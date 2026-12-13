package com.xdenside.dinosaurs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** The dyed part of a saddle blanket, over the undyed one. */
final class ClothLayer<M extends EntityModel<HeavyRenderState>> extends RenderLayer<HeavyRenderState, M> {
    private final Identifier texture;

    ClothLayer(RenderLayerParent<HeavyRenderState, M> renderer, Identifier texture) {
        super(renderer);
        this.texture = texture;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, HeavyRenderState state, float yRot, float xRot) {
        if (state.saddled && state.cloth != CompanionEntity.UNDYED && !state.isInvisible) {
            renderColoredCutoutModel(getParentModel(), texture, pose, collector, light, state, ARGB.opaque(state.cloth), 1);
        }
    }
}
