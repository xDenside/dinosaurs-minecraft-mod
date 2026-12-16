package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Protoceratops: a pig-sized plant eater with a beak and a broad frill, in small herds in the badlands. The grown-ups
 * leave people alone, unless their young are close: then they shake the frill, squeal and come at you beak first.
 */
public class ProtoceratopsEntity extends HerdGrazerEntity {
    private static final double GUARDS = 10;

    public ProtoceratopsEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.3);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(0.6);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(5);
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(4);
        xpReward = 4;
    }

    /** Only the parents of young close by mind people. */
    @Override
    public boolean mindsPlayers() {
        return super.mindsPlayers() && !young() && !level().getEntitiesOfClass(ProtoceratopsEntity.class, getBoundingBox().inflate(GUARDS, 4, GUARDS),
                other -> other.young() && other.isAlive() && !other.isTame()).isEmpty();
    }

    @Override
    public double goreReach() {
        return 1.9;
    }

    @Override
    protected float adultStep() {
        return 1.0F;
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.WARN) {        // the frill and a squeal; too small to shake the ground
            if (!level().isClientSide() && tick == 4) {
                playSound(ModSounds.PROTOCERATOPS_WARN.get(), isTame() ? 0.5F : 0.8F, getVoicePitch());
            }
            return;
        }
        super.onActionTick(action, tick);
    }

    /** Herd sounds made for giants, made to fit. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (sound == ModSounds.TRICERATOPS_GORE.get()) {
            super.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.6F, 1.3F);
        } else if (sound == ModSounds.GIANT_CRASH.get() || sound == ModSounds.GIANT_STEP.get()) {
            super.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.4F, 1.0F);
        } else if (sound == ModSounds.TRICERATOPS_EAT.get() || sound == ModSounds.TRICERATOPS_DRINK.get()) {
            super.playSound(sound, volume * 0.4F, pitch * 1.4F);
        } else {
            super.playSound(sound, volume, pitch);
        }
    }

    @Override
    protected void footfall(float weight) {
        BlockPos below = getOnPos();
        BlockState ground = level().getBlockState(below);
        if (!ground.isAir()) {
            var sound = ground.getSoundType(level(), below, this);
            stepper.step(this, sound.getStepSound(), sound.getVolume() * 0.1F, sound.getPitch() * 1.2F);
        }
    }

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return true;
    }

    @Override
    protected float turnLimit() {
        return 14;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.5F : 1F) + random.nextFloat() * 0.12F;
    }
}
