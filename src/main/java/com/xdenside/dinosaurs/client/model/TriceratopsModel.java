package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Triceratops and its northern cousin; the shapes are generated ({@link TriceratopsGeometry}). */
public class TriceratopsModel extends EntityModel<HeavyRenderState> {
    /** Lengths in pixels, the same numbers as in tools/dinos: height of the joint, upper bone, lower bone. */
    public record Build(float shoulder, float frontUpper, float frontLower, float hip, float backUpper, float backLower, float reachWalk, float reachRun) {
        static final Build TRICERATOPS = new Build(30, 15, 13, 35, 18, 16, 11, 16);
        public static final Build PACHYRHINOSAURUS = new Build(27, 13, 12, 31, 16, 14, 10, 14);
        /** Built at twice its size, see {@link ProtoceratopsModel}. */
        public static final Build PROTOCERATOPS = new Build(18, 8, 7, 22, 10, 9, 5, 7);
    }

    private final Build build;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart frill;
    private final ModelPart leftHorn;
    private final ModelPart rightHorn;
    private final ModelPart saddle;
    private final ModelPart[] tail = new ModelPart[4];
    private final QuadrupedLeg leftFront;
    private final QuadrupedLeg rightFront;
    private final QuadrupedLeg leftBack;
    private final QuadrupedLeg rightBack;

    public TriceratopsModel(ModelPart baked) {
        this(baked, Build.TRICERATOPS);
    }

    public TriceratopsModel(ModelPart baked, Build build) {
        super(baked);
        this.build = build;
        ModelPart root = baked.getChild("root");
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        frill = head.getChild("frill");
        ModelPart horns = head.hasChild("left_horn") ? head : frill;
        leftHorn = horns.getChild("left_horn");
        rightHorn = horns.getChild("right_horn");
        saddle = body.getChild("saddle");
        ModelPart parent = body;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        leftFront = new QuadrupedLeg(root, "left_front", build.shoulder, build.frontUpper, build.frontLower, 4, 1);
        rightFront = new QuadrupedLeg(root, "right_front", build.shoulder, build.frontUpper, build.frontLower, 4, 1);
        leftBack = new QuadrupedLeg(root, "left_back", build.hip, build.backUpper, build.backLower, 4, -1);
        rightBack = new QuadrupedLeg(root, "right_back", build.hip, build.backUpper, build.backLower, 4, -1);
    }

    public static LayerDefinition createBodyLayer() {
        return TriceratopsGeometry.create();
    }

    public static LayerDefinition createPachyrhinosaurus() {
        return PachyrhinosaurusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float breath = Mth.sin(age * 0.06F);
        saddle.visible = s.saddled;
        childlike(s.baby);

        // --- a rolling, shoulder-heavy walk
        float bob = Mth.sin(step * 2) * Mth.lerp(s.run, 0.5F, 1.6F) * walk - 0.5F * walk + breath * 0.2F;
        body.y -= bob;
        body.zRot += Mth.sin(step) * Mth.lerp(s.run, 0.035F, 0.02F) * walk;
        body.yRot += Mth.cos(step) * 0.03F * walk;
        body.xRot += Mth.sin(step * 2 + 0.7F) * Mth.lerp(s.run, 0.008F, 0.045F) * walk;
        neck.xRot += breath * 0.015F + Mth.sin(step * 2 - 0.5F) * 0.04F * walk;
        head.xRot -= breath * 0.012F + Mth.sin(step * 2 - 0.9F) * 0.035F * walk;
        head.zRot -= Mth.sin(step) * 0.03F * walk;

        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.4F;
        head.yRot += yaw * 0.45F;
        head.xRot += Mth.clamp(s.xRot, -25, 25) * Mth.DEG_TO_RAD * 0.4F;
        float turn = s.turn * Mth.DEG_TO_RAD;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.05F - i * 0.7F) * 0.07F + Mth.cos(step - i * 0.7F) * 0.06F * walk - turn * (1 + i * 0.5F);
            tail[i].xRot += Mth.sin(age * 0.037F - i) * 0.02F - s.run * rad(i == 0 ? -7 : -3) * walk;
        }
        head.zRot += Mth.sin(age * 0.021F) * 0.025F;

        // --- horns forward
        neck.xRot += rad(13) * s.charge;
        head.xRot += rad(13) * s.charge;
        body.xRot += rad(2) * s.charge;

        float reach = Mth.lerp(s.run, build.reachWalk, build.reachRun);
        float stamp = act(s.action, s.actionTime, age);

        leftFront.pose(s.gait + Mth.lerp(s.run, 0.25F, 0.42F), bob, walk, s.run, reach, 0, 0);
        rightFront.pose(s.gait + Mth.lerp(s.run, 0.75F, 0.58F), bob, walk, s.run, reach, 0, stamp);
        leftBack.pose(s.gait, bob, walk, s.run, reach, 1.5F, 0);
        rightBack.pose(s.gait + Mth.lerp(s.run, 0.5F, 0.16F), bob, walk, s.run, reach, 0.5F, 0);
    }

    /** Little ones have a big head with stubs for horns and a small frill, and a short tail. */
    private void childlike(float baby) {
        if (baby == 0) {
            return;
        }
        size(head, 1 + 0.42F * baby);
        size(frill, 1 - 0.36F * baby);
        size(leftHorn, 1 - 0.68F * baby);
        size(rightHorn, 1 - 0.68F * baby);
        size(tail[0], 1 - 0.2F * baby);
        head.y -= 2 * baby;
    }

    /** Returns how high the right front foot is raised, in pixels. */
    private float act(HeavyDinosaurEntity.Action action, float t, float age) {
        switch (action) {
            case GRAZE -> {
                float down = curve(t, 0, 0, 16, 1, 94, 1, 110, 0);
                reachDown(down);
                neck.yRot += Mth.sin(t * 0.06F) * 0.22F * down;
                head.zRot += Mth.sin(t * 0.19F) * 0.06F * down;
                neck.xRot -= Math.max(0, Mth.sin(t * 0.26F)) * 0.07F * down;      // tugging
                jaw.xRot += rad(5 + 5 * Mth.sin(t * 0.52F)) * down;
            }
            case DRINK -> {
                float down = curve(t, 0, 0, 20, 1, 104, 1, 120, 0);
                reachDown(down * 1.08F);
                jaw.xRot += rad(3 + 3 * Mth.sin(t * 0.6F)) * down;
            }
            case WARN -> {
                float low = curve(t, 0, 0, 9, 1, 38, 1, 48, 0);
                neck.xRot += rad(14) * low;
                head.xRot += rad(12) * low;
                head.zRot += Mth.sin(t * 0.55F) * 0.16F * low;
                head.yRot += Mth.sin(t * 0.55F + 0.8F) * 0.14F * low;
                jaw.xRot += rad(14) * curve(t, 2, 0, 6, 1, 15, 1, 22, 0);
                body.xRot += rad(2.5F) * low;
                return curve(t, 7, 0, 14, 9, 18, 0) + curve(t, 21, 0, 28, 9, 32, 0);
            }
            case GORE -> {
                float dip = curve(t, 0, 0, 5, 1, 8, 0);
                float toss = curve(t, 5, 0, 9, 1, 12, 0.9F, 20, 0);
                neck.xRot += rad(22) * dip - rad(26) * toss;
                head.xRot += rad(18) * dip - rad(20) * toss;
                head.zRot += rad(14) * toss;
                body.xRot += rad(4) * dip - rad(5) * toss;
                jaw.xRot += rad(12) * toss;
            }
            case STUNNED -> {
                float down = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                neck.xRot += rad(16) * down;
                head.yRot += Mth.sin(age * 0.6F) * 0.25F * down;
                head.zRot += Mth.sin(age * 0.6F + 1) * 0.18F * down;
                body.zRot += Mth.sin(age * 0.35F) * 0.03F * down;
            }
            default -> {}
        }
        return 0;
    }

    private void reachDown(float f) {
        body.xRot += rad(5) * f;
        neck.xRot += rad(33) * f;
        head.xRot += rad(8) * f;
    }
}
