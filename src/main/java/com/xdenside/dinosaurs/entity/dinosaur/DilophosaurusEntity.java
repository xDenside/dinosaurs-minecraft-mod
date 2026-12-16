package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Dilophosaurus: a canyon skirmisher with two thin crests. Close to trouble it throws out the frill round its neck and
 * hisses, spits from a few blocks away so you can hardly see, darts in for one bite and is gone again. Raised from an egg only.
 */
public class DilophosaurusEntity extends PackHunterEntity {
    /** Ticks into a spit when the gob leaves its mouth. */
    public static final int SPIT_TICK = 10;

    private int nextSpit;

    public DilophosaurusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        xpReward = 9;
    }

    @Override
    public double mouth() {
        return 1.8;
    }

    /** Ready to spit again. */
    public boolean canSpit() {
        return tickCount >= nextSpit;
    }

    public void spat() {
        nextSpit = tickCount + 90 + random.nextInt(60);
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (level().isClientSide()) {
            return;
        }
        LivingEntity target = getTarget();
        if (action == Action.WARN && tick == 3) {
            playSound(ModSounds.DILOPHOSAURUS_WARN.get(), isTame() ? 0.7F : 1.1F, getVoicePitch());
        }
        if (action == Action.SPIT && tick == SPIT_TICK && target != null) {
            spit(target);
        }
        if (action == Action.BITE && tick == 7) {
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 1.1F);
            if (target != null && distanceTo(target) - target.getBbWidth() / 2 < 2.4) {
                doHurtTarget((ServerLevel) level(), target);
            }
        }
    }

    /** A gob from its open mouth, aimed a little above the eyes of whatever it spits at. */
    public void spit(LivingEntity target) {
        DiloSpit gob = new DiloSpit(level(), this);
        Vec3 mouth = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.4 * getScale())).add(0, getBbHeight() * 0.85, 0);
        gob.setPos(mouth);
        Vec3 to = target.getEyePosition().subtract(mouth);
        gob.shoot(to.x, to.y + to.horizontalDistance() * 0.12, to.z, 1.1F, 2.5F);
        level().addFreshEntity(gob);
        playSound(SoundEvents.LLAMA_SPIT, 0.7F, 1.2F + random.nextFloat() * 0.2F);
        spat();
    }

    @Override
    protected float strideBlocks(float run) {
        return 23F / 16 / footDown(run);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return action() == Action.NONE && mood() != Mood.STALK ? ModSounds.DILOPHOSAURUS_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DILOPHOSAURUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DILOPHOSAURUS_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return isTame() ? 900 : 600;
    }
}
