package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Pteranodon: long glides, a few deep beats, and a lean into every turn. */
public class PteranodonModel extends EntityModel<HeavyRenderState> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart[] left = new ModelPart[4];
    private final ModelPart[] right = new ModelPart[4];
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public PteranodonModel(ModelPart baked) {
        super(baked);
        body = baked.getChild("root").getChild("body");
        neck = body.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        tail = body.getChild("tail");
        wing(left, "left_wing");
        wing(right, "right_wing");
        leftLeg = body.getChild("left_leg");
        rightLeg = body.getChild("right_leg");
    }

    private void wing(ModelPart[] parts, String name) {
        ModelPart parent = body;
        for (int i = 0; i < parts.length; i++) {
            parent = parts[i] = parent.getChild(i == 0 ? name : name + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        return PteranodonGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float beat = s.gait * Mth.TWO_PI;
        float work = s.run;
        float dead = s.deathTime > 0 ? Math.min(1, s.deathTime / 8) : 0;

        // s.stride carries the climb here: nose up when rising, down in a dive.
        body.xRot -= s.stride * 1.1F;
        body.zRot += s.turn * 0.16F + Mth.sin(age * 0.03F) * 0.03F;
        body.y -= Mth.cos(beat) * 2.2F * work;
        neck.xRot += s.stride * 0.5F - Mth.cos(beat) * 0.05F * work;
        neck2.yRot -= s.turn * 0.05F;
        head.yRot -= s.turn * 0.05F - Mth.sin(age * 0.041F) * 0.12F;
        head.xRot += Mth.sin(age * 0.033F) * 0.05F;
        jaw.xRot += Math.max(0, Mth.sin(age * 0.023F) - 0.8F) * 0.9F;
        tail.xRot += Mth.sin(age * 0.06F) * 0.05F;
        leftLeg.xRot += Mth.sin(age * 0.05F) * 0.05F;
        rightLeg.xRot += Mth.sin(age * 0.05F + 1) * 0.05F;

        float flutter = Mth.sin(age * 0.31F) * 0.012F;
        float[] spread = {-7, 3, 4, 5};         // a gliding wing: up from the shoulder, drooping to the tip
        float[] swing = {30, 17, 13, 9};
        for (int i = 0; i < left.length; i++) {
            float up = rad(spread[i]) - Mth.sin(beat - i * 0.65F) * rad(swing[i]) * work + flutter * i;
            float sweep = rad(i == 0 ? 5 : i == 1 ? -9 : 6) * (1 + 0.6F * Math.max(0, Mth.cos(beat - 0.5F)) * work);
            up = Mth.lerp(dead, up, rad(i == 0 ? -25 : 20));
            left[i].zRot += up;
            right[i].zRot -= up;
            left[i].yRot -= sweep;
            right[i].yRot += sweep;
        }
    }
}
