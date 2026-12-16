package com.xdenside.dinosaurs.life;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A glowing lump of lava thrown out of an erupting crater. It flies a plain arc (no air drag, so it lands where it was
 * aimed), trails fire and smoke, and where it comes down leaves a small splash of magma and basalt: see {@link Eruption#splash}.
 */
public class LavaBomb extends ThrowableItemProjectile {
    static final double GRAVITY = 0.04;

    public LavaBomb(EntityType<? extends LavaBomb> type, Level level) {
        super(type, level);
    }

    public LavaBomb(Level level, Vec3 from, Vec3 speed) {
        super(Life.LAVA_BOMB.get(), from.x, from.y, from.z, level, new ItemStack(Items.MAGMA_BLOCK));
        setDeltaMovement(speed);
    }

    /** The speed that lands it on {@code to} after {@code ticks} ticks. */
    public static Vec3 aim(Vec3 from, Vec3 to, int ticks) {
        double dy = to.y - from.y + GRAVITY * ticks * (ticks + 1) / 2.0;
        return new Vec3((to.x - from.x) / ticks, dy / ticks, (to.z - from.z) / ticks);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MAGMA_BLOCK;
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    protected float getAirDrag() {
        return 1;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.3, getZ(), 0, 0.02, 0);
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.LAVA, getX(), getY(), getZ(), 0, 0, 0);
            }
        } else if (tickCount > 400 || getY() < level().getMinY()) {
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) {
            Eruption.splash(level, hit.getBlockPos());
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, level.damageSources().onFire(), 4);
            target.igniteForSeconds(3);
            Eruption.splash(level, target.blockPosition().below());
            discard();
        }
    }
}
