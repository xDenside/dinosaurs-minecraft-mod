package com.xdenside.dinosaurs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.client.model.TroodonModel;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.TroodonEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** The Troodon: its big eyes shine in the dark, like a spider's, while it is awake at night. */
public class TroodonRenderer extends HeavyDinosaurRenderer<TroodonModel> {
    public static final Identifier EYES = DinosaursMod.id("textures/entity/troodon_eyes.png");

    /** What the model and the eyes need besides the usual. */
    public static class State extends HeavyRenderState {
        public boolean napping;
        public boolean shining;
    }

    public TroodonRenderer(EntityRendererProvider.Context context, TroodonModel model, Identifier texture, float shadow) {
        super(context, model, texture, shadow);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void submit(PoseStack pose, SubmitNodeCollector collector, int light, HeavyRenderState state, float yRot, float xRot) {
                if (state instanceof State troodon && troodon.shining && !state.isInvisible) {
                    collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(EYES), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
                }
            }
        });
    }

    @Override
    public HeavyRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DinosaurEntity entity, HeavyRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        if (state instanceof State troodon && entity instanceof TroodonEntity dino) {
            troodon.napping = dino.napping();
            troodon.shining = !dino.napping() && dino.level().isDarkOutside() && dino.deathTime == 0;
        }
    }
}
