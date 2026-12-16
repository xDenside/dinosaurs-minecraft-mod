package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Thunderstorms in the dinosaur lands. Lightning goes for the tallest tree or the highest ground near where it was going to
 * strike, and sets a tree alight; herds close by run from it together. Never moved onto anything people built.
 */
public final class Storms {
    /** How far from the strike herds still take fright. */
    public static final double SPOOKS = 48;
    private static final int SEEKS = 12;

    private Storms() {}

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt) || !(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()
                || bolt.getCause() != null || level.dimension() != ServerLevel.OVERWORLD || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        BlockPos at = bolt.blockPosition();
        BlockPos better = seek(level, at, level.getRandom());
        if (better != null) {
            bolt.snapTo(Vec3.atBottomCenterOf(better));
            ignite(level, better, level.getRandom());
            at = better;
        }
        spook(level, Vec3.atCenterOf(at));
    }

    /** Every wild herd within reach runs from that spot. */
    public static void spook(ServerLevel level, Vec3 strike) {
        java.util.Set<HerdGrazerEntity> told = new java.util.HashSet<>();
        for (HerdGrazerEntity dino : level.getEntitiesOfClass(HerdGrazerEntity.class, new AABB(strike, strike).inflate(SPOOKS, 32, SPOOKS),
                dino -> dino.isAlive() && !dino.isTame() && dino.position().distanceTo(strike) < SPOOKS)) {
            if (told.add(dino)) {
                dino.spook(strike);
                told.addAll(dino.herd());
            }
        }
    }

    /**
     * The highest point within a few blocks, a tree crown counting a little more. Null when the strike should stay where it is:
     * on a lightning rod, on an animal, or when the better spot is anything but plain land and trees.
     */
    static BlockPos seek(ServerLevel level, BlockPos at, RandomSource random) {
        if (level.getBlockState(at.below()).is(BlockTags.LIGHTNING_RODS) || !level.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(1.5)).isEmpty()) {
            return null;
        }
        BlockPos best = null;
        double most = score(level, at);
        for (int i = 0; i < 28; i++) {
            BlockPos column = at.offset(random.nextInt(SEEKS * 2 + 1) - SEEKS, 0, random.nextInt(SEEKS * 2 + 1) - SEEKS);
            if (!level.hasChunkAt(column)) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            double score = score(level, top);
            if (score > most + 2 && wild(level, top.below()) && level.isRainingAt(top)) {
                most = score;
                best = top;
            }
        }
        return best != null && !nearHome(level, best) ? best : null;
    }

    private static double score(ServerLevel level, BlockPos top) {
        BlockState below = level.getBlockState(top.below());
        return top.getY() + (below.is(BlockTags.LEAVES) ? 4 : below.is(BlockTags.LOGS) ? 3 : 0);
    }

    /** Leaves, wood and natural ground: never a roof or a wall. */
    private static boolean wild(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW) || state.is(Blocks.GRAVEL) || state.is(com.xdenside.dinosaurs.registry.ModBlocks.VOLCANIC_ASH.get())
                || state.is(BlockTags.TERRACOTTA);
    }

    /** Anything with a block entity (chest, bed, furnace, sign, trough, egg) or a tame animal close by means people live there. */
    private static boolean nearHome(ServerLevel level, BlockPos pos) {
        if (!level.getEntitiesOfClass(CompanionEntity.class, new AABB(pos).inflate(16), CompanionEntity::isTame).isEmpty()) {
            return true;
        }
        for (int cx = (pos.getX() - 16) >> 4; cx <= (pos.getX() + 16) >> 4; cx++) {
            for (int cz = (pos.getZ() - 16) >> 4; cz <= (pos.getZ() + 16) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    return true;
                }
                for (BlockPos be : chunk.getBlockEntities().keySet()) {
                    if (be.distManhattan(pos) < 24 && !level.getBlockState(be).is(com.xdenside.dinosaurs.registry.ModBlocks.VENT.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** A crown that was struck catches: a few flames along its top as well as where the bolt came down. */
    private static void ignite(ServerLevel level, BlockPos top, RandomSource random) {
        if (!level.getBlockState(top.below()).is(BlockTags.LEAVES) || !level.canSpreadFireAround(top)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            BlockPos column = top.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            if (Math.abs(at.getY() - top.getY()) < 4 && level.getBlockState(at).isAir() && level.getBlockState(at.below()).is(BlockTags.LEAVES)) {
                BlockState fire = BaseFireBlock.getState(level, at);
                if (fire.canSurvive(level, at)) {
                    level.setBlockAndUpdate(at, fire);
                }
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos at = top.below(2).relative(side);
            if (random.nextBoolean() && level.getBlockState(at).isAir() && BaseFireBlock.getState(level, at).canSurvive(level, at)) {
                level.setBlockAndUpdate(at, BaseFireBlock.getState(level, at));
            }
        }
    }
}
