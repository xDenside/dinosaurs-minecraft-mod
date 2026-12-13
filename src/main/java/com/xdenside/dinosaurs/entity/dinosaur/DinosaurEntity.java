package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.entity.ai.BehaviorGoals;
import com.xdenside.dinosaurs.registry.ModEntities;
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

    public static AttributeSupplier.Builder createAttributes(DinosaurSpecies species) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, species.maxHealth())
                .add(Attributes.MOVEMENT_SPEED, species.movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, species.attackDamage())
                .add(Attributes.FOLLOW_RANGE, species.followRange());
    }
}
