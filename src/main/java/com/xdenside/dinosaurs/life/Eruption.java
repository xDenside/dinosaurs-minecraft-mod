package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.registry.ModParticles;
import com.xdenside.dinosaurs.world.Storms;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Now and then a volcano wakes while somebody is near it: the ground rumbles, the plume swells, ash comes down (drawn on the
 * client, see {@code client/life/Ashfall}), lumps of lava fly out and land within about sixty blocks, and every wild herd
 * close by stampedes away. A minute and a half later it settles. A lava bomb never lands on anything people built.
 */
public final class Eruption {
    /** How long one lasts, in ticks. */
    public static final int LENGTH = 1800;
    /** How near a player must be for one to start by itself. */
    public static final double NEAR = 400;
    /** About once in this many ticks spent near a volcano. */
    private static final int ODDS = 3 * 24000;
    private static final int ROLL_EVERY = 200;
    /** Herds this close to the crater run when it wakes. */
    public static final double SPOOKS = 140;
    /** How far from the crater the bombs come down. */
    private static final double LEAST = 14;
    private static final double MOST = 60;
    private static final int MOST_BOMBS = 30;

    private record Active(DeltaTerrain.Crater crater, long start) {}

    private static Active active;
    private static long quietUntil;
    private static int bombs;

    private Eruption() {}

    public static boolean active() {
        return active != null;
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ServerLevel.OVERWORLD) {
            active = null;
            quietUntil = 0;
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD) {
            return;
        }
        if (active != null) {
            tick(level);
        } else if (level.getGameTime() % ROLL_EVERY == 0 && level.getGameTime() > quietUntil && DeltaWorld.isPrehistoric(level)) {
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && level.getRandom().nextInt(ODDS / ROLL_EVERY) == 0) {
                    nearest(level, player.position(), NEAR).ifPresent(crater -> start(level, crater));
                    return;
                }
            }
        }
    }

    public static Optional<DeltaTerrain.Crater> nearest(ServerLevel level, Vec3 from, double range) {
        if (!DeltaWorld.isPrehistoric(level)) {
            return Optional.empty();
        }
        return DeltaWorld.terrain(level).cratersNear(from.x, from.z, range).stream()
                .min(java.util.Comparator.comparingDouble(c -> Math.hypot(c.x() - from.x, c.z() - from.z)));
    }

    /** Wakes this crater now. */
    public static void start(ServerLevel level, DeltaTerrain.Crater crater) {
        active = new Active(crater, level.getGameTime());
        bombs = 0;
        Vec3 at = new Vec3(crater.x(), crater.y(), crater.z());
        spookHerds(level, at, SPOOKS);
        rumble(level, at);
        sync(level);
        com.xdenside.dinosaurs.DinosaursMod.LOGGER.info("Eruption at {} {} {}", (int) crater.x(), (int) crater.y(), (int) crater.z());
    }

    public static void stop(ServerLevel level) {
        if (active != null) {
            active = null;
            quietUntil = level.getGameTime() + 24000;
            PacketDistributor.sendToPlayersInDimension(level, new EruptionSync(0, 0, 0, 0));
        }
    }

    private static void tick(ServerLevel level) {
        long t = level.getGameTime() - active.start;
        DeltaTerrain.Crater c = active.crater;
        Vec3 crater = new Vec3(c.x(), c.y(), c.z());
        if (t >= LENGTH) {
            stop(level);
            return;
        }
        RandomSource random = level.getRandom();
        // The plume swells over the first half minute and dies down over the last.
        float swell = Math.min(1, t / 600F) * Math.min(1, (LENGTH - t) / 400F);
        if (t % 2 == 0) {
            for (ServerPlayer player : level.players()) {
                if (flat(player.position(), crater) > 700) {
                    continue;
                }
                for (int k = 0; k < 2; k++) {
                    level.sendParticles(player, ModParticles.VOLCANO_SMOKE.get(), true, true,
                            c.x() + (random.nextDouble() - 0.5) * (12 + 14 * swell), c.y() + 4 + random.nextDouble() * 6, c.z() + (random.nextDouble() - 0.5) * (12 + 14 * swell),
                            0, (random.nextDouble() - 0.5) * 0.1, 0.18 + 0.3 * swell, (random.nextDouble() - 0.5) * 0.1, 1);
                }
                if (t % 4 == 0 && flat(player.position(), crater) < 300) {
                    level.sendParticles(player, ParticleTypes.LAVA, true, true, c.x(), c.y() + 2, c.z(), 6 + (int) (10 * swell), 4, 1, 4, 0.4);
                }
            }
        }
        if (t % 40 == 0) {
            sync(level);
        }
        if (t > 0 && t % 450 == 0 && t < LENGTH - 300) {
            rumble(level, crater);
            spookHerds(level, crater, SPOOKS);
        }
        if (t > 80 && t < LENGTH - 250 && t % 20 == 0 && bombs < MOST_BOMBS && random.nextFloat() < 0.7F && level.isPositionEntityTicking(BlockPos.containing(crater))) {
            for (int k = 1 + random.nextInt(2); k > 0; k--) {
                launch(level, crater, random);
            }
        }
    }

    private static double flat(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static void sync(ServerLevel level) {
        long t = level.getGameTime() - active.start;
        DeltaTerrain.Crater c = active.crater;
        for (ServerPlayer player : level.players()) {
            if (flat(player.position(), new Vec3(c.x(), 0, c.z())) < 800) {
                PacketDistributor.sendToPlayer(player, new EruptionSync(c.x(), c.y(), c.z(), (int) (LENGTH - t)));
            }
        }
    }

    /** A deep, quiet roll of thunder from the mountain's direction for everyone in earshot. */
    private static void rumble(ServerLevel level, Vec3 crater) {
        for (ServerPlayer player : level.players()) {
            double far = flat(player.position(), crater);
            if (far < NEAR + 100) {
                Vec3 toward = crater.subtract(player.position()).multiply(1, 0, 1).normalize().scale(Math.min(far, 12));
                level.playSound(null, player.getX() + toward.x, player.getY() + 2, player.getZ() + toward.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                        (float) (0.55 * (1 - far / (NEAR + 120))), 0.45F + level.getRandom().nextFloat() * 0.1F);
            }
        }
    }

    /** One bomb out of the crater towards a spot 14 to 60 blocks off. */
    public static LavaBomb launch(ServerLevel level, Vec3 crater, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        double far = LEAST + random.nextDouble() * (MOST - LEAST);
        int x = (int) Math.floor(crater.x + Math.cos(angle) * far);
        int z = (int) Math.floor(crater.z + Math.sin(angle) * far);
        double ground = level.hasChunkAt(new BlockPos(x, 0, z)) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) : crater.y - 20;
        Vec3 from = crater.add(0, 8, 0);
        LavaBomb bomb = new LavaBomb(level, from, LavaBomb.aim(from, new Vec3(x + 0.5, ground, z + 0.5), 70 + random.nextInt(30)));
        level.addFreshEntity(bomb);
        bombs++;
        level.playSound(null, from.x, from.y, from.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2.5F, 0.45F);
        return bomb;
    }

    /** Natural rock, soil, sand and ash: what a bomb may melt into. */
    private static boolean meltable(BlockState state) {
        return state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.GRAVEL)
                || state.is(BlockTags.TERRACOTTA) || state.is(com.xdenside.dinosaurs.registry.ModBlocks.VOLCANIC_ASH.get()) || state.is(com.xdenside.dinosaurs.registry.ModBlocks.BLACK_SAND.get())
                || state.is(Blocks.BASALT) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SNOW_BLOCK);
    }

    /**
     * Where a bomb came down: a magma block where it struck, basalt splashed round it on the surface, a lick of fire, herds
     * close by bolt. Nothing changes on anything built, nor anywhere people live (block entities or tame animals near).
     * @return whether the ground was changed
     */
    public static boolean splash(ServerLevel level, BlockPos hit) {
        Vec3 at = Vec3.atCenterOf(hit);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 1, at.z, 12, 0.6, 0.3, 0.6, 0.2);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 10, 0.8, 0.5, 0.8, 0.03);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.7F, 0.7F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hit.above()).inflate(2))) {
            near.igniteForSeconds(2);
        }
        Storms.spook(level, at);
        if (!meltable(level.getBlockState(hit)) || Storms.nearHome(level, hit) || !level.getBlockState(hit.above()).getCollisionShape(level, hit.above()).isEmpty()) {
            return false;
        }
        RandomSource random = level.getRandom();
        level.setBlock(hit, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (random.nextInt(3) == 0) {
                continue;
            }
            BlockPos column = hit.relative(side);
            // the surface next to it: the same height, or one up or down
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos pos = column.above(dy);
                if (meltable(level.getBlockState(pos)) && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                    level.setBlock(pos, (random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BASALT).defaultBlockState(), Block.UPDATE_ALL);
                    break;
                }
            }
        }
        BlockPos above = hit.above();
        if (random.nextInt(3) == 0 && level.getBlockState(above).canBeReplaced() && level.getFluidState(above).isEmpty()) {
            BlockState fire = BaseFireBlock.getState(level, above);
            if (fire.canSurvive(level, above)) {
                level.setBlockAndUpdate(above, fire);
            }
        }
        return true;
    }

    /** Every wild herd within range runs from that spot. */
    public static int spookHerds(ServerLevel level, Vec3 from, double range) {
        Set<HerdGrazerEntity> told = new HashSet<>();
        for (HerdGrazerEntity dino : level.getEntitiesOfClass(HerdGrazerEntity.class, new AABB(from, from).inflate(range, 80, range),
                dino -> dino.isAlive() && !dino.isTame() && dino.position().distanceTo(from) < range)) {
            if (told.add(dino)) {
                dino.spook(from);
                told.addAll(dino.herd());
            }
        }
        return told.size();
    }
}
