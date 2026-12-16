package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompsognathusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What makes a Compsognathus a Compsognathus: stealing food, running off with it, and tagging along behind people. */
final class CompyGoals {
    private static final double SMELLS = 10;

    private CompyGoals() {}

    static void add(CompsognathusEntity dino) {
        dino.goalSelector.addGoal(2, new Snatch(dino));
        dino.goalSelector.addGoal(2, new Getaway(dino));
        dino.goalSelector.addGoal(2, new Bring(dino));
        dino.goalSelector.addGoal(3, new Trail(dino));
        dino.goalSelector.addGoal(3, new com.xdenside.dinosaurs.life.CritterHunt(dino));      // small mammals
    }

    private static boolean calm(CompsognathusEntity dino) {
        return dino.alarm() == null && dino.action() != Action.WARN && !dino.young() && !dino.isVehicle();
    }

    /** The tame ones only fetch while they follow somebody. */
    private static @Nullable Player friend(CompsognathusEntity dino) {
        Player player = dino.isTame() && dino.order() == Bond.Order.FOLLOW ? dino.bond().friend() : null;
        return player == null || !player.isAlive() || player.isSpectator() || dino.distanceTo(player) > 32 ? null : player;
    }

    /** Food on the ground close by: off to get it, meat first, whoever gets there first. */
    static final class Snatch extends Goal {
        private final CompsognathusEntity dino;
        private @Nullable ItemEntity food;
        private int lookAgain;
        private int ticks;

        Snatch(CompsognathusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!calm(dino) || !dino.carried().isEmpty() || dino.tickCount < lookAgain || dino.isTame() && friend(dino) == null) {
                return false;
            }
            lookAgain = dino.tickCount + 10 + dino.getRandom().nextInt(10);
            food = dino.level().getEntitiesOfClass(ItemEntity.class, dino.getBoundingBox().inflate(SMELLS, 4, SMELLS),
                            item -> item.isAlive() && item.onGround() && !item.isInWater() && CompsognathusEntity.food(item.getItem()) && !item.hasPickUpDelay())
                    .stream().min(Comparator.comparingDouble(item -> dino.distanceToSqr(item) * (CompsognathusEntity.meat(item.getItem()) ? 0.3 : 1))).orElse(null);
            return food != null;
        }

        @Override
        public boolean canContinueToUse() {
            return food != null && food.isAlive() && calm(dino) && dino.carried().isEmpty() && ticks < 200;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            dino.getLookControl().setLookAt(food, 40, 40);
            if (ticks++ % 6 == 0) {
                dino.getNavigation().moveTo(food, 1.6);
            }
            if (dino.distanceToSqr(food) < 1.4) {
                dino.snatch(food);
            }
        }

        @Override
        public void stop() {
            food = null;
            dino.getNavigation().stop();
        }
    }

    /** A wild one with something in its mouth keeps it away from people until it has eaten it. */
    static final class Getaway extends Goal {
        private final CompsognathusEntity dino;
        private @Nullable Player from;

        Getaway(CompsognathusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (dino.isTame() || dino.carried().isEmpty()) {
                return false;
            }
            from = dino.level().getNearestPlayer(dino, 9);
            return from != null && !from.isSpectator();
        }

        @Override
        public boolean canContinueToUse() {
            return !dino.carried().isEmpty() && from != null && dino.distanceTo(from) < 14 && !dino.getNavigation().isDone();
        }

        @Override
        public void start() {
            Vec3 away = DefaultRandomPos.getPosAway(dino, 14, 5, from.position());
            if (away != null) {
                dino.getNavigation().moveTo(away.x, away.y, away.z, 1.8);
            }
        }
    }

    /** A tame one brings what it found to its friend and drops it at their feet. */
    static final class Bring extends Goal {
        private final CompsognathusEntity dino;
        private int ticks;

        Bring(CompsognathusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return dino.isTame() && !dino.carried().isEmpty() && friend(dino) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && ticks < 400;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Player friend = friend(dino);
            dino.getLookControl().setLookAt(friend, 40, 40);
            if (ticks++ % 8 == 0) {
                dino.getNavigation().moveTo(friend, 1.4);
            }
            if (dino.distanceTo(friend) < 1.8) {
                dino.dropCarried();
                dino.setDeltaMovement(dino.getDeltaMovement().add(0, 0.3, 0));
            }
        }

        @Override
        public void stop() {
            ticks = 0;
            if (!dino.carried().isEmpty() && friend(dino) == null) {
                dino.dropCarried();
            }
            dino.getNavigation().stop();
        }
    }

    /**
     * A wild flock tags along behind a player for a while, a few blocks back. Looked at straight on, they freeze. Someone who
     * stands about with meat in their hand gets company right at their feet, and now and then a nip on the ankle.
     */
    static final class Trail extends Goal {
        private final CompsognathusEntity dino;
        private @Nullable Player player;
        private int until;
        private int nextNip;
        private Vec3 stood = Vec3.ZERO;
        private int stillFor;

        Trail(CompsognathusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private static boolean meatOut(Player player) {
            return CompsognathusEntity.meat(player.getMainHandItem());
        }

        @Override
        public boolean canUse() {
            if (dino.isTame() || !calm(dino) || !dino.carried().isEmpty() || dino.getRandom().nextInt(40) != 0) {
                return false;
            }
            player = dino.level().getNearestPlayer(dino, 18);
            if (player == null || player.isSpectator() || !dino.hasLineOfSight(player)) {
                return false;
            }
            // The leader decides for the flock; the others come along with whoever their leader trails.
            boolean wants = meatOut(player) || dino.getRandom().nextInt(6) == 0 || dino.leader() != dino && dino.leader().getTarget() == null && dino.leader().distanceTo(player) < 10;
            if (wants) {
                until = dino.tickCount + 500 + dino.getRandom().nextInt(700);
            }
            return wants;
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && player.isAlive() && !player.isSpectator() && calm(dino) && dino.carried().isEmpty() && dino.distanceTo(player) < 26
                    && (dino.tickCount < until || meatOut(player));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            boolean meat = meatOut(player);
            double keep = meat ? 1.4 : 4 + (dino.getId() % 5);
            double dist = dino.distanceTo(player);
            Vec3 eyes = player.getViewVector(1);
            Vec3 to = dino.getEyePosition().subtract(player.getEyePosition());
            boolean watched = dist < 16 && eyes.dot(to.normalize()) > 0.985;
            dino.getLookControl().setLookAt(player, 40, 40);
            if (watched && !meat) {
                dino.getNavigation().stop();        // caught: freeze
            } else if (dist > keep + 1.5) {
                if (dino.tickCount % 8 == 0 || dino.getNavigation().isDone()) {
                    dino.getNavigation().moveTo(player, dist > keep + 6 ? 1.5 : 1.15);
                }
            } else if (dist < keep - 1) {
                dino.getNavigation().stop();
            }
            stillFor = player.position().distanceToSqr(stood) < 0.01 ? stillFor + 1 : 0;
            stood = player.position();
            if (meat && stillFor > 60 && dist < 1.8 && dino.tickCount >= nextNip && dino.getRandom().nextInt(80) == 0
                    && dino.level() instanceof ServerLevel level && !player.isCreative()) {
                nextNip = dino.tickCount + 900 + dino.getRandom().nextInt(900);
                dino.startAction(Action.BITE);
                player.hurtServer(level, dino.damageSources().mobAttack(dino), 1);
                dino.raiseAlarm(player);        // and off they all go
            }
        }

        @Override
        public void stop() {
            player = null;
            dino.getNavigation().stop();
        }
    }
}
