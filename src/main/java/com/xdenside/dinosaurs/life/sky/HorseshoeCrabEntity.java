package com.xdenside.dinosaurs.life.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A horseshoe crab, the same then as now: a domed shell and a spike of a tail, crawling slowly over the sea beaches and the swamp
 * banks, more of them out at night. Now and then one ends up on its back, waves its legs for a while and levers itself over with
 * its tail. Harmless; it breathes in the water and out of it.
 */
public class HorseshoeCrabEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> FLIPPED = SynchedEntityData.defineId(HorseshoeCrabEntity.class, EntityDataSerializers.INT);
    /** The last ticks of being on its back are the tail push that turns it over. */
    public static final int RIGHTING = 16;

    public HorseshoeCrabEntity(EntityType<? extends HorseshoeCrabEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.12);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLIPPED, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.8, 70) {
            @Override
            public boolean canUse() {
                // slower by day: most of them wait for the dark
                return (level().isDarkOutside() || mob.getRandom().nextInt(3) == 0) && super.canUse();
            }
        });
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    /** Ticks left on its back; 0 when it is the right way up. */
    public int flipped() {
        return entityData.get(FLIPPED);
    }

    public boolean onBack() {
        return flipped() > 0;
    }

    /** Over it goes, for four to eight seconds. */
    public void flip() {
        if (!onBack()) {
            entityData.set(FLIPPED, 80 + random.nextInt(80) + RIGHTING);
            getNavigation().stop();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        int left = flipped();
        if (left > 0) {
            entityData.set(FLIPPED, left - 1);
            if (left == RIGHTING) {
                playSound(SoundEvents.TURTLE_SHAMBLE_BABY, 0.2F, 1.4F);
            }
        } else if (onGround() && random.nextInt(4000) == 0) {
            flip();
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || onBack();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && isAlive() && random.nextInt(3) == 0) {
            flip();
        }
        return hurt;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Flipped", flipped());
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(FLIPPED, Math.max(0, input.getIntOr("Flipped", 0)));
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return true;
    }

    @Override
    protected float getSoundVolume() {
        return 0.2F;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT_BABY;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH_BABY;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
