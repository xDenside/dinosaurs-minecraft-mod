package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The river hunter: as much at home in the water as on land. A wild one wades the rivers and swamps after fish and whatever
 * comes down to drink. In the saddle it walks like the other big hunters, but in deep water it swims where its riders look,
 * under water too, and the saddle lets them breathe, the first mount for both.
 */
public class SpinosaurusEntity extends ApexPredatorEntity {
    private static final double SWIM = 0.3;
    private static final double SWIM_FAST = 0.46;

    public SpinosaurusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
    }

    /** Deep enough that it swims rather than wades. */
    public boolean swims() {
        return isInWater() && getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.5;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && tickCount % 20 == 0) {
            for (Entity passenger : getPassengers()) {
                if (passenger instanceof Player player && player.isEyeInFluid(FluidTags.WATER)) {
                    player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, true, false, true));
                }
            }
            if (!isTame() && getTarget() == null && !full() && random.nextInt(4) == 0) {       // fish first: it is a fisher at heart
                level.getEntitiesOfClass(AbstractFish.class, getBoundingBox().inflate(14, 6, 14), Entity::isAlive).stream().findFirst().ifPresent(this::setTarget);
            }
            if (swims() && random.nextInt(3) == 0) {
                level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + getBbHeight() * 0.5, getZ(), 6, 0.8, 0.4, 0.8, 0.02);
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!swims() || !isAlive()) {
            super.travel(input);
            return;
        }
        if (getControllingPassenger() instanceof Player rider) {
            boolean forward = rider.zza > 0;
            float pitch = Mth.clamp(rider.getXRot(), -45, 45);
            Vec3 want = Vec3.directionFromRotation(pitch, getYRot()).scale(forward ? rider.isSprinting() ? SWIM_FAST : SWIM : 0);
            if (rider.isJumping()) {
                want = new Vec3(want.x, Math.max(want.y, 0.2), want.z);
            }
            setDeltaMovement(getDeltaMovement().lerp(want, forward || rider.isJumping() ? 0.12 : 0.06));
            move(MoverType.SELF, getDeltaMovement());
            return;
        }
        super.travel(input);       // wild: it walks the riverbed and wades, as heavy as it is
        if (getTarget() != null && getTarget().isInWater()) {
            Vec3 to = getTarget().position().subtract(position());
            setDeltaMovement(getDeltaMovement().add(to.normalize().scale(0.02)).add(0, Mth.clamp(to.y * 0.02, -0.03, 0.04), 0));
        }
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (swims()) {
            setXRot(Mth.clamp(rider.getXRot(), -45, 45) * 0.6F);
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 self) {
        return swims() ? Vec3.ZERO : super.getRiddenInput(rider, self);
    }
}
