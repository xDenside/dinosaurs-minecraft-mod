package com.xdenside.dinosaurs.life.sky;

import com.xdenside.dinosaurs.DinosaursMod;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Small life of the coasts and the air over them: flocks of Rhamphorhynchus ({@link RhamphorhynchusEntity}), schools of little
 * fish ({@link FishSchoolEntity}), ammonites ({@link AmmoniteEntity}) and horseshoe crabs ({@link HorseshoeCrabEntity}), placed round
 * the players by {@link SkySpawns}, prehistoric worlds only. Also the particle kinds of the weather moods
 * ({@code client/life/Moods}). Registers everything itself, so the shared registries stay as they are.
 */
public final class SkyLife {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DinosaursMod.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DinosaursMod.MOD_ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, DinosaursMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<RhamphorhynchusEntity>> RHAMPHORHYNCHUS = ENTITY_TYPES.register("rhamphorhynchus", () ->
            EntityType.Builder.<RhamphorhynchusEntity>of(RhamphorhynchusEntity::new, MobCategory.AMBIENT).sized(0.7F, 0.35F).eyeHeight(0.2F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("rhamphorhynchus"))));
    public static final DeferredHolder<EntityType<?>, EntityType<FishSchoolEntity>> FISH_SCHOOL = ENTITY_TYPES.register("fish_school", () ->
            EntityType.Builder.<FishSchoolEntity>of(FishSchoolEntity::new, MobCategory.WATER_AMBIENT).noLootTable().sized(1.2F, 0.5F).eyeHeight(0.25F).clientTrackingRange(6)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("fish_school"))));
    public static final DeferredHolder<EntityType<?>, EntityType<AmmoniteEntity>> AMMONITE = ENTITY_TYPES.register("ammonite", () ->
            EntityType.Builder.<AmmoniteEntity>of(AmmoniteEntity::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.5F).eyeHeight(0.25F).clientTrackingRange(6)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("ammonite"))));
    public static final DeferredHolder<EntityType<?>, EntityType<HorseshoeCrabEntity>> HORSESHOE_CRAB = ENTITY_TYPES.register("horseshoe_crab", () ->
            EntityType.Builder.<HorseshoeCrabEntity>of(HorseshoeCrabEntity::new, MobCategory.AMBIENT).sized(0.55F, 0.2F).eyeHeight(0.12F).clientTrackingRange(6)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("horseshoe_crab"))));

    public static final DeferredItem<MobBucketItem> AMMONITE_BUCKET = ITEMS.registerItem("ammonite_bucket", props ->
            new MobBucketItem(AMMONITE.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, props.stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)));

    /** Morning fog lying in the valley bottoms. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GROUND_FOG = PARTICLES.register("ground_fog", () -> new SimpleParticleType(false));
    /** The air wavering over hot rock. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHIMMER = PARTICLES.register("shimmer", () -> new SimpleParticleType(false));
    /** Dust whirled up by a dust devil. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DUST = PARTICLES.register("dust_devil", () -> new SimpleParticleType(false));

    private SkyLife() {}

    public static List<DeferredItem<?>> items() {
        return List.of(AMMONITE_BUCKET);
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        PARTICLES.register(modBus);
        modBus.addListener(EntityAttributeCreationEvent.class, event -> {
            event.put(RHAMPHORHYNCHUS.get(), RhamphorhynchusEntity.createAttributes().build());
            event.put(FISH_SCHOOL.get(), FishSchoolEntity.createAttributes().build());
            event.put(AMMONITE.get(), AmmoniteEntity.createAttributes().build());
            event.put(HORSESHOE_CRAB.get(), HorseshoeCrabEntity.createAttributes().build());
        });
        NeoForge.EVENT_BUS.addListener(SkySpawns::onLevelTick);
    }
}
