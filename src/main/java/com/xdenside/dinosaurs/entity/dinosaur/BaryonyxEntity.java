package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/**
 * The Baryonyx: a fisher with a crocodile's snout and a hooked claw on each thumb. It wades into the shallows, stands still
 * and snatches the fish that swim by. It leaves people alone, but anyone who hits it gets the claws. Raised from an egg only.
 */
public class BaryonyxEntity extends PackHunterEntity {
    public BaryonyxEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 2);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
        getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).setBaseValue(0.6);
        xpReward = 10;
    }

    @Override
    public double mouth() {
        return 2.2;
    }

    @Override
    protected float adultStep() {
        return 1.1F;
    }

    /** Catches a fish it can reach. */
    public void catchFish(AbstractFish fish) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, fish.getX(), fish.getY() + 0.3, fish.getZ(), 12, 0.3, 0.2, 0.3, 0.1);
            fish.hurtServer(level, damageSources().mobAttack(this), 100);
            playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 0.8F);
            heal(4);
            if (isTame()) {
                bond().eat(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COD));
            }
        }
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (level().isClientSide()) {
            return;
        }
        if (action == Action.WARN && tick == 4) {
            playSound(ModSounds.BARYONYX_WARN.get(), isTame() ? 0.8F : 1.2F, getVoicePitch());
        }
        if (action == Action.BITE && tick == 7) {
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 0.8F);
            LivingEntity target = getTarget();
            if (target != null && distanceTo(target) - target.getBbWidth() / 2 < 3.0) {
                doHurtTarget((ServerLevel) level(), target);
                fling(target, 0.5, 0.3);
            }
        }
    }

    @Override
    protected float strideBlocks(float run) {
        return 26F / 16 / footDown(run);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return action() == Action.NONE ? ModSounds.BARYONYX_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.BARYONYX_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.BARYONYX_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return isTame() ? 1000 : 700;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.6F : 0.95F) + random.nextFloat() * 0.1F;
    }
}
