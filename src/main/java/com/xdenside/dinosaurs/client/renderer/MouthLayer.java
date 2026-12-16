package com.xdenside.dinosaurs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xdenside.dinosaurs.client.model.Mouth;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** What a raptor or a Compsognathus carries between its teeth. */
final class MouthLayer<M extends EntityModel<HeavyRenderState>> extends RenderLayer<HeavyRenderState, M> {
    private final Mouth model;

    MouthLayer(RenderLayerParent<HeavyRenderState, M> renderer, Mouth model) {
        super(renderer);
        this.model = model;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, HeavyRenderState state, float yRot, float xRot) {
        if (state.carried.isEmpty()) {
            return;
        }
        pose.pushPose();
        model.toMouth(pose);
        // Hangs from its teeth, turned so that it shows from the side as well as from the front.
        pose.rotateDegrees(Axis.ZP, 180);
        pose.rotateDegrees(Axis.YP, 62);
        float size = model.carriedSize();
        pose.scale(size, size, size);
        state.carried.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
