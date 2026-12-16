package com.xdenside.dinosaurs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Predicate;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** A texture painted over the animal's own body while a flag is set: an alpha's scars, the saddlebags. */
final class FlagLayer<M extends EntityModel<HeavyRenderState>> extends RenderLayer<HeavyRenderState, M> {
    private final Identifier texture;
    private final Predicate<HeavyRenderState> on;
    /** Drawn after the layers with a lower order where they cover the same faces. */
    private final int order;

    FlagLayer(RenderLayerParent<HeavyRenderState, M> renderer, Identifier texture, int order, Predicate<HeavyRenderState> on) {
        super(renderer);
        this.texture = texture;
        this.order = order;
        this.on = on;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, HeavyRenderState state, float yRot, float xRot) {
        if (on.test(state) && !state.isInvisible) {
            renderColoredCutoutModel(getParentModel(), texture, pose, collector, light, state, -1, order);
        }
    }
}
