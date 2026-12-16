package com.xdenside.dinosaurs.cart;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.client.ModModelLayers;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Draws the cart; the wheels turn with the ground it covers. */
public class CartRenderer extends EntityRenderer<CartEntity, CartRenderer.State> {
    private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/cart.png");

    public static class State extends EntityRenderState {
        public float yRot;
        public float wheel;
        public float hurt;
        public int hurtDir;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart left;
        private final ModelPart right;

        public Model(ModelPart baked) {
            super(baked);
            left = baked.getChild("root").getChild("left_wheel");
            right = baked.getChild("root").getChild("right_wheel");
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            left.xRot = -state.wheel;
            right.xRot = -state.wheel;
        }
    }

    /** Built at the size of a farm cart; a grown Triceratops needs one nearly twice as big. */
    public static final float SCALE = 1.8F;
    private final Model model;

    public CartRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new Model(context.bakeLayer(ModModelLayers.CART));
        shadowRadius = 1.5F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CartEntity cart, State state, float partialTicks) {
        super.extractRenderState(cart, state, partialTicks);
        state.yRot = cart.getYRot(partialTicks);
        state.wheel = Mth.lerp(partialTicks, cart.wheelO, cart.wheel);
        state.hurt = cart.getHurtTime() - partialTicks;
        state.hurtDir = cart.getHurtDir();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        if (state.hurt > 0) {
            pose.rotateDegrees(Axis.ZP, Mth.sin(state.hurt) * state.hurt * 0.4F * state.hurtDir);
        }
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0, -1.501F, 0);
        collector.submitModel(model, state, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
