package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Carnotaurus: horns down when it charges (the shared charge pose), a scrape and a toss of the head before it goes
 * (WARN), and a skid (STUNNED) leaning back hard with the tail up.
 */
public class CarnotaurusModel extends BipedModel {
    public static final Kind KIND = new Kind(CarnotaurusGeometry::create, 1, 36, 15, 15, 11, 3, 14, -22, 1.0F);

    private final ModelPart jaw;

    public CarnotaurusModel(ModelPart baked) {
        super(baked, KIND);
        jaw = head.getChild("jaw");
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        Action action = s.action;
        boolean own = action == Action.WARN || action == Action.STUNNED;
        if (own) {
            s.action = Action.NONE;
        }
        super.setupAnim(s);
        s.action = action;
        float t = s.actionTime;
        // The shared charge pose puts the head right down; this one runs with its horns forward instead.
        neck.xRot -= rad(16) * s.charge;
        neck2.xRot -= rad(6) * s.charge;
        head.xRot -= rad(26) * s.charge;
        if (action == Action.WARN) {            // horns low, a toss of the head, a bellow
            float low = curve(t, 0, 0, 6, 1, 40, 1, 48, 0);
            float toss = Math.max(0, Mth.sin(t * 0.45F)) * low;
            neck.xRot += rad(22) * low - rad(16) * toss;
            head.xRot += rad(12) * low;
            head.zRot += Mth.sin(t * 0.45F) * 0.12F * low;
            hips.xRot += rad(5) * low;
            hips.y += 1.5F * Mth.abs(Mth.sin(t * 0.45F)) * low;
            jaw.xRot += rad(26) * curve(t, 4, 0, 9, 1, 30, 0.7F, 40, 0);
        } else if (action == Action.STUNNED) {  // feet dug in, leaning right back
            float skid = curve(t, 0, 1, 14, 1, 30, 0.4F, 44, 0);
            hips.xRot -= rad(16) * skid;
            neck.xRot -= rad(10) * skid;
            head.xRot += rad(8) * skid;
            head.zRot += Mth.sin(s.ageInTicks * 0.6F) * 0.08F * skid;
            hips.y += 3 * skid;
        }
    }
}
