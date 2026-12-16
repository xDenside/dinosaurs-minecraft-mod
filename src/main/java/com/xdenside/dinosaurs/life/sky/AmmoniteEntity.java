package com.xdenside.dinosaurs.life.sky;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An ammonite: a coiled shell with a fringe of arms, drifting slowly in the shallows and over the reefs. Someone coming close
 * makes it jet away backwards, shell first, its arms still towards them, with a puff of bubbles. Caught with a water bucket
 * like a fish, and let out again the same way.
 */
public class AmmoniteEntity extends AbstractFish {
    static final double WARY = 4;
    /** Ticks left of a jet. */
    private int jet;

    public AmmoniteEntity(EntityType<? extends AmmoniteEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // it does not turn tail and swim off like a fish: it jets (below)
        goalSelector.removeAllGoals(goal -> goal instanceof AvoidEntityGoal<?>);
    }

    public boolean jetting() {
        return jet > 0;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (jet > 0) {
            jet--;
            getNavigation().stop();
            return;
        }
        if ((tickCount + getId()) % 5 != 0 || !isInWater()) {
            return;
        }
        Player near = level.getNearestPlayer(getX(), getY(), getZ(), WARY, player -> !player.isSpectator());
        if (near != null) {
            jetFrom(level, near.position());
        }
    }

    /** Arms towards the danger, and away backwards. */
    public void jetFrom(ServerLevel level, Vec3 danger) {
        Vec3 away = position().subtract(danger);
        away = away.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : away.normalize();
        float yaw = (float) (Mth.atan2(-away.z, -away.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        setDeltaMovement(getDeltaMovement().add(away.x * 0.45, away.y * 0.2 + 0.03, away.z * 0.45));
        jet = 16;
        level.sendParticles(ParticleTypes.BUBBLE, getX() - away.x * 0.3, getY() + 0.25, getZ() - away.z * 0.3, 6, 0.1, 0.1, 0.1, 0.05);
    }

    @Override
    public void tick() {
        super.tick();
        if (jet > 0) {
            // keeps facing what scared it while it shoots away
            setYRot(yBodyRot);
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(SkyLife.AMMONITE_BUCKET.get());
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.FISH_SWIM;
    }
}
