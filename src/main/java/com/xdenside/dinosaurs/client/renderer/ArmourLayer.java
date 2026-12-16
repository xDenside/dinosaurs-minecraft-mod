package com.xdenside.dinosaurs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** The one dinosaur armour: bone plates over each animal's own back, neck and tail, so it takes every body's shape. */
final class ArmourLayer<M extends EntityModel<HeavyRenderState>> extends RenderLayer<HeavyRenderState, M> {
    private final Identifier texture;

    ArmourLayer(RenderLayerParent<HeavyRenderState, M> renderer, Identifier texture) {
        super(renderer);
        this.texture = texture;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, HeavyRenderState state, float yRot, float xRot) {
        if (state.armoured && !state.isInvisible) {
            renderColoredCutoutModel(getParentModel(), texture, pose, collector, light, state, -1, 2);      // over an alpha's scars
        }
    }
}
