package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.DiplodocusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.world.Wildlife;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain.Zone;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Migrations: every few days, while a player is out on open land (the flats, a grove, a hidden valley), a line of four to seven
 * Brachiosaurus or Diplodocus, adults with a calf or two, comes in at the edge of the loaded land and walks straight across,
 * passing the player 40 to 70 blocks off, one behind the other, and is gone once it is far away again. Nothing turns them aside:
 * a player can ride along beside the line. Only a blow makes one stop to deal with it before it walks on.
 */
public final class Migrations {
    public static final String TAG = "dinosaurs:migration";
    private static final int EVERY = 600;
    /** Days between two, at the least and at the most; the first comes a day or two into the world. */
    private static final int LEAST = 2 * 24000;
    private static final int MOST = 4 * 24000;
    /** How far off the watcher the line passes, at its nearest. */
    public static final double SIDE_LEAST = 40;
    public static final double SIDE_MOST = 70;
    /** From the first animal's start to the point nearest the watcher, and from there to where they are going. */
    public static final double BEFORE = 60;
    public static final double AFTER = 150;
    /** Once past the end and nobody this close, they are gone. */
    public static final double GONE = 112;
    private static final Set<Zone> OPEN = Set.of(Zone.FLATS, Zone.GROVE, Zone.VALLEY);
    private static final Set<DinosaurSpecies> WALKERS = Set.of(Species.BRACHIOSAURUS, Species.DIPLODOCUS);

    private static long nextAt;

    private Migrations() {}

    public static boolean walks(DinosaurSpecies species) {
        return WALKERS.contains(species);
    }

    public static boolean migrating(Entity entity) {
        return entity.getPersistentData().contains(TAG);
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ServerLevel.OVERWORLD) {
            nextAt = 0;
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 23 || level.dimension() != ServerLevel.OVERWORLD
                || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        long now = level.getGameTime();
        if (nextAt == 0) {
            nextAt = now + 24000 + level.getRandom().nextInt(24000);
        }
        if (now < nextAt || !HerdNights.night(level) && level.isRaining() && level.getRandom().nextBoolean()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && start(level, player, false) > 0) {
                nextAt = now + LEAST + level.getRandom().nextInt(MOST - LEAST);
                return;
            }
        }
    }

    /** Which giants walk past here. */
    static DinosaurSpecies kind(Zone zone, RandomSource random) {
        return switch (zone) {
            case VALLEY -> Species.BRACHIOSAURUS;
            case GROVE -> Species.DIPLODOCUS;
            default -> random.nextBoolean() ? Species.BRACHIOSAURUS : Species.DIPLODOCUS;
        };
    }

    /** Puts a migrating line down to walk past this player; returns how many walk. With force it ignores where the player is. */
    public static int start(ServerLevel level, ServerPlayer player, boolean force) {
        boolean wild = DeltaWorld.isPrehistoric(level);
        Zone zone = wild ? DeltaWorld.terrain(level).sample(player.getBlockX(), player.getBlockZ()).zone() : Zone.FLATS;
        if (!force && (!OPEN.contains(zone) || player.getY() < level.getSeaLevel() - 4
                || !level.getEntitiesOfClass(HerdGrazerEntity.class, player.getBoundingBox().inflate(200, 80, 200), Migrations::migrating).isEmpty())) {
            return 0;
        }
        RandomSource random = level.getRandom();
        DinosaurSpecies species = kind(zone, random);
        for (int attempt = 0; attempt < 16; attempt++) {
            float yaw = random.nextFloat() * 360;
            double side = (random.nextBoolean() ? 1 : -1) * (SIDE_LEAST + random.nextDouble() * (SIDE_MOST - SIDE_LEAST));
            int size = 4 + random.nextInt(4);
            boolean[] calves = calves(size, random);
            // as far out as the land is awake: the whole line must be where animals move
            for (double before : new double[] {BEFORE, 42, 24}) {
                MigrationRoute route = MigrationRoute.past(player.getX(), player.getZ(), yaw, side, before, AFTER);
                if (!open(level, route, size, calves, force ? 8 : 3, before)) {
                    continue;
                }
                int walking = put(level, route, species, calves, random, force);
                if (walking >= 3) {
                    com.xdenside.dinosaurs.DinosaursMod.LOGGER.info("Migration: {} {} from {} {} to {} {}", walking, species.id(), (int) route.sx(), (int) route.sz(), (int) route.ex(), (int) route.ez());
                    return walking;
                }
                break;
            }
        }
        return 0;
    }

    /** Which places in a line of this many are calves: one or two, never the first, each right behind an adult. */
    public static boolean[] calves(int size, RandomSource random) {
        boolean[] calves = new boolean[size];
        int count = size >= 6 && random.nextBoolean() ? 2 : 1;
        for (int i = 2; i < size && count > 0; i += 2) {
            if (random.nextInt(3) != 0 || size - i <= count) {
                calves[i] = true;
                count--;
            }
        }
        if (count > 0 && size > 2 && !calves[2]) {
            calves[2] = true;
        }
        return calves;
    }

    /** Whether the way is loaded and walkable: no water, no cliffs, the whole line in the ticking land. */
    static boolean open(ServerLevel level, MigrationRoute route, int size, boolean[] calves, int roughAllowed, double before) {
        Vec3 last = route.slot(size - 1, calves);
        double from = route.progress(last.x, last.z);
        int rough = 0;
        int lastY = Integer.MIN_VALUE;
        for (double along = from; along <= before + 60; along += 6) {
            Vec3 at = route.at(along);
            BlockPos column = BlockPos.containing(at.x, 0, at.z);
            if (!level.hasChunkAt(column)) {
                return false;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            int step = lastY == Integer.MIN_VALUE ? 0 : Math.abs(y - lastY);
            if (step > 8) {
                return false;      // a cliff
            }
            if (step > 3 || !level.getFluidState(column.atY(y - 1)).isEmpty()) {
                rough++;
            }
            lastY = y;
        }
        for (int n = 0; n < size; n++) {
            Vec3 slot = route.slot(n, calves);
            if (!level.isPositionEntityTicking(BlockPos.containing(slot.x, lastY, slot.z))) {
                return false;
            }
        }
        return rough <= roughAllowed;
    }

    private static int put(ServerLevel level, MigrationRoute route, DinosaurSpecies species, boolean[] calves, RandomSource random, boolean force) {
        long id = random.nextLong();
        List<HerdGrazerEntity> line = new ArrayList<>();
        for (int n = 0; n < calves.length; n++) {
            Vec3 slot = route.slot(n, calves);
            HerdGrazerEntity walker = null;
            for (int shift = 0; shift < 4 && walker == null; shift++) {
                Vec3 across = new Vec3(-route.direction().z, 0, route.direction().x).scale((shift % 2 == 0 ? 1 : -1) * (shift + 1) / 2 * 3.0);
                walker = place(level, species, BlockPos.containing(slot.add(across)), random, calves[n], force);
            }
            if (walker == null) {
                continue;
            }
            walker.setYRot(route.yaw());
            walker.yBodyRot = walker.yHeadRot = route.yaw();
            if (walker instanceof DiplodocusEntity diplodocus) {
                diplodocus.setHeading(route.yaw());
            }
            mark(walker, route, n, id, level.getGameTime());
            line.add(walker);
        }
        if (line.size() < 3) {
            line.forEach(Entity::discard);
            return 0;
        }
        return line.size();
    }

    /** One of the line, put down as new land puts animals down; when forced, on top of whatever is there (a test stage, say). */
    private static @Nullable HerdGrazerEntity place(ServerLevel level, DinosaurSpecies species, BlockPos column, RandomSource random, boolean young, boolean force) {
        if (Wildlife.place(level, species, column, random, young) instanceof HerdGrazerEntity grazer) {
            return grazer;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (!force || !level.getFluidState(pos.below()).isEmpty()
                || !(com.xdenside.dinosaurs.registry.ModEntities.DINOSAURS.get(species).get().create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT) instanceof HerdGrazerEntity grazer)) {
            return null;
        }
        if (young) {
            grazer.makeYoung();
        }
        grazer.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        if (!level.noCollision(grazer)) {
            return null;
        }
        grazer.setPersistenceRequired();
        return level.addFreshEntity(grazer) ? grazer : null;
    }

    /** Makes this animal one of a migrating line. */
    public static void mark(HerdGrazerEntity walker, MigrationRoute route, int place, long id, long now) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("sx", route.sx());
        tag.putDouble("sz", route.sz());
        tag.putDouble("ex", route.ex());
        tag.putDouble("ez", route.ez());
        tag.putInt("place", place);
        tag.putLong("id", id);
        tag.putLong("born", now);
        walker.getPersistentData().put(TAG, tag);
    }

    /** Walks its place in the line along the route; waits for the one behind, keeps its distance to the one ahead. */
    public static final class Walk extends Goal {
        private final HerdGrazerEntity dino;
        private @Nullable MigrationRoute route;
        private int place;
        private long id;
        private long born;
        private List<HerdGrazerEntity> line = List.of();
        private int ticks;
        private double lastProgress;
        private int stuck;
        private int nextLook;

        public Walk(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean read() {
            CompoundTag tag = dino.getPersistentData().getCompoundOrEmpty(TAG);
            if (tag.isEmpty()) {
                route = null;
                return false;
            }
            if (route == null) {
                route = new MigrationRoute(tag.getDoubleOr("sx", 0), tag.getDoubleOr("sz", 0), tag.getDoubleOr("ex", 0), tag.getDoubleOr("ez", 0));
                place = tag.getIntOr("place", 0);
                id = tag.getLongOr("id", 0);
                born = tag.getLongOr("born", 0);
            }
            return true;
        }

        /** Out of the line for good: tamed, or stuck. */
        private void leave() {
            dino.getPersistentData().remove(TAG);
            route = null;
        }

        @Override
        public boolean canUse() {
            if (dino.tickCount < nextLook) {
                return false;
            }
            nextLook = dino.tickCount + 10;
            if (!read()) {
                return false;
            }
            if (dino.isTame()) {
                leave();
                return false;
            }
            return !dino.isVehicle() && !hurtLately();
        }

        /** A blow stops it for a moment: it deals with whoever it was, then walks on. */
        private boolean hurtLately() {
            return dino.getLastHurtByMob() != null && dino.tickCount - dino.getLastHurtByMobTimestamp() < 160;
        }

        @Override
        public boolean canContinueToUse() {
            return route != null && !dino.isTame() && !dino.isVehicle() && !hurtLately();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;      // a wanted position lasts one tick
        }

        @Override
        public void start() {
            ticks = 0;
            stuck = 0;
            lastProgress = route.progress(dino.getX(), dino.getZ());
        }

        @Override
        public void stop() {
            dino.getNavigation().stop();
        }

        private double progressOf(Entity other) {
            return route.progress(other.getX(), other.getZ());
        }

        @Override
        public void tick() {
            if (route == null) {
                return;
            }
            ticks++;
            ServerLevel level = (ServerLevel) dino.level();
            double progress = progressOf(dino);
            if (ticks % 40 == 1) {
                line = level.getEntitiesOfClass(HerdGrazerEntity.class, dino.getBoundingBox().inflate(90, 30, 90),
                        other -> other != dino && other.isAlive() && migrating(other) && other.getPersistentData().getCompoundOrEmpty(TAG).getLongOr("id", 0) == id);
                if (gone(level, progress)) {
                    dino.discard();
                    return;
                }
                if (ticks % 400 == 1) {
                    stuck = progress - lastProgress < 3 && progress < route.length() ? stuck + 1 : 0;
                    lastProgress = progress;
                    if (stuck >= 3) {      // cannot get on: it stays where it is, an ordinary animal now
                        leave();
                        return;
                    }
                }
            }
            HerdGrazerEntity ahead = null;
            HerdGrazerEntity behind = null;
            for (HerdGrazerEntity other : line) {
                double p = progressOf(other);
                if (p > progress && (ahead == null || p < progressOf(ahead))) {
                    ahead = other;
                }
                if (p < progress && (behind == null || p > progressOf(behind))) {
                    behind = other;
                }
            }
            double spacing = dino.young() || ahead != null && ahead.young() ? MigrationRoute.CALF_SPACING : MigrationRoute.SPACING;
            double speed = 0.9;
            boolean wait = false;
            if (ahead != null) {
                double gap = progressOf(ahead) - progress;
                wait = gap < spacing * 0.7;
                speed = gap > spacing * 1.5 ? 1.1 : 0.9;
            } else if (behind != null && progress - progressOf(behind) > MigrationRoute.SPACING * 3) {
                wait = true;      // the leader lets the line close up
            }
            if (wait) {
                dino.getNavigation().stop();
                dino.getMoveControl().setWait();
                return;
            }
            // Straight at a point a little way on along the line, no path: the way was checked when the line was put down, the feet
            // step up what there is, and leaves give way. (Paths for something this wide drift off to one side.)
            Vec3 to = route.at(progress + 10);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(to).getX(), BlockPos.containing(to).getZ());
            dino.getNavigation().stop();
            dino.getMoveControl().setWantedPosition(to.x, y, to.z, speed);
            dino.getLookControl().setLookAt(to.x, dino.getEyeY() - 1, to.z, 3, 10);
        }

        /** Past the end of its way with nobody near, or nobody anywhere near for a long time. */
        private boolean gone(ServerLevel level, double progress) {
            Vec3 at = dino.position();
            boolean past = progress > route.length();
            double range = past ? GONE : 176;
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.distanceToSqr(at) < range * range) {
                    return false;
                }
            }
            return past || level.getGameTime() - born > 12000;
        }
    }

    /** The animals of one line within a box, for tests and shots. */
    public static List<HerdGrazerEntity> walkers(ServerLevel level, AABB box) {
        return level.getEntitiesOfClass(HerdGrazerEntity.class, box, Migrations::migrating);
    }
}
