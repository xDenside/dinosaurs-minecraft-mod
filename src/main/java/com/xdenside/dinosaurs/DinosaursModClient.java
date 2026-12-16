package com.xdenside.dinosaurs;

import com.xdenside.dinosaurs.client.AirParticle;
import com.xdenside.dinosaurs.client.ModModelLayers;
import com.xdenside.dinosaurs.client.NameScreen;
import com.xdenside.dinosaurs.client.CameraShake;
import com.xdenside.dinosaurs.client.Footsteps;
import com.xdenside.dinosaurs.client.RideControls;
import com.xdenside.dinosaurs.client.WarmthOverlay;
import com.xdenside.dinosaurs.client.journal.JournalClient;
import com.xdenside.dinosaurs.client.model.AnkylosaurusModel;
import com.xdenside.dinosaurs.client.model.BipedModel;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.client.model.StegosaurusModel;
import com.xdenside.dinosaurs.client.model.BrachiosaurusModel;
import com.xdenside.dinosaurs.client.model.CompsognathusModel;
import com.xdenside.dinosaurs.client.model.DiplodocusModel;
import com.xdenside.dinosaurs.client.model.GallimimusModel;
import com.xdenside.dinosaurs.client.model.ParasaurolophusModel;
import com.xdenside.dinosaurs.client.model.PteranodonModel;
import com.xdenside.dinosaurs.client.model.TriceratopsModel;
import com.xdenside.dinosaurs.client.model.TyrannosaurusModel;
import com.xdenside.dinosaurs.client.model.VelociraptorModel;
import com.xdenside.dinosaurs.client.dev.ShotRunner;
import com.xdenside.dinosaurs.client.renderer.HeavyDinosaurRenderer;
import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.registry.ModParticles;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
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
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent.class, event -> {
            event.registerSpriteSet(ModParticles.MIST.get(), AirParticle::mist);
            event.registerSpriteSet(ModParticles.VOLCANO_SMOKE.get(), AirParticle::volcanoSmoke);
            event.registerSpriteSet(ModParticles.POLLEN.get(), AirParticle::pollen);
        });
        CameraShake.register();
        Footsteps.register();
        RideControls.register();
        JournalClient.register(modBus);
        WarmthOverlay.register(modBus);
        com.xdenside.dinosaurs.client.Aurora.register(modBus);
        com.xdenside.dinosaurs.client.life.LifeClient.register(modBus);
        com.xdenside.dinosaurs.ranch.CanoeRenderer.register(modBus);
        com.xdenside.dinosaurs.client.camera.CameraZoom.register();
        com.xdenside.dinosaurs.client.life.SkyClient.register(modBus, container);
        CompanionEntity.namer = NameScreen::open;
        if (!FMLEnvironment.isProduction() && System.getProperty("dinosaurs.shots") != null) {
            ShotRunner.start(System.getProperty("dinosaurs.shots"));
        }
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.ANKYLOSAURUS, AnkylosaurusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.BRACHIOSAURUS, BrachiosaurusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.GALLIMIMUS, GallimimusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.PARASAUROLOPHUS, ParasaurolophusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.PTERANODON, PteranodonModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.TRICERATOPS, TriceratopsModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.TYRANNOSAURUS, TyrannosaurusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.VELOCIRAPTOR, VelociraptorModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.STEGOSAURUS, StegosaurusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.ALLOSAURUS, TyrannosaurusModel::createAllosaurus);
        event.registerLayerDefinition(ModModelLayers.PACHYRHINOSAURUS, TriceratopsModel::createPachyrhinosaurus);
        event.registerLayerDefinition(ModModelLayers.NANUQSAURUS, TyrannosaurusModel::createNanuqsaurus);
        event.registerLayerDefinition(ModModelLayers.DIPLODOCUS, DiplodocusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.COMPSOGNATHUS, com.xdenside.dinosaurs.client.model.CompsognathusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.PLESIOSAURUS, com.xdenside.dinosaurs.client.model.SeaModels.Plesiosaurus::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.MOSASAURUS, com.xdenside.dinosaurs.client.model.SeaModels.Mosasaurus::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SPINOSAURUS, TyrannosaurusModel::createSpinosaurus);
        event.registerLayerDefinition(ModModelLayers.QUETZALCOATLUS, PteranodonModel::createQuetzalcoatlus);
        event.registerLayerDefinition(ModModelLayers.ICHTHYOSAURUS, com.xdenside.dinosaurs.client.model.SeaModels.Mosasaurus::createIchthyosaurus);
        event.registerLayerDefinition(ModModelLayers.ARCHELON, com.xdenside.dinosaurs.client.model.SeaModels.Archelon::createBodyLayer);
        // the river swamp, the badlands and the canyon
        event.registerLayerDefinition(ModModelLayers.SARCOSUCHUS, com.xdenside.dinosaurs.client.model.SarcosuchusModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.PROTOCERATOPS, com.xdenside.dinosaurs.client.model.ProtoceratopsModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.BARYONYX, () -> BipedModel.create(BipedModel.Kind.BARYONYX));
        event.registerLayerDefinition(ModModelLayers.OVIRAPTOR, () -> BipedModel.create(BipedModel.Kind.OVIRAPTOR));
        event.registerLayerDefinition(ModModelLayers.DILOPHOSAURUS, () -> BipedModel.create(BipedModel.Kind.DILOPHOSAURUS));
        event.registerLayerDefinition(ModModelLayers.PACHYCEPHALOSAURUS, () -> BipedModel.create(BipedModel.Kind.PACHYCEPHALOSAURUS));
        // the forests by night and by day, and the badlands bull
        event.registerLayerDefinition(ModModelLayers.THERIZINOSAURUS, () -> BipedModel.create(com.xdenside.dinosaurs.client.model.TherizinosaurusModel.KIND));
        event.registerLayerDefinition(ModModelLayers.TROODON, () -> BipedModel.create(com.xdenside.dinosaurs.client.model.TroodonModel.KIND));
        event.registerLayerDefinition(ModModelLayers.CARNOTAURUS, () -> BipedModel.create(com.xdenside.dinosaurs.client.model.CarnotaurusModel.KIND));
        event.registerLayerDefinition(ModModelLayers.CART, com.xdenside.dinosaurs.client.model.CartGeometry::create);
        com.xdenside.dinosaurs.client.MoreKindsClient.layers(event);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SLING_SHOT.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.CART.get(), com.xdenside.dinosaurs.cart.CartRenderer::new);
        dinosaur(event, ModEntities.ANKYLOSAURUS.get(), ModModelLayers.ANKYLOSAURUS, AnkylosaurusModel::new, 1.6F);
        dinosaur(event, ModEntities.BRACHIOSAURUS.get(), ModModelLayers.BRACHIOSAURUS, BrachiosaurusModel::new, 3.2F);
        dinosaur(event, ModEntities.GALLIMIMUS.get(), ModModelLayers.GALLIMIMUS, GallimimusModel::new, 0.8F);
        dinosaur(event, ModEntities.PARASAUROLOPHUS.get(), ModModelLayers.PARASAUROLOPHUS, ParasaurolophusModel::new, 1.2F);
        dinosaur(event, ModEntities.PTERANODON.get(), ModModelLayers.PTERANODON, PteranodonModel::new, 1.2F);
        dinosaur(event, ModEntities.TRICERATOPS.get(), ModModelLayers.TRICERATOPS, TriceratopsModel::new, 1.9F);
        dinosaur(event, ModEntities.TYRANNOSAURUS.get(), ModModelLayers.TYRANNOSAURUS, TyrannosaurusModel::new, 2.4F);
        dinosaur(event, ModEntities.VELOCIRAPTOR.get(), ModModelLayers.VELOCIRAPTOR, VelociraptorModel::new, 0.6F);
        dinosaur(event, ModEntities.STEGOSAURUS.get(), ModModelLayers.STEGOSAURUS, StegosaurusModel::new, 1.6F);
        dinosaur(event, ModEntities.ALLOSAURUS.get(), ModModelLayers.ALLOSAURUS, part -> new TyrannosaurusModel(part, TyrannosaurusModel.Build.ALLOSAURUS), 1.7F);
        dinosaur(event, ModEntities.PACHYRHINOSAURUS.get(), ModModelLayers.PACHYRHINOSAURUS, part -> new TriceratopsModel(part, TriceratopsModel.Build.PACHYRHINOSAURUS), 1.7F);
        dinosaur(event, ModEntities.DIPLODOCUS.get(), ModModelLayers.DIPLODOCUS, DiplodocusModel::new, 2.6F);
        dinosaur(event, ModEntities.COMPSOGNATHUS.get(), ModModelLayers.COMPSOGNATHUS, com.xdenside.dinosaurs.client.model.CompsognathusModel::new, 0.25F);
        dinosaur(event, ModEntities.PLESIOSAURUS.get(), ModModelLayers.PLESIOSAURUS, com.xdenside.dinosaurs.client.model.SeaModels.Plesiosaurus::new, 1.4F);
        dinosaur(event, ModEntities.MOSASAURUS.get(), ModModelLayers.MOSASAURUS, com.xdenside.dinosaurs.client.model.SeaModels.Mosasaurus::new, 2.0F);
        dinosaur(event, ModEntities.SPINOSAURUS.get(), ModModelLayers.SPINOSAURUS, part -> new TyrannosaurusModel(part, TyrannosaurusModel.Build.SPINOSAURUS), 1.8F);
        dinosaur(event, ModEntities.QUETZALCOATLUS.get(), ModModelLayers.QUETZALCOATLUS, PteranodonModel::new, 1.6F);
        dinosaur(event, ModEntities.ICHTHYOSAURUS.get(), ModModelLayers.ICHTHYOSAURUS, com.xdenside.dinosaurs.client.model.SeaModels.Mosasaurus::new, 0.8F);
        dinosaur(event, ModEntities.ARCHELON.get(), ModModelLayers.ARCHELON, com.xdenside.dinosaurs.client.model.SeaModels.Archelon::new, 1.8F);
        dinosaur(event, ModEntities.NANUQSAURUS.get(), ModModelLayers.NANUQSAURUS, part -> new TyrannosaurusModel(part, TyrannosaurusModel.Build.NANUQSAURUS), 1.6F);
        // the river swamp, the badlands and the canyon
        event.registerEntityRenderer(ModEntities.DILO_SPIT.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.SARCOSUCHUS).get(), ModModelLayers.SARCOSUCHUS, com.xdenside.dinosaurs.client.model.SarcosuchusModel::new, 1.4F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.PROTOCERATOPS).get(), ModModelLayers.PROTOCERATOPS, com.xdenside.dinosaurs.client.model.ProtoceratopsModel::new, 0.5F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.BARYONYX).get(), ModModelLayers.BARYONYX, part -> new BipedModel(part, BipedModel.Kind.BARYONYX), 0.9F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.OVIRAPTOR).get(), ModModelLayers.OVIRAPTOR, part -> new BipedModel.Mouthed(part, BipedModel.Kind.OVIRAPTOR), 0.35F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.DILOPHOSAURUS).get(), ModModelLayers.DILOPHOSAURUS, part -> new BipedModel(part, BipedModel.Kind.DILOPHOSAURUS), 0.7F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.PACHYCEPHALOSAURUS).get(), ModModelLayers.PACHYCEPHALOSAURUS, part -> new BipedModel(part, BipedModel.Kind.PACHYCEPHALOSAURUS), 0.7F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.THERIZINOSAURUS).get(), ModModelLayers.THERIZINOSAURUS, com.xdenside.dinosaurs.client.model.TherizinosaurusModel::new, 1.4F);
        dinosaur(event, ModEntities.DINOSAURS.get(Species.CARNOTAURUS).get(), ModModelLayers.CARNOTAURUS, com.xdenside.dinosaurs.client.model.CarnotaurusModel::new, 0.9F);
        event.registerEntityRenderer(ModEntities.DINOSAURS.get(Species.TROODON).get(), ctx -> new com.xdenside.dinosaurs.client.renderer.TroodonRenderer(ctx,
                new com.xdenside.dinosaurs.client.model.TroodonModel(ctx.bakeLayer(ModModelLayers.TROODON)), DinosaursMod.id("textures/entity/troodon.png"), 0.3F));
        com.xdenside.dinosaurs.client.MoreKindsClient.renderers(event);
    }

    /** The texture is named like the layer. */
    private static void dinosaur(EntityRenderersEvent.RegisterRenderers event, EntityType<DinosaurEntity> type, ModelLayerLocation layer,
                                 Function<ModelPart, EntityModel<HeavyRenderState>> model, float shadow) {
        event.registerEntityRenderer(type, ctx -> new HeavyDinosaurRenderer<>(ctx, model.apply(ctx.bakeLayer(layer)),
                DinosaursMod.id("textures/entity/" + layer.model().getPath() + ".png"), shadow));
    }
}
