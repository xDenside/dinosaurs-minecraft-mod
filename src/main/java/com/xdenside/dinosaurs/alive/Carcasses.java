package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.world.Storms;
import com.xdenside.dinosaurs.world.Wildlife;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where the carcasses are and who comes to them. A wild hunter's kill leaves a {@link CarcassBlock}; the hunters feed first
 * ({@link FeedGoal}), Pteranodons gather and circle overhead, and once the hunters have gone the compies come in to pick at it
 * and the Pteranodons land beside it. A few at most in the world, the oldest go first.
 */
public final class Carcasses {
    /** At most this many in the world. */
    public static final int MOST = 6;
    /** Ticks after the kill: the fliers turn up, the compies come, the fliers land, everyone has gone. */
    public static final int FLIERS = 500;
    public static final int COMPIES = 1800;
    public static final int LANDING = 2600;
    public static final int HUNTERS_DONE = 1700;
    private static final int EVERY = 20;
    /** Nobody further than this from a carcass sees the scavengers come, so none are put down. */
    private static final double WATCHED = 96;
    public static final String SCAVENGER = "dinosaurs.scavenger";

    static final class Carcass {
        final BlockPos pos;
        final long born;
        boolean fliers;
        boolean compies;
        boolean landed;

        Carcass(BlockPos pos, long born) {
            this.pos = pos;
            this.born = born;
        }
    }

    private static final Map<BlockPos, Carcass> ALL = new LinkedHashMap<>();

    private Carcasses() {}

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ServerLevel.OVERWORLD) {
            ALL.clear();
        }
    }

    static void remember(ServerLevel level, BlockPos pos) {
        if (level.dimension() == ServerLevel.OVERWORLD) {
            ALL.putIfAbsent(pos.immutable(), new Carcass(pos.immutable(), level.getGameTime()));
        }
    }

    static void forget(BlockPos pos) {
        ALL.remove(pos);
    }

    public static int count() {
        return ALL.size();
    }

    public static void clear(ServerLevel level) {
        for (BlockPos pos : List.copyOf(ALL.keySet())) {
            if (level.getBlockState(pos).is(Alive.CARCASS.get())) {
                level.removeBlock(pos, false);
            }
        }
        ALL.clear();
    }

    /** Ticks since that carcass was left, or -1 if there is none there. */
    public static long age(ServerLevel level, BlockPos pos) {
        Carcass carcass = ALL.get(pos);
        return carcass == null ? -1 : level.getGameTime() - carcass.born;
    }

    /** The nearest carcass within range that is still there and passes the test (age in ticks, stage). */
    public static Optional<BlockPos> nearest(ServerLevel level, Vec3 from, double range, java.util.function.BiPredicate<Long, Integer> wanted) {
        if (ALL.isEmpty()) {
            return Optional.empty();
        }
        BlockPos best = null;
        double bestDistance = range * range;
        for (Carcass carcass : List.copyOf(ALL.values())) {
            double distance = Vec3.atBottomCenterOf(carcass.pos).distanceToSqr(from);
            if (distance > bestDistance || !level.hasChunkAt(carcass.pos)) {
                continue;
            }
            BlockState state = level.getBlockState(carcass.pos);
            if (!state.is(Alive.CARCASS.get())) {
                ALL.remove(carcass.pos);
                continue;
            }
            if (wanted.test(level.getGameTime() - carcass.born, state.getValue(CarcassBlock.STAGE))) {
                best = carcass.pos;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    /** A kill by a wild hunter leaves a carcass where the animal fell. */
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof DinosaurEntity victim && victim.level() instanceof ServerLevel level && DeltaWorld.isPrehistoric(level)
                && leaves(victim, event.getSource().getEntity())) {
            place(level, victim.blockPosition(), Direction.fromYRot(victim.getYRot()));
        }
    }

    /** Whether this death leaves a carcass: a wild animal of some size, killed on land by a wild hunter. */
    public static boolean leaves(DinosaurEntity victim, @org.jspecify.annotations.Nullable Entity killer) {
        return killer instanceof CompanionEntity hunter && !hunter.isTame() && hunter.species().behaviorClass().hunts()
                && !(victim instanceof CompanionEntity pet && pet.isTame()) && victim.getBbWidth() >= 0.55F && !victim.isInWater();
    }

    /** Puts a fresh carcass on the ground at (or just above or below) this place; false where it does not fit. */
    public static boolean place(ServerLevel level, BlockPos near, Direction facing) {
        for (int dy : new int[] {0, 1, -1, 2}) {
            BlockPos pos = near.above(dy);
            BlockState here = level.getBlockState(pos);
            if (!(here.isAir() || here.canBeReplaced()) || !here.getFluidState().isEmpty()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                continue;
            }
            if (Storms.nearHome(level, pos) || nearest(level, Vec3.atBottomCenterOf(pos), 6, (age, stage) -> true).isPresent()) {
                return false;
            }
            while (ALL.size() >= MOST) {
                BlockPos oldest = ALL.keySet().iterator().next();
                ALL.remove(oldest);
                if (level.getBlockState(oldest).is(Alive.CARCASS.get())) {
                    level.removeBlock(oldest, false);
                }
            }
            return level.setBlock(pos, Alive.CARCASS.get().defaultBlockState().setValue(CarcassBlock.FACING, facing), 3);
        }
        return false;
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 11 || ALL.isEmpty() || level.dimension() != ServerLevel.OVERWORLD) {
            return;
        }
        boolean wild = DeltaWorld.isPrehistoric(level);
        for (Carcass carcass : List.copyOf(ALL.values())) {
            if (!level.hasChunkAt(carcass.pos)) {
                continue;
            }
            if (!level.getBlockState(carcass.pos).is(Alive.CARCASS.get())) {
                ALL.remove(carcass.pos);
                continue;
            }
            if (wild) {
                scavengers(level, carcass);
            }
        }
    }

    /** Fliers first, then the compies, then the fliers come down. Only while somebody is near enough to see it. */
    private static void scavengers(ServerLevel level, Carcass carcass) {
        long age = level.getGameTime() - carcass.born;
        Vec3 at = Vec3.atBottomCenterOf(carcass.pos);
        boolean watched = level.getNearestPlayer(at.x, at.y, at.z, WATCHED, (java.util.function.Predicate<Entity>) null) != null;
        RandomSource random = level.getRandom();
        if (!carcass.fliers && age >= FLIERS) {
            carcass.fliers = true;
            if (watched && fliers(level, at).size() < 2) {
                for (int i = 1 + random.nextInt(2); i > 0; i--) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    BlockPos column = BlockPos.containing(at.x + Math.cos(angle) * 30, 0, at.z + Math.sin(angle) * 30);
                    if (level.hasChunkAt(column) && Wildlife.place(level, Species.PTERANODON, column, random, false) instanceof FlyerEntity flyer) {
                        flyer.addTag(SCAVENGER);
                    }
                }
            }
            fliers(level, at).forEach(flyer -> flyer.circleOver(at, CarcassBlock.LASTS[0]));
        }
        if (!carcass.compies && age >= COMPIES) {
            carcass.compies = true;
            int near = level.getEntitiesOfClass(CompanionEntity.class, new AABB(carcass.pos).inflate(40, 12, 40),
                    e -> e.species() == Species.COMPSOGNATHUS && !e.isTame()).size();
            if (watched && near < 3) {
                double angle = random.nextDouble() * Math.PI * 2;
                for (int i = 2 + random.nextInt(3); i > 0; i--) {
                    BlockPos column = BlockPos.containing(at.x + Math.cos(angle) * 22 + random.nextInt(5) - 2, 0, at.z + Math.sin(angle) * 22 + random.nextInt(5) - 2);
                    if (level.hasChunkAt(column) && Wildlife.place(level, Species.COMPSOGNATHUS, column, random, false) instanceof Entity compy) {
                        compy.addTag(SCAVENGER);
                    }
                }
            }
        }
        if (!carcass.landed && age >= LANDING) {
            carcass.landed = true;
            int spot = 0;
            for (FlyerEntity flyer : fliers(level, at)) {
                double angle = spot++ * 2.4 + carcass.pos.hashCode();
                Vec3 beside = at.add(Math.cos(angle) * 2.6, 0, Math.sin(angle) * 2.6);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(beside).getX(), BlockPos.containing(beside).getZ());
                flyer.perch(new Vec3(beside.x, y, beside.z), 1200 + random.nextInt(900));
                if (spot >= 2) {
                    break;
                }
            }
        }
    }

    /** Wild Pteranodons near enough to see a carcass from the air. */
    private static List<FlyerEntity> fliers(ServerLevel level, Vec3 at) {
        List<FlyerEntity> found = new ArrayList<>(level.getEntitiesOfClass(FlyerEntity.class, new AABB(at, at).inflate(64, 80, 64),
                flyer -> flyer.isAlive() && !flyer.isTame() && !flyer.giant() && !flyer.young() && !flyer.hasHome() && flyer.getTarget() == null));
        found.sort(Comparator.comparingDouble(flyer -> flyer.distanceToSqr(at)));
        return found.size() > 3 ? found.subList(0, 3) : found;
    }
}
