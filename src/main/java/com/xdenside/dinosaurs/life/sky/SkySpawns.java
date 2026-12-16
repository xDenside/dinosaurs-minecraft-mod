package com.xdenside.dinosaurs.life.sky;

import com.xdenside.dinosaurs.life.Critters;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Puts the coast's small life round the players of a prehistoric world, a little at a time: a flock or two of Rhamphorhynchus
 * over the coast and the big lakes by day, fish schools and ammonites in the shallows and over the reefs, horseshoe crabs on the
 * beaches and swamp banks (more at night). Same rules as {@link Critters}: nothing in other worlds or with mob spawning off.
 */
public final class SkySpawns {
    private static final int EVERY = 40;
    static final int FLOCKS = 2;
    static final int SCHOOLS = 4;
    static final int AMMONITES = 4;
    static final int CRABS_NIGHT = 6;
    static final int CRABS_DAY = 2;

    public static final Set<DeltaTerrain.Zone> FLOCK_ZONES = Set.of(DeltaTerrain.Zone.COAST, DeltaTerrain.Zone.LAKE);
    public static final Set<DeltaTerrain.Zone> SCHOOL_ZONES = Set.of(DeltaTerrain.Zone.COAST, DeltaTerrain.Zone.SEA, DeltaTerrain.Zone.LAKE);
    public static final Set<DeltaTerrain.Zone> AMMONITE_ZONES = Set.of(DeltaTerrain.Zone.COAST, DeltaTerrain.Zone.SEA);
    public static final Set<DeltaTerrain.Zone> CRAB_ZONES = Set.of(DeltaTerrain.Zone.COAST, DeltaTerrain.Zone.SWAMP);

    private SkySpawns() {}

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 25 || !Critters.livesHere(level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            populate(level, player.blockPosition(), level.getRandom());
        }
    }

    /** A few tries round one place; returns how many came. Nothing at all outside a prehistoric world. */
    public static int populate(ServerLevel level, BlockPos around, RandomSource random) {
        if (!Critters.livesHere(level)) {
            return 0;
        }
        int made = 0;
        if (level.isBrightOutside() && !level.isThundering() && random.nextInt(3) == 0) {
            Set<Integer> flocks = new HashSet<>();
            level.getEntitiesOfClass(RhamphorhynchusEntity.class, new AABB(around).inflate(128, 64, 128)).forEach(bird -> flocks.add(bird.flock()));
            if (flocks.size() < FLOCKS) {
                made += flock(level, around, random);
            }
        }
        if (level.getEntitiesOfClass(FishSchoolEntity.class, new AABB(around).inflate(40, 24, 40)).size() < SCHOOLS) {
            for (int i = 0; i < 2; i++) {
                made += water(level, around, random, SCHOOL_ZONES, 2, 14) instanceof BlockPos at ? spawn(level, SkyLife.FISH_SCHOOL.get().create(level, EntitySpawnReason.NATURAL), Vec3.atBottomCenterOf(at), random) : 0;
            }
        }
        if (level.getEntitiesOfClass(AmmoniteEntity.class, new AABB(around).inflate(48, 24, 48)).size() < AMMONITES) {
            for (int i = 0; i < 2; i++) {
                made += water(level, around, random, AMMONITE_ZONES, 3, 20) instanceof BlockPos at ? spawn(level, SkyLife.AMMONITE.get().create(level, EntitySpawnReason.NATURAL), Vec3.atBottomCenterOf(at), random) : 0;
            }
        }
        int crabs = level.isDarkOutside() ? CRABS_NIGHT : CRABS_DAY;
        if (level.getEntitiesOfClass(HorseshoeCrabEntity.class, new AABB(around).inflate(48, 24, 48)).size() < crabs) {
            for (int i = 0; i < 2; i++) {
                made += shore(level, around, random) instanceof BlockPos at ? spawn(level, SkyLife.HORSESHOE_CRAB.get().create(level, EntitySpawnReason.NATURAL), Vec3.atBottomCenterOf(at), random) : 0;
            }
        }
        return made;
    }

    private static BlockPos column(BlockPos around, RandomSource random, double near, double far) {
        double angle = random.nextDouble() * Math.PI * 2;
        double out = near + random.nextDouble() * (far - near);
        return BlockPos.containing(around.getX() + Math.cos(angle) * out, 0, around.getZ() + Math.sin(angle) * out);
    }

    public static DeltaTerrain.Zone zone(ServerLevel level, BlockPos column) {
        return DeltaWorld.terrain(level).sample(column.getX(), column.getZ()).zone();
    }

    /** Five to nine birds together, high over the coast or a lake. */
    private static int flock(ServerLevel level, BlockPos around, RandomSource random) {
        BlockPos column = column(around, random, 30, 70);
        if (!level.hasChunkAt(column) || !FLOCK_ZONES.contains(zone(level, column))) {
            return 0;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        if (zone(level, column) == DeltaTerrain.Zone.LAKE && !level.getFluidState(column.atY(top - 1)).is(FluidTags.WATER)) {
            return 0;
        }
        return flockAt(level, new Vec3(column.getX() + 0.5, Math.max(top, DeltaTerrain.SEA_LEVEL) + 12 + random.nextInt(7), column.getZ() + 0.5), random);
    }

    /** A whole flock round one place (also for shot scripts and tests). */
    public static int flockAt(ServerLevel level, Vec3 home, RandomSource random) {
        int seed = random.nextInt(1 << 20);
        int made = 0;
        for (int k = 5 + random.nextInt(5); k > 0; k--) {
            RhamphorhynchusEntity bird = SkyLife.RHAMPHORHYNCHUS.get().create(level, EntitySpawnReason.NATURAL);
            if (bird == null) {
                continue;
            }
            bird.joinFlock(home, seed);
            Vec3 at = bird.middle(level.getGameTime()).add((random.nextDouble() - 0.5) * 6, (random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 6);
            made += spawn(level, bird, at, random);
        }
        return made;
    }

    /** Somewhere in the water of these zones at least {@code depth} deep, in water no deeper than {@code deepest}, near its floor. */
    private static BlockPos water(ServerLevel level, BlockPos around, RandomSource random, Set<DeltaTerrain.Zone> zones, int depth, int deepest) {
        BlockPos column = column(around, random, 10, 40);
        if (!level.hasChunkAt(column) || !zones.contains(zone(level, column))) {
            return null;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()) - 1;
        if (!level.getFluidState(column.atY(top)).is(FluidTags.WATER)) {
            return null;
        }
        int deep = 0;
        while (deep <= deepest && level.getFluidState(column.atY(top - deep - 1)).is(FluidTags.WATER)) {
            deep++;
        }
        deep++;
        if (deep < depth || deep > deepest) {
            return null;
        }
        int floor = top - deep + 1;
        return column.atY(floor + random.nextInt(Math.max(1, Math.min(deep - 1, 5))));
    }

    /** A sandy beach just over the sea, or a swamp bank right by the water. */
    private static BlockPos shore(ServerLevel level, BlockPos around, RandomSource random) {
        BlockPos column = column(around, random, 10, 40);
        if (!level.hasChunkAt(column)) {
            return null;
        }
        DeltaTerrain.Zone zone = zone(level, column);
        if (!CRAB_ZONES.contains(zone)) {
            return null;
        }
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        BlockPos under = at.below();
        if (!level.getFluidState(at).isEmpty() || !level.getFluidState(under).isEmpty() || !level.getBlockState(at).isAir()
                || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) {
            return null;
        }
        if (zone == DeltaTerrain.Zone.COAST) {
            return level.getBlockState(under).is(BlockTags.SAND) && at.getY() <= DeltaTerrain.SEA_LEVEL + 3 ? at : null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int far = 1; far <= 3; far++) {
                if (level.getFluidState(under.relative(side, far)).is(FluidTags.WATER)) {
                    return at;
                }
            }
        }
        return null;
    }

    private static int spawn(ServerLevel level, Mob critter, Vec3 at, RandomSource random) {
        if (critter == null) {
            return 0;
        }
        critter.snapTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
        if (!level.noCollision(critter)) {
            return 0;
        }
        critter.finalizeSpawn(level, level.getCurrentDifficultyAt(critter.blockPosition()), EntitySpawnReason.NATURAL, null);
        return level.addFreshEntity(critter) ? 1 : 0;
    }
}
