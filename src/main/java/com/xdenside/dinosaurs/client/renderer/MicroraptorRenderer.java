package com.xdenside.dinosaurs.client.renderer;

import com.xdenside.dinosaurs.client.model.MicroraptorModel;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.MicroraptorEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The Microraptor: the model needs to know how far its wings are out. */
public class MicroraptorRenderer extends HeavyDinosaurRenderer<MicroraptorModel> {
    /** 0 folded, 1 gliding; eased so the wings open and fold over a few ticks. */
    private final Map<DinosaurEntity, Float> spread = new WeakHashMap<>();

    public static class State extends HeavyRenderState {
        public float glide;
    }

    public MicroraptorRenderer(EntityRendererProvider.Context context, MicroraptorModel model, Identifier texture, float shadow) {
        super(context, model, texture, shadow);
    }

    @Override
    public HeavyRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DinosaurEntity entity, HeavyRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        if (state instanceof State glider && entity instanceof MicroraptorEntity dino) {
            float was = spread.getOrDefault(entity, 0F);
            float now = Mth.approach(was, dino.gliding() ? 1 : 0, 0.08F);
            spread.put(entity, now);
            glider.glide = now;
        }
    }
}
