package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * Movement for the Sarcosuchus: a low walk with the legs out to the sides and the whole body swinging like a snake, the
 * jaws left open while it lies still, a snap, and the roll with something in its jaws. Shapes: {@link SarcosuchusGeometry}.
 */
public class SarcosuchusModel extends EntityModel<HeavyRenderState> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] tail = new ModelPart[6];
    private final ModelPart[][] legs = new ModelPart[4][];
    /** Phase of each leg in the stride: left front, right front, left back, right back. Diagonals move together. */
    private static final float[] PHASE = {0, 0.5F, 0.5F, 0};

    public SarcosuchusModel(ModelPart baked) {
        super(baked);
        body = baked.getChild("root").getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        ModelPart parent = body;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        String[] names = {"left_front", "right_front", "left_back", "right_back"};
        for (int i = 0; i < 4; i++) {
            ModelPart upper = body.getChild(names[i]);
            ModelPart lower = upper.getChild(names[i] + "_low");
            legs[i] = new ModelPart[] {upper, lower, lower.getChild(names[i] + "_foot")};
        }
    }

    public static LayerDefinition createBodyLayer() {
        return SarcosuchusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        if (s.baby > 0) {
            size(head, 1 + 0.4F * s.baby);
        }

        // The body bends from side to side as it walks; the tail carries the wave on.
        float bend = Mth.sin(step) * walk;
        body.yRot += bend * 0.07F;
        neck.yRot -= bend * 0.06F;
        head.yRot -= bend * 0.04F;
        body.y -= Mth.abs(Mth.sin(step)) * 0.4F * walk - 0.3F * walk;
        float turn = Mth.clamp(s.turn, -8, 8) * Mth.DEG_TO_RAD;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(step - 1 - i * 0.8F) * (0.1F + i * 0.03F) * walk + Mth.sin(age * 0.03F - i * 0.6F) * 0.035F - turn * (0.5F + i * 0.3F);
        }
        float yaw = Mth.clamp(s.yRot, -20, 20) * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.5F;
        head.yRot += yaw * 0.5F;

        for (int i = 0; i < 4; i++) {
            float p = (s.gait + PHASE[i]) * Mth.TWO_PI;
            float side = i % 2 == 0 ? 1 : -1;
            ModelPart upper = legs[i][0];
            upper.yRot += side * Mth.sin(p) * 0.5F * walk * (i < 2 ? 1 : -1);
            upper.zRot += side * Math.max(0, Mth.cos(p)) * 0.35F * walk;      // lifted on the way forward
            legs[i][1].zRot -= side * Math.max(0, Mth.cos(p)) * 0.25F * walk;
        }

        // Lying still it leaves its jaws open in the sun, now and then.
        float rest = 1 - walk;
        float gape = Mth.clamp(Mth.sin(age * 0.008F + s.yRot * 0.001F) * 3 - 1.6F, 0, 1) * rest;
        jaw.xRot += rad(28) * gape;
        head.xRot -= rad(4) * gape;

        float t = s.actionTime;
        switch (s.action) {
            case BITE -> {
                float open = curve(t, 0, 0, 3, 1, 5, 1, 7, 0);
                head.xRot -= rad(16) * open;
                jaw.xRot += rad(44) * open;
                float lunge = curve(t, 0, 0, 4, 1, 10, 0.4F, 20, 0);
                body.z -= 6 * lunge;
                neck.xRot -= rad(6) * lunge;
            }
            case ROLL -> {
                float spin = curve(t, 0, 0, 34, 1, 40, 1);
                body.zRot += spin * Mth.TWO_PI * 2;
                jaw.xRot += rad(6) * (1 - spin);
                for (ModelPart[] leg : legs) {
                    leg[0].zRot *= 0.4F;      // legs tucked in to roll
                }
            }
            case WARN -> jaw.xRot += rad(36) * curve(t, 0, 0, 6, 1, 36, 1, 46, 0);
            case STUNNED -> head.zRot += Mth.sin(age * 0.6F) * 0.15F * curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
            default -> {}
        }
    }
}
