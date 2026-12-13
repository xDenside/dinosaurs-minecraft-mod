package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Gallimimus: an ostrich with a tail. The head stays still while the body runs on below it. */
public class GallimimusModel extends EntityModel<HeavyRenderState> {
    private static final float HIP = 38;

    private final ModelPart hips;
    private final ModelPart torso;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart neck3;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart saddle;
    private final ModelPart[] tail = new ModelPart[4];
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftForearm;
    private final ModelPart rightForearm;
    private final TheropodLeg left;
    private final TheropodLeg right;

    public GallimimusModel(ModelPart baked) {
        super(baked);
        ModelPart root = baked.getChild("root");
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        saddle = torso.getChild("saddle");
        chest = torso.getChild("chest");
        neck = chest.getChild("neck");
        neck2 = neck.getChild("neck2");
        neck3 = neck2.getChild("neck3");
        head = neck3.getChild("head");
        jaw = head.getChild("jaw");
        ModelPart parent = hips;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        // Same numbers as tools/dinos/gallimimus.py.
        left = new TheropodLeg(root, "left", HIP, 14, 18, 14, 2.5F, 15, -18);
        right = new TheropodLeg(root, "right", HIP, 14, 18, 14, 2.5F, 15, -18);
    }

    public static LayerDefinition createBodyLayer() {
        return GallimimusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float fast = s.run * walk;
        float breath = Mth.sin(age * 0.1F);

        saddle.visible = s.saddled;
        if (s.baby > 0) {       // big eyes on a short neck, hardly any wing
            size(head, 1 + 0.55F * s.baby);
            size(neck, 1 - 0.15F * s.baby);
            size(leftArm, 1 - 0.35F * s.baby);
            size(rightArm, 1 - 0.35F * s.baby);
            size(tail[0], 1 - 0.35F * s.baby);
        }

        float bob = (-Mth.cos(step * 2 - 0.6F) * Mth.lerp(s.run, 0.7F, 1.9F) - 1) * walk + breath * 0.15F;
        hips.zRot += Mth.sin(step) * 0.035F * walk;
        hips.yRot += Mth.cos(step) * 0.05F * walk;
        torso.yRot -= Mth.cos(step) * 0.05F * walk;
        chest.xRot += breath * 0.012F;

        // Walking, the neck pumps once for each step, like a hen; running, it leans into the wind and the head floats.
        float pump = Mth.sin(step * 2 + 0.8F) * walk * (1 - s.run);
        neck.xRot += rad(15) * fast + 0.13F * pump;
        neck2.xRot += rad(9) * fast + 0.06F * pump;
        neck3.xRot -= 0.06F * pump;
        head.xRot -= rad(24) * fast + 0.13F * pump;
        neck.xRot += Mth.cos(step * 2 - 0.6F) * 0.05F * fast;
        head.xRot -= Mth.cos(step * 2 - 0.6F) * 0.05F * fast;

        // Out of its rider's sight.
        neck.xRot += rad(24) * s.ridden;
        neck2.xRot += rad(14) * s.ridden * (1 - 0.6F * fast);
        head.xRot -= rad(38) * s.ridden - rad(8) * s.ridden * fast;

        // Standing, it looks about in quick little turns.
        float glance = Mth.sin(Mth.floor(age * 0.035F) * 12.9898F) * (1 - walk);
        head.yRot += glance * 0.35F;
        head.zRot += glance * 0.1F;
        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.25F;
        neck2.yRot += yaw * 0.25F;
        neck3.yRot += yaw * 0.2F;
        head.yRot += yaw * 0.3F;
        head.xRot += Mth.clamp(s.xRot, -30, 30) * Mth.DEG_TO_RAD * 0.5F;

        float turn = Mth.clamp(s.turn, -12, 12) * Mth.DEG_TO_RAD;
        hips.zRot += turn * s.run * 1.1F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.06F - i * 0.7F) * 0.05F + Mth.cos(step - 0.5F - i * 0.65F) * 0.05F * walk - turn * (0.7F + i * 0.4F);
            tail[i].xRot += Mth.sin(step * 2 - i * 0.8F) * 0.025F * walk + Mth.sin(age * 0.05F - i) * 0.015F;
        }
        // The wing on the inside of a turn comes out, as a brake.
        float ruffle = Mth.sin(age * 0.9F) * 0.05F * fast;
        wing(leftArm, leftForearm, -1, Math.max(0, turn) * 3.2F * s.run + rad(7) * fast + ruffle);
        wing(rightArm, rightForearm, 1, Math.max(0, -turn) * 3.2F * s.run + rad(7) * fast - ruffle);

        float t = s.actionTime;
        float bow = 0;
        float kick = 0;
        switch (s.action) {
            case GRAZE -> {
                bow = curve(t, 0, 0, 12, 1, 98, 1, 110, 0);
                float peck = Math.max(0, Mth.sin(t * 0.42F)) * bow;
                neck.xRot -= 0.16F * peck;
                head.xRot += 0.1F * peck;
                neck.yRot += Mth.sin(t * 0.06F) * 0.3F * bow;
                jaw.xRot += rad(10) * peck;
            }
            case DRINK -> {
                bow = curve(t, 0, 0, 16, 1, 48, 1, 58, 0.1F, 72, 0.1F, 82, 1, 106, 1, 119, 0);      // birds lift their heads to swallow
                jaw.xRot += rad(4 + 4 * Mth.sin(t * 0.6F)) * bow;
                head.xRot -= rad(26) * curve(t, 54, 0, 62, 1, 70, 1, 76, 0);
            }
            case WARN -> {
                float up = curve(t, 0, 0, 5, 1, 36, 1, 48, 0);
                neck.xRot -= rad(8) * up;
                neck2.xRot -= rad(10) * up;
                head.xRot += rad(14) * up;
                head.yRot += Mth.sin(Mth.floor(t * 0.16F) * 2.1F) * 0.6F * up;
                jaw.xRot += rad(22) * curve(t, 3, 0, 5, 1, 10, 0.2F, 14, 1, 20, 0);
                wing(leftArm, leftForearm, -1, rad(26) * up);
                wing(rightArm, rightForearm, 1, rad(26) * up);
            }
            case KICK -> {
                kick = curve(t, 0, 0, 5, 1, 8, 1, 14, 0);
                hips.xRot -= rad(17) * kick;
                neck.xRot += rad(10) * kick;
                tail[0].xRot += rad(12) * kick;
                wing(leftArm, leftForearm, -1, rad(40) * kick);
                wing(rightArm, rightForearm, 1, rad(40) * kick);
            }
            case STUNNED -> head.zRot += Mth.sin(age * 0.6F) * 0.2F * curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
            default -> {}
        }
        hips.xRot += rad(20) * bow;
        neck.xRot += rad(56) * bow;
        neck2.xRot += rad(52) * bow;
        neck3.xRot -= rad(16) * bow;
        head.xRot -= rad(74) * bow;

        hips.y -= bob - 3 * bow;
        float down = PackHunterEntity.footDown(s.run);
        left.pose(s.gait, HIP + bob - 3 * bow, walk, s.run, down, 2 - 4 * bow, 0);
        right.pose(s.gait + 0.5F, HIP + bob - 3 * bow, walk, s.run, down, -2 - 3 * bow, kick);
    }

    private static void wing(ModelPart arm, ModelPart forearm, int side, float out) {
        arm.zRot += side * out;
        arm.xRot += out * 0.4F;
        forearm.xRot += out * 0.9F;
    }
}
