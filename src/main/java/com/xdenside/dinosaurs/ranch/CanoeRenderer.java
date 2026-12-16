package com.xdenside.dinosaurs.ranch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the dugout from {@code CanoeGeometry} (tools/dinos/canoe.py); the paddles dip while someone paddles. */
public class CanoeRenderer extends EntityRenderer<CanoeEntity, BoatRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(DinosaursMod.id("dugout_canoe"), "main");
    private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/dugout_canoe.png");

    /** Client wiring, called from the client entry point. */
    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, event ->
                event.registerLayerDefinition(LAYER, com.xdenside.dinosaurs.client.model.CanoeGeometry::create));
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> event.registerEntityRenderer(Ranch.CANOE.get(), CanoeRenderer::new));
    }

    public static class Model extends EntityModel<BoatRenderState> {
        private final ModelPart left;
        private final ModelPart right;

        public Model(ModelPart baked) {
            super(baked);
            left = baked.getChild("root").getChild("left_paddle");
            right = baked.getChild("root").getChild("right_paddle");
        }

        @Override
        public void setupAnim(BoatRenderState state) {
            super.setupAnim(state);
            paddle(left, state.rowingTimeLeft, 1);
            paddle(right, state.rowingTimeRight, -1);
        }

        /** At rest a paddle lies along the gunwale; paddling, it leans out over the side and sweeps back and forth. */
        private static void paddle(ModelPart paddle, float time, int side) {
            if (time == 0) {
                return;
            }
            paddle.zRot = side * (0.9F + Mth.cos(time) * 0.15F);
            paddle.xRot = -0.35F + Mth.sin(time) * 0.55F;
        }
    }

    private final Model model;

    public CanoeRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new Model(context.bakeLayer(LAYER));
        shadowRadius = 0.9F;
    }

    @Override
    public BoatRenderState createRenderState() {
        return new BoatRenderState();
    }

    @Override
    public void extractRenderState(CanoeEntity canoe, BoatRenderState state, float partialTicks) {
        super.extractRenderState(canoe, state, partialTicks);
        state.yRot = canoe.getYRot(partialTicks);
        state.hurtTime = canoe.getHurtTime() - partialTicks;
        state.hurtDir = canoe.getHurtDir();
        state.damageTime = Math.max(canoe.getDamage() - partialTicks, 0);
        state.bubbleAngle = canoe.getBubbleAngle(partialTicks);
        state.isUnderWater = canoe.isUnderWater();
        state.rowingTimeLeft = canoe.getRowingTime(0, partialTicks);
        state.rowingTimeRight = canoe.getRowingTime(1, partialTicks);
    }

    @Override
    public void submit(BoatRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        if (state.hurtTime > 0) {
            pose.rotateDegrees(Axis.ZP, Mth.sin(state.hurtTime) * state.hurtTime * state.damageTime / 10.0F * state.hurtDir);
        }
        if (!state.isUnderWater && !Mth.equal(state.bubbleAngle, 0)) {
            pose.rotate(new org.joml.Quaternionf().setAngleAxis(state.bubbleAngle * Mth.DEG_TO_RAD, 1, 0, 1));
        }
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        collector.submitModel(model, state, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
