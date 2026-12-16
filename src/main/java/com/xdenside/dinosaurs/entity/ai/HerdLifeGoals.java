package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdStyle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** An ordinary day in the herd: follow, graze, wander, drink. */
final class HerdLifeGoals {
    private HerdLifeGoals() {}

    /** Everyone but the leader keeps a loose place round it. Calves stay tighter, and tighter still when adults are alarmed. */
    static final class Follow extends Goal {
        private final HerdGrazerEntity dino;
        private final double angle;
        private int repath;

        Follow(HerdGrazerEntity dino) {
            this.dino = dino;
            this.angle = dino.getRandom().nextDouble() * Math.PI * 2;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private double slack() {
            return (dino.young() ? dino.leader().mood() == Mood.CALM ? 8 : 5 : 13) + (dino.getBbWidth() > 3.5 ? 9 : 0);
        }

        @Override
        public boolean canUse() {
            return dino.leader() != dino && dino.distanceTo(dino.leader()) > slack() && dino.leader().mood() != Mood.CHARGE;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.leader() != dino && dino.distanceTo(dino.leader()) > slack() * 0.6 && !(dino.getNavigation().isDone() && repath > 0);
        }

        @Override
        public void start() {
            repath = 0;
            dino.startAction(Action.NONE);
        }

        @Override
        public void tick() {
            if (--repath <= 0) {
                repath = adjustedTickDelay(20);
                HerdGrazerEntity leader = dino.leader();
                double place = (dino.young() ? 3.5 : 6) + (leader.getBbWidth() > 3.5 ? 8 : 0);
                Vec3 behind = Vec3.directionFromRotation(0, leader.yBodyRot).scale(dino.young() ? -3 : 0);
                double x = leader.getX() + Math.cos(angle) * place + behind.x;
                double z = leader.getZ() + Math.sin(angle) * place + behind.z;
                double speed = dino.style().runner() && leader.getDeltaMovement().horizontalDistance() > 0.2 ? 1.75 : dino.distanceTo(leader) > 22 ? 1.4 : 1.1;
                int y = dino.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
                boolean wet = !dino.level().getFluidState(BlockPos.containing(x, y - 1, z)).isEmpty();
                if (wet || Math.abs(y - leader.getY()) > 5) {
                    dino.getNavigation().moveTo(leader, speed);
                } else {
                    dino.getNavigation().moveTo(x, y, z, speed);
                }
            }
        }

        @Override
        public void stop() {
            dino.getNavigation().stop();
        }
    }

    /** Only the leader wanders and the herd follows it, but nobody stays standing in the river. */
    static final class Lead extends WaterAvoidingRandomStrollGoal {
        private final HerdGrazerEntity dino;

        Lead(HerdGrazerEntity dino) {
            super(dino, 0.95);
            this.dino = dino;
            setInterval(260);
        }

        @Override
        public boolean canUse() {
            if (dino.action() != Action.NONE) {
                return false;
            }
            if (dino.journey() != null && !dino.isTame() && !dino.isInWater()) {
                return false;       // Migrate walks it on
            }
            setInterval(dino.isInWater() ? 50 : 260);
            return (dino.leader() == dino && (!dino.isTame() || dino.order() == Bond.Order.WANDER) || dino.isInWater()) && super.canUse();
        }

        /** Now and then a flock of runners runs for no reason at all. */
        @Override
        public void start() {
            boolean dash = dino.style().runner() && !dino.isTame() && dino.getRandom().nextInt(3) == 0;
            dino.getNavigation().moveTo(wantedX, wantedY, wantedZ, dash ? 1.6 : speedModifier);
        }

        @Override
        protected Vec3 getPosition() {
            Vec3 far = LandRandomPos.getPos(dino, 20, 6);
            return far != null ? far : super.getPosition();
        }
    }

    /**
     * The leader of a herd that never settles walks on, a stretch at a time, along its heading; it turns aside where the land
     * will not let it on. Unlike a stroll it does not stop when nobody is watching, so the herd really gets somewhere.
     */
    static final class Migrate extends Goal {
        private final HerdGrazerEntity dino;
        private int next;

        Migrate(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !dino.isTame() && dino.journey() != null && dino.leader() == dino && dino.action() == Action.NONE && dino.onGround()
                    && dino.getNavigation().isDone() && dino.tickCount >= next;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.action() == Action.NONE && !dino.getNavigation().isDone();
        }

        @Override
        public void start() {
            Vec3 journey = dino.journey();
            Vec3 ahead = journey.subtract(dino.position()).multiply(1, 0, 1).normalize();
            RandomSource random = dino.getRandom();
            boolean open = false;
            // A stretch straight on, a little to one side or the other; where that is water or a cliff, any way that gets closer.
            for (int tries = 0; tries < 3 && !open; tries++) {
                double side = (random.nextDouble() - 0.5) * 12;
                double x = dino.getX() + ahead.x * 22 - ahead.z * side;
                double z = dino.getZ() + ahead.z * 22 + ahead.x * side;
                int y = dino.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
                open = dino.level().getFluidState(BlockPos.containing(x, y - 1, z)).isEmpty() && Math.abs(y - dino.getY()) < 9
                        && dino.getNavigation().moveTo(x, y, z, 0.9);
            }
            if (!open) {
                Vec3 on = LandRandomPos.getPosTowards(dino, 24, 8, journey);
                open = on != null && on.distanceToSqr(journey) < dino.position().distanceToSqr(journey) - 40 && dino.getNavigation().moveTo(on.x, on.y, on.z, 0.9);
            }
            dino.journeyGoes(open);
            next = dino.tickCount + (open ? 10 + random.nextInt(40) : 20);
        }
    }

    static final class Graze extends Goal {
        private final HerdGrazerEntity dino;

        Graze(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            boolean travelling = !dino.isTame() && dino.journey() != null && dino.leader() == dino;
            if (dino.action() != Action.NONE || dino.getRandom().nextInt(reducedTickDelay(travelling ? 220 : 70)) != 0 || !dino.onGround()
                    || dino.isInWater() || !dino.getNavigation().isDone()) {
                return false;
            }
            // A giant eats from the treetops, so the ground in front of it does not matter.
            return dino.style().temper() == HerdStyle.Temper.IGNORES || dino.level().getFluidState(mouth()).isEmpty() && dino.level().getBlockState(mouth().below()).is(BlockTags.SUPPORTS_VEGETATION);
        }

        private BlockPos mouth() {
            Vec3 at = dino.position().add(Vec3.directionFromRotation(0, dino.yBodyRot).scale(dino.style().mouth() * dino.getScale()));
            return BlockPos.containing(at.x, dino.getY() + 0.2, at.z);
        }

        @Override
        public boolean canContinueToUse() {
            return dino.action() == Action.GRAZE;
        }

        @Override
        public void start() {
            dino.getNavigation().stop();
            dino.startAction(Action.GRAZE);
        }

        @Override
        public void stop() {
            if (dino.action() == Action.GRAZE) {
                dino.startAction(Action.NONE);
            }
        }
    }

    /** The leader gets thirsty, finds a bank and the whole herd lines up along it. */
    static final class Drink extends Goal {
        private final HerdGrazerEntity dino;
        private BlockPos water;
        private int ticks;
        private int searchAgain;
        private boolean drinking;

        Drink(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.isTame() && dino.order() != Bond.Order.WANDER || !dino.thirsty() || dino.tickCount < searchAgain) {
                return false;
            }
            searchAgain = dino.tickCount + 100;
            if (dino.leader() != dino && !dino.leader().thirsty()) {
                return false;
            }
            water = findWater(dino.leader() == dino ? 44 : 26);
            return water != null;
        }

        /** Nearest of many random columns that is water with a low bank beside it. */
        private BlockPos findWater(int range) {
            Level level = dino.level();
            RandomSource random = dino.getRandom();
            BlockPos best = null;
            for (int i = 0; i < 160; i++) {
                int x = dino.getBlockX() + random.nextInt(range * 2 + 1) - range;
                int z = dino.getBlockZ() + random.nextInt(range * 2 + 1) - range;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (best != null && pos.distSqr(dino.blockPosition()) >= best.distSqr(dino.blockPosition()) || !level.getFluidState(pos).is(FluidTags.WATER)) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos bank = pos.relative(side);
                    if (level.getFluidState(bank).isEmpty() && level.getBlockState(bank.above(2)).isAir()
                            && (level.getBlockState(bank).isSolidRender() || level.getBlockState(bank.above()).isSolidRender())) {
                        best = pos;
                        break;
                    }
                }
            }
            return best;
        }

        @Override
        public void start() {
            ticks = 0;
            drinking = false;
            dino.startAction(Action.NONE);
            if (dino.leader() == dino) {
                dino.herd().forEach(HerdGrazerEntity::callToWater);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return drinking ? dino.action() == Action.DRINK : ticks < 500;
        }

        @Override
        public void tick() {
            ticks++;
            if (drinking) {
                return;
            }
            Vec3 to = Vec3.atCenterOf(water).subtract(dino.position());
            double distance = to.horizontalDistance();
            double reach = dino.style().mouth() * dino.getScale();
            if (distance > reach) {
                if (ticks % 20 == 1) {
                    dino.getNavigation().moveTo(water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5, 1.0);
                }
                if (distance > reach + 2.5 || !dino.getNavigation().isDone()) {
                    return;
                }
            }
            dino.getNavigation().stop();
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 4));
            dino.yBodyRot = dino.getYRot();
            if (Math.abs(Mth.wrapDegrees(yaw - dino.getYRot())) < 6) {
                drinking = true;
                dino.startAction(Action.DRINK);
                dino.drank();
            }
        }

        @Override
        public void stop() {
            dino.getNavigation().stop();
            if (dino.action() == Action.DRINK) {
                dino.startAction(Action.NONE);
            }
        }
    }

    /** Easily frightened herds: whoever sees danger first calls, then all of them run the same way. */
    static final class Flee extends Goal {
        private static final double SEES_HUNTER = 26;
        private static final double SEES_PLAYER = 6;

        private final HerdGrazerEntity dino;
        private int repath;

        Flee(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.alarm() == null && dino.tickCount % 8 == dino.getId() % 8) {
                LivingEntity danger = dino.getLastHurtByMob() != null && dino.tickCount - dino.getLastHurtByMobTimestamp() < 60 ? dino.getLastHurtByMob() : dino.isTame() ? null : look();
                if (danger != null) {
                    dino.raiseAlarm(danger);
                }
            }
            return dino.alarm() != null;
        }

        private LivingEntity look() {
            for (HeavyDinosaurEntity other : dino.level().getEntitiesOfClass(HeavyDinosaurEntity.class, dino.getBoundingBox().inflate(SEES_HUNTER, 10, SEES_HUNTER),
                    e -> e.isAlive() && e.species().behaviorClass().hunts() && e.mood() != Mood.STALK && !(e instanceof FlyerEntity) && !HerdDefendGoal.harmless(e))) {
                if (dino.hasLineOfSight(other)) {
                    return other;
                }
            }
            Player player = dino.level().getNearestPlayer(dino, 14);
            if (player == null || !dino.mindsPlayers() || player.isCreative() || player.isSpectator() || !dino.hasLineOfSight(player)) {
                return null;
            }
            return dino.distanceTo(player) < dino.frightRange(player) ? player : null;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.alarm() != null;
        }

        @Override
        public void start() {
            repath = 8 + dino.getRandom().nextInt(10);      // a ripple through the herd
            dino.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity from = dino.alarm();
            if (from == null || --repath > 0 && !(dino.getNavigation().isDone() && repath < 0)) {
                return;
            }
            boolean flock = dino.style().runner();
            repath = flock ? 12 : 25;
            if (dino.action() != Action.WARN) {
                dino.startAction(Action.NONE);
            }
            HerdGrazerEntity leader = dino.leader();
            Vec3 goal = null;
            if (flock && leader.alarm() != null) {
                // One heading for all of them, swinging left and right, and everyone keeps its place.
                Vec3 away = leader.position().subtract(from.position()).multiply(1, 0, 1).normalize();
                float swing = dino.level().getGameTime() / 45 % 2 == 0 ? 0.65F : -0.65F;
                Vec3 place = dino.position().subtract(leader.position()).multiply(0.75, 0, 0.75);
                Vec3 at = leader.position().add(place).add(away.yRot(swing).scale(15));
                int y = dino.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
                if (Math.abs(y - dino.getY()) < 7 && dino.level().getFluidState(BlockPos.containing(at.x, y - 1, at.z)).isEmpty()) {
                    goal = new Vec3(at.x, y, at.z);
                }
            }
            if (goal == null && leader != dino && leader.alarm() != null && !leader.getNavigation().isDone() && dino.distanceTo(leader) > 5) {
                goal = leader.position().add(leader.getDeltaMovement().scale(30));
            }
            if (goal == null) {
                goal = DefaultRandomPos.getPosAway(dino, 26, 8, from.position());
            }
            if (goal != null) {
                dino.getNavigation().moveTo(goal.x, goal.y, goal.z, dino.young() ? 2.0 : flock ? 1.9 : 1.75);
            }
        }

        @Override
        public void stop() {
            dino.getNavigation().stop();
        }
    }

    /**
     * Lightning close by: the herd runs from the strike as one, every kind of herd, the fighters too. Like a flock in {@link Flee}:
     * one heading for all, taken from the leader, and everyone keeps its place.
     */
    static final class Stampede extends Goal {
        private final HerdGrazerEntity dino;
        private int repath;

        Stampede(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return dino.spooked() != null && !dino.isVehicle();
        }

        @Override
        public void start() {
            repath = dino.getRandom().nextInt(6);
            dino.getNavigation().stop();
            if (dino.action() != Action.WARN) {
                dino.startAction(Action.NONE);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 from = dino.spooked();
            if (from == null || --repath > 0) {
                return;
            }
            repath = 14;
            HerdGrazerEntity leader = dino.leader();
            Vec3 away = leader.position().subtract(from).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, leader.getYRot()) : away.normalize();
            Vec3 place = dino.position().subtract(leader.position()).multiply(0.8, 0, 0.8);
            Vec3 at = leader.position().add(place).add(away.scale(18));
            int y = dino.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
            Vec3 goal = Math.abs(y - dino.getY()) < 8 ? new Vec3(at.x, y, at.z) : DefaultRandomPos.getPosAway(dino, 24, 8, from);
            if (goal != null) {
                dino.getNavigation().moveTo(goal.x, goal.y, goal.z, dino.young() ? 2.0 : 1.8);
            }
        }

        @Override
        public void stop() {
            dino.getNavigation().stop();
        }
    }

    /** A Diplodocus that has been hurt turns its back on whatever did it, and the tail does the rest. */
    static final class Whip extends Goal {
        private final HerdGrazerEntity dino;
        private int next;

        Whip(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private @org.jspecify.annotations.Nullable LivingEntity enemy() {
            LivingEntity enemy = dino.getLastHurtByMob();
            return enemy != null && enemy.isAlive() && dino.tickCount - dino.getLastHurtByMobTimestamp() < 200
                    && dino.distanceTo(enemy) < dino.style().tailReach() * dino.getScale() + 5 ? enemy : null;
        }

        @Override
        public boolean canUse() {
            return !dino.young() && dino.onGround() && enemy() != null && !(dino.isTame() && enemy() == dino.bond().friend());
        }

        @Override
        public boolean canContinueToUse() {
            return dino.action() == Action.SWING || canUse();
        }

        @Override
        public void start() {
            dino.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity enemy = enemy();
            if (enemy == null || dino.action() == Action.SWING) {
                return;
            }
            double dx = enemy.getX() - dino.getX();
            double dz = enemy.getZ() - dino.getZ();
            float away = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90 + 180;
            dino.setYRot(Mth.approachDegrees(dino.getYRot(), away, 4.5F));
            dino.yBodyRot = dino.getYRot();
            boolean behind = Math.abs(Mth.wrapDegrees(away - dino.yBodyRot)) < 55;
            if (behind && dino.tickCount >= next && dino.distanceTo(enemy) < dino.style().tailReach() * dino.getScale() + enemy.getBbWidth()) {
                dino.startAction(Action.SWING);
                next = dino.tickCount + 50;
            }
        }
    }

    /** A giant that has been hurt by something close rears up and stamps. */
    static final class Stomp extends Goal {
        private final HerdGrazerEntity dino;
        private int next;

        Stomp(HerdGrazerEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity enemy = dino.getLastHurtByMob();
            return !dino.young() && enemy != null && dino.tickCount > next && dino.tickCount - dino.getLastHurtByMobTimestamp() < 80
                    && dino.distanceTo(enemy) < 11 && dino.onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return dino.action() == Action.STOMP;
        }

        @Override
        public void start() {
            dino.getNavigation().stop();
            dino.startAction(Action.STOMP);
            next = dino.tickCount + 110;
        }
    }
}
