package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.*;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Moves like the Ankylosaurus, with the spiked tail for a club; the little plates over its shoulders lean with each step. */
public class KentrosaurusModel extends AnkylosaurusModel {
    private final ModelPart[] plates;

    public KentrosaurusModel(ModelPart baked) {
        super(baked, new float[] {15, 7, 7}, new float[] {24, 11, 9}, 5, 7);       // same numbers as tools/dinos/kentrosaurus.py
        ModelPart[] on = {neck, neck, body, body};
        plates = new ModelPart[on.length];
        for (int i = 0; i < on.length; i++) {
            plates[i] = on[i].getChild("plate" + i);
        }
    }

    public static net.minecraft.client.model.geom.builders.LayerDefinition createBodyLayer() {
        return KentrosaurusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float spread = s.action == Action.WARN ? curve(s.actionTime, 0, 0, 8, 1, 38, 1, 48, 0) : 0;
        for (int i = 0; i < plates.length; i++) {
            plates[i].zRot += Mth.sin(s.gait * Mth.TWO_PI - i * 0.3F) * 0.04F * s.stride + (i % 2 == 0 ? -1 : 1) * rad(10) * spread;
        }
    }
}
