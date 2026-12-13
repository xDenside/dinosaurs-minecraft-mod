package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.entity.ai.BehaviorGoals;
import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Shared base for every land dinosaur. Species-specific numbers come from {@link DinosaurSpecies};
 * goals come from {@link BehaviorGoals} based on the species' {@link BehaviorClass}.
 * Subclass only when a species needs truly unique code (the Ashmaw boss, flyers, swimmers).
 */
public class DinosaurEntity extends PathfinderMob {
    private static final double EARSHOT = 56;

    public DinosaurEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
    }

    /** Looked up from the entity type, so it is already valid while the super constructor registers goals. */
    public DinosaurSpecies species() {
        return ModEntities.speciesOf(getType());
    }

    @Override
    protected void registerGoals() {
        BehaviorGoals.addGoals(this, species());
    }

    /**
     * Animals take turns: after one calls, the rest of its herd stay quiet for about a full interval and every other
     * dinosaur in earshot for a few seconds. Without this a herd of six calls six times as often as one animal.
     */
    @Override
    public void playAmbientSound() {
        SoundEvent call = getAmbientSound();
        if (call == null || level().isClientSide()) {
            return;
        }
        makeSound(call);
        int rest = getAmbientSoundInterval();
        for (DinosaurEntity other : level().getEntitiesOfClass(DinosaurEntity.class, getBoundingBox().inflate(EARSHOT), other -> other != this)) {
            int quiet = other.getType() == getType() ? rest / 2 + random.nextInt(rest) : 100 + random.nextInt(100);
            other.ambientSoundTime = Math.min(other.ambientSoundTime, -quiet);
        }
    }

    public static AttributeSupplier.Builder createAttributes(DinosaurSpecies species) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, species.maxHealth())
                .add(Attributes.MOVEMENT_SPEED, species.movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, species.attackDamage())
                .add(Attributes.FOLLOW_RANGE, species.followRange());
    }
}
