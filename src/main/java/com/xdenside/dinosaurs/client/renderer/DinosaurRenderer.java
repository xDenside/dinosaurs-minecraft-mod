package com.xdenside.dinosaurs.client.renderer;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * One generic renderer for all dinosaurs: the model and texture are passed in per species.
 * Phase 1 swaps the hand-written models for Blockbench models with keyframed animations.
 */
public class DinosaurRenderer<M extends EntityModel<LivingEntityRenderState>>
        extends MobRenderer<DinosaurEntity, LivingEntityRenderState, M> {
    private final Identifier texture;

    public DinosaurRenderer(EntityRendererProvider.Context context, M model, Identifier texture, float shadowRadius) {
        super(context, model, shadowRadius);
        this.texture = texture;
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return texture;
    }
}
