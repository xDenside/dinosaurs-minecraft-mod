package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Velociraptor: quick and bird-like, never quite still. */
public class VelociraptorModel extends EntityModel<HeavyRenderState> implements Mouth {
    private static final float HIP = 30;

    private final ModelPart hips;
    private final ModelPart torso;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] tail = new ModelPart[5];
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftForearm;
    private final ModelPart rightForearm;
    private final TheropodLeg left;
    private final TheropodLeg right;

    public VelociraptorModel(ModelPart baked) {
        super(baked);
        ModelPart root = baked.getChild("root");
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        neck = chest.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        ModelPart parent = hips;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        // Same numbers as tools/dinos/velociraptor.py.
        left = new TheropodLeg(root, "left", HIP, 13, 13, 9, 2.5F, 10, -24);
        right = new TheropodLeg(root, "right", HIP, 13, 13, 9, 2.5F, 10, -24);
    }

    public static LayerDefinition createBodyLayer() {
        return VelociraptorGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float breath = Mth.sin(age * 0.13F);

        if (s.baby > 0) {       // all head and feet
            size(head, 1 + 0.6F * s.baby);
            size(tail[0], 1 - 0.3F * s.baby);
            size(leftArm, 1 - 0.25F * s.baby);
            size(rightArm, 1 - 0.25F * s.baby);
        }
        float bob = (-Mth.cos(step * 2 - 0.6F) * Mth.lerp(s.run, 0.5F, 1.4F) - 0.8F) * walk - 3.5F * s.stalk + breath * 0.15F;
        hips.zRot += Mth.sin(step) * 0.04F * walk;
        hips.yRot += Mth.cos(step) * 0.06F * walk;
        hips.xRot += rad(4) * s.run * walk + rad(5) * s.stalk;
        torso.yRot -= Mth.cos(step) * 0.05F * walk;
        chest.xRot += breath * 0.012F;

        // A running raptor stretches out and keeps its head level; a calm one looks about in quick little turns.
        float low = Math.max(s.stalk, s.run * walk);
        neck.xRot += rad(24) * low + Mth.sin(step * 2 + 0.8F) * 0.05F * walk;
        neck2.xRot += rad(8) * low;
        head.xRot -= rad(37) * low + Mth.sin(step * 2 + 0.8F) * 0.05F * walk;
        float glance = Mth.sin(Mth.floor(age * 0.045F) * 12.9898F) * (1 - low);
        head.zRot += glance * 0.16F;
        head.yRot += glance * 0.22F;

        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.3F;
        neck2.yRot += yaw * 0.3F;
        head.yRot += yaw * 0.4F;
        head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.6F;
        float turn = Mth.clamp(s.turn, -12, 12) * Mth.DEG_TO_RAD;
        hips.zRot += turn * s.run * 0.8F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.08F - i * 0.7F) * 0.05F + Mth.cos(step - 0.5F - i * 0.65F) * 0.06F * walk - turn * (0.5F + i * 0.25F);
            tail[i].xRot += Mth.sin(step * 2 - i * 0.8F) * 0.02F * walk + Mth.sin(age * 0.07F - i) * 0.015F;
        }
        float twitch = Mth.sin(age * 0.2F) * 0.06F;
        leftArm.xRot += twitch + Mth.sin(step) * 0.1F * walk;
        rightArm.xRot += twitch * 0.7F - Mth.sin(step) * 0.1F * walk;
        jaw.xRot -= rad(6) * (1 - s.run);

        float t = s.actionTime;
        float tuck = 0;
        if (!s.carried.isEmpty()) {
            jaw.xRot += rad(16);
        }
        switch (s.action) {
            case CALL -> {
                float up = curve(t, 0, 0, 5, 1, 26, 1, 34, 0);
                float cry = curve(t, 4, 0, 7, 1, 11, 0.2F, 15, 0.2F, 18, 1, 24, 0);
                neck.xRot -= rad(14) * up + rad(6) * cry;
                head.xRot += rad(4) * up - rad(16) * cry;
                jaw.xRot += rad(32) * cry;
                chest.xRot -= rad(6) * up;
                tail[0].xRot -= rad(8) * cry;
            }
            case BITE -> {
                float back = curve(t, 0, 0, 3, 1, 6, 0);
                float snap = curve(t, 3, 0, 7, 1, 10, 0.9F, 17, 0);
                neck.xRot += rad(-14) * back + rad(26) * snap;
                head.xRot -= rad(20) * snap;
                jaw.xRot += rad(38) * curve(t, 0, 0, 4, 1, 6, 1, 7.5F, 0);
                head.zRot += curve(t, 7, 0, 9, 0.3F, 12, -0.25F, 16, 0);
            }
            case POUNCE -> {
                tuck = curve(t, 0, 0, 4, 1, 12, 1, 17, 0);
                hips.xRot -= rad(24) * tuck;
                neck.xRot += rad(14) * tuck;
                jaw.xRot += rad(34) * tuck;
                leftArm.xRot -= rad(70) * tuck;
                rightArm.xRot -= rad(70) * tuck;
                leftArm.zRot -= rad(18) * tuck;
                rightArm.zRot += rad(18) * tuck;
                leftForearm.xRot += rad(50) * tuck;
                rightForearm.xRot += rad(50) * tuck;
                tail[0].xRot += rad(14) * tuck;
            }
            case STUNNED -> head.zRot += Mth.sin(age * 0.6F) * 0.2F * curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
            default -> {}
        }

        hips.y -= bob;
        float down = com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity.footDown(s.run);
        left.pose(s.gait, HIP + bob, walk, s.run, down, 1, tuck);
        right.pose(s.gait + 0.5F, HIP + bob, walk, s.run, down, -1.5F, tuck * 0.9F);
    }

    /** Moves to the front of its jaws. */
    @Override
    public void toMouth(PoseStack pose) {
        root().getChild("root").translateAndRotate(pose);
        for (ModelPart part : new ModelPart[] {hips, torso, chest, neck, neck2, head}) {
            part.translateAndRotate(pose);
        }
        pose.translate(0, 9 / 16F, -13 / 16F);
    }
}
