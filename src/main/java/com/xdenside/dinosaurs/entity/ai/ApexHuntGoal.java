package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Stalk, roar, charge, bite. The charge runs nearly straight, so stepping aside at the last moment beats it;
 * running into rock or a tree trunk stuns the animal for a moment.
 */
public final class ApexHuntGoal extends Goal {
    private enum Phase { STALK, ROAR, CHARGE, CHASE }

    private static final double STALK_SPEED = 0.85;
    private static final double CHASE_SPEED = 1.35;
    private static final double CHARGE_SPEED = 1.72;

    private final ApexPredatorEntity dino;
    private Phase phase = Phase.STALK;
    private int phaseTicks;
    private int unseenTicks;
    private int chargeCooldown;
    private ChargeRun run;
    private LivingEntity lastTarget;

    public ApexHuntGoal(ApexPredatorEntity dino) {
        this.dino = dino;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = dino.getTarget();
        return target != null && target.isAlive() && !(dino.retreating() && target instanceof HeavyDinosaurEntity);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = dino.getTarget();
        if (target instanceof HeavyDinosaurEntity && dino.getHealth() < dino.getMaxHealth() * 0.4F) {
            dino.retreat();      // a herd can drive it off
            return false;
        }
        return target != null && target.isAlive() && unseenTicks < 240
                && !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        unseenTicks = 0;
        chargeCooldown = 0;
        boolean surprised = dino.getLastHurtByMob() == dino.getTarget();
        enter(surprised || lastTarget == dino.getTarget() && dino.distanceTo(lastTarget) < 12 ? Phase.ROAR : Phase.STALK);
        lastTarget = dino.getTarget();
    }

    @Override
    public void stop() {
        dino.setMood(Mood.CALM);
        dino.getNavigation().stop();
        if (dino.getTarget() == null || !dino.getTarget().isAlive() || unseenTicks >= 240) {
            dino.setTarget(null);
        }
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
        switch (next) {
            case STALK -> dino.setMood(Mood.STALK);
            case ROAR -> {
                dino.setMood(Mood.HUNT);
                dino.getNavigation().stop();
                dino.startAction(Action.ROAR);
            }
            case CHARGE -> {
                dino.setMood(Mood.CHARGE);
                run = new ChargeRun(dino, dino.getTarget(), CHARGE_SPEED, dino.mouth());
            }
            case CHASE -> dino.setMood(Mood.HUNT);
        }
    }

    @Override
    public void tick() {
        LivingEntity target = dino.getTarget();
        if (target == null) {
            return;
        }
        phaseTicks++;
        chargeCooldown--;
        boolean sees = dino.getSensing().hasLineOfSight(target);
        unseenTicks = sees ? 0 : unseenTicks + 1;
        double distance = dino.distanceTo(target);
        if (phase != Phase.CHARGE) {
            dino.getLookControl().setLookAt(target, 8, 30);
        }
        switch (phase) {
            case STALK -> stalk(target, distance, sees);
            case ROAR -> {
                turnTowards(target, 5);
                if (phaseTicks >= Action.ROAR.ticks - 6) {
                    enter(distance > 9 && sees && clearRun(target) ? Phase.CHARGE : Phase.CHASE);
                }
            }
            case CHARGE -> charge(target);
            case CHASE -> chase(target, distance, sees);
        }
    }

    private void stalk(LivingEntity target, double distance, boolean sees) {
        if (phaseTicks % 10 == 1) {
            dino.getNavigation().moveTo(target, STALK_SPEED);
        }
        boolean watched = sees && distance < 34 && lookedAt(target);
        boolean patienceOver = phaseTicks > 320 && sees;
        if (sees && distance < 19 || watched && phaseTicks > 50 || patienceOver) {
            enter(Phase.ROAR);
        }
    }

    private void chase(LivingEntity target, double distance, boolean sees) {
        Action action = dino.action();
        if (action == Action.STUNNED) {
            dino.getNavigation().stop();
            return;
        }
        if (action == Action.BITE) {
            dino.getNavigation().stop();
            if (dino.actionTicks() < ApexPredatorEntity.BITE_HIT_TICK) {
                turnTowards(target, 6);
            }
            if (dino.actionTicks() == ApexPredatorEntity.BITE_HIT_TICK) {
                dino.playSound(ModSounds.TYRANNOSAURUS_BITE.get(), 2.0F, dino.getVoicePitch());
                if (dino.canBite(target)) {
                    dino.doHurtTarget((ServerLevel) dino.level(), target);
                }
            }
            return;
        }
        if (dino.canBite(target) && phaseTicks > 5) {
            dino.startAction(Action.BITE);
            return;
        }
        if (distance < dino.mouth() + 1) {
            dino.getNavigation().stop();
            turnTowards(target, 7);
        } else if (phaseTicks % 6 == 0) {
            dino.getNavigation().moveTo(target, CHASE_SPEED);
        }
        if (distance > 13 && chargeCooldown <= 0 && sees && clearRun(target)) {
            enter(Phase.CHARGE);
        }
    }

    private void charge(LivingEntity target) {
        ChargeRun.Result result = run.tick(target);
        if (result != ChargeRun.Result.RUNNING) {
            if (result == ChargeRun.Result.HIT) {
                dino.playSound(ModSounds.TYRANNOSAURUS_BITE.get(), 2.5F, dino.getVoicePitch());
            }
            chargeCooldown = 110 + dino.getRandom().nextInt(80);
            dino.getMoveControl().setWait();
            enter(Phase.CHASE);
        }
    }

    private boolean clearRun(LivingEntity target) {
        return Math.abs(target.getY() - dino.getY()) < 5 && !target.isInWater();
    }

    private boolean lookedAt(LivingEntity target) {
        Vec3 to = dino.getEyePosition().subtract(target.getEyePosition()).normalize();
        return target.getViewVector(1).dot(to) > 0.88;
    }

    private void turnTowards(LivingEntity target, float speed) {
        Vec3 to = target.position().subtract(dino.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, speed));
        dino.yBodyRot = dino.getYRot();
    }
}
