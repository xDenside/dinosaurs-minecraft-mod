package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** What a tame animal does besides its ordinary day. */
public final class CompanionGoals {
    private CompanionGoals() {}

    /** Puts it on the ground close to its friend, if there is room. */
    public static boolean join(CompanionEntity dino, Player friend) {
        return Follow.join(dino, friend);
    }

    /** Walks after its friend; one that is left far behind catches up out of sight. */
    static final class Follow extends Goal {
        private static final double LOST = 40;

        private final CompanionEntity dino;
        private Player friend;
        private int repath;

        Follow(CompanionEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private double near() {
            return 2.2 + dino.getBbWidth() * 1.3;
        }

        private Player candidate() {
            if (!dino.isTame() || dino.order() != Bond.Order.FOLLOW || dino.isVehicle() || !dino.grounded()) {
                return null;
            }
            Player player = dino.bond().friend();
            return player == null || player.isSpectator() || !player.isAlive() ? null : player;
        }

        @Override
        public boolean canUse() {
            friend = candidate();
            return friend != null && dino.distanceTo(friend) > near() + 3;
        }

        @Override
        public boolean canContinueToUse() {
            return candidate() == friend && dino.distanceTo(friend) > near();
        }

        @Override
        public void start() {
            repath = 0;
            dino.startAction(Action.NONE);
        }

        @Override
        public void tick() {
            dino.getLookControl().setLookAt(friend, 12, 30);
            if (--repath > 0) {
                return;
            }
            repath = adjustedTickDelay(8);
            double distance = dino.distanceTo(friend);
            if (distance > LOST && friend.getRootVehicle().onGround()) {
                join(dino, friend);
                return;
            }
            dino.getNavigation().moveTo(friend, distance > 14 ? 1.75 : distance > 8 ? 1.45 : 1.15);
        }

        /** Puts it on the ground close to its friend. */
        private static boolean join(CompanionEntity dino, Player friend) {
            for (int i = 0; i < 14; i++) {
                double angle = dino.getRandom().nextDouble() * Math.PI * 2;
                double far = 5 + dino.getBbWidth() + dino.getRandom().nextDouble() * 4;
                int x = Mth.floor(friend.getX() + Math.cos(angle) * far);
                int z = Mth.floor(friend.getZ() + Math.sin(angle) * far);
                for (int y = friend.getBlockY() + 2; y >= friend.getBlockY() - 3; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (dino.level().getBlockState(pos.below()).isSolidRender() && dino.level().getFluidState(pos).isEmpty()
                            && dino.level().noCollision(dino, dino.getBoundingBox().move(x + 0.5 - dino.getX(), y - dino.getY(), z + 0.5 - dino.getZ()))) {
                        dino.snapTo(x + 0.5, y, z + 0.5, dino.getYRot(), dino.getXRot());
                        dino.getNavigation().stop();
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void stop() {
            dino.getNavigation().stop();
        }
    }

    /** Keeps its place, but still looks around and defends itself. */
    static final class Stay extends Goal {
        private final CompanionEntity dino;

        Stay(CompanionEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return dino.isTame() && dino.order() == Bond.Order.STAY && dino.grounded() && !dino.isVehicle() && !dino.isInWater();
        }

        @Override
        public void start() {
            dino.getNavigation().stop();
        }
    }

    /** Goes for whatever attacks its friend, or whatever its friend attacks. */
    static final class StandBy extends TargetGoal {
        private final CompanionEntity dino;
        private LivingEntity enemy;

        StandBy(CompanionEntity dino) {
            super(dino, false);
            this.dino = dino;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!dino.isTame() || dino.young() || dino.isVehicle() || dino.order() == Bond.Order.WANDER || dino.getHealth() < dino.getMaxHealth() * 0.35F) {
                return false;
            }
            Player friend = dino.bond().friend();
            if (friend == null || dino.distanceTo(friend) > 24) {
                return false;
            }
            enemy = recent(friend.getLastHurtByMob(), friend.tickCount - friend.getLastHurtByMobTimestamp());
            if (enemy == null) {
                enemy = recent(friend.getLastHurtMob(), friend.tickCount - friend.getLastHurtMobTimestamp());
            }
            return enemy != null && canAttack(enemy, TargetingConditions.DEFAULT);
        }

        private LivingEntity recent(LivingEntity other, int ago) {
            boolean hunts = dino.species().behaviorClass().hunts();
            return other != null && ago < 100 && other.isAlive() && !dino.spares(other) && !(other instanceof Player)
                    && (hunts ? other.getBbHeight() > 0.3 : other.getBbHeight() > 0.9 && !(other instanceof HerdGrazerEntity)) ? other : null;
        }

        @Override
        public void start() {
            dino.setTarget(enemy);
            super.start();
        }
    }

    /** Picks up what its prey dropped and lays it at its friend's feet, one mouthful at a time. */
    static final class Fetch extends Goal {
        private final PackHunterEntity dino;
        private ItemEntity loot;
        private int ticks;
        private int lookAgain;

        Fetch(PackHunterEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private Player friend() {
            Player player = dino.isTame() && !dino.young() && dino.order() == Bond.Order.FOLLOW && dino.getTarget() == null ? dino.bond().friend() : null;
            return player == null || player.isSpectator() || !player.isAlive() || dino.distanceTo(player) > 48 ? null : player;
        }

        @Override
        public boolean canUse() {
            if (friend() == null) {
                return false;
            }
            if (!dino.getMainHandItem().isEmpty()) {
                return true;
            }
            if (dino.kill() == null || dino.tickCount < lookAgain) {
                return false;
            }
            lookAgain = dino.tickCount + 10;
            loot = dino.level().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(dino.kill(), 12, 6, 12), item -> item.isAlive() && item.onGround() && !item.isInWater())
                    .stream().min(Comparator.comparingDouble(dino::distanceToSqr)).orElse(null);
            return loot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return friend() != null && ticks < 400 && (!dino.getMainHandItem().isEmpty() || loot != null && loot.isAlive());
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
            Entity to = dino.getMainHandItem().isEmpty() ? loot : friend();
            if (to == null) {
                return;
            }
            dino.getLookControl().setLookAt(to, 20, 40);
            if (ticks++ % 8 == 0) {
                dino.getNavigation().moveTo(to, 1.4);
            }
            if (to == loot && dino.distanceTo(loot) < 2) {
                dino.setItemSlot(EquipmentSlot.MAINHAND, loot.getItem().copy());
                dino.setGuaranteedDrop(EquipmentSlot.MAINHAND);
                dino.take(loot, loot.getItem().getCount());
                loot.discard();
                ticks = 0;
            } else if (to != loot && dino.distanceTo(to) < 2.6) {
                dino.spawnAtLocation((ServerLevel) dino.level(), dino.getMainHandItem().copy());
                dino.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        }

        @Override
        public void stop() {
            loot = null;
            dino.getNavigation().stop();
        }
    }
}
