package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Creep up, call, surround, then strike in turns. At most two raptors attack at the same time; after every strike that
 * one falls back into the circle, so there is always a moment to turn round or run.
 */
final class PackHuntGoal extends Goal {
    private static final double CIRCLE = 8.5;
    private static final int TURN = 46;

    private final PackHunterEntity raptor;
    private int repath;
    private int stalking;
    private int rest;
    private boolean called;
    private boolean landed;
    private int side;

    PackHuntGoal(PackHunterEntity raptor) {
        this.raptor = raptor;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = raptor.getTarget();
        return target != null && target.isAlive() && raptor.canAttack(target) && raptor.distanceTo(target) < 42;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() && raptor.getHealth() > raptor.getMaxHealth() * 0.25F;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        stalking = raptor.distanceTo(raptor.getTarget()) > 12 && raptor.getLastHurtByMob() == null && !raptor.isTame() ? 140 : 0;
        called = raptor.isTame();      // it has a friend beside it, no need to call
        rest = (raptor.isTame() ? 0 : 20) + raptor.getRandom().nextInt(20);
        repath = 0;
        side = raptor.getRandom().nextBoolean() ? 1 : -1;
        raptor.setMood(stalking > 0 ? Mood.STALK : Mood.HUNT);
    }

    @Override
    public void stop() {
        raptor.setMood(Mood.CALM);
        raptor.getNavigation().stop();
        raptor.setTarget(null);
    }

    @Override
    public void tick() {
        LivingEntity target = raptor.getTarget();
        if (target == null) {
            return;
        }
        double distance = raptor.distanceTo(target) - target.getBbWidth() / 2;
        raptor.getLookControl().setLookAt(target, 20, 30);
        rest--;
        repath--;

        if (raptor.action() == Action.CALL) {
            raptor.getNavigation().stop();
            return;
        }
        if (raptor.action() == Action.POUNCE) {
            if (!landed && distance < 1.5) {
                landed = true;
                raptor.playSound(ModSounds.VELOCIRAPTOR_BITE.get(), 1.1F, raptor.getVoicePitch());
                raptor.doHurtTarget((ServerLevel) raptor.level(), target);
                raptor.setDeltaMovement(raptor.getDeltaMovement().multiply(0.3, 1, 0.3));
            }
            return;
        }

        if (stalking > 0) {
            stalking--;
            boolean seen = target instanceof net.minecraft.world.entity.player.Player && Math.abs(Mth.wrapDegrees(
                    (float) Math.toDegrees(Math.atan2(-(raptor.getX() - target.getX()), raptor.getZ() - target.getZ())) - target.getYHeadRot())) < 35;
            if (repath <= 0) {
                repath = 10;
                go(spot(target, 10), 0.75);
            }
            if (distance > 11 && !(seen && distance < 18) && stalking > 0 && raptor.leader().mood() != Mood.HUNT) {
                return;
            }
            stalking = 0;
            raptor.setMood(Mood.HUNT);
        }
        if (!called) {
            called = true;
            if (raptor.leader() == raptor) {
                raptor.startAction(Action.CALL);
                return;
            }
        }

        int size = raptor.pack().size();
        long turn = raptor.level().getGameTime() / TURN;
        boolean myTurn = raptor.isTame() && size < 3 || (size < 2 ? turn % 2 == 0 : Math.floorMod(turn - raptor.rank(), size) < (size > 3 ? 2 : 1));
        if (myTurn && rest <= 0) {
            if (distance < 2.1 && raptor.action() == Action.NONE) {
                raptor.startAction(Action.BITE);
                rest = raptor.isTame() ? 18 : 34;
            } else if (distance > 2.6 && distance < 6 && target.getBbHeight() > 1.1 && raptor.onGround() && Math.abs(target.getY() - raptor.getY()) < 2.5 && raptor.hasLineOfSight(target)) {
                Vec3 to = target.position().add(target.getDeltaMovement().scale(5)).subtract(raptor.position());
                double flat = Math.max(0.1, to.horizontalDistance());
                raptor.setDeltaMovement(to.x / flat * (0.28 + flat * 0.085), 0.36 + Math.max(0, to.y) * 0.08, to.z / flat * (0.28 + flat * 0.085));
                raptor.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
                raptor.yBodyRot = raptor.getYRot();
                raptor.getNavigation().stop();
                raptor.startAction(Action.POUNCE);
                landed = false;
                rest = 50;
            } else if (repath <= 0) {
                repath = 6;
                raptor.getNavigation().moveTo(target, 1.5);
            }
        } else if (repath <= 0) {
            repath = 9;
            go(spot(target, CIRCLE), distance > 14 ? 1.45 : 1.15);
        }
    }

    /** This raptor's place in a slowly turning ring round the prey. */
    private Vec3 spot(LivingEntity target, double radius) {
        int size = raptor.pack().size();
        double angle;
        if (size < 2) {
            angle = Math.atan2(raptor.getZ() - target.getZ(), raptor.getX() - target.getX()) + side * 0.6;
        } else {
            angle = raptor.rank() * Math.PI * 2 / size + raptor.level().getGameTime() * 0.013;
        }
        double out = radius + target.getBbWidth() / 2;
        return target.position().add(Math.cos(angle) * out, 0, Math.sin(angle) * out);
    }

    private void go(Vec3 to, double speed) {
        BlockPos at = BlockPos.containing(to);
        int y = raptor.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        raptor.getNavigation().moveTo(to.x, Math.abs(y - to.y) < 7 ? y : to.y, to.z, speed);
    }
}
