package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdStyle;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.world.Wildlife;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Hunts you can watch: now and then, when a wild Allosaurus pair or a raptor pack lives near a player and a small or young plant
 * eater is within their reach, they go after it, in sight of the player if they can. The kill leaves a carcass ({@link Carcasses}).
 * They never go after anything tame. The hunt itself is the hunters' own goals; this only points them at the prey.
 */
public final class Hunts {
    private static final int EVERY = 200;
    /** About once in this many ticks a player spends near hunters and prey. */
    private static final int ODDS = 9000;
    /** At least this long between two hunts started this way. */
    private static final int REST = 6000;
    private static final double SEARCH = 80;
    private static final double REACH = 40;
    /** Hunters that go after prey this way. */
    public static final Set<DinosaurSpecies> HUNTERS = Set.of(Species.ALLOSAURUS, Species.VELOCIRAPTOR, Species.DILOPHOSAURUS);
    /** Small plant eaters that are prey even grown up. */
    public static final Set<DinosaurSpecies> SMALL = Set.of(Species.GALLIMIMUS, Species.PROTOCERATOPS);

    private static long quietUntil;

    private Hunts() {}

    public static void onLevelTick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 17 || level.dimension() != ServerLevel.OVERWORLD) {
            return;
        }
        if (quietUntil > level.getGameTime() + REST) {
            quietUntil = 0;      // another world, with its own clock
        }
        if (level.getGameTime() < quietUntil || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && level.getRandom().nextInt(ODDS / EVERY) == 0 && start(level, player, false)) {
                return;
            }
        }
    }

    /** Whether this animal is fair prey for a watched hunt: wild, not ridden, not migrating, small or young. */
    public static boolean prey(HerdGrazerEntity grazer) {
        return grazer.isAlive() && !grazer.isTame() && !grazer.isVehicle() && !grazer.isLeashed() && !Migrations.migrating(grazer)
                && grazer.species() != Species.COMPSOGNATHUS && !grazer.style().giant()
                && (grazer.young() && grazer.getBbHeight() < 3 || SMALL.contains(grazer.species()) || grazer.style().temper() == HerdStyle.Temper.FLEES && grazer.getBbHeight() < 2.4);
    }

    /** Whether this one could start a hunt now. */
    public static boolean hunter(CompanionEntity dino) {
        return dino.isAlive() && !dino.isTame() && !dino.young() && HUNTERS.contains(dino.species()) && (dino.getTarget() == null || !dino.getTarget().isAlive())
                && !(dino instanceof ApexPredatorEntity apex && (apex.full() || apex.retreating()));
    }

    /** Points hunters near this player at prey near them; with force and nobody there, brings a raptor pack and a small herd. */
    public static boolean start(ServerLevel level, ServerPlayer player, boolean force) {
        List<CompanionEntity> hunters = level.getEntitiesOfClass(CompanionEntity.class, player.getBoundingBox().inflate(SEARCH, 30, SEARCH), Hunts::hunter);
        hunters.sort(Comparator.comparingDouble(player::distanceToSqr));
        for (CompanionEntity first : hunters) {
            List<CompanionEntity> group = group(level, first);
            HerdGrazerEntity prey = preyNear(level, first, player);
            if (prey != null) {
                chase(group, prey);
                quietUntil = level.getGameTime() + REST;
                return true;
            }
        }
        if (!force) {
            return false;
        }
        return bring(level, player);
    }

    /** The hunters that go together: its kind close by (the Allosaurus and its mate) and, for raptors, the whole pack. */
    static List<CompanionEntity> group(ServerLevel level, CompanionEntity first) {
        List<CompanionEntity> pair = new ArrayList<>(level.getEntitiesOfClass(CompanionEntity.class, first.getBoundingBox().inflate(28, 10, 28),
                mate -> mate.getType() == first.getType() && hunter(mate)));
        if (first instanceof PackHunterEntity raptor) {
            for (CompanionEntity member : raptor.pack()) {
                if (hunter(member) && !pair.contains(member)) {
                    pair.add(member);
                }
            }
        }
        if (!pair.contains(first)) {
            pair.add(first);
        }
        return pair;
    }

    /** The best prey for them: a calf before a grown one, a stander before a runner, close to the hunters, and nearer the player is better. */
    private static @Nullable HerdGrazerEntity preyNear(ServerLevel level, CompanionEntity hunter, ServerPlayer player) {
        return level.getEntitiesOfClass(HerdGrazerEntity.class, hunter.getBoundingBox().inflate(REACH, 12, REACH), Hunts::prey).stream()
                .min(Comparator.comparingDouble(prey -> prey.distanceTo(hunter) + prey.distanceTo(player) * 0.5 + (prey.young() ? 0 : 30)
                        + (prey.style().temper() == HerdStyle.Temper.FLEES ? 20 : 0))).orElse(null);
    }

    static void chase(List<CompanionEntity> group, HerdGrazerEntity prey) {
        for (CompanionEntity hunter : group) {
            hunter.setTarget(prey);
        }
        com.xdenside.dinosaurs.DinosaursMod.LOGGER.info("Hunt: {} {} after a {} at {}", group.size(), group.getFirst().species().id(), prey.species().id(), prey.blockPosition());
    }

    /** Whether the ground is open and fairly level along this stretch: dry, loaded, no step of more than two blocks. */
    private static boolean level(ServerLevel level, Vec3 from, Vec3 way, double length) {
        int last = Integer.MIN_VALUE;
        for (double d = 0; d <= length; d += 4) {
            BlockPos column = BlockPos.containing(from.add(way.scale(d)));
            if (!level.hasChunkAt(column)) {
                return false;
            }
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            if (!level.getFluidState(column.atY(y - 1)).isEmpty() || last != Integer.MIN_VALUE && Math.abs(y - last) > 2) {
                return false;
            }
            last = y;
        }
        return true;
    }

    /** On open level ground, a small herd of Protoceratops (they stand and fight, so the raptors catch one) about 24 blocks from the player and a raptor pack beyond it, then the chase. */
    private static boolean bring(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3 way = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 herdAt = player.position().add(way.scale(24));
            Vec3 packAt = player.position().add(way.scale(44));
            if (!level(level, player.position().add(way.scale(14)), way, 36)) {
                continue;
            }
            List<HerdGrazerEntity> herd = new ArrayList<>();
            List<CompanionEntity> pack = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                BlockPos column = BlockPos.containing(herdAt.x + random.nextInt(7) - 3, 0, herdAt.z + random.nextInt(7) - 3);
                if (level.hasChunkAt(column) && Wildlife.place(level, Species.PROTOCERATOPS, column, random, false) instanceof HerdGrazerEntity grazer) {
                    herd.add(grazer);
                }
            }
            for (int i = 0; i < 3 && !herd.isEmpty(); i++) {
                BlockPos column = BlockPos.containing(packAt.x + random.nextInt(5) - 2, 0, packAt.z + random.nextInt(5) - 2);
                if (level.hasChunkAt(column) && Wildlife.place(level, Species.VELOCIRAPTOR, column, random, false) instanceof CompanionEntity raptor) {
                    pack.add(raptor);
                }
            }
            if (herd.isEmpty() || pack.isEmpty()) {
                herd.forEach(net.minecraft.world.entity.Entity::discard);
                pack.forEach(net.minecraft.world.entity.Entity::discard);
                continue;
            }
            HerdGrazerEntity prey = herd.stream().min(Comparator.comparingDouble(grazer -> grazer.distanceToSqr(pack.getFirst()))).orElseThrow();
            chase(pack, prey);
            quietUntil = level.getGameTime() + REST;
            return true;
        }
        return false;
    }
}
