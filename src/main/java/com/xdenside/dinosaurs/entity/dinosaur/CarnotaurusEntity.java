package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Carnotaurus: the horned bull of the volcanic badlands. It picks something out, turns to face it, scrapes the ground
 * and charges in a dead straight line, faster than anything can run. Step aside at the last moment and it thunders past,
 * skids, and needs a moment to come round. It hits very hard. It cannot be won, and nobody has found its nest.
 */
public class CarnotaurusEntity extends PackHunterEntity {
    /** Where it is in a charge. */
    public enum Charge { NONE, LINE_UP, CHARGE, SKID }

    private Charge charge = Charge.NONE;
    private Vec3 heading = Vec3.ZERO;
    private boolean overshot;

    public CarnotaurusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(1.6);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(6);
        xpReward = 12;
    }

    public Charge charge() {
        return charge;
    }

    /** Direction of the charge now running, flat and of length one. */
    public Vec3 heading() {
        return heading;
    }

    /** Whether the last charge ended with it past where its target stood. */
    public boolean overshot() {
        return overshot;
    }

    public void setCharge(Charge next, @Nullable LivingEntity target) {
        if (next == Charge.CHARGE && target != null) {
            heading = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
            overshot = false;
        }
        if (next == Charge.SKID && target != null && charge == Charge.CHARGE) {
            overshot = target.position().subtract(position()).dot(heading) < 0;
        }
        charge = next;
        setMood(switch (next) {
            case CHARGE -> Mood.CHARGE;
            case LINE_UP -> Mood.HUNT;
            default -> Mood.CALM;
        });
        if (next == Charge.SKID) {
            startAction(Action.STUNNED);
        }
    }

    /** Dust and grit thrown up as it digs its feet in. */
    public void skidDust(ServerLevel level) {
        BlockPos below = getOnPos();
        BlockState ground = level.getBlockState(below);
        Vec3 feet = position().add(heading.scale(0.6));
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), feet.x, getY() + 0.1, feet.z, 8, 0.5, 0.05, 0.5, 0.15);
        }
        level.sendParticles(ParticleTypes.POOF, feet.x, getY() + 0.2, feet.z, 2, 0.4, 0.05, 0.4, 0.02);
    }

    /** The horns: whatever it runs into is hit hard and thrown aside along the charge. */
    public void ram(ServerLevel level, LivingEntity target) {
        doHurtTarget(level, target);
        playSound(SoundEvents.GOAT_RAM_IMPACT, 1.2F, 0.75F);
        if (target.getBbWidth() < 2) {
            target.push(heading.x * 1.1 - heading.z * 0.3, 0.5, heading.z * 1.1 + heading.x * 0.3);
            target.syncVelocity = true;
        }
    }

    @Override
    public double mouth() {
        return 2.1;
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (level().isClientSide()) {
            return;
        }
        if (action == Action.WARN && tick == 4) {       // a short bellow before it lines up
            playSound(ModSounds.ALLOSAURUS_ROAR.get(), 0.9F, 1.15F + random.nextFloat() * 0.1F);
        }
        if (action == Action.BITE && tick == 7) {
            playSound(ModSounds.TYRANNOSAURUS_BITE.get(), 0.8F, 1.25F);
            LivingEntity target = getTarget();
            if (target != null && distanceTo(target) - target.getBbWidth() / 2 < 3.0) {
                doHurtTarget((ServerLevel) level(), target);
            }
        }
    }

    /** It turns like a cart: barely at all in a charge, slowly the rest of the time. */
    @Override
    protected float turnLimit() {
        return switch (charge) {
            case CHARGE -> 0.6F;
            case SKID -> 1.5F;
            case LINE_UP -> 4.5F;
            default -> 7;
        };
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return entity instanceof HeavyDinosaurEntity;
    }

    @Override
    protected float strideBlocks(float run) {
        return 26F / 16 / footDown(run);
    }

    @Override
    protected void footfall(float weight) {
        BlockPos below = getOnPos();
        BlockState ground = level().getBlockState(below);
        if (!ground.isAir()) {
            var sound = ground.getSoundType(level(), below, this);
            stepper.step(this, sound.getStepSound(), sound.getVolume() * (charge == Charge.CHARGE ? 0.5F : 0.22F), sound.getPitch() * 0.8F);
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return action() == Action.NONE && charge == Charge.NONE ? ModSounds.ALLOSAURUS_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ALLOSAURUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ALLOSAURUS_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 700;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.6F : 1.08F) + random.nextFloat() * 0.1F;
    }
}
