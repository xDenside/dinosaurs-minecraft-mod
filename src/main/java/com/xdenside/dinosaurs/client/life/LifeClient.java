package com.xdenside.dinosaurs.client.life;

import com.xdenside.dinosaurs.life.EruptionSync;
import com.xdenside.dinosaurs.life.Life;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** Client side of {@link Life}: the small animals' models, the lava bombs, ash and fireflies. */
public final class LifeClient {
    private LifeClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, event -> {
            event.registerLayerDefinition(LifeModels.MEGANEURA, LifeModels.Meganeura::create);
            event.registerLayerDefinition(LifeModels.ZALAMBDALESTES, LifeModels.Zalambdalestes::create);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerEntityRenderer(Life.MEGANEURA.get(), LifeModels.MeganeuraRenderer::new);
            event.registerEntityRenderer(Life.ZALAMBDALESTES.get(), LifeModels.ZalambdalestesRenderer::new);
            event.registerEntityRenderer(Life.LAVA_BOMB.get(), context -> new ThrownItemRenderer<>(context, 3.5F, true));
        });
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, event -> event.register(EruptionSync.TYPE, (payload, context) -> Ashfall.receive(payload)));
        Ashfall.register();
        Fireflies.register();
    }
}
