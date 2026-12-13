package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Brachiosaurus: slow, heavy, with waves that take their time to travel up the neck and down the tail. */
public class BrachiosaurusModel extends EntityModel<HeavyRenderState> {
    /** Degrees added to each neck part, then the head, to bring the mouth from the sky to the ground. */
    private static final float[] DRINK = {60, 35, 20, 2, -13, -23, -33};
    /** The same for stretching up into a treetop. */
    private static final float[] BROWSE = {-6, -5, -2, 0, 4, 2, 4};

    private final ModelPart body;
    private final ModelPart[] neck = new ModelPart[6];
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart saddle;
    private final ModelPart[] tail = new ModelPart[6];
    private final QuadrupedLeg leftFront;
    private final QuadrupedLeg rightFront;
    private final QuadrupedLeg leftBack;
    private final QuadrupedLeg rightBack;

    public BrachiosaurusModel(ModelPart baked) {
        super(baked);
        ModelPart root = baked.getChild("root");
        body = root.getChild("body");
        ModelPart parent = body;
        for (int i = 0; i < neck.length; i++) {
            parent = neck[i] = parent.getChild("neck" + (i + 1));
        }
        head = parent.getChild("head");
        jaw = head.getChild("jaw");
        saddle = body.getChild("saddle");
        parent = body;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        // Same numbers as tools/dinos/brachiosaurus.py.
        leftFront = new QuadrupedLeg(root, "left_front", 88, 43, 38, 8, 1);
        rightFront = new QuadrupedLeg(root, "right_front", 88, 43, 38, 8, 1);
        leftBack = new QuadrupedLeg(root, "left_back", 76, 39, 33, 7, -1);
        rightBack = new QuadrupedLeg(root, "right_back", 76, 39, 33, 7, -1);
    }

    public static LayerDefinition createBodyLayer() {
        return BrachiosaurusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;

        saddle.visible = s.saddled;
        if (s.baby > 0) {       // a short neck, a big head and hardly any tail
            size(neck[0], 1 - 0.28F * s.baby);
            size(head, 1 + 1.1F * s.baby);
            size(tail[0], 1 - 0.3F * s.baby);
        }

        float bob = Mth.sin(step * 2) * 1.4F * walk - 1.5F * walk + Mth.sin(age * 0.04F) * 0.5F;
        body.zRot += Mth.sin(step) * 0.028F * walk;
        body.yRot += Mth.cos(step) * 0.02F * walk;

        float yaw = Mth.clamp(s.yRot, -60, 60) * Mth.DEG_TO_RAD;
        float turn = s.turn * Mth.DEG_TO_RAD;
        for (int i = 0; i < neck.length; i++) {
            neck[i].xRot += Mth.sin(age * 0.028F - i * 0.5F) * 0.012F + Mth.sin(step * 2 - 0.6F - i * 0.45F) * 0.013F * walk;
            neck[i].yRot += yaw * 0.1F + turn * 1.3F + Mth.sin(age * 0.017F - i * 0.4F) * 0.025F;
        }
        head.yRot += yaw * 0.25F;
        head.xRot += Mth.sin(age * 0.028F + 1) * 0.04F;
        jaw.xRot += Math.max(0, Mth.sin(age * 0.011F) - 0.6F) * Mth.sin(age * 0.35F) * 0.2F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.03F - i * 0.6F) * 0.06F + Mth.cos(step - i * 0.6F) * 0.04F * walk - turn * (1 + i * 0.4F);
            tail[i].xRot += Mth.sin(age * 0.023F - i) * 0.015F;
        }

        float t = s.actionTime;
        float rise = 0;
        switch (s.action) {
            case GRAZE -> {
                float up = curve(t, 0, 0, 24, 1, 88, 1, 110, 0);
                bend(BROWSE, up);
                for (ModelPart part : neck) {
                    part.yRot += Mth.sin(t * 0.045F) * 0.07F * up;
                }
                head.zRot += Mth.sin(t * 0.17F) * 0.1F * up;
                head.xRot -= Math.max(0, Mth.sin(t * 0.17F)) * 0.16F * up;      // pulling leaves off a branch
                jaw.xRot += rad(9 + 9 * Mth.sin(t * 0.5F)) * up;
            }
            case DRINK -> {
                float down = curve(t, 0, 0, 34, 1, 88, 1, 119, 0);
                bend(DRINK, down);
                jaw.xRot += rad(4 + 4 * Mth.sin(t * 0.5F)) * down;
            }
            case STOMP -> {
                float crouch = curve(t, 0, 0, 8, 1, 14, 0);
                float up = curve(t, 8, 0, 25, 1, 29, 1, 34, 0);
                float land = curve(t, 33, 0, 36, 1, 52, 0);
                float angle = rad(26) * up;
                bob -= 7 * crouch + 5 * land;
                // Rears round its hind legs: the shoulders climb, the hips stay.
                body.xRot -= angle;
                body.y -= 26 * Mth.sin(angle);
                body.z += 26 * (1 - Mth.cos(angle));
                rise = 52 * Mth.sin(angle);
                neck[0].xRot += rad(12) * up - rad(8) * crouch + rad(16) * land;
                neck[1].xRot += rad(8) * up + rad(10) * land;
                head.xRot += rad(10) * up;
                jaw.xRot += rad(24) * curve(t, 10, 0, 18, 1, 34, 1, 44, 0);
                tail[0].xRot += rad(16) * up;
                tail[1].xRot += rad(7) * up;
            }
            case STUNNED -> {
                float down = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                neck[0].xRot += rad(18) * down;
                head.zRot += Mth.sin(age * 0.5F) * 0.15F * down;
            }
            default -> {}
        }

        body.y -= bob;
        float reach = Mth.lerp(s.run, 21, 26);
        leftFront.pose(s.gait + 0.22F, bob + rise, walk, s.run, reach, 1, rise * 1.35F);
        rightFront.pose(s.gait + 0.72F, bob + rise, walk, s.run, reach, 3, rise * 1.5F);
        leftBack.pose(s.gait, bob, walk, s.run, reach, 4, 0);
        rightBack.pose(s.gait + 0.5F, bob, walk, s.run, reach, 0, 0);
    }

    private void bend(float[] degrees, float amount) {
        for (int i = 0; i < neck.length; i++) {
            neck[i].xRot += rad(degrees[i]) * amount;
        }
        head.xRot += rad(degrees[neck.length]) * amount;
    }
}
