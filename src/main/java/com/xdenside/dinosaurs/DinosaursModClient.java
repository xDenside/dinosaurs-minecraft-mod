package com.xdenside.dinosaurs;

import com.xdenside.dinosaurs.client.ModModelLayers;
import com.xdenside.dinosaurs.client.model.TestTheropodModel;
import com.xdenside.dinosaurs.client.renderer.DinosaurRenderer;
import com.xdenside.dinosaurs.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only wiring: models, renderers, config screen. Never referenced from common code. */
@Mod(value = DinosaursMod.MOD_ID, dist = Dist.CLIENT)
public final class DinosaursModClient {
    public DinosaursModClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(DinosaursModClient::registerLayers);
        modBus.addListener(DinosaursModClient::registerRenderers);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.TEST_THEROPOD, TestTheropodModel::createBodyLayer);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.TEST_THEROPOD.get(),
                ctx -> new DinosaurRenderer<>(ctx, new TestTheropodModel(ctx.bakeLayer(ModModelLayers.TEST_THEROPOD)),
                        DinosaursMod.id("textures/entity/test_theropod.png"), 0.6F));
    }
}
