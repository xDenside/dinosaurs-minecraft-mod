package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Parasaurolophus: walks on four legs, rises onto two to run. */
public class ParasaurolophusModel extends EntityModel<HeavyRenderState> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart crest;
    private final ModelPart saddle;
    private final ModelPart[] tail = new ModelPart[5];
    private final QuadrupedLeg leftFront;
    private final QuadrupedLeg rightFront;
    private final QuadrupedLeg leftBack;
    private final QuadrupedLeg rightBack;

    public ParasaurolophusModel(ModelPart baked) {
        super(baked);
        ModelPart root = baked.getChild("root");
        body = root.getChild("body");
        neck = body.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        crest = head.getChild("crest1");
        saddle = body.getChild("saddle");
        ModelPart parent = body;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        // Same numbers as tools/dinos/parasaurolophus.py.
        leftFront = new QuadrupedLeg(root, "left_front", 35, 17, 16, 3, 1);
        rightFront = new QuadrupedLeg(root, "right_front", 35, 17, 16, 3, 1);
        leftBack = new QuadrupedLeg(root, "left_back", 46, 23, 22, 4, -1);
        rightBack = new QuadrupedLeg(root, "right_back", 46, 23, 22, 4, -1);
    }

    public static LayerDefinition createBodyLayer() {
        return ParasaurolophusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float breath = Mth.sin(age * 0.07F);
        float upright = s.run * walk;

        saddle.visible = s.saddled;
        if (s.baby > 0) {       // a round head with only a bump of a crest
            size(head, 1 + 0.5F * s.baby);
            size(crest, 1 - 0.7F * s.baby);
            size(tail[0], 1 - 0.15F * s.baby);
        }

        float bob = Mth.sin(step * 2) * Mth.lerp(s.run, 0.6F, 1.8F) * walk - 1.2F * walk + breath * 0.2F;
        body.zRot += Mth.sin(step) * 0.03F * walk;
        body.yRot += Mth.cos(step) * 0.04F * walk;
        body.xRot += Mth.sin(step * 2 + 0.7F) * 0.02F * walk - rad(9) * upright;
        neck.xRot += breath * 0.015F + Mth.sin(step * 2 - 0.5F) * 0.05F * walk + rad(14) * upright;
        neck2.xRot += rad(6) * upright;
        head.xRot -= Mth.sin(step * 2 - 0.9F) * 0.05F * walk + rad(9) * upright;

        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.3F;
        neck2.yRot += yaw * 0.25F;
        head.yRot += yaw * 0.35F;
        head.xRot += Mth.clamp(s.xRot, -25, 25) * Mth.DEG_TO_RAD * 0.5F;
        head.zRot += Mth.sin(age * 0.023F) * 0.04F;
        float turn = s.turn * Mth.DEG_TO_RAD;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.05F - i * 0.7F) * 0.05F + Mth.cos(step - i * 0.6F) * 0.05F * walk - turn * (1 + i * 0.5F);
            tail[i].xRot += Mth.sin(age * 0.037F - i) * 0.015F + (i == 0 ? rad(8) * upright : 0);
        }

        float t = s.actionTime;
        float kneel = 0;
        switch (s.action) {
            case GRAZE -> {
                kneel = curve(t, 0, 0, 16, 1, 94, 1, 110, 0);
                neck.yRot += Mth.sin(t * 0.06F) * 0.2F * kneel;
                neck.xRot -= Math.max(0, Mth.sin(t * 0.26F)) * 0.08F * kneel;
                jaw.xRot += rad(6 + 6 * Mth.sin(t * 0.8F)) * kneel;
            }
            case DRINK -> {
                kneel = curve(t, 0, 0, 22, 1, 98, 1, 119, 0);
                jaw.xRot += rad(3 + 3 * Mth.sin(t * 0.6F)) * kneel;
            }
            case WARN -> {
                // Head up, chest out: the call comes through the crest.
                float call = curve(t, 0, 0, 6, 1, 34, 1, 48, 0);
                neck.xRot -= rad(10) * call;
                neck2.xRot -= rad(6) * call;
                head.xRot -= rad(6) * call - Mth.sin(age * 1.9F) * 0.012F * call;
                head.yRot += Mth.sin(t * 0.14F) * 0.25F * call;
                jaw.xRot += rad(20) * curve(t, 3, 0, 8, 1, 28, 1, 36, 0);
            }
            case STUNNED -> {
                float down = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                head.zRot += Mth.sin(age * 0.6F) * 0.2F * down;
            }
            default -> {}
        }
        body.xRot += rad(16) * kneel;
        neck.xRot += rad(52) * kneel;
        neck2.xRot += rad(34) * kneel;
        head.xRot -= rad(45) * kneel;

        body.y -= bob;
        float reach = Mth.lerp(s.run, 12, 21);
        float front = Math.min(reach, 13) * (1 - upright * 0.7F);
        float tuck = upright * 9;
        leftFront.pose(s.gait + 0.28F, bob - 6 * kneel + 4 * upright, walk, s.run, front, 1, tuck);
        rightFront.pose(s.gait + 0.78F, bob - 6 * kneel + 4 * upright, walk, s.run, front, -1, tuck);
        leftBack.pose(s.gait, bob, walk, s.run, reach, 4, 0);
        rightBack.pose(s.gait + 0.5F, bob, walk, s.run, reach, 1.5F, 0);
    }
}
