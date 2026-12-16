package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * Movement for the Compsognathus: a nervous little runner. Standing, the head snaps from one thing to the next like a bird's;
 * running, the legs blur and the long tail streams out behind. Built at twice its size and shrunk here.
 */
public class CompsognathusModel extends EntityModel<HeavyRenderState> implements Mouth {
    /** The model is drawn at this share of the size it was built at. */
    public static final float SIZE = 0.5F;
    private static final float HIP = 18;

    private final ModelPart root;
    private final ModelPart hips;
    private final ModelPart torso;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] tail = new ModelPart[6];
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final TheropodLeg left;
    private final TheropodLeg right;

    public CompsognathusModel(ModelPart baked) {
        super(baked);
        root = baked.getChild("root");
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
        // Same numbers as tools/dinos/compsognathus.py.
        left = new TheropodLeg(root, "left", HIP, 7, 8, 6, 1, 7, -22);
        right = new TheropodLeg(root, "right", HIP, 7, 8, 6, 1, 7, -22);
    }

    public static LayerDefinition createBodyLayer() {
        return CompsognathusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        size(root, SIZE);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float fast = s.run * walk;
        float breath = Mth.sin(age * 0.25F);
        if (s.baby > 0) {
            size(head, 1 + 0.5F * s.baby);
            size(tail[0], 1 - 0.3F * s.baby);
        }

        float bob = (-Mth.cos(step * 2 - 0.6F) * Mth.lerp(s.run, 0.6F, 1.4F) - 0.6F) * walk + breath * 0.12F;
        hips.zRot += Mth.sin(step) * 0.05F * walk;
        hips.xRot += rad(8) * fast;
        chest.xRot += breath * 0.02F;

        // Running it stretches out flat, neck and tail in one line.
        neck.xRot += rad(22) * fast;
        neck2.xRot += rad(10) * fast;
        head.xRot -= rad(30) * fast;
        float pump = Mth.sin(step * 2 + 0.8F) * walk * (1 - s.run);
        neck.xRot += 0.12F * pump;
        head.xRot -= 0.12F * pump;

        // Standing, the head snaps from one thing to the next and holds there.
        float beat = age * 0.09F + s.yRot * 0.01F;
        int k = Mth.floor(beat);
        float into = Mth.clamp((beat - k) * 7, 0, 1);
        float from = Mth.sin(k * 12.9898F) * 0.9F;
        float to = Mth.sin((k + 1) * 12.9898F) * 0.9F;
        float glance = Mth.lerp(into * into * (3 - 2 * into), from, to) * (1 - walk);
        float tilt = Mth.sin((k + 1) * 78.233F) * (1 - walk);
        head.yRot += glance * 0.6F;
        neck2.yRot += glance * 0.25F;
        head.zRot += tilt * 0.3F;
        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.3F;
        neck2.yRot += yaw * 0.3F;
        head.yRot += yaw * 0.35F;
        head.xRot += Mth.clamp(s.xRot, -30, 30) * Mth.DEG_TO_RAD * 0.5F;

        float turn = Mth.clamp(s.turn, -12, 12) * Mth.DEG_TO_RAD;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.12F - i * 0.7F) * 0.06F + Mth.cos(step - 0.5F - i * 0.65F) * 0.07F * walk - turn * (0.5F + i * 0.3F);
            tail[i].xRot += Mth.sin(step * 2 - i * 0.8F) * 0.03F * walk + Mth.sin(age * 0.09F - i) * 0.02F - rad(2) * fast;
        }
        float twitch = Mth.sin(age * 0.3F) * 0.08F;
        leftArm.xRot += twitch + Mth.sin(step) * 0.15F * walk;
        rightArm.xRot += twitch * 0.7F - Mth.sin(step) * 0.15F * walk;

        if (!s.carried.isEmpty()) {
            jaw.xRot += rad(20);
        }
        float t = s.actionTime;
        float bow = 0;
        switch (s.action) {
            case GRAZE -> {      // quick pecks at something on the ground
                bow = curve(t, 0, 0, 6, 1, 100, 1, 110, 0);
                float peck = Math.max(0, Mth.sin(t * 0.7F)) * bow;
                neck.xRot += 0.25F * peck;
                head.xRot += 0.2F * peck;
                jaw.xRot += rad(14) * peck;
                head.yRot += Mth.sin(Mth.floor(t * 0.08F) * 3.1F) * 0.3F * bow;
            }
            case DRINK -> {
                bow = curve(t, 0, 0, 10, 1, 48, 1, 56, 0.1F, 70, 0.1F, 78, 1, 110, 1, 119, 0);
                jaw.xRot += rad(6 + 6 * Mth.sin(t * 0.8F)) * bow;
            }
            case WARN -> {      // up tall, mouth open, a shriek
                float up = curve(t, 0, 0, 4, 1, 36, 1, 48, 0);
                neck.xRot -= rad(16) * up;
                head.xRot += rad(10) * up;
                jaw.xRot += rad(34) * curve(t, 2, 0, 4, 1, 9, 0.3F, 12, 1, 18, 0);
                leftArm.zRot -= rad(30) * up;
                rightArm.zRot += rad(30) * up;
            }
            case BITE -> {
                float snap = curve(t, 0, 0, 3, 1, 6, 0.8F, 12, 0);
                neck.xRot += rad(30) * snap;
                head.xRot -= rad(10) * snap;
                jaw.xRot += rad(30) * curve(t, 0, 0, 2, 1, 4, 0);
            }
            case STUNNED -> head.zRot += Mth.sin(age * 0.8F) * 0.25F * curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
            default -> {}
        }
        hips.xRot += rad(16) * bow;
        neck.xRot += rad(48) * bow;
        neck2.xRot += rad(30) * bow;
        head.xRot -= rad(40) * bow;

        hips.y -= bob - 2 * bow;
        float down = PackHunterEntity.footDown(s.run);
        left.pose(s.gait, HIP + bob - 2 * bow, walk, s.run, down, 1 - 2 * bow, 0);
        right.pose(s.gait + 0.5F, HIP + bob - 2 * bow, walk, s.run, down, -1 - 2 * bow, 0);
    }

    @Override
    public void toMouth(PoseStack pose) {
        for (ModelPart part : new ModelPart[] {root, hips, torso, chest, neck, neck2, head}) {
            part.translateAndRotate(pose);
        }
        pose.translate(0, 2F / 16, -7 / 16F);
    }

    @Override
    public float carriedSize() {
        return 0.75F;
    }
}
