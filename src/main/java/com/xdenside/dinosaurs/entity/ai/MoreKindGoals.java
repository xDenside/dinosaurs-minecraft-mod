package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.DeinonychusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.IguanodonEntity;
import com.xdenside.dinosaurs.entity.dinosaur.KentrosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.MicroraptorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The brains of the Iguanodon, the Microraptor, the Deinonychus and the Kentrosaurus. */
final class MoreKindGoals {
    private MoreKindGoals() {}

    private static float yawTo(LivingEntity from, Vec3 to) {
        Vec3 d = to.subtract(from.position());
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    // --- Iguanodon ----------------------------------------------------------------------------------------------------

    /** A grazing herd; hit one, or let a hunter at it, and it turns on whoever did it and stabs with its thumb spikes. */
    static void iguanodon(IguanodonEntity dino) {
        dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.7) {
            @Override
            protected boolean shouldPanic() {
                return (dino.young() || dino.isOnFire()) && super.shouldPanic();
            }
        });
        dino.goalSelector.addGoal(1, new HerdLifeGoals.Stampede(dino));
        dino.goalSelector.addGoal(2, new NewKindGoals.Swipe(dino));
        dino.goalSelector.addGoal(3, new TroughGoal(dino));
        dino.goalSelector.addGoal(3, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(3, new HerdLifeGoals.Drink(dino));
        dino.goalSelector.addGoal(4, new HerdLifeGoals.Follow(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Stay(dino));
        dino.goalSelector.addGoal(5, new HerdLifeGoals.Graze(dino));
        dino.goalSelector.addGoal(6, new HerdLifeGoals.Lead(dino));
        dino.goalSelector.addGoal(6, new HerdLifeGoals.Migrate(dino));
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 16.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));
        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino).setAlertOthers());
        dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
    }

    // --- Kentrosaurus -------------------------------------------------------------------------------------------------

    /** Like any club or spike tail: it turns its back on trouble. On top of that, nothing may stand at its back for long. */
    static void kentrosaurus(KentrosaurusEntity dino) {
        BehaviorGoals.addHerdGoals(dino);
        dino.goalSelector.addGoal(1, new Crowd(dino));
    }

    /** Something stands close behind it: a moment later the spiked tail comes round. */
    static final class Crowd extends Goal {
        private final KentrosaurusEntity dino;

        Crowd(KentrosaurusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.isVehicle() || dino.action() != Action.NONE && dino.action() != Action.GRAZE) {
                return false;
            }
            return dino.crowdedBy() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.action() == Action.SWING;
        }

        @Override
        public void start() {
            dino.getNavigation().stop();
            dino.startAction(Action.SWING);
            dino.calmDown();
        }
    }

    // --- Microraptor --------------------------------------------------------------------------------------------------

    /** A skittish flock: up the trees, across from one to the next through the air, and away at the first fright. */
    static void microraptor(MicroraptorEntity dino) {
        BehaviorGoals.addHerdGoals(dino);
        dino.goalSelector.addGoal(1, new Glide(dino));
        dino.goalSelector.addGoal(4, new Perch(dino));
        dino.goalSelector.addGoal(5, new Climb(dino));
    }

    private static boolean roams(MicroraptorEntity dino) {
        return !dino.isTame() || dino.order() == Bond.Order.WANDER;
    }

    /** Walks to the foot of a tree and scrambles up to the top. */
    static final class Climb extends Goal {
        private final MicroraptorEntity dino;
        private @Nullable BlockPos top;
        private int ticks;

        Climb(MicroraptorEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!roams(dino) || dino.young() || !dino.onGround() || dino.perched() || dino.climbing() || dino.isInWater() || dino.action() != Action.NONE
                    || dino.alarm() != null || dino.getRandom().nextInt(reducedTickDelay(160)) != 0) {
                return false;
            }
            top = dino.findTree();
            return top != null;
        }

        @Override
        public boolean canContinueToUse() {
            return top != null && !dino.climbing() && ticks < 200 && dino.alarm() == null;
        }

        @Override
        public void start() {
            ticks = 0;
            dino.getNavigation().moveTo(top.getX() + 0.5, dino.getY(), top.getZ() + 0.5, 1.2);
        }

        @Override
        public void tick() {
            if (top == null) {
                return;
            }
            ticks++;
            double flat = Math.hypot(dino.getX() - (top.getX() + 0.5), dino.getZ() - (top.getZ() + 0.5));
            if (flat < 1.6 || dino.getNavigation().isDone() && flat < 3.5) {
                dino.climb(top);
                top = null;
            } else if (dino.getNavigation().isDone() && ticks > 20) {
                top = null;      // no way through
            } else if (ticks % 20 == 0) {
                dino.getNavigation().moveTo(top.getX() + 0.5, dino.getY(), top.getZ() + 0.5, 1.2);
            }
        }

        @Override
        public void stop() {
            top = null;
            if (!dino.climbing()) {
                dino.getNavigation().stop();
            }
        }
    }

    /** Sits still up in the leaves for a while and looks about. */
    static final class Perch extends Goal {
        private final MicroraptorEntity dino;
        private int left;

        Perch(MicroraptorEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return dino.perched() && roams(dino) && dino.alarm() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && dino.perched() && dino.alarm() == null;
        }

        @Override
        public void start() {
            left = 200 + dino.getRandom().nextInt(400);
            dino.getNavigation().stop();
        }

        @Override
        public void tick() {
            left -= 2;
        }
    }

    /**
     * Pushes off from a treetop and glides: away from a fright, after its friend, back to the flock, or on to another tree.
     * The slow fall itself is MicroraptorEntity's; this only picks the way.
     */
    static final class Glide extends Goal {
        private final MicroraptorEntity dino;
        private int ticks;

        Glide(MicroraptorEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private @Nullable Vec3 wantsTo() {
            if (!dino.perched() || dino.isVehicle() || dino.isPassenger()) {
                return null;
            }
            LivingEntity fright = dino.alarm();
            if (fright != null) {
                return dino.position().add(dino.position().subtract(fright.position()).multiply(1, 0, 1).normalize().scale(16));
            }
            Player friend = dino.isTame() && dino.order() == Bond.Order.FOLLOW ? dino.bond().friend() : null;
            if (friend != null) {
                return dino.distanceTo(friend) > 6 ? friend.position() : null;
            }
            if (!roams(dino) || dino.getRandom().nextInt(reducedTickDelay(500)) != 0) {
                return null;
            }
            HerdGrazerEntity leader = dino.leader();
            if (leader != dino && dino.distanceTo(leader) > 14) {
                return leader.position();
            }
            float yaw = dino.getRandom().nextFloat() * 360;
            return dino.position().add(Vec3.directionFromRotation(0, yaw).scale(14));
        }

        @Override
        public boolean canUse() {
            Vec3 to = wantsTo();
            if (to == null) {
                return false;
            }
            // Only off a tree that stands high enough over the ground below.
            int ground = dino.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dino.getBlockX(), dino.getBlockZ());
            if (dino.getY() - ground < 3) {
                return false;
            }
            dino.launch(yawTo(dino, to));
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 200 && !(ticks > 6 && (dino.onGround() || dino.isInWater()));
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks++;
        }
    }

    // --- Deinonychus --------------------------------------------------------------------------------------------------

    /** Pack life like the raptors', but the hunt is the flanking one below. */
    static void deinonychus(DeinonychusEntity dino) {
        BehaviorGoals.addPackGoals(dino);
        dino.goalSelector.removeAllGoals(goal -> goal instanceof PackHuntGoal);
        dino.goalSelector.addGoal(2, new Flank(dino));
    }

    /**
     * One holds the prey's eye from in front while the others swing out wide to its sides and come in from there, in turns,
     * with the sickle claw. Alone it circles to the side first.
     */
    static final class Flank extends Goal {
        private static final double RING = 7.5;
        private static final int TURN = 40;
        /** Where each one stands round the prey, by rank, in degrees from the way the prey faces. */
        private static final float[] PLACES = {0, 95, -95, 180};

        private final DeinonychusEntity dino;
        private int repath;
        private int stalking;
        private int rest;
        private boolean called;
        private boolean landed;

        Flank(DeinonychusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = dino.getTarget();
            return target != null && target.isAlive() && dino.canAttack(target) && dino.distanceTo(target) < 42 && !dino.isVehicle();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && dino.getHealth() > dino.getMaxHealth() * 0.25F;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            stalking = dino.distanceTo(dino.getTarget()) > 12 && dino.getLastHurtByMob() == null && !dino.isTame() ? 120 : 0;
            called = dino.isTame();
            rest = (dino.isTame() ? 0 : 30) + dino.getRandom().nextInt(20);
            repath = 0;
            dino.setMood(stalking > 0 ? Mood.STALK : Mood.HUNT);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            dino.getNavigation().stop();
            dino.setTarget(null);
        }

        /** Its place by rank; a lone one takes the side it is already nearer to. */
        static float place(PackHunterEntity dino, LivingEntity target) {
            int size = dino.pack().size();
            if (size < 2) {
                float bearing = Mth.wrapDegrees(yawTo(target, dino.position()) - facing(target));
                return bearing >= 0 ? 95 : -95;
            }
            return PLACES[Math.min(dino.rank(), PLACES.length - 1)];
        }

        private static float facing(LivingEntity target) {
            return target instanceof Player ? target.getYHeadRot() : target.yBodyRot;
        }

        static Vec3 spot(PackHunterEntity dino, LivingEntity target, double radius) {
            float yaw = facing(target) + place(dino, target);
            return target.position().add(Vec3.directionFromRotation(0, yaw).scale(radius + target.getBbWidth() / 2));
        }

        @Override
        public void tick() {
            LivingEntity target = dino.getTarget();
            if (target == null) {
                return;
            }
            double distance = dino.distanceTo(target) - target.getBbWidth() / 2;
            dino.getLookControl().setLookAt(target, 20, 30);
            rest--;
            repath--;
            if (dino.action() == Action.CALL || dino.action() == Action.KICK && dino.actionTicks() < DeinonychusEntity.KICK_TICK) {
                dino.getNavigation().stop();
                return;
            }
            if (dino.action() == Action.POUNCE) {
                if (!landed && distance < 1.6) {
                    landed = true;
                    dino.playSound(ModSounds.VELOCIRAPTOR_BITE.get(), 1.0F, dino.getVoicePitch());
                    dino.doHurtTarget((ServerLevel) dino.level(), target);
                    dino.setDeltaMovement(dino.getDeltaMovement().multiply(0.3, 1, 0.3));
                }
                return;
            }
            if (stalking > 0) {
                stalking--;
                if (repath <= 0) {
                    repath = 10;
                    go(spot(dino, target, 11), 0.8);
                }
                if (distance > 10 && stalking > 0 && dino.leader().mood() != Mood.HUNT) {
                    return;
                }
                stalking = 0;
                dino.setMood(Mood.HUNT);
            }
            if (!called) {
                called = true;
                if (dino.leader() == dino) {
                    dino.startAction(Action.CALL);
                    return;
                }
            }
            int size = dino.pack().size();
            int rank = dino.rank();
            long turn = dino.level().getGameTime() / TURN;
            // The one in front only holds the prey's eye, unless it is alone with it or the prey turned on it.
            boolean front = size > 1 && rank == 0 && dino.getLastHurtByMob() != target;
            boolean placed = dino.position().distanceTo(spot(dino, target, RING)) < 3.5;
            boolean myTurn = dino.isTame() && size < 3 || size < 2 || !front && Math.floorMod(turn - rank, Math.max(1, size - 1)) < (size > 3 ? 2 : 1);
            if (myTurn && rest <= 0 && (placed || distance < 4 || size < 2 && turn % 2 == 0)) {
                if (distance < 2.2 && dino.action() == Action.NONE) {
                    dino.getNavigation().stop();
                    dino.setYRot(yawTo(dino, target.position()));
                    dino.yBodyRot = dino.getYRot();
                    dino.startAction(Action.KICK);
                    rest = dino.isTame() ? 18 : 30;
                } else if (distance > 2.8 && distance < 7 && dino.onGround() && Math.abs(target.getY() - dino.getY()) < 2.5 && dino.hasLineOfSight(target)) {
                    Vec3 to = target.position().add(target.getDeltaMovement().scale(5)).subtract(dino.position());
                    double flat = Math.max(0.1, to.horizontalDistance());
                    dino.setDeltaMovement(to.x / flat * (0.3 + flat * 0.08), 0.38 + Math.max(0, to.y) * 0.08, to.z / flat * (0.3 + flat * 0.08));
                    dino.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
                    dino.yBodyRot = dino.getYRot();
                    dino.getNavigation().stop();
                    dino.startAction(Action.POUNCE);
                    landed = false;
                    rest = 46;
                } else if (repath <= 0) {
                    repath = 6;
                    dino.getNavigation().moveTo(target, 1.55);
                }
            } else if (repath <= 0) {
                repath = 8;
                go(spot(dino, target, RING), distance > 14 ? 1.5 : 1.25);
            }
        }

        private void go(Vec3 to, double speed) {
            BlockPos at = BlockPos.containing(to);
            int y = dino.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            dino.getNavigation().moveTo(to.x, Math.abs(y - to.y) < 7 ? y : to.y, to.z, speed);
        }
    }
}
