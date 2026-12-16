package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A gob of Dilophosaurus spit: it stings, and for a few seconds whoever it hits can hardly see. */
public class DiloSpit extends ThrowableItemProjectile {
    private static final int GREEN = 0x8FD14A;

    public DiloSpit(EntityType<? extends DiloSpit> type, Level level) {
        super(type, level);
    }

    public DiloSpit(Level level, LivingEntity owner) {
        super(ModEntities.DILO_SPIT.get(), owner, level, new ItemStack(Items.SLIME_BALL));
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SLIME_BALL;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            level().addParticle(new DustParticleOptions(GREEN, 0.7F), getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > 40) {
            discard();
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.02;
    }

    /** It does not hit the one that spat, nor anyone the spitter is friends with. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && mayHit(target);
    }

    public boolean mayHit(Entity target) {
        return !(getOwner() instanceof CompanionEntity spitter && target instanceof LivingEntity living && spitter.spares(living));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), 2);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), getOwner());
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(getItem())), getX(), getY(), getZ(), 6, 0.05, 0.05, 0.05, 0.05);
            level.sendParticles(new DustParticleOptions(GREEN, 1), getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0);
            playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.6F, 1.3F);
            discard();
        }
    }
}
