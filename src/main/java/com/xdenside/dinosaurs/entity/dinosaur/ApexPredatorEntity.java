package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The huge hunters; {@link HunterStyle} says how the kinds differ. A wild one never trusts anybody, but it cannot pass
 * by fresh meat. One that hatched beside a player grows into the strongest animal there is and carries two: attack
 * bites, the jump key makes it roar and everything wild runs, or leap.
 */
public class ApexPredatorEntity extends CompanionEntity implements PlayerRideableJumping {
    /** Ticks into a bite when the jaws close. */
    public static final int BITE_HIT_TICK = 9;
    /** Ticks into a roar when the sound starts. */
    private static final int ROAR_SOUND_TICK = 12;
    private static final int ROAR_REST = 260;
    private static final int LEAP_REST = 30;

    protected final HunterStyle style = HunterStyle.of(species());
    /** Beaten by its prey: backs off until this tick. */
    private int retreatUntil;
    /** Just ate: does not look for trouble until this tick. */
    private int fullUntil;
    private int roarRest;
    private float pace;

    public ApexPredatorEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(2);
        xpReward = species() == Species.TYRANNOSAURUS ? 30 : 20;
    }

    @Override
    public boolean canBeWon() {
        return false;
    }

    @Override
    public double mouth() {
        return style.mouth();
    }

    @Override
    protected float adultStep() {
        return style.step();
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.ROAR && tick == ROAR_SOUND_TICK) {
            if (level().isClientSide()) {
                shaker.accept(new Shake(position(), (isVehicle() ? 0.5F : getScale()) * (float) style.hips() / 3.94F, 40));
            } else {
                playSound(style.roar().get(), isTame() ? 2.5F : 6.0F, getVoicePitch());
                if (isVehicle()) {
                    scare((ServerLevel) level());
                }
            }
        }
        if (action == Action.SNIFF && tick == 12 && !level().isClientSide()) {
            playSound(ModSounds.TYRANNOSAURUS_SNIFF.get(), 1.5F, getVoicePitch());
        }
        if (action == Action.BITE && tick == BITE_HIT_TICK && isVehicle() && level() instanceof ServerLevel level) {
            Vec3 front = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(style.mouth() * 0.88)).add(0, 1.6, 0);
            boolean hit = false;
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, new AABB(front, front).inflate(2.3, 2.2, 2.3), e -> e.isAlive() && !spares(e))) {
                doHurtTarget(level, other);
                fling(other, 0.5, 0.4);
                hit = true;
            }
            playSound(ModSounds.TYRANNOSAURUS_BITE.get(), hit ? 1.6F : 0.9F, getVoicePitch());
        }
    }

    /** Whatever is wild and hears it from up close drops what it was doing and runs. */
    public int scare(ServerLevel level) {
        int scared = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(style.scares(), 10, style.scares()), e -> e.isAlive() && !spares(e) && !(e instanceof ApexPredatorEntity))) {
            mob.setTarget(null);
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false));
            if (mob instanceof HerdGrazerEntity grazer) {
                grazer.raiseAlarm(this);
            }
            if (mob instanceof PathfinderMob runner) {
                Vec3 away = DefaultRandomPos.getPosAway(runner, 24, 8, position());
                if (away != null) {
                    runner.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
                }
            }
            scared++;
        }
        return scared;
    }

    @Override
    public void tick() {
        super.tick();
        if (roarRest > 0) {
            roarRest--;
        }
        if (!level().isClientSide()) {
            if (!isTame() && tickCount % 100 == 0 && mood() == Mood.CALM) {
                heal(2);
            }
            if (style.pair() && !isTame() && getTarget() == null && !full() && !retreating() && tickCount % 20 == 0) {       // the two of them hunt together
                level().getEntitiesOfClass(ApexPredatorEntity.class, getBoundingBox().inflate(28, 10, 28), mate -> mate != this && mate.getType() == getType() && !mate.isTame() && mate.getTarget() != null)
                        .stream().findFirst().ifPresent(mate -> setTarget(mate.getTarget()));
            }
            if (isVehicle() && mood() != Mood.CALM) {
                setMood(Mood.CALM);
            }
        }
    }

    /** It has just eaten and leaves everyone alone who leaves it alone. */
    public boolean full() {
        return tickCount < fullUntil;
    }

    public void ate() {
        fullUntil = tickCount + 240;
        setTarget(null);
        heal(10);
    }

    @Override
    public void betrayedBy(Player thief) {
        fullUntil = 0;
        super.betrayedBy(thief);
    }

    /** A tame one only pushes through leaves; it must not walk through its family's house. */
    @Override
    protected boolean breaks(BlockState state) {
        return isTame() ? state.is(BlockTags.LEAVES) : super.breaks(state);
    }

    @Override
    protected boolean smashes() {
        return super.smashes() || isVehicle();
    }

    // --- in the saddle ----------------------------------------------------------------------------------------------

    @Override
    public int seats() {
        return style.seats().length;
    }

    @Override
    public boolean canSprint() {
        return isSaddled();
    }

    private boolean rooted() {
        return action() == Action.ROAR && actionTicks() < 48;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double seat = style.seats()[Mth.clamp(getPassengers().indexOf(passenger), 0, style.seats().length - 1)];
        // The same moves as in TyrannosaurusModel: the back turns round the hips.
        double lean = 0;
        int t = actionTicks();
        if (action() == Action.BITE) {
            lean = 11 * curve(t, 5, 9, 12, 20) - 4 * curve(t, 0, 5, 5, 9);
        } else if (action() == Action.ROAR) {
            lean = 4 * curve(t, 0, 9, 9, 15) - 7 * curve(t, 8, 16, 46, 62);
        }
        double angle = lean * Mth.DEG_TO_RAD;
        double hips = style.hips() + (-Math.cos(gait * Mth.TWO_PI * 2 - 0.6) * Mth.lerp(run, 1.3, 2.2) - 0.6) * stride / 16 * style.hips() / 3.94;
        double up = style.high();
        double ahead = seat + style.behind();
        return new Vec3(0, hips + up * Math.cos(angle) - ahead * Math.sin(angle), ahead * Math.cos(angle) + up * Math.sin(angle) - style.behind())
                .scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** 0, up to 1 between the first two times, back to 0 between the last two. */
    private static double curve(double t, double from, double full, double until, double over) {
        double f = t <= from || t >= over ? 0 : t < full ? (t - from) / (full - from) : t <= until ? 1 : (over - t) / (over - until);
        return f * f * (3 - 2 * f);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        float limit = rooted() ? 1 : Mth.lerp(run, 5.5F, 3.2F);
        yRotO = getYRot();
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - getYRot()) * 0.2F, -limit, limit));
        yBodyRot = getYRot();
        yHeadRot = yBodyRot + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - yBodyRot), -45, 45);
        setXRot(rider.getXRot() * 0.4F);
        if (isInWater() && getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.58) {
            setDeltaMovement(getDeltaMovement().add(0, 0.05, 0));
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 self) {
        return rooted() ? Vec3.ZERO : new Vec3(rider.xxa * 0.2, 0, rider.zza < 0 ? rider.zza * 0.35 : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        float wanted = rider.zza <= 0 ? style.walk() * 0.7F : rider.isSprinting() ? style.gallop() : style.walk();
        pace = Mth.approach(pace, wanted, wanted > pace ? 0.0045F : 0.015F);
        return pace * (0.92F + 0.16F * trust() / Bond.FULL) * com.xdenside.dinosaurs.registry.ModEffects.pace(rider);
    }

    @Override
    public void rideAttack() {
        if (action() != Action.BITE && !rooted()) {
            startAction(Action.BITE);
        }
    }

    @Override
    public boolean canJump() {
        return isSaddled() && !isInWater();
    }

    @Override
    public int getJumpCooldown() {
        return roarRest;
    }

    @Override
    public void onPlayerJump(int amount) {
        if (roarRest > 0) {
            return;
        }
        if (!style.leaps()) {
            roarRest = ROAR_REST;
        } else if (onGround()) {       // far enough for the cracks in the ice
            roarRest = LEAP_REST;
            float power = Mth.clamp(amount, 0, 100) / 100F;
            Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(getControllingPassenger() instanceof Player rider && rider.zza > 0 ? 0.2 + 0.55 * power : 0);
            setDeltaMovement(getDeltaMovement().x + ahead.x, 0.45 + 0.4 * power, getDeltaMovement().z + ahead.z);
            needsSync = true;
        }
    }

    @Override
    public void handleStartJump(int amount) {
        if (roarRest > 0 || !isVehicle()) {
            return;
        }
        if (style.leaps()) {
            roarRest = LEAP_REST;
            playSound(net.minecraft.sounds.SoundEvents.HORSE_JUMP, 0.5F, 0.6F);
        } else {
            roarRest = ROAR_REST;
            startAction(Action.ROAR);
        }
    }

    @Override
    public void handleStopJump() {}

    // --- hunting ----------------------------------------------------------------------------------------------------

    public boolean retreating() {
        return tickCount < retreatUntil;
    }

    public void retreat() {
        retreatUntil = tickCount + 400;
        setTarget(null);
    }

    @Override
    protected float strideBlocks(float run) {
        return style.sweep() / footDown(run);
    }

    @Override
    protected int feet() {
        return 2;
    }

    @Override
    protected float footWeight(float run) {
        return Mth.lerp(run, 0.28F, 0.62F) * (float) style.hips() / 3.94F;
    }

    /** Share of a stride during which a foot is on the ground. */
    public static float footDown(float run) {
        return Mth.lerp(run, 0.62F, 0.42F);
    }

    public boolean canBite(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        double distance = to.horizontalDistance() - target.getBbWidth() / 2;
        float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
        return distance < style.reach() * getScale() && angle < (distance < 3 ? 80 : 32) && Math.abs(to.y) < 5;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return mood() == Mood.CALM && action() == Action.NONE ? style.ambient().get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return style.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return style.death().get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return isTame() ? 1100 : 320;
    }

    @Override
    protected float getSoundVolume() {
        return isTame() ? 0.8F : style.volume();
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.8F : 1) * style.pitch() + random.nextFloat() * 0.1F;
    }
}
