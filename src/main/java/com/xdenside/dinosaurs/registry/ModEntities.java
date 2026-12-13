package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One entity type per species in {@link Species#ALL}, registered in a loop. */
public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, DinosaursMod.MOD_ID);

    private static final Map<DinosaurSpecies, DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>>> BY_SPECIES =
            new LinkedHashMap<>();
    /** Every dinosaur entity type, keyed by species, in registration order. */
    public static final Map<DinosaurSpecies, DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>>> DINOSAURS =
            Collections.unmodifiableMap(BY_SPECIES);

    static {
        Species.ALL.forEach(ModEntities::registerDinosaur);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> TEST_THEROPOD =
            BY_SPECIES.get(Species.TEST_THEROPOD);

    private ModEntities() {}

    private static void registerDinosaur(DinosaurSpecies species) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id(species.id()));
        BY_SPECIES.put(species, ENTITY_TYPES.register(species.id(), () ->
                EntityType.Builder.<DinosaurEntity>of(DinosaurEntity::new, MobCategory.CREATURE)
                        .sized(species.width(), species.height())
                        .clientTrackingRange(10)
                        .build(key)));
    }

    public static DinosaurSpecies speciesOf(EntityType<?> type) {
        for (var entry : BY_SPECIES.entrySet()) {
            if (entry.getValue().get() == type) {
                return entry.getKey();
            }
        }
        throw new IllegalArgumentException("Not a dinosaur entity type: " + type);
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }
}
