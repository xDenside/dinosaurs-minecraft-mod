package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Big plant eaters that live in herds; {@link HerdStyle} says how each kind differs. The oldest adult leads: it picks where to graze and when to
 * drink, the rest stay close, and the adults face danger together while the young keep behind them.
 */
public class HerdGrazerEntity extends CompanionEntity {
    /** Ticks into a gore when the horns come up. */
    public static final int GORE_HIT_TICK = 8;
    public static final int SWING_HIT_TICK = 14;
    public static final int STOMP_HIT_TICK = 34;
    private static final double HERD_RANGE = 40;

    private List<HerdGrazerEntity> herd = List.of();
    private HerdGrazerEntity leader = this;
    private int herdCheck;
    private int thirstyAt;
    private @Nullable LivingEntity alarm;
    private int alarmUntil;

    public HerdGrazerEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(1.5);
        if (style().giant()) {
            getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(16);
        } else if (style().temper() == HerdStyle.Temper.SWINGS) {
            getAttribute(Attributes.ARMOR).setBaseValue(14);
        }
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(adultStep());
        thirstyAt = 900 + random.nextInt(2400);
        xpReward = 12;
    }

    @Override
    void setTame(boolean tame) {
        super.setTame(tame);
        herdCheck = 0;
    }

    @Override
    public double mouth() {
        return style().mouth();
    }

    @Override
    protected float adultStep() {
        return switch (style().temper()) {
            case IGNORES, WHIPS -> 3.1F;
            case SWINGS -> 1.6F;
            default -> 2.1F;
        };
    }

    @Override
    public void betrayedBy(Player thief) {
        super.betrayedBy(thief);
        if (style().temper() == HerdStyle.Temper.FLEES) {
            setTarget(null);
            raiseAlarm(thief);
        }
    }

    public HerdStyle style() {
        return HerdStyle.of(species());
    }

    /** The whole herd hears about it and runs. */
    public void raiseAlarm(LivingEntity from) {
        boolean calm = alarm() == null;
        for (HerdGrazerEntity other : herd()) {
            other.alarm = from;
            other.alarmUntil = other.tickCount + 110 + other.random.nextInt(50);
        }
        if (calm && action() != Action.WARN) {
            startAction(Action.WARN);
        }
    }

    private net.minecraft.world.phys.@Nullable Vec3 spookedBy;
    private int spookedUntil;

    /** Thunder struck close by: the whole herd, wild ones only, runs from that spot together for a while. */
    public void spook(net.minecraft.world.phys.Vec3 from) {
        for (HerdGrazerEntity other : herd()) {
            if (!other.isTame() && !other.isVehicle()) {
                other.spookedBy = from;
                other.spookedUntil = other.tickCount + 160 + other.random.nextInt(60);
            }
        }
    }

    /** Where the lightning was, while the herd still runs from it; null when calm. */
    public net.minecraft.world.phys.@Nullable Vec3 spooked() {
        return spookedBy != null && tickCount < spookedUntil ? spookedBy : null;
    }

    /** What the herd is running from, or null. */
    public @Nullable LivingEntity alarm() {
        return alarm != null && alarm.isAlive() && tickCount < alarmUntil ? alarm : null;
    }

    /** Where a herd that never settles is walking to, or null for one that stays in its valley. */
    public net.minecraft.world.phys.@Nullable Vec3 journey() {
        return null;
    }

    /** Told whether the way on is open; a wandering herd turns aside when it is not. */
    public void journeyGoes(boolean open) {}

    /** Blocks from its middle that its horns (or its head) reach in a fight. */
    public double goreReach() {
        return 3.9;
    }

    /** How close a player may come before the herd runs; 0 = not at all. */
    public double frightRange(Player player) {
        return player.isSprinting() ? 14 : player.isCrouching() ? 2.5 : 6;
    }

    /** Makes this one a calf. */
    public void makeYoung() {
        getAttribute(Attributes.SCALE).setBaseValue(0.4 + random.nextFloat() * 0.15);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(species().maxHealth() * 0.3);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
        setHealth(getMaxHealth());
    }

    /** Herd members close by, including this one. */
    public List<HerdGrazerEntity> herd() {
        refreshHerd();
        return herd;
    }

    public HerdGrazerEntity leader() {
        refreshHerd();
        return leader;
    }

    private void refreshHerd() {
        if (tickCount < herdCheck && leader.isAlive()) {
            return;
        }
        herdCheck = tickCount + 40;
        if (isTame()) {      // its family is the players now
            herd = List.of(this);
            leader = this;
            return;
        }
        herd = level().getEntitiesOfClass(HerdGrazerEntity.class, getBoundingBox().inflate(HERD_RANGE, 12, HERD_RANGE),
                other -> other.getType() == getType() && other.isAlive() && !other.isTame());
        leader = this;
        for (HerdGrazerEntity other : herd) {
            boolean better = leader.young() != other.young() ? leader.young() : other.getId() < leader.getId();
            if (better) {
                leader = other;
            }
        }
    }

    public boolean thirsty() {
        return tickCount > thirstyAt;
    }

    public void callToWater() {
        thirstyAt = Math.min(thirstyAt, tickCount);
    }

    public void drank() {
        thirstyAt = tickCount + 3600 + random.nextInt(2400);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target instanceof HerdGrazerEntity ? null : target);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
        if (!(group instanceof Herd herdSoFar)) {
            return new Herd();      // the first one is always an adult
        }
        if (++herdSoFar.members == 2 || herdSoFar.members > 2 && random.nextInt(4) == 0) {
            makeYoung();
        }
        return herdSoFar;
    }

    private static final class Herd implements SpawnGroupData {
        private int members;
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        boolean client = level().isClientSide();
        switch (action) {
            case GRAZE -> {
                if (!client && tick == 44) {
                    playSound(ModSounds.TRICERATOPS_EAT.get(), 0.5F, getVoicePitch());
                }
            }
            case DRINK -> {
                if (!client && (tick == 20 || tick == 64)) {
                    playSound(ModSounds.TRICERATOPS_DRINK.get(), 0.5F, getVoicePitch());
                }
            }
            case STOMP -> {
                if (tick == STOMP_HIT_TICK) {
                    if (client) {
                        shaker.accept(new Shake(position(), 1, 48));
                    } else {
                        playSound(ModSounds.GIANT_CRASH.get(), 3, 0.7F);
                        stomp((ServerLevel) level());
                    }
                }
            }
            case SWING -> {
                if (!client && tick == SWING_HIT_TICK) {
                    swing((ServerLevel) level());
                }
            }
            case WARN -> {
                if (!client && tick == 4 && style().warn() != null) {
                    playSound(style().warn().get(), isTame() ? 1.3F : 2.5F, getVoicePitch());
                }
                if (style().temper() == HerdStyle.Temper.FLEES) {
                    return;
                }
                if (tick == 18 || tick == 32) {
                    if (client) {
                        shaker.accept(new Shake(position(), 0.35F * getScale(), 18));
                    } else {
                        playSound(ModSounds.GIANT_STEP.get(), 2.0F, 1.0F);
                    }
                }
            }
            default -> {}
        }
    }

    /** Comes down with both front feet: everything close is hurt and thrown back. */
    private void stomp(ServerLevel level) {
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6, 1, 6), this::swats)) {
            doHurtTarget(level, near);
            fling(near, 0.9, 0.5);
        }
    }

    /** The club (or the whip) sweeps the half circle behind it. */
    private void swing(ServerLevel level) {
        boolean hit = false;
        double reach = style().tailReach() * getScale();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 0.5 + (reach > 6 ? 1.5 : 0), reach), this::swats)) {
            if (near.distanceTo(this) > reach + near.getBbWidth()) {
                continue;
            }
            net.minecraft.world.phys.Vec3 to = near.position().subtract(position());
            float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
            if (angle > (isVehicle() ? 35 : 75)) {
                doHurtTarget(level, near);
                fling(near, 1.2, 0.5);
                hit = true;
            }
        }
        if (style().temper() == HerdStyle.Temper.WHIPS) {      // a long hiss through the air and a crack at the end
            playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.45F);
            playSound(hit ? net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_KNOCKBACK : net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT, 1.4F, 0.6F);
            return;
        }
        playSound(hit ? ModSounds.TRICERATOPS_GORE.get() : net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, hit ? 1.6F : 0.8F, 0.6F);
    }

    /** Whether its big sweeping moves hurt this one. */
    protected boolean swats(LivingEntity other) {
        return other.isAlive() && !spares(other) && (other.getType() != getType() || isTame());
    }

    /** Small things under the feet of a walking giant get stepped on. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && style().giant() && !young() && !isTame() && tickCount % 10 == 0
                && getDeltaMovement().horizontalDistanceSqr() > 0.002) {
            for (LivingEntity under : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().setMaxY(getY() + 1.2).deflate(0.6, 0, 0.6),
                    e -> e.getBbHeight() < 2.3 && e.getType() != getType() && e.isAlive())) {
                under.hurtServer(level, damageSources().mobAttack(this), 4);
            }
        }
    }

    @Override
    protected boolean smashes() {
        return super.smashes() || style().giant();
    }

    /** A tame one only pushes through leaves; it must not walk through its family's house. */
    @Override
    protected boolean breaks(net.minecraft.world.level.block.state.BlockState state) {
        return isTame() && mood() != Mood.CHARGE ? state.is(net.minecraft.tags.BlockTags.LEAVES) : super.breaks(state);
    }

    @Override
    protected float turnLimit() {
        return style().giant() ? 1.6F : super.turnLimit();
    }

    /** Share of a stride during which a foot is on the ground. */
    public static float footDown(float run) {
        return Mth.lerp(run, 0.68F, 0.5F);
    }

    @Override
    protected float strideBlocks(float run) {
        return Mth.lerp(run, style().reachWalk(), style().reachRun()) * 2 / 16 / (style().biped() ? PackHunterEntity.footDown(run) : footDown(run));
    }

    @Override
    protected int feet() {
        return style().biped() ? 2 : 4;
    }

    @Override
    protected float footWeight(float run) {
        return Mth.lerp(run, style().stepWalk(), style().stepRun());
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return action() == Action.NONE && mood() == Mood.CALM ? style().ambient().get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return style().hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return style().death().get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return style().interval();
    }

    @Override
    protected float getSoundVolume() {
        return style().volume();
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.6F : 0.95F) + random.nextFloat() * 0.1F;
    }
}
