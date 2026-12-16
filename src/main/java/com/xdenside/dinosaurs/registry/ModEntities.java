package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.MountEntity;
import com.xdenside.dinosaurs.entity.dinosaur.MountStyle;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.entity.dinosaur.TowerEntity;
import com.xdenside.dinosaurs.tool.SlingShot;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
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

    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> TYRANNOSAURUS =
            BY_SPECIES.get(Species.TYRANNOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> TRICERATOPS =
            BY_SPECIES.get(Species.TRICERATOPS);

    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> BRACHIOSAURUS = BY_SPECIES.get(Species.BRACHIOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> PARASAUROLOPHUS = BY_SPECIES.get(Species.PARASAUROLOPHUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> ANKYLOSAURUS = BY_SPECIES.get(Species.ANKYLOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> VELOCIRAPTOR = BY_SPECIES.get(Species.VELOCIRAPTOR);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> PTERANODON = BY_SPECIES.get(Species.PTERANODON);

    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> GALLIMIMUS = BY_SPECIES.get(Species.GALLIMIMUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> STEGOSAURUS = BY_SPECIES.get(Species.STEGOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> ALLOSAURUS = BY_SPECIES.get(Species.ALLOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> PACHYRHINOSAURUS = BY_SPECIES.get(Species.PACHYRHINOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> NANUQSAURUS = BY_SPECIES.get(Species.NANUQSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> DIPLODOCUS = BY_SPECIES.get(Species.DIPLODOCUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> COMPSOGNATHUS = BY_SPECIES.get(Species.COMPSOGNATHUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> PLESIOSAURUS = BY_SPECIES.get(Species.PLESIOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> MOSASAURUS = BY_SPECIES.get(Species.MOSASAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> SPINOSAURUS = BY_SPECIES.get(Species.SPINOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> QUETZALCOATLUS = BY_SPECIES.get(Species.QUETZALCOATLUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> ICHTHYOSAURUS = BY_SPECIES.get(Species.ICHTHYOSAURUS);
    public static final DeferredHolder<EntityType<?>, EntityType<DinosaurEntity>> ARCHELON = BY_SPECIES.get(Species.ARCHELON);

    public static final DeferredHolder<EntityType<?>, EntityType<com.xdenside.dinosaurs.cart.CartEntity>> CART = ENTITY_TYPES.register("dinosaur_cart", () ->
            EntityType.Builder.<com.xdenside.dinosaurs.cart.CartEntity>of(com.xdenside.dinosaurs.cart.CartEntity::new, MobCategory.MISC).noLootTable().sized(2.6F, 1.6F).clientTrackingRange(10).updateInterval(2)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("dinosaur_cart"))));

    public static final DeferredHolder<EntityType<?>, EntityType<SlingShot>> SLING_SHOT = ENTITY_TYPES.register("sling_shot", () ->
            EntityType.Builder.<SlingShot>of(SlingShot::new, MobCategory.MISC).noLootTable().sized(0.25F, 0.25F).clientTrackingRange(5).updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("sling_shot"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.xdenside.dinosaurs.entity.dinosaur.DiloSpit>> DILO_SPIT = ENTITY_TYPES.register("dilo_spit", () ->
            EntityType.Builder.<com.xdenside.dinosaurs.entity.dinosaur.DiloSpit>of(com.xdenside.dinosaurs.entity.dinosaur.DiloSpit::new, MobCategory.MISC).noLootTable().sized(0.25F, 0.25F)
                    .clientTrackingRange(5).updateInterval(10).build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("dilo_spit"))));

    private ModEntities() {}

    private static void registerDinosaur(DinosaurSpecies species) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id(species.id()));
        BY_SPECIES.put(species, ENTITY_TYPES.register(species.id(), () ->
                EntityType.Builder.<DinosaurEntity>of(ModEntities::create, MobCategory.CREATURE)
                        .eyeHeight(species.height() * 0.92F)
                        .sized(species.width(), species.height())
                        .clientTrackingRange(species.height() > 2.5F || species.behaviorClass() == com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass.FLYER || species.behaviorClass() == com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass.SWIMMER ? 16 : 10)
                        .build(key)));
    }

    private static DinosaurEntity create(EntityType<DinosaurEntity> type, Level level) {
        DinosaurEntity beast = com.xdenside.dinosaurs.entity.dinosaur.Beasts.create(type, level, speciesOf(type));
        if (beast != null) {
            return beast;
        }
        return switch (speciesOf(type).behaviorClass()) {
            case APEX_PREDATOR -> speciesOf(type) == Species.SPINOSAURUS ? new com.xdenside.dinosaurs.entity.dinosaur.SpinosaurusEntity(type, level) : new ApexPredatorEntity(type, level);
            case PACK_HUNTER -> new PackHunterEntity(type, level);
            case FLYER -> new FlyerEntity(type, level);
            case SMALL_CRITTER -> new com.xdenside.dinosaurs.entity.dinosaur.CompsognathusEntity(type, level);
            case SWIMMER -> new com.xdenside.dinosaurs.entity.dinosaur.SwimmerEntity(type, level);
            case HERD_GRAZER, ARMORED_TANK, GIANT -> speciesOf(type) == Species.BRACHIOSAURUS ? new TowerEntity(type, level) : speciesOf(type) == Species.DIPLODOCUS ? new com.xdenside.dinosaurs.entity.dinosaur.DiplodocusEntity(type, level) : MountStyle.carries(speciesOf(type)) ? new MountEntity(type, level) : new HerdGrazerEntity(type, level);
            default -> new DinosaurEntity(type, level);
        };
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
