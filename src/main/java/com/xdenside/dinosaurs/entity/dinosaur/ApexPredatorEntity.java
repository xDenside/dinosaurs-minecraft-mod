package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The huge hunters: T. rex now; Allosaurus and Spinosaurus later. */
public class ApexPredatorEntity extends HeavyDinosaurEntity {
    /** Ticks into a bite when the jaws close. */
    public static final int BITE_HIT_TICK = 9;
    /** Ticks into a roar when the sound starts. */
    private static final int ROAR_SOUND_TICK = 12;

    /** Beaten by its prey: backs off until this tick. */
    private int retreatUntil;

    public ApexPredatorEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(2);
        xpReward = 30;
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.ROAR && tick == ROAR_SOUND_TICK) {
            if (level().isClientSide()) {
                shaker.accept(new Shake(position(), 1.0F, 40));
            } else {
                playSound(ModSounds.TYRANNOSAURUS_ROAR.get(), 6.0F, getVoicePitch());
            }
        }
        if (action == Action.SNIFF && tick == 12 && !level().isClientSide()) {
            playSound(ModSounds.TYRANNOSAURUS_SNIFF.get(), 1.5F, getVoicePitch());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount % 100 == 0 && mood() == Mood.CALM) {
            heal(2);
        }
    }

    public boolean retreating() {
        return tickCount < retreatUntil;
    }

    public void retreat() {
        retreatUntil = tickCount + 400;
        setTarget(null);
    }

    @Override
    protected float strideBlocks(float run) {
        return strideLength(run);
    }

    @Override
    protected int feet() {
        return 2;
    }

    @Override
    protected float footWeight(float run) {
        return Mth.lerp(run, 0.28F, 0.62F);
    }

    /** Share of a stride during which a foot is on the ground. */
    public static float footDown(float run) {
        return Mth.lerp(run, 0.62F, 0.42F);
    }

    /** Blocks covered by one full stride; a planted foot sweeps 2.5 blocks under the body. */
    public static float strideLength(float run) {
        return 2.5F / footDown(run);
    }

    /** Where the teeth are. */
    public Vec3 mouth() {
        return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(5)).add(0, 3.2, 0);
    }

    public boolean canBite(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        double distance = to.horizontalDistance() - target.getBbWidth() / 2;
        float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
        return distance < 6.2 && angle < (distance < 3 ? 80 : 32) && Math.abs(to.y) < 5;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return mood() == Mood.CALM && action() == Action.NONE ? ModSounds.TYRANNOSAURUS_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TYRANNOSAURUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TYRANNOSAURUS_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public float getVoicePitch() {
        return 0.95F + random.nextFloat() * 0.1F;
    }
}
