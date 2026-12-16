package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.registry.ModSounds;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * The herds' day: at sunrise the Parasaurolophus herds (and the Brachiosaurus) call to each other, one after the other, a few
 * seconds apart; from dusk they gather close round their leader and lie down, the young pressed against an adult. Anything
 * that frightens them wakes the whole herd (the herd's own flee and defend goals come first).
 */
public final class HerdNights {
    /** Time of day (0 to 24000) when they lie down and when they get up. */
    public static final int DUSK = 12800;
    public static final int DAWN = 23000;
    /** The calls: from the first light until the sun is up. */
    public static final int CALLS_FROM = 23100;
    public static final int CALLS_UNTIL = 23900;
    /** Herds that lie down at night. The giants doze on their feet; compies and the night hunters keep their own hours. */
    private static final Set<DinosaurSpecies> RESTERS = Set.of(Species.PARASAUROLOPHUS, Species.TRICERATOPS, Species.PACHYRHINOSAURUS, Species.PROTOCERATOPS,
            Species.STEGOSAURUS, Species.ANKYLOSAURUS, Species.GALLIMIMUS);
    private static final Set<DinosaurSpecies> CALLERS = Set.of(Species.PARASAUROLOPHUS, Species.BRACHIOSAURUS);
    private static final double CALLERS_NEAR = 96;

    private HerdNights() {}

    public static boolean rests(DinosaurSpecies species) {
        return RESTERS.contains(species);
    }

    /** Time of day, 0 (morning) to 24000. */
    public static long timeOfDay(Level level) {
        return Math.floorMod(level.getOverworldClockTime(), 24000L);
    }

    public static boolean night(Level level) {
        long t = timeOfDay(level);
        return t >= DUSK && t < DAWN;
    }

    // --- the dawn calls --------------------------------------------------------------------------------------------

    private record Due(long at, HerdGrazerEntity caller) {}

    private static final PriorityQueue<Due> DUE = new PriorityQueue<>((a, b) -> Long.compare(a.at, b.at));
    /** The last morning each player heard the herds, by day number. */
    private static final Map<UUID, Long> MORNING = new HashMap<>();

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD) {
            return;
        }
        long now = level.getGameTime();
        while (!DUE.isEmpty() && DUE.peek().at <= now) {
            HerdGrazerEntity caller = DUE.poll().caller;
            if (caller.isAlive() && caller.level() == level && caller.alarm() == null && caller.getTarget() == null) {
                callOut(caller);
            }
        }
        if (now % 40 != 9 || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        long t = timeOfDay(level);
        if (t < CALLS_FROM || t >= CALLS_UNTIL) {
            return;
        }
        long day = Math.floorDiv(level.getOverworldClockTime(), 24000L);
        for (ServerPlayer player : level.players()) {
            Long last = MORNING.get(player.getUUID());
            if (last != null && last == day || level.getRandom().nextInt(6) != 0) {      // a random moment in the first light
                continue;
            }
            MORNING.put(player.getUUID(), day);
            dawn(level, player.position(), level.getRandom());
        }
    }

    /** Lines up the morning calls of the herds round this place; returns how many leaders will call. */
    public static int dawn(ServerLevel level, Vec3 around, RandomSource random) {
        List<HerdGrazerEntity> leaders = new ArrayList<>();
        for (HerdGrazerEntity grazer : level.getEntitiesOfClass(HerdGrazerEntity.class, new net.minecraft.world.phys.AABB(around, around).inflate(CALLERS_NEAR, 40, CALLERS_NEAR),
                g -> CALLERS.contains(g.species()) && !g.isTame() && !g.young() && g.isAlive())) {
            if (grazer.leader() == grazer && leaders.size() < 3) {
                leaders.add(grazer);
            }
        }
        long at = level.getGameTime() + random.nextInt(40);
        for (HerdGrazerEntity leader : leaders) {
            DUE.add(new Due(at, leader));
            if (random.nextBoolean()) {
                DUE.add(new Due(at + 50 + random.nextInt(30), leader));      // once more
            }
            // one of its herd answers
            long answer = at + 30 + random.nextInt(30);
            leader.herd().stream().filter(other -> other != leader && !other.young()).findAny().ifPresent(other -> DUE.add(new Due(answer, other)));
            at += 70 + random.nextInt(80);
        }
        return leaders.size();
    }

    private static void callOut(HerdGrazerEntity caller) {
        SoundEvent sound = caller.species() == Species.BRACHIOSAURUS ? ModSounds.BRACHIOSAURUS_AMBIENT.get() : ModSounds.PARASAUROLOPHUS_WARN.get();
        caller.playSound(sound, 1.8F, (caller.species() == Species.BRACHIOSAURUS ? 0.85F : 0.92F) + caller.getRandom().nextFloat() * 0.08F);
        caller.getLookControl().setLookAt(caller.getX() + caller.getLookAngle().x * 10, caller.getEyeY() + 6, caller.getZ() + caller.getLookAngle().z * 10);
    }

    // --- the night's rest ------------------------------------------------------------------------------------------

    private static final Map<HerdGrazerEntity, Rest> RESTING = new WeakHashMap<>();

    /** Gathers by the leader at dusk and lies down until dawn; the young lie pressed against an adult. */
    public static final class Rest extends Goal {
        private final HerdGrazerEntity dino;
        private int nextLook;
        private int wokeUntil;
        private int ticks;
        private boolean down;

        public Rest(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
            RESTING.put(dino, this);
        }

        public boolean lying() {
            return down;
        }

        private boolean calm() {
            return !dino.isTame() && !dino.isVehicle() && !dino.isPassenger() && !dino.isLeashed() && !dino.isInWater() && dino.alarm() == null && dino.spooked() == null
                    && dino.getTarget() == null && !Migrations.migrating(dino) && (dino.action() == Action.NONE || down)
                    && (dino.getLastHurtByMob() == null || dino.tickCount - dino.getLastHurtByMobTimestamp() > 200) && dino.tickCount >= wokeUntil;
        }

        @Override
        public boolean canUse() {
            if (dino.tickCount < nextLook) {
                return false;
            }
            nextLook = dino.tickCount + 40 + dino.getRandom().nextInt(20);
            return night(dino.level()) && calm() && DeltaWorld.isPrehistoric((ServerLevel) dino.level());
        }

        @Override
        public boolean canContinueToUse() {
            if (!night(dino.level()) || !calm()) {
                return false;
            }
            if (down && ticks % 20 == 0 && disturbed()) {
                wakeHerd();
                return false;
            }
            return true;
        }

        /** Someone walking right up to them, or a hunter close by. */
        private boolean disturbed() {
            Player player = dino.level().getNearestPlayer(dino, 4 + dino.getBbWidth());
            if (player != null && !player.isSpectator() && !player.isCrouching()) {
                return true;
            }
            return !dino.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, dino.getBoundingBox().inflate(14, 5, 14),
                    e -> e.isAlive() && (e instanceof ApexPredatorEntity apex && !apex.isTame() || e instanceof PackHunterEntity pack && !pack.isTame())).isEmpty();
        }

        private void wakeHerd() {
            for (HerdGrazerEntity other : dino.herd()) {
                Rest rest = RESTING.get(other);
                if (rest != null) {
                    rest.wokeUntil = other.tickCount + 1200;
                }
            }
            wokeUntil = dino.tickCount + 1200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return false;
        }

        @Override
        public void start() {
            ticks = 0;
            down = false;
        }

        @Override
        public void stop() {
            down = false;
            if (dino.getPose() == Pose.SITTING) {
                dino.setPose(Pose.STANDING);
            }
        }

        /**
         * Where it lies: the leader where it stands, the grown ones side by side next to it in two loose rows facing the same way,
         * each calf against the nearest grown one's flank.
         */
        private @Nullable Vec3 bed() {
            HerdGrazerEntity leader = dino.leader();
            if (leader == dino) {
                return null;
            }
            if (dino.young()) {
                HerdGrazerEntity mother = mother();
                if (mother != null) {
                    Vec3 side = Vec3.directionFromRotation(0, mother.yBodyRot + (dino.getId() % 2 == 0 ? 90 : -90));
                    return mother.position().add(side.scale(mother.getBbWidth() / 2 + dino.getBbWidth() / 2 + 0.15));
                }
            }
            List<HerdGrazerEntity> adults = dino.herd().stream().filter(other -> !other.young() && other != leader).sorted(java.util.Comparator.comparingInt(net.minecraft.world.entity.Entity::getId)).toList();
            int rank = Math.max(0, adults.indexOf(dino));
            double width = leader.getBbWidth() + 0.9;
            Vec3 across = Vec3.directionFromRotation(0, leader.yBodyRot + 90);
            Vec3 ahead = Vec3.directionFromRotation(0, leader.yBodyRot);
            double side = (rank / 2 + 1) * width * (rank % 2 == 0 ? 1 : -1);
            double stagger = (rank % 3 - 1) * width * 0.9;
            return leader.position().add(across.scale(side)).add(ahead.scale(stagger));
        }

        private @Nullable HerdGrazerEntity mother() {
            HerdGrazerEntity mother = null;
            for (HerdGrazerEntity other : dino.herd()) {
                if (!other.young() && (mother == null || other.distanceToSqr(dino) < mother.distanceToSqr(dino))) {
                    mother = other;
                }
            }
            return mother;
        }

        /** Lies down facing the way the herd faces. */
        private void lieDown() {
            dino.getNavigation().stop();
            HerdGrazerEntity leader = dino.leader();
            HerdGrazerEntity beside = dino.young() ? mother() : leader;
            if (beside != null && beside != dino) {
                float yaw = beside.yBodyRot + (dino.getRandom().nextFloat() - 0.5F) * 16;
                dino.setYRot(yaw);
                dino.yBodyRot = dino.yHeadRot = yaw;
            }
            dino.setPose(Pose.SITTING);
            down = true;
        }

        @Override
        public void tick() {
            ticks += 2;
            if (down) {
                dino.getNavigation().stop();
                dino.setYRot(dino.yBodyRot);
                dino.yHeadRot = Mth.approachDegrees(dino.yHeadRot, dino.yBodyRot, 2);
                return;
            }
            Vec3 bed = bed();
            if (bed == null || dino.position().subtract(bed).horizontalDistance() < 1.0 || ticks > 400) {
                if (dino.onGround()) {
                    lieDown();
                }
                return;
            }
            if (ticks % 20 == 2) {
                dino.getNavigation().moveTo(bed.x, bed.y, bed.z, 0.7);
            }
        }
    }
}
