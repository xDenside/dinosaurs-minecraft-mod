package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.*;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Moves like the Ankylosaurus, with spikes for a club. The plates lean with every step, spread when it is angry and grow with it. */
public class StegosaurusModel extends AnkylosaurusModel {
    private final ModelPart[] plates;

    public StegosaurusModel(ModelPart baked) {
        super(baked, new float[] {25, 11, 11}, new float[] {42, 20, 18}, 8, 10);       // same numbers as tools/dinos/stegosaurus.py
        ModelPart[] on = {neck, neck, body, body, body, body, tail[0], tail[0], tail[1], tail[2], tail[2]};
        plates = new ModelPart[on.length];
        for (int i = 0; i < on.length; i++) {
            plates[i] = on[i].getChild("plate" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        return StegosaurusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float spread = s.action == Action.WARN || s.action == Action.BRACE ? curve(s.actionTime, 0, 0, 8, 1, s.action == Action.WARN ? 38 : 80, 1, s.action == Action.WARN ? 48 : 90, 0) : 0;
        for (int i = 0; i < plates.length; i++) {
            plates[i].zRot += Mth.sin(s.gait * Mth.TWO_PI - i * 0.3F) * 0.04F * s.stride + (i % 2 == 0 ? -1 : 1) * rad(13) * spread;
            size(plates[i], 1 - 0.45F * s.baby);
        }
    }
}
