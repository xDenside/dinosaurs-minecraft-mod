package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Puts the small life round the players of a prehistoric world, a few at a time and never many: dragonflies over the
 * water of the delta and the swamp by day, Zalambdalestes in the forest undergrowth, mostly from dusk on. They are
 * ambient animals: nobody keeps them, and they are gone once everyone is far away.
 */
public final class Critters {
    private static final int EVERY = 40;
    /** Most dragonflies round one player, and most small mammals by night (by day a quarter of that). */
    static final int DRAGONFLIES = 6;
    static final int MAMMALS = 4;
    private static final double AROUND = 48;

    public static final Set<DeltaTerrain.Zone> WATERS = Set.of(DeltaTerrain.Zone.SWAMP, DeltaTerrain.Zone.RIVER, DeltaTerrain.Zone.FLATS, DeltaTerrain.Zone.LAKE);
    public static final Set<DeltaTerrain.Zone> WOODS = Set.of(DeltaTerrain.Zone.GROVE, DeltaTerrain.Zone.JUNGLE, DeltaTerrain.Zone.CONIFER, DeltaTerrain.Zone.VALLEY, DeltaTerrain.Zone.SWAMP);

    private Critters() {}

    /** Only in the dinosaurs' own worlds, and only where the game is spawning animals at all. */
    public static boolean livesHere(ServerLevel level) {
        return level.dimension() == ServerLevel.OVERWORLD && DeltaWorld.isPrehistoric(level) && level.getGameRules().get(GameRules.SPAWN_MOBS);
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 5 || !livesHere(level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            populate(level, player.blockPosition(), level.getRandom());
        }
    }

    /** A few tries round one place; returns how many came. Nothing at all outside a prehistoric world. */
    public static int populate(ServerLevel level, BlockPos around, RandomSource random) {
        if (!livesHere(level)) {
            return 0;
        }
        int made = 0;
        AABB near = new AABB(around).inflate(AROUND, 24, AROUND);
        if (level.isBrightOutside() && !level.isRaining()
                && level.getEntitiesOfClass(MeganeuraEntity.class, near).size() < DRAGONFLIES) {
            for (int i = 0; i < 3; i++) {
                made += dragonflies(level, around, random);
            }
        }
        int mammals = level.isBrightOutside() ? MAMMALS / 4 : MAMMALS;
        if (level.getEntitiesOfClass(ZalambdalestesEntity.class, near).size() < mammals) {
            for (int i = 0; i < 2; i++) {
                made += mammal(level, around, random);
            }
        }
        return made;
    }

    /** Somewhere 12 to 40 blocks out, where the player is not looking straight at it being made. */
    private static BlockPos column(BlockPos around, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        double far = 12 + random.nextDouble() * 28;
        return BlockPos.containing(around.getX() + Math.cos(angle) * far, 0, around.getZ() + Math.sin(angle) * far);
    }

    private static DeltaTerrain.Zone zone(ServerLevel level, BlockPos column) {
        return DeltaWorld.terrain(level).sample(column.getX(), column.getZ()).zone();
    }

    private static int dragonflies(ServerLevel level, BlockPos around, RandomSource random) {
        BlockPos column = column(around, random);
        if (!level.hasChunkAt(column) || !WATERS.contains(zone(level, column))) {
            return 0;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        if (!level.getFluidState(column.atY(top - 1)).is(FluidTags.WATER)) {
            return 0;
        }
        int made = 0;
        for (int k = 1 + random.nextInt(2); k > 0; k--) {
            made += spawn(level, Life.MEGANEURA.get().create(level, EntitySpawnReason.NATURAL), column.getX() + random.nextDouble(), top + 1.5 + random.nextDouble() * 2,
                    column.getZ() + random.nextDouble(), random) ? 1 : 0;
        }
        return made;
    }

    private static int mammal(ServerLevel level, BlockPos around, RandomSource random) {
        BlockPos column = column(around, random);
        if (!level.hasChunkAt(column) || !WOODS.contains(zone(level, column))) {
            return 0;
        }
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        // On the ground, in the open air or under a plant, never on water.
        if (!level.getFluidState(at.below()).isEmpty() || !level.getFluidState(at).isEmpty() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)
                || !(level.getBlockState(at).isAir() || ZalambdalestesEntity.cover(level.getBlockState(at)))) {
            return 0;
        }
        return spawn(level, Life.ZALAMBDALESTES.get().create(level, EntitySpawnReason.NATURAL), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random) ? 1 : 0;
    }

    private static boolean spawn(ServerLevel level, Mob critter, double x, double y, double z, RandomSource random) {
        if (critter == null) {
            return false;
        }
        critter.snapTo(x, y, z, random.nextFloat() * 360, 0);
        if (!level.noCollision(critter)) {
            return false;
        }
        critter.finalizeSpawn(level, level.getCurrentDifficultyAt(critter.blockPosition()), EntitySpawnReason.NATURAL, null);
        return level.addFreshEntity(critter);
    }
}
