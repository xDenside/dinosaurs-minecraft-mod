package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.client.model.BipedModel;
import com.xdenside.dinosaurs.client.model.DeinonychusModel;
import com.xdenside.dinosaurs.client.model.IguanodonModel;
import com.xdenside.dinosaurs.client.model.KentrosaurusModel;
import com.xdenside.dinosaurs.client.model.MicroraptorModel;
import com.xdenside.dinosaurs.client.renderer.HeavyDinosaurRenderer;
import com.xdenside.dinosaurs.client.renderer.MicroraptorRenderer;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.registry.ModEntities;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Models and renderers of the Iguanodon, the Microraptor, the Deinonychus and the Kentrosaurus. */
public final class MoreKindsClient {
    private MoreKindsClient() {}

    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.IGUANODON, () -> BipedModel.create(IguanodonModel.KIND));
        event.registerLayerDefinition(ModModelLayers.MICRORAPTOR, () -> BipedModel.create(MicroraptorModel.KIND));
        event.registerLayerDefinition(ModModelLayers.DEINONYCHUS, () -> BipedModel.create(DeinonychusModel.KIND));
        event.registerLayerDefinition(ModModelLayers.KENTROSAURUS, KentrosaurusModel::createBodyLayer);
    }

    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DINOSAURS.get(Species.IGUANODON).get(), ctx -> new HeavyDinosaurRenderer<>(ctx,
                new IguanodonModel(ctx.bakeLayer(ModModelLayers.IGUANODON)), DinosaursMod.id("textures/entity/iguanodon.png"), 1.1F));
        event.registerEntityRenderer(ModEntities.DINOSAURS.get(Species.MICRORAPTOR).get(), ctx -> new MicroraptorRenderer(ctx,
                new MicroraptorModel(ctx.bakeLayer(ModModelLayers.MICRORAPTOR)), DinosaursMod.id("textures/entity/microraptor.png"), 0.25F));
        event.registerEntityRenderer(ModEntities.DINOSAURS.get(Species.DEINONYCHUS).get(), ctx -> new HeavyDinosaurRenderer<>(ctx,
                new DeinonychusModel(ctx.bakeLayer(ModModelLayers.DEINONYCHUS)), DinosaursMod.id("textures/entity/deinonychus.png"), 0.7F));
        event.registerEntityRenderer(ModEntities.DINOSAURS.get(Species.KENTROSAURUS).get(), ctx -> new HeavyDinosaurRenderer<>(ctx,
                new KentrosaurusModel(ctx.bakeLayer(ModModelLayers.KENTROSAURUS)), DinosaursMod.id("textures/entity/kentrosaurus.png"), 1.0F));
    }
}
