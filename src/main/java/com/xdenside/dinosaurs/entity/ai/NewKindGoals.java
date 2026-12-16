package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.CarnotaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CarnotaurusEntity.Charge;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.TherizinosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.TroodonEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The brains of the Therizinosaurus, the Troodon and the Carnotaurus. */
final class NewKindGoals {
    private NewKindGoals() {}

    private static float yawTo(LivingEntity from, Vec3 to) {
        Vec3 d = to.subtract(from.position());
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    // --- Therizinosaurus ----------------------------------------------------------------------------------------------

    static void therizinosaurus(TherizinosaurusEntity dino) {
        dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.7) {
            @Override
            protected boolean shouldPanic() {
                return (dino.young() || dino.isOnFire()) && super.shouldPanic();
            }
        });
        dino.goalSelector.addGoal(1, new HerdLifeGoals.Stampede(dino));
        dino.goalSelector.addGoal(2, new Swipe(dino));
        dino.goalSelector.addGoal(3, new TroughGoal(dino));
        dino.goalSelector.addGoal(3, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(3, new HerdLifeGoals.Drink(dino));
        dino.goalSelector.addGoal(4, new HerdLifeGoals.Follow(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Stay(dino));
        dino.goalSelector.addGoal(5, new Browse(dino));
        dino.goalSelector.addGoal(6, new HerdLifeGoals.Lead(dino));
        dino.goalSelector.addGoal(6, new HerdLifeGoals.Migrate(dino));
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 16.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));
        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino));
        dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
    }

    /**
     * Calm until hurt, or until somebody hangs about too long beside its young: then it rears, spreads its arms, and swipes.
     * Crowding earns one warning and one swipe; whoever hurt it is followed a little way and swiped until it backs off.
     */
    static final class Swipe extends Goal {
        private static final int GIVE_UP = 240;

        private final TherizinosaurusEntity dino;
        private @Nullable LivingEntity threat;
        private boolean angry;
        private int ticks;
        private int rest;
        private int swipes;

        Swipe(TherizinosaurusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.young() || dino.isVehicle()) {
                return false;
            }
            LivingEntity target = dino.getTarget();
            if (target != null && target.isAlive() && !dino.spares(target)) {
                threat = target;
                angry = true;
                return true;
            }
            threat = dino.crowdedBy();
            angry = false;
            return threat != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (threat == null || !threat.isAlive() || dino.isVehicle() || ticks > GIVE_UP || dino.spares(threat)) {
                return false;
            }
            if (threat instanceof Player player && (player.isCreative() || player.isSpectator())) {
                return false;
            }
            return dino.action() == Action.GORE || dino.action() == Action.WARN || (angry ? dino.distanceTo(threat) < 20 : swipes == 0 && dino.distanceTo(threat) < 12);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            swipes = 0;
            rest = angry ? 4 : 0;
            dino.getNavigation().stop();
            dino.setMood(Mood.HUNT);
            if (!angry) {
                dino.startAction(Action.WARN);      // a warning first, always
                rest = 30;
            }
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            dino.calmDown();
            if (dino.getTarget() == threat) {
                dino.setTarget(null);
            }
            dino.getNavigation().stop();
            threat = null;
        }

        @Override
        public void tick() {
            ticks++;
            rest--;
            dino.getLookControl().setLookAt(threat, 10, 30);
            Action action = dino.action();
            if (action == Action.GORE && dino.actionTicks() >= TherizinosaurusEntity.SWIPE_TICK || action == Action.WARN && dino.actionTicks() > 30) {
                return;
            }
            float yaw = yawTo(dino, threat.position());
            dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 6));
            dino.yBodyRot = dino.getYRot();
            if (action != Action.NONE) {
                return;
            }
            double gap = dino.distanceTo(threat) - threat.getBbWidth() / 2;
            boolean facing = Math.abs(Mth.wrapDegrees(yaw - dino.yBodyRot)) < 40;
            if (gap < dino.clawReach() - 0.4 && facing && rest <= 0) {
                dino.getNavigation().stop();
                dino.startAction(Action.GORE);
                swipes++;
                rest = 34;
            } else if (angry && gap > dino.clawReach() - 1 && ticks % 10 == 0) {
                dino.getNavigation().moveTo(threat, 1.25);
            } else if (!angry && gap > dino.clawReach() && ticks % 10 == 0) {
                dino.getNavigation().moveTo(threat, 0.9);
            }
        }
    }

    /** Walks under a leafy branch, reaches up and hooks it down with its claws, and strips the leaves. */
    static final class Browse extends Goal {
        private final TherizinosaurusEntity dino;
        private @Nullable BlockPos branch;
        private int ticks;
        private boolean pulling;

        Browse(TherizinosaurusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.young() || dino.isVehicle() || dino.action() != Action.NONE || dino.mood() != Mood.CALM || !dino.onGround() || dino.isInWater()
                    || dino.isTame() && dino.order() != Bond.Order.WANDER || dino.getRandom().nextInt(reducedTickDelay(160)) != 0) {
                return false;
            }
            branch = dino.branch();
            return branch != null;
        }

        @Override
        public boolean canContinueToUse() {
            return branch != null && ticks < 400 && !dino.isVehicle() && (pulling ? dino.action() == Action.GRAZE : true);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            pulling = false;
            dino.getNavigation().moveTo(branch.getX() + 0.5, dino.getY(), branch.getZ() + 0.5, 0.8);
        }

        @Override
        public void stop() {
            branch = null;
            dino.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (branch == null) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atCenterOf(branch);
            dino.getLookControl().setLookAt(at.x, at.y, at.z, 10, 40);
            if (pulling) {
                if (dino.actionTicks() == 30 || dino.actionTicks() == 70) {
                    dino.strip(branch);
                }
                if (dino.actionTicks() == 72 && dino.getHealth() < dino.getMaxHealth()) {
                    dino.heal(4);
                }
                return;
            }
            double flat = Math.hypot(at.x - dino.getX(), at.z - dino.getZ());
            if (flat < 3.2 + dino.getBbWidth() / 2 || dino.getNavigation().isDone() && flat < 6) {
                dino.getNavigation().stop();
                float yaw = yawTo(dino, at);
                dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 5));
                dino.yBodyRot = dino.getYRot();
                if (Math.abs(Mth.wrapDegrees(yaw - dino.yBodyRot)) < 12) {
                    dino.startAction(Action.GRAZE);
                    pulling = true;
                }
            } else if (dino.getNavigation().isDone()) {
                branch = null;
            }
        }
    }

    // --- Troodon ------------------------------------------------------------------------------------------------------

    static void troodon(TroodonEntity dino) {
        BehaviorGoals.addHerdGoals(dino);
        dino.goalSelector.addGoal(0, new Nap(dino));
        dino.goalSelector.addGoal(1, new ShunLight(dino));
        dino.goalSelector.addGoal(2, new CompyGoals.Getaway(dino));
        dino.goalSelector.addGoal(2, new CompyGoals.Bring(dino));
        dino.goalSelector.addGoal(2, new Recover(dino));
        dino.goalSelector.addGoal(2, new Nip(dino));
        dino.goalSelector.addGoal(2, new Thieve(dino));
    }

    /** Asleep by day: it does not move, look round or jump. */
    static final class Nap extends Goal {
        private final TroodonEntity dino;

        Nap(TroodonEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return dino.napping();
        }

        @Override
        public void start() {
            dino.getNavigation().stop();
        }
    }

    /** A torch in a hand, or a lit spot: it runs for the dark. */
    static final class ShunLight extends Goal {
        private final TroodonEntity dino;
        private @Nullable Vec3 from;

        ShunLight(TroodonEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (dino.tickCount % 4 != dino.getId() % 4) {
                return false;
            }
            from = dino.scaredOf();
            return from != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !dino.getNavigation().isDone();
        }

        @Override
        public void start() {
            dino.setMood(Mood.CALM);
            // The darkest of a handful of spots round about, the further from the light the better.
            Vec3 best = null;
            double score = Double.MAX_VALUE;
            for (int i = 0; i < 12; i++) {
                Vec3 spot = i % 2 == 0 ? DefaultRandomPos.getPosAway(dino, 14, 5, from) : DefaultRandomPos.getPos(dino, 14, 5);
                if (spot == null) {
                    continue;
                }
                double value = dino.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, BlockPos.containing(spot)) * 4 - spot.distanceTo(from);
                if (value < score) {
                    score = value;
                    best = spot;
                }
            }
            if (best != null) {
                dino.getNavigation().moveTo(best.x, best.y, best.z, 1.7);
            }
        }
    }

    /** Creeps up on somebody in the dark, a quick nip at the ankle, and off again. */
    static final class Nip extends Goal {
        private final TroodonEntity dino;
        private @Nullable Player player;
        private int ticks;
        private boolean done;

        Nip(TroodonEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private static boolean fair(TroodonEntity dino, Player player) {
            return player.isAlive() && !player.isCreative() && !player.isSpectator() && !TroodonEntity.holdsLight(player)
                    && !TroodonEntity.lit(dino.level(), player.blockPosition()) && !dino.spares(player);
        }

        @Override
        public boolean canUse() {
            if (!dino.readyToNip() || dino.getRandom().nextInt(reducedTickDelay(40)) != 0) {
                return false;
            }
            player = dino.level().getNearestPlayer(dino, 16);
            return player != null && fair(dino, player);
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && ticks < 300 && (done ? !dino.getNavigation().isDone() : fair(dino, player) && dino.carried().isEmpty());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            dino.setMood(Mood.STALK);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            if (!done) {
                dino.nipped();
            }
            player = null;
        }

        @Override
        public void tick() {
            ticks++;
            if (done) {
                return;
            }
            dino.getLookControl().setLookAt(player, 30, 30);
            if (dino.distanceTo(player) < 1.4) {
                dino.nip((ServerLevel) dino.level(), player);
                done = true;
                dino.setMood(Mood.CALM);
                Vec3 away = DefaultRandomPos.getPosAway(dino, 10, 4, player.position());
                if (away != null) {
                    dino.getNavigation().moveTo(away.x, away.y, away.z, 1.8);
                }
            } else if (ticks % 6 == 0) {
                dino.getNavigation().moveTo(player, dino.distanceTo(player) < 5 ? 1.5 : 0.8);
            }
        }
    }

    /** Off to a nest or an unwatched chest, takes one egg or one stack of food, and away. */
    static final class Thieve extends Goal {
        private final TroodonEntity dino;
        private @Nullable BlockPos loot;
        private int ticks;

        Thieve(TroodonEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!dino.readyToRaid() || dino.getRandom().nextInt(reducedTickDelay(30)) != 0) {
                return false;
            }
            loot = dino.findLoot(16);
            if (loot == null) {
                dino.raided();      // nothing about tonight: try again later
            }
            return loot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return loot != null && ticks < 400 && dino.carried().isEmpty() && dino.alarm() == null
                    && (dino.mayRaidChest(loot) || dino.mayRaidNest(loot));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dino.setMood(Mood.STALK);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            if (dino.carried().isEmpty()) {
                dino.raided();
            }
            loot = null;
        }

        @Override
        public void tick() {
            ticks++;
            dino.getLookControl().setLookAt(loot.getX() + 0.5, loot.getY() + 0.5, loot.getZ() + 0.5);
            if (dino.position().distanceTo(Vec3.atBottomCenterOf(loot)) < 1.9) {
                dino.startAction(Action.BITE);
                if (!dino.raidChest(loot)) {
                    dino.raidNest(loot);
                }
            } else if (ticks % 8 == 0) {
                dino.getNavigation().moveTo(loot.getX() + 0.5, loot.getY(), loot.getZ() + 0.5, 1.1);
            }
        }
    }

    /** A tame one that sees a wild one running with something takes it off it, then brings it home (CompyGoals.Bring). */
    static final class Recover extends Goal {
        private final TroodonEntity dino;
        private @Nullable TroodonEntity thief;
        private int ticks;

        Recover(TroodonEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!dino.isTame() || dino.young() || !dino.carried().isEmpty() || dino.order() == Bond.Order.STAY || dino.tickCount % 10 != 0) {
                return false;
            }
            List<TroodonEntity> found = dino.level().getEntitiesOfClass(TroodonEntity.class, dino.getBoundingBox().inflate(14, 5, 14),
                    other -> !other.isTame() && !other.carried().isEmpty() && other.isAlive());
            thief = found.isEmpty() ? null : found.getFirst();
            return thief != null;
        }

        @Override
        public boolean canContinueToUse() {
            return thief != null && thief.isAlive() && !thief.carried().isEmpty() && dino.carried().isEmpty() && ticks < 300 && dino.distanceTo(thief) < 24;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            thief = null;
            dino.getNavigation().stop();
        }

        @Override
        public void tick() {
            ticks++;
            dino.getLookControl().setLookAt(thief, 30, 30);
            if (dino.distanceTo(thief) < 1.6) {
                dino.takeFrom(thief);
            } else if (ticks % 5 == 0) {
                dino.getNavigation().moveTo(thief, 1.7);
            }
        }
    }

    // --- Carnotaurus --------------------------------------------------------------------------------------------------

    static void carnotaurus(CarnotaurusEntity dino) {
        dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.5) {
            @Override
            protected boolean shouldPanic() {
                return (dino.young() || dino.isOnFire()) && super.shouldPanic();
            }
        });
        dino.goalSelector.addGoal(2, new Bullrush(dino));
        dino.goalSelector.addGoal(5, new PackFollowGoal(dino));
        dino.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(dino, 0.8) {
            @Override
            public boolean canUse() {
                return dino.leader() == dino && super.canUse();
            }
        });
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 24.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));
        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino).setAlertOthers());
        dino.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(dino, Player.class, 30, true, false, (prey, level) -> true));
        dino.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(dino, HerdGrazerEntity.class, 900, true, false,
                (prey, level) -> prey instanceof HerdGrazerEntity other && !other.isTame() && other.getBbHeight() < 3.5 && !(prey instanceof CarnotaurusEntity)));
    }

    /**
     * Lines up on its target, paws the ground, and charges in a dead straight line. It does not steer once it is running:
     * whoever steps aside is missed, and it thunders on past, skids to a stop and has to come round slowly. Close up it bites.
     */
    static final class Bullrush extends Goal {
        /** Never longer than this in one charge, in ticks. */
        static final int MAX_CHARGE = 60;
        /** How far it runs on past its target before it digs its feet in. */
        static final double OVERRUN = 6;
        static final double SPEED = 2.5;

        private final CarnotaurusEntity dino;
        private @Nullable LivingEntity target;
        private int ticks;
        private int phase;
        private int rest;
        private boolean landed;
        private double passedAt;

        Bullrush(CarnotaurusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            target = dino.getTarget();
            return target != null && target.isAlive() && !dino.young() && dino.distanceTo(target) < 40;
        }

        @Override
        public boolean canContinueToUse() {
            if (dino.charge() == Charge.CHARGE || dino.charge() == Charge.SKID) {
                return true;
            }
            target = dino.getTarget();
            return target != null && target.isAlive() && dino.distanceTo(target) < 48
                    && !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            lineUp();
            rest = 10;
        }

        @Override
        public void stop() {
            dino.setCharge(Charge.NONE, null);
            dino.getNavigation().stop();
        }

        private void lineUp() {
            dino.setCharge(Charge.LINE_UP, target);
            dino.getNavigation().stop();
            phase = 0;
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks++;
            rest--;
            switch (dino.charge()) {
                case LINE_UP -> lineUpTick();
                case CHARGE -> chargeTick();
                case SKID -> skidTick();
                default -> lineUp();
            }
        }

        private void lineUpTick() {
            if (target == null) {
                return;
            }
            double gap = dino.distanceTo(target) - target.getBbWidth() / 2;
            float yaw = yawTo(dino, target.position());
            float off = Math.abs(Mth.wrapDegrees(yaw - dino.yBodyRot));
            dino.getLookControl().setLookAt(target, 30, 30);
            if (gap < 2.6 && off < 50) {        // close enough to bite
                if (dino.action() == Action.NONE && rest <= 0) {
                    dino.startAction(Action.BITE);
                    rest = 26;
                }
                dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 4));
                dino.yBodyRot = dino.getYRot();
                return;
            }
            if (gap > 22) {                     // too far to see it properly: trot nearer first
                if (ticks % 10 == 0) {
                    dino.getNavigation().moveTo(target, 1.1);
                }
                return;
            }
            dino.getNavigation().stop();
            dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 4.5F));
            dino.yBodyRot = dino.getYRot();
            if (off < 8 && phase == 0) {
                phase = 1;
                dino.startAction(Action.WARN);      // scrapes the ground and bellows
            }
            if (phase == 1 && dino.action() != Action.WARN || phase == 1 && ticks > 80) {
                dino.startAction(Action.NONE);
                dino.setCharge(Charge.CHARGE, target);
                dino.setYRot((float) Math.toDegrees(Math.atan2(-dino.heading().x, dino.heading().z)));
                dino.yBodyRot = dino.getYRot();
                ticks = 0;
                landed = false;
                passedAt = -1;
                dino.playSound(com.xdenside.dinosaurs.registry.ModSounds.ALLOSAURUS_ROAR.get(), 1.2F, 0.95F);
            }
        }

        private void chargeTick() {
            Vec3 heading = dino.heading();
            Vec3 goal = dino.position().add(heading.scale(8));
            dino.getMoveControl().setWantedPosition(goal.x, dino.getY(), goal.z, SPEED);
            dino.getLookControl().setLookAt(goal.x, dino.getEyeY() - 0.5, goal.z);
            ServerLevel level = (ServerLevel) dino.level();
            if (!landed && target != null) {
                Vec3 front = dino.position().add(heading.scale(1.4)).add(0, 1.2, 0);
                if (new net.minecraft.world.phys.AABB(front, front).inflate(1.2, 1.5, 1.2).intersects(target.getBoundingBox())) {
                    dino.ram(level, target);
                    landed = true;
                }
            }
            double ahead = target == null ? 0 : target.position().subtract(dino.position()).dot(heading);
            if (passedAt < 0 && ahead < 0) {
                passedAt = ticks;
            }
            boolean overran = target != null && ahead < -OVERRUN;
            boolean blocked = dino.horizontalCollision && ticks > 6;
            if (overran || blocked || ticks > MAX_CHARGE || !safeAhead(level, heading)) {
                dino.setCharge(Charge.SKID, target);
                ticks = 0;
                if (blocked) {
                    dino.playSound(com.xdenside.dinosaurs.registry.ModSounds.GIANT_CRASH.get(), 1.4F, 1.2F);
                }
            }
        }

        private void skidTick() {
            Vec3 heading = dino.heading();
            dino.getNavigation().stop();
            double slow = Math.max(0, 1 - ticks / 14.0);
            dino.setDeltaMovement(heading.x * 0.45 * slow, dino.getDeltaMovement().y, heading.z * 0.45 * slow);
            if (ticks < 14 && ticks % 2 == 0) {
                dino.skidDust((ServerLevel) dino.level());
            }
            if (ticks == 2) {
                dino.playSound(net.minecraft.sounds.SoundEvents.GRAVEL_BREAK, 1.0F, 0.6F);
            }
            if (ticks > 34) {       // shaken off, now it has to come round
                if (target != null && target.isAlive()) {
                    lineUp();
                } else {
                    dino.setCharge(Charge.NONE, null);
                }
            }
        }

        /** Never charges off a cliff, into deep water or into lava. */
        private boolean safeAhead(ServerLevel level, Vec3 heading) {
            Vec3 point = dino.position().add(heading.scale(3));
            BlockPos.MutableBlockPos pos = BlockPos.containing(point.x, dino.getY() + 1, point.z).mutable();
            for (int i = 0; i < 6; i++) {
                var state = level.getBlockState(pos);
                if (state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) {
                    return false;
                }
                if (!state.getCollisionShape(level, pos).isEmpty()) {
                    return true;
                }
                pos.move(0, -1, 0);
            }
            return false;
        }
    }
}
