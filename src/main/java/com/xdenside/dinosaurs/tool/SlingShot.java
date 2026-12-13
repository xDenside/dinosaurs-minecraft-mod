package com.xdenside.dinosaurs.tool;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Something out of a sling. A stone hits, food drops to the ground, and a tame dinosaur catches its food. */
public class SlingShot extends ThrowableItemProjectile {
    float power = 1;
    private boolean eaten;

    public SlingShot(EntityType<? extends SlingShot> type, Level level) {
        super(type, level);
    }

    public SlingShot(Level level, LivingEntity owner, ItemStack load) {
        super(ModEntities.SLING_SHOT.get(), owner, level, load);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FLINT;
    }

    private boolean food() {
        return getItem().is(SlingItem.BAIT);
    }

    /** Stones fly past tame animals; food does not. */
    @Override
    protected boolean canHitEntity(Entity target) {
        boolean friend = target instanceof CompanionEntity dino && dino.isTame();
        return super.canHitEntity(target) && (getOwner() == null || !getOwner().isPassengerOfSameVehicle(target)) && (!friend || food());
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (!food()) {
            hit.getEntity().hurtServer(level, damageSources().thrown(this, getOwner()), 1.5F + 3.5F * power);
            return;
        }
        ItemStack meal = getItem().copy();
        if (hit.getEntity() instanceof CompanionEntity dino && dino.isTame() && getOwner() instanceof Player thrower && dino.bond().likes(meal)) {
            eaten = dino.bond().feed(thrower, meal);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (food() && !eaten) {
            ItemEntity lure = new ItemEntity(level, getX(), getY() + 0.1, getZ(), getItem().copy(), 0, 0.1, 0);
            lure.setPickUpDelay(60);
            level.addFreshEntity(lure);
            playSound(SoundEvents.SLIME_BLOCK_FALL, 0.5F, 0.9F);
        } else if (!food()) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(getItem())), getX(), getY(), getZ(), 6, 0.05, 0.05, 0.05, 0.06);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        discard();
    }
}
