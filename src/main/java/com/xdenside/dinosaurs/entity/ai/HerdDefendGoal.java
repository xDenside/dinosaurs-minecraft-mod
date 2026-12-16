package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdStyle;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Adults turn to face whatever comes too close, stamp and lower their horns. Back off and they calm down; keep coming,
 * or hurt one of them, and they charge. Sneaking lets a player get closer.
 */
final class HerdDefendGoal extends Goal {
    private static final double CHARGE_SPEED = 1.85;
    private static final double PLAYER_RANGE = 10;
    private static final double SNEAK_RANGE = 5;
    private static final double PREDATOR_RANGE = 28;
    private static final int PATIENCE = 60;

    private final HerdGrazerEntity dino;
    private LivingEntity threat;
    private ChargeRun run;
    private int pressure;
    private int rest;
    private int nextWarning;
    private boolean goreLanded;

    HerdDefendGoal(HerdGrazerEntity dino) {
        this.dino = dino;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dino.young()) {
            return false;
        }
        threat = dino.getTarget() != null ? dino.getTarget() : dino.tickCount % 5 == dino.getId() % 5 ? findThreat() : null;
        return threat != null;
    }

    private LivingEntity findThreat() {
        AABB area = dino.getBoundingBox().inflate(PREDATOR_RANGE, 8, PREDATOR_RANGE);
        for (PackHunterEntity raptor : dino.level().getEntitiesOfClass(PackHunterEntity.class, dino.getBoundingBox().inflate(11, 5, 11), e -> e.isAlive() && !harmless(e) && !dino.spares(e))) {
            if (dino.hasLineOfSight(raptor)) {
                return raptor;
            }
        }
        for (ApexPredatorEntity hunter : dino.level().getEntitiesOfClass(ApexPredatorEntity.class, area, e -> e.isAlive() && !harmless(e) && !dino.spares(e))) {
            if (!hunter.retreating() && dino.hasLineOfSight(hunter)) {
                return hunter;
            }
        }
        Player player = dino.level().getNearestPlayer(dino, PLAYER_RANGE);
        return player != null && scares(player, PLAYER_RANGE) ? player : null;
    }

    /** A tame raptor that only walks along with its friend. */
    static boolean harmless(LivingEntity hunter) {
        return hunter instanceof CompanionEntity tame && tame.isTame() && tame.getTarget() == null;
    }

    /** Comes quietly, with something good to eat. */
    private boolean calming(Player player) {
        return player.isCrouching() && (dino.bond().likes(player.getMainHandItem()) || dino.bond().likes(player.getOffhandItem()));
    }

    private boolean scares(Player player, double range) {
        if (!dino.mindsPlayers() || calming(player)) {
            return false;
        }
        return !player.isCreative() && !player.isSpectator()
                && dino.distanceTo(player) < (player.isCrouching() ? SNEAK_RANGE : range) && dino.hasLineOfSight(player);
    }

    @Override
    public boolean canContinueToUse() {
        if (dino.spares(threat) || dino.getTarget() != threat && harmless(threat)) {     // it has made friends in the meantime
            return false;
        }
        if (run != null || dino.action() == Action.GORE || dino.action() == Action.SWING) {
            return threat.isAlive();
        }
        if (!threat.isAlive() || threat instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (dino.getTarget() == threat) {
            return dino.distanceTo(threat) < 30;
        }
        if (threat instanceof Player player && (!dino.mindsPlayers() || calming(player))) {
            return false;
        }
        return threat instanceof ApexPredatorEntity hunter ? !hunter.retreating() && dino.distanceTo(hunter) < PREDATOR_RANGE + 6
                : dino.distanceTo(threat) < PLAYER_RANGE + 4;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        dino.setMood(Mood.HUNT);
        dino.getNavigation().stop();
        dino.startAction(Action.NONE);
        pressure = 0;
        rest = 12 + dino.getRandom().nextInt(16);      // the herd reacts as a ripple, not in step
        nextWarning = 4 + dino.getRandom().nextInt(26);
    }

    @Override
    public void stop() {
        dino.setMood(Mood.CALM);
        if (dino.action() == Action.WARN) {
            dino.startAction(Action.NONE);
        }
        if (dino.getTarget() == threat) {
            dino.setTarget(null);
        }
        run = null;
        threat = null;
    }

    @Override
    public void tick() {
        Action action = dino.action();
        if (action == Action.STUNNED || action == Action.SWING) {
            return;
        }
        if (action == Action.GORE) {
            if (dino.actionTicks() < HerdGrazerEntity.GORE_HIT_TICK) {
                turnTowards(8);
            } else if (!goreLanded) {
                goreLanded = true;
                if (inReach()) {
                    gore();
                }
            }
            return;
        }
        if (run != null) {
            ChargeRun.Result result = run.tick(threat);
            if (result == ChargeRun.Result.HIT) {
                dino.playSound(ModSounds.TRICERATOPS_GORE.get(), 2.2F, dino.getVoicePitch());
                dino.startAction(Action.GORE);
                goreLanded = true;
            }
            if (result != ChargeRun.Result.RUNNING) {
                run = null;
                rest = 50 + dino.getRandom().nextInt(50);
                pressure = 0;
                dino.setMood(Mood.HUNT);
                dino.getMoveControl().setWait();
            }
            return;
        }

        rest--;
        double distance = dino.distanceTo(threat);
        dino.getLookControl().setLookAt(threat, 8, 30);
        boolean swings = dino.style().temper() == HerdStyle.Temper.SWINGS;
        if (swings && dino.getTarget() == threat && distance - threat.getBbWidth() / 2 > 5 && dino.action() == Action.NONE) {
            if (dino.tickCount % 10 == 0) {      // it comes to you, slowly
                dino.getNavigation().moveTo(threat, 1.6);
            }
            return;
        }
        if (swings) {
            dino.getNavigation().stop();
        }
        // The club is at the other end: once something is close, it turns its back.
        boolean back = swings && distance < 10 && dino.action() != Action.WARN;
        dino.setYRot(Mth.approachDegrees(dino.getYRot(), yawTo() + (back ? 180 : 0), back ? 7 : 5));
        dino.yBodyRot = dino.getYRot();
        boolean angry = dino.getTarget() == threat;
        boolean tooClose = threat instanceof ApexPredatorEntity ? distance < 13 : distance < 7;
        pressure = Math.max(0, pressure + (tooClose ? 1 : -1));
        if (swings) {
            if (rest <= 0 && distance - threat.getBbWidth() / 2 < 6 && Math.abs(Mth.wrapDegrees(yawTo() + 180 - dino.yBodyRot)) < 60
                    && (angry || distance < 4.5 || !(threat instanceof Player))) {
                dino.startAction(Action.SWING);
                rest = 46;
            } else if (--nextWarning <= 0 && distance > 5) {
                dino.startAction(Action.WARN);
                nextWarning = 90 + dino.getRandom().nextInt(50);
            }
            return;
        }
        if (inReach() && rest <= 0) {
            goreLanded = false;
            dino.startAction(Action.GORE);
            rest = 35;
        } else if ((angry || pressure > PATIENCE) && rest <= 0 && distance > 4 && Math.abs(threat.getY() - dino.getY()) < 4 && facing(22)) {
            run = new ChargeRun(dino, threat, CHARGE_SPEED, dino.goreReach() - 0.7);
            dino.startAction(Action.NONE);
            dino.setMood(Mood.CHARGE);
        } else if (--nextWarning <= 0) {
            dino.startAction(Action.WARN);
            nextWarning = 80 + dino.getRandom().nextInt(50);
        }
    }

    private void gore() {
        dino.playSound(ModSounds.TRICERATOPS_GORE.get(), 2.0F, dino.getVoicePitch());
        dino.doHurtTarget((ServerLevel) dino.level(), threat);
        if (threat.getBbWidth() < 2) {
            threat.push(0, 0.55, 0);
            threat.syncVelocity = true;
        }
    }

    private boolean inReach() {
        return dino.distanceTo(threat) - threat.getBbWidth() / 2 < dino.goreReach() && facing(45);
    }

    private float yawTo() {
        Vec3 to = threat.position().subtract(dino.position());
        return (float) Math.toDegrees(Math.atan2(-to.x, to.z));
    }

    private boolean facing(float degrees) {
        return Math.abs(Mth.wrapDegrees(yawTo() - dino.yBodyRot)) < degrees;
    }

    private void turnTowards(float speed) {
        dino.setYRot(Mth.approachDegrees(dino.getYRot(), yawTo(), speed));
        dino.yBodyRot = dino.getYRot();
    }
}
