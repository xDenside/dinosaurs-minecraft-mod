package com.xdenside.dinosaurs.client.life;

import com.xdenside.dinosaurs.config.MoodConfig;
import com.xdenside.dinosaurs.life.sky.SkyLife;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Client side of {@link SkyLife}: the coast animals' models, the weather moods and their particles, and the moods' setting. */
public final class SkyClient {
    private SkyClient() {}

    public static void register(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, MoodConfig.SPEC);
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, event -> {
            event.registerLayerDefinition(SkyModels.RHAMPHORHYNCHUS, SkyModels.Rhamphorhynchus::create);
            event.registerLayerDefinition(SkyModels.FISH, SkyModels::fish);
            event.registerLayerDefinition(SkyModels.AMMONITE, SkyModels.Ammonite::create);
            event.registerLayerDefinition(SkyModels.HORSESHOE_CRAB, SkyModels.HorseshoeCrab::create);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerEntityRenderer(SkyLife.RHAMPHORHYNCHUS.get(), SkyModels.RhamphorhynchusRenderer::new);
            event.registerEntityRenderer(SkyLife.FISH_SCHOOL.get(), SkyModels.FishSchoolRenderer::new);
            event.registerEntityRenderer(SkyLife.AMMONITE.get(), SkyModels.AmmoniteRenderer::new);
            event.registerEntityRenderer(SkyLife.HORSESHOE_CRAB.get(), SkyModels.HorseshoeCrabRenderer::new);
        });
        modBus.addListener(RegisterParticleProvidersEvent.class, event -> {
            event.registerSpriteSet(SkyLife.GROUND_FOG.get(), MoodParticle::fog);
            event.registerSpriteSet(SkyLife.SHIMMER.get(), MoodParticle::shimmer);
            event.registerSpriteSet(SkyLife.DUST.get(), MoodParticle::dust);
        });
        Moods.register();
    }
}
