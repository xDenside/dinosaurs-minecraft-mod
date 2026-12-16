package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Pachycephalosaurus: a two-legged plant eater with a dome of solid bone on its head. The males butt heads to show off;
 * anyone who walks up too close gets the dome, which does little harm but throws you a long way, off your mount as well.
 * One person can ride it, and its rider's attack key is a head-down charge.
 */
public class PachycephalosaurusEntity extends MountEntity {
    private @Nullable PachycephalosaurusEntity rival;
    private int nextShow;

    public PachycephalosaurusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(2.5);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(6);
        nextShow = 600 + random.nextInt(1800);
        xpReward = 8;
    }

    /** Half of them; only these show off. */
    public boolean male() {
        return (getUUID().getLeastSignificantBits() & 1) == 0;
    }

    public @Nullable PachycephalosaurusEntity rival() {
        return rival != null && rival.isAlive() && rival.rival == this ? rival : null;
    }

    /** Whether it is in the mood to show off, and calm enough. */
    public boolean showy() {
        return male() && !young() && !isTame() && !isVehicle() && tickCount >= nextShow && mood() == Mood.CALM && action() == Action.NONE && alarm() == null;
    }

    public void challenge(PachycephalosaurusEntity other) {
        rival = other;
        other.rival = this;
    }

    public void showOver() {
        if (rival != null && rival.rival == this) {
            rival.rival = null;
            rival.nextShow = rival.tickCount + 1800 + rival.random.nextInt(2400);
        }
        rival = null;
        nextShow = tickCount + 1800 + random.nextInt(2400);
    }

    /** Domes meet: a crack heard across the canyon, both bounce back, nobody is hurt. */
    public void clash(PachycephalosaurusEntity other) {
        playSound(SoundEvents.GOAT_RAM_IMPACT, 1.2F, 0.7F + random.nextFloat() * 0.1F);
        for (PachycephalosaurusEntity one : new PachycephalosaurusEntity[] {this, other}) {
            one.startAction(Action.GORE);
            Vec3 back = one.position().subtract(one == this ? other.position() : position()).multiply(1, 0, 1).normalize();
            one.push(back.x * 0.5, 0.15, back.z * 0.5);
        }
    }

    @Override
    public double goreReach() {
        return 2.4;
    }

    /** The rider's attack key: a short charge with the head down. */
    @Override
    public void rideAttack() {
        if (!charging()) {
            handleStartJump(45);
        }
    }

    /** The dome hits hard and throws far, rider and all. */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit && target instanceof LivingEntity living) {
            playSound(SoundEvents.GOAT_RAM_IMPACT, 1.0F, 0.9F + random.nextFloat() * 0.15F);
            living.stopRiding();
            Entity thrown = living.isVehicle() && living.getBbWidth() > 1.5F ? living.getFirstPassenger() : living;
            if (thrown != living && thrown != null) {
                thrown.stopRiding();
            }
            Vec3 away = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            Entity flung = thrown != null ? thrown : living;
            flung.push(away.x * 1.3, 0.5, away.z * 1.3);
            flung.syncVelocity = true;
        }
        return hit;
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.WARN) {        // a snort and the head down; it stamps once
            if (!level().isClientSide() && tick == 4) {
                playSound(ModSounds.PACHYCEPHALOSAURUS_WARN.get(), isTame() ? 0.6F : 0.9F, getVoicePitch());
            }
            return;
        }
        super.onActionTick(action, tick);
    }

    /** Herd sounds made for giants, made to fit. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (sound == ModSounds.TRICERATOPS_GORE.get()) {
            super.playSound(SoundEvents.GOAT_RAM_IMPACT, 0.9F, 0.85F);
        } else if (sound == ModSounds.GIANT_CRASH.get()) {
            super.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.1F, 0.6F);
        } else if (sound == ModSounds.GIANT_STEP.get()) {
            super.playSound(sound, Math.min(volume, 0.3F), pitch * 1.3F);
        } else if (sound == ModSounds.TRICERATOPS_EAT.get() || sound == ModSounds.TRICERATOPS_DRINK.get()) {
            super.playSound(sound, volume * 0.5F, pitch * 1.2F);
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
            stepper.step(this, sound.getStepSound(), sound.getVolume() * 0.18F, sound.getPitch() * 0.9F);
        }
    }

    @Override
    protected boolean smashes() {
        return mood() == Mood.CHARGE;
    }

    @Override
    protected float adultStep() {
        return 1.1F;
    }

    @Override
    protected float turnLimit() {
        return mood() == Mood.CHARGE ? 4 : 12;
    }
}
