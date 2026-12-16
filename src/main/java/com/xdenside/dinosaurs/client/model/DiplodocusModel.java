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
 * Movement for the Diplodocus: a neck held out ahead that sways as it walks, a tail that trails in long slow waves,
 * a head that sweeps the ferns, and a whip at the end of the tail that cracks.
 */
public class DiplodocusModel extends EntityModel<HeavyRenderState> {
    /** Degrees added to each neck part, then the head, to bring the mouth down to the ground. */
    private static final float[] GRAZE = {16, 13, 12, 10, 8, 6, 14};
    /** The same, lower and further, for water. */
    private static final float[] DRINK = {20, 15, 13, 11, 9, 7, 18};

    private final ModelPart body;
    private final ModelPart[] neck = new ModelPart[6];
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart saddle;
    private final ModelPart[] tail = new ModelPart[8];
    private final QuadrupedLeg leftFront;
    private final QuadrupedLeg rightFront;
    private final QuadrupedLeg leftBack;
    private final QuadrupedLeg rightBack;

    public DiplodocusModel(ModelPart baked) {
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
        // Same numbers as tools/dinos/diplodocus.py.
        leftFront = new QuadrupedLeg(root, "left_front", 62, 30, 25, 7, 1);
        rightFront = new QuadrupedLeg(root, "right_front", 62, 30, 25, 7, 1);
        leftBack = new QuadrupedLeg(root, "left_back", 74, 36, 31, 8, -1);
        rightBack = new QuadrupedLeg(root, "right_back", 74, 36, 31, 8, -1);
    }

    public static LayerDefinition createBodyLayer() {
        return DiplodocusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;

        saddle.visible = s.saddled;
        if (s.baby > 0) {       // a short neck, a big head and a short tail
            size(neck[0], 1 - 0.3F * s.baby);
            size(head, 1 + 1.0F * s.baby);
            size(tail[0], 1 - 0.35F * s.baby);
        }

        float bob = Mth.sin(step * 2) * 1.2F * walk - 1.2F * walk + Mth.sin(age * 0.045F) * 0.4F;
        body.zRot += Mth.sin(step) * 0.025F * walk;
        body.yRot += Mth.cos(step) * 0.018F * walk;

        float yaw = Mth.clamp(s.yRot, -60, 60) * Mth.DEG_TO_RAD;
        float turn = s.turn * Mth.DEG_TO_RAD;
        for (int i = 0; i < neck.length; i++) {
            // The neck swings side to side against the step, so the head stays steady.
            neck[i].yRot += yaw * 0.11F + turn * 1.2F + Mth.sin(age * 0.02F - i * 0.45F) * 0.03F - Mth.cos(step - i * 0.35F) * 0.025F * walk;
            neck[i].xRot += Mth.sin(age * 0.03F - i * 0.5F) * 0.01F + Mth.sin(step * 2 - 0.6F - i * 0.4F) * 0.012F * walk;
        }
        head.yRot += yaw * 0.25F;
        head.xRot += Mth.sin(age * 0.03F + 1) * 0.04F;
        jaw.xRot += Math.max(0, Mth.sin(age * 0.012F) - 0.6F) * Mth.sin(age * 0.4F) * 0.2F;
        for (int i = 0; i < tail.length; i++) {
            float k = i / (float) (tail.length - 1);
            tail[i].yRot += Mth.sin(age * 0.028F - i * 0.55F) * (0.05F + 0.05F * k) + Mth.cos(step - i * 0.6F) * 0.035F * walk - turn * (0.9F + i * 0.3F);
            tail[i].xRot += Mth.sin(age * 0.022F - i * 0.8F) * 0.012F;
        }

        float t = s.actionTime;
        float rise = 0;
        switch (s.action) {
            case GRAZE -> {
                float down = curve(t, 0, 0, 26, 1, 88, 1, 110, 0);
                bend(GRAZE, down);
                for (int i = 2; i < neck.length; i++) {         // sweeping the ferns from side to side
                    neck[i].yRot += Mth.sin(t * 0.05F - i * 0.3F) * 0.08F * down;
                }
                head.xRot += Math.max(0, Mth.sin(t * 0.2F)) * 0.14F * down;        // stripping the fronds
                jaw.xRot += rad(8 + 8 * Mth.sin(t * 0.55F)) * down;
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
                float angle = rad(32) * up;
                bob -= 6 * crouch + 5 * land;
                // Rears round its hips, the tail on the ground like a third leg.
                body.xRot -= angle;
                body.y -= 26 * Mth.sin(angle);
                body.z += 26 * (1 - Mth.cos(angle));
                rise = 50 * Mth.sin(angle);
                neck[0].xRot += rad(14) * up - rad(8) * crouch + rad(14) * land;
                neck[1].xRot += rad(6) * up + rad(8) * land;
                head.xRot += rad(14) * up;
                jaw.xRot += rad(22) * curve(t, 10, 0, 18, 1, 34, 1, 44, 0);
                tail[0].xRot += rad(22) * up;
                tail[1].xRot += rad(10) * up;
                tail[2].xRot -= rad(6) * up;
            }
            case SWING -> {
                // Wind up to one side, then the lash runs down the tail and the tip snaps over to the other.
                float wind = curve(t, 0, 0, 9, 1, 13, 0);
                for (int i = 0; i < tail.length; i++) {
                    float lash = curve(t - i * 0.6F, 9, 0, 14, 1, 20, -0.25F, 28, 0);
                    tail[i].yRot += rad(-10 - i * 1.5F) * wind + rad(13 + i * 3) * lash;
                    tail[i].xRot -= rad(2) * lash;
                }
                body.yRot += rad(4) * (wind - curve(t, 9, 0, 14, 1, 28, 0));
                neck[0].yRot -= rad(6) * curve(t, 0, 0, 12, 1, 28, 0);
            }
            case WARN -> {
                float up = curve(t, 0, 0, 10, 1, 36, 1, 48, 0);
                neck[0].xRot -= rad(12) * up;
                neck[1].xRot -= rad(6) * up;
                head.xRot -= rad(10) * up;
            }
            case STUNNED -> {
                float down = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                neck[0].xRot += rad(14) * down;
                head.zRot += Mth.sin(age * 0.5F) * 0.15F * down;
            }
            default -> {}
        }

        body.y -= bob;
        float reach = Mth.lerp(s.run, 16, 21);
        leftFront.pose(s.gait + 0.22F, bob + rise, walk, s.run, reach, 1, rise * 1.3F);
        rightFront.pose(s.gait + 0.72F, bob + rise, walk, s.run, reach, 3, rise * 1.45F);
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
