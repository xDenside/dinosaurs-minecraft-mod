package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.Storms;
import com.xdenside.dinosaurs.world.Wildlife;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import com.xdenside.dinosaurs.world.site.Site;
import com.xdenside.dinosaurs.world.site.Sites;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Fresh tracks. Every alpha, and now and then a big "wanderer" put down far from the players, presses footprints into soft
 * ground as it goes ({@link TrackBlock}, gone in three minutes). Look at one and the journal says what made it, if it knows.
 * Tracks are laid only in air over plain natural ground, never by anything people built and never near a site.
 */
public final class Tracks {
    /** At most this many fresh prints in the world at once; the oldest go first. */
    public static final int MOST = 240;
    /** Tag on a wanderer: a big animal that leaves tracks too. */
    public static final String WANDERER = "dinosaurs.wanderer";
    private static final int WANDER_EVERY = 1200;
    /** Chance per player per minute that a wanderer is put down somewhere near. */
    private static final float WANDER_CHANCE = 1 / 10F;

    private record Print(DinosaurSpecies species, boolean alpha) {}

    private static final ArrayDeque<BlockPos> ORDER = new ArrayDeque<>();
    private static final Map<BlockPos, Print> PRINTS = new HashMap<>();
    private static final Map<Entity, Vec3> LAST = new WeakHashMap<>();
    private static final Map<Entity, Boolean> FOOT = new WeakHashMap<>();
    private static final Map<UUID, BlockPos> TOLD = new HashMap<>();

    private Tracks() {}

    public static int count() {
        return PRINTS.size();
    }

    /** Wipes what is remembered (and every remembered print that can be reached), for the tests. */
    public static void clear(ServerLevel level) {
        for (BlockPos pos : ORDER) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(Life.TRACK.get())) {
                level.removeBlock(pos, false);
            }
        }
        ORDER.clear();
        PRINTS.clear();
        LAST.clear();
    }

    static void forget(BlockPos pos) {
        if (PRINTS.remove(pos) != null) {
            ORDER.remove(pos);
        }
    }

    public static boolean leavesTracks(Entity entity) {
        return entity instanceof CompanionEntity dino && dino.isAlive() && !dino.isTame() && !dino.young()
                && (dino.isAlpha() || dino.entityTags().contains(WANDERER));
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof CompanionEntity dino && dino.level() instanceof ServerLevel level && dino.tickCount % 4 == 0 && leavesTracks(dino)) {
            step(level, dino);
        }
    }

    /** Called as it walks: a print every stride on the ground under it. */
    public static void step(ServerLevel level, DinosaurEntity dino) {
        if (!dino.onGround() || dino.isInWater() || dino.isPassenger() || dino.species().behaviorClass() == BehaviorClass.SWIMMER) {
            return;
        }
        Vec3 last = LAST.get(dino);
        double stride = Math.max(1.4, dino.getBbWidth() * 0.7);
        if (last != null && last.distanceToSqr(dino.position()) < stride * stride) {
            return;
        }
        Vec3 way = last == null ? Vec3.directionFromRotation(0, dino.getYRot()) : dino.position().subtract(last);
        LAST.put(dino, dino.position());
        // The feet: a little to the left, then a little to the right, of the line it walks.
        boolean left = FOOT.merge(dino, true, (was, x) -> !was);
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize().scale(dino.getBbWidth() * 0.25 * (left ? 1 : -1));
        BlockPos at = BlockPos.containing(dino.position().add(side));
        place(level, at, Direction.getApproximateNearest(way.x, 0, way.z), dino.getBbWidth() > 1.3F, new Print(dino.species(), dino instanceof CompanionEntity c && c.isAlpha()));
    }

    /** Lays one print if it may go there. */
    public static boolean place(ServerLevel level, BlockPos at, Direction facing, boolean big, DinosaurSpecies species, boolean alpha) {
        return place(level, at, facing, big, new Print(species, alpha));
    }

    private static boolean place(ServerLevel level, BlockPos at, Direction facing, boolean big, Print print) {
        if (facing.getAxis().isVertical()) {
            facing = Direction.NORTH;
        }
        if (!allowed(level, at)) {
            return false;
        }
        level.setBlock(at, Life.TRACK.get().defaultBlockState().setValue(TrackBlock.FACING, facing).setValue(TrackBlock.BIG, big), Block.UPDATE_ALL);
        PRINTS.put(at.immutable(), print);
        ORDER.add(at.immutable());
        while (ORDER.size() > MOST) {
            BlockPos old = ORDER.poll();
            PRINTS.remove(old);
            if (level.isLoaded(old) && level.getBlockState(old).is(Life.TRACK.get())) {
                level.removeBlock(old, false);
            }
        }
        return true;
    }

    /** Air over plain natural ground, nobody living close by, no site. */
    public static boolean allowed(ServerLevel level, BlockPos at) {
        if (!level.isLoaded(at) || !level.getBlockState(at).isAir() || !level.getFluidState(at).isEmpty()) {
            return false;
        }
        BlockPos below = at.below();
        BlockState ground = level.getBlockState(below);
        if (!soft(ground) || !ground.isFaceSturdy(level, below, Direction.UP) || Storms.nearHome(level, at)) {
            return false;
        }
        if (DeltaWorld.isPrehistoric(level)) {
            DeltaTerrain terrain = DeltaWorld.terrain(level);
            for (Site site : Site.values()) {
                if (Sites.within(site, terrain, at.getX(), at.getZ(), site.keepOff)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Grass, dirt, mud and sand, and the land's own forest floor, black sand and ash. */
    public static boolean soft(BlockState ground) {
        return ground.is(BlockTags.SUBSTRATE_OVERWORLD) || ground.is(BlockTags.SAND) || ground.is(ModBlocks.FOREST_FLOOR.get()) || ground.is(ModBlocks.BLACK_SAND.get())
                || ground.is(ModBlocks.VOLCANIC_ASH.get());
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ServerLevel.OVERWORLD) {
            ORDER.clear();
            PRINTS.clear();
            LAST.clear();
            TOLD.clear();
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD) {
            return;
        }
        if (level.getGameTime() % 10 == 3) {
            for (ServerPlayer player : level.players()) {
                look(level, player);
            }
        }
        if (level.getGameTime() % WANDER_EVERY == 11 && DeltaWorld.isPrehistoric(level) && level.getGameRules().get(GameRules.SPAWN_MOBS)) {
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && level.getRandom().nextFloat() < WANDER_CHANCE) {
                    wanderer(level, player, level.getRandom());
                }
            }
        }
        if (level.getGameTime() % 200 == 17) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof DinosaurEntity dino && dino.entityTags().contains(WANDERER) && dino.isAlive()) {
                    // Passing through: once nobody is near, it has gone on its way.
                    if (level.getNearestPlayer(dino, 160) == null && !(dino instanceof CompanionEntity c && c.isTame())) {
                        dino.discard();
                    } else {
                        roam(dino);
                    }
                }
            }
        }
    }

    /** The journal's hint for the print a player is looking at. */
    private static void look(ServerLevel level, ServerPlayer player) {
        HitResult hit = player.pick(10, 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = block.getBlockPos();
        if (!level.getBlockState(pos).is(Life.TRACK.get()) || pos.equals(TOLD.get(player.getUUID()))) {
            return;
        }
        TOLD.put(player.getUUID(), pos.immutable());
        player.sendOverlayMessage(hint(level, PRINTS.get(pos)));
    }

    private static Component hint(ServerLevel level, Print print) {
        if (print == null) {
            return Component.translatable("track.dinosaurs.unknown");
        }
        boolean known = FieldJournal.of(level).notes().has(print.species(), Note.SEEN);
        if (!known) {
            return Component.translatable(print.alpha() ? "track.dinosaurs.unknown_huge" : "track.dinosaurs.unknown");
        }
        Component name = Component.translatable("entity.dinosaurs." + print.species().id());
        return Component.translatable(print.alpha() ? "track.dinosaurs.alpha" : "track.dinosaurs.known", name);
    }

    /** For the tests: the hint for whatever print lies at this place. */
    public static Component hintAt(ServerLevel level, BlockPos pos) {
        return hint(level, PRINTS.get(pos));
    }

    // --- wanderers ----------------------------------------------------------------------------------------------------

    /** Which big animal might be walking through, by the land. */
    private static List<DinosaurSpecies> walkers(DeltaTerrain.Zone zone) {
        return switch (zone) {
            case FLATS, RIVER -> List.of(Species.TRICERATOPS, Species.TRICERATOPS, Species.BRACHIOSAURUS, Species.TYRANNOSAURUS);
            case GROVE, VALLEY -> List.of(Species.TRICERATOPS, Species.PARASAUROLOPHUS, Species.DIPLODOCUS);
            case JUNGLE -> List.of(Species.ANKYLOSAURUS, Species.TYRANNOSAURUS);
            case HIGHLANDS -> List.of(Species.BRACHIOSAURUS, Species.ANKYLOSAURUS);
            case CONIFER -> List.of(Species.STEGOSAURUS, Species.STEGOSAURUS, Species.ALLOSAURUS);
            case SNOWFIELD, SNOW_WOOD -> List.of(Species.PACHYRHINOSAURUS, Species.NANUQSAURUS);
            case SWAMP -> List.of(Species.SPINOSAURUS, Species.PARASAUROLOPHUS);
            case BADLANDS -> List.of(Species.ANKYLOSAURUS);
            default -> List.of();
        };
    }

    /** One big animal, alone, somewhere in loaded land 70 to 130 blocks from this player, unless one is about already. */
    public static DinosaurEntity wanderer(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (!level.getEntitiesOfClass(DinosaurEntity.class, player.getBoundingBox().inflate(400, 200, 400), d -> d.entityTags().contains(WANDERER)).isEmpty()) {
            return null;
        }
        for (int tries = 0; tries < 8; tries++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double far = 70 + random.nextDouble() * 60;
            BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * far, 0, player.getZ() + Math.sin(angle) * far);
            if (!level.hasChunkAt(column)) {
                continue;
            }
            DeltaTerrain.Zone zone = DeltaWorld.terrain(level).sample(column.getX(), column.getZ()).zone();
            List<DinosaurSpecies> kinds = walkers(zone).stream()
                    .filter(s -> Math.hypot(column.getX(), column.getZ()) > 250 || s.behaviorClass() != BehaviorClass.APEX_PREDATOR).toList();
            if (kinds.isEmpty()) {
                continue;
            }
            DinosaurEntity dino = Wildlife.place(level, kinds.get(random.nextInt(kinds.size())), column, random, false);
            if (dino != null) {
                dino.addTag(WANDERER);
                return dino;
            }
        }
        return null;
    }

    /** A wanderer keeps going: a fresh point ahead of it whenever it stops. */
    private static void roam(DinosaurEntity dino) {
        if (dino.getTarget() != null || !dino.getNavigation().isDone() || dino.isVehicle()) {
            return;
        }
        float yaw = dino.getYRot() + (dino.getRandom().nextFloat() - 0.5F) * 70;
        Vec3 to = dino.position().add(Vec3.directionFromRotation(0, yaw).scale(22));
        dino.getNavigation().moveTo(to.x, to.y, to.z, 0.8);
    }
}
