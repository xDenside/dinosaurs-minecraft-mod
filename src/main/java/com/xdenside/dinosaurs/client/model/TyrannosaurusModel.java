package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * Movement for the T. rex and its smaller cousins, which are built the same way. The shapes are generated ({@link TyrannosaurusGeometry}); the legs are solved from
 * where each foot should be, everything else is layered on top: breathing, walk, mood, then roar or bite.
 */
public class TyrannosaurusModel extends EntityModel<HeavyRenderState> {
    /** Lengths in pixels, the same numbers as in tools/dinos; a planted foot goes {@code reach} ahead of and behind the hip. */
    public record Build(float hip, float thigh, float shin, float meta, float foot, float reach) {
        static final Build TYRANNOSAURUS = new Build(63, 25, 24, 18, 5, 20);
        public static final Build ALLOSAURUS = new Build(48, 20, 19, 13, 4, 16);
        public static final Build NANUQSAURUS = new Build(43, 18, 17, 11, 4, 14.4F);
        public static final Build SPINOSAURUS = new Build(54, 21, 20, 14, 5, 17);
    }

    private final Build build;
    private final float scale;

    private final ModelPart root;
    private final ModelPart hips;
    private final ModelPart torso;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] tail = new ModelPart[5];
    private final ModelPart saddle;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftForearm;
    private final ModelPart rightForearm;
    private final TheropodLeg left;
    private final TheropodLeg right;

    public TyrannosaurusModel(ModelPart baked) {
        this(baked, Build.TYRANNOSAURUS);
    }

    public TyrannosaurusModel(ModelPart baked, Build build) {
        super(baked);
        this.build = build;
        scale = build.hip / Build.TYRANNOSAURUS.hip;
        root = baked.getChild("root");
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        saddle = torso.getChild("saddle");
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
        left = leg("left");
        right = leg("right");
    }

    private TheropodLeg leg(String side) {
        return new TheropodLeg(root, side, build.hip, build.thigh, build.shin, build.meta, build.foot, build.reach, -20);
    }

    public static LayerDefinition createBodyLayer() {
        return TyrannosaurusGeometry.create();
    }

    public static LayerDefinition createAllosaurus() {
        return AllosaurusGeometry.create();
    }

    public static LayerDefinition createSpinosaurus() {
        return SpinosaurusGeometry.create();
    }

    public static LayerDefinition createNanuqsaurus() {
        return NanuqsaurusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float breath = Mth.sin(age * 0.07F);

        saddle.visible = s.saddled;
        if (s.saddled) {        // keeps its head out of the riders' view
            neck.xRot += rad(13);
            head.xRot -= rad(9);
        }
        if (s.baby > 0) {       // a big head on a short tail
            size(head, 1 + 0.5F * s.baby);
            size(tail[0], 1 - 0.28F * s.baby);
            size(leftArm, 1 + 0.35F * s.baby);
            size(rightArm, 1 + 0.35F * s.baby);
        }

        // --- weight of the walk: drops after each footfall, rolls over the standing leg
        float bob = (-Mth.cos(step * 2 - 0.6F) * Mth.lerp(s.run, 1.3F, 2.2F) - 0.6F) * walk + s.stalk * -5 + breath * 0.25F;
        bob *= scale;
        hips.y -= bob;
        hips.zRot += Mth.sin(step) * 0.035F * walk;
        hips.yRot += Mth.cos(step) * 0.05F * walk;
        hips.xRot += rad(1) * Mth.sin(step * 2) * walk;
        torso.yRot -= Mth.cos(step) * 0.06F * walk;
        chest.yRot -= Mth.cos(step) * 0.05F * walk;
        chest.xRot += breath * 0.012F;
        neck.xRot += breath * 0.02F + Mth.sin(step * 2 + 0.8F) * 0.045F * walk;
        head.xRot += -breath * 0.02F - Mth.sin(step * 2 + 0.8F) * 0.04F * walk;
        head.zRot -= Mth.sin(step) * 0.03F * walk;

        // --- looking round and turning: head leads, tail swings out the other way
        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.3F;
        neck2.yRot += yaw * 0.3F;
        head.yRot += yaw * 0.4F;
        head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.5F;
        float turn = s.turn * Mth.DEG_TO_RAD;
        torso.yRot += turn * 0.8F;
        for (int i = 0; i < tail.length; i++) {
            float wave = Mth.sin(age * 0.045F - i * 0.7F) * 0.045F + Mth.cos(step - 0.5F - i * 0.65F) * (0.05F + 0.02F * i) * walk;
            tail[i].yRot += wave - turn * (0.9F + i * 0.5F);
            tail[i].xRot += Mth.sin(step * 2 - i * 0.8F) * 0.018F * walk + Mth.sin(age * 0.05F - i) * 0.012F;
        }
        float twitch = Mth.sin(age * 0.11F) * 0.06F;
        leftArm.xRot += twitch + Mth.sin(step) * 0.1F * walk;
        rightArm.xRot += twitch * 0.7F - Mth.sin(step) * 0.1F * walk;
        jaw.xRot += breath * 0.025F - rad(7) * (1 - Math.max(s.run, s.charge));

        // --- mood
        hips.xRot += rad(5) * s.stalk - rad(1) * s.charge;
        neck.xRot += rad(20) * s.stalk + rad(17) * s.charge;
        neck2.xRot += rad(2) * s.stalk + rad(4) * s.charge;
        head.xRot -= rad(25) * s.stalk + rad(19) * s.charge;
        jaw.xRot += rad(17) * s.charge;
        tail[0].xRot -= rad(5) * s.stalk - rad(3) * s.charge;

        act(s.action, s.actionTime, age);

        float hipHeight = build.hip + bob;
        float down = ApexPredatorEntity.footDown(s.run);
        left.pose(s.gait, hipHeight, walk, s.run, down, 1.5F * scale, 0);
        right.pose(s.gait + 0.5F, hipHeight, walk, s.run, down, -2.5F * scale, 0);
    }

    private void act(HeavyDinosaurEntity.Action action, float t, float age) {
        switch (action) {
            case ROAR -> {
                float inhale = curve(t, 0, 0, 9, 1, 15, 0);
                float roar = curve(t, 8, 0, 16, 1, 46, 1, 62, 0);
                float tremble = Mth.sin(age * 2.6F) * roar;
                hips.xRot += rad(4) * inhale - rad(7) * roar;
                neck.xRot += rad(-16) * inhale + rad(24) * roar;
                neck2.xRot += rad(-8) * inhale + rad(6) * roar;
                head.xRot += rad(22) * inhale - rad(33) * roar + tremble * 0.012F;
                head.zRot += Mth.sin(age * 0.33F) * 0.10F * roar;
                neck.yRot += Mth.sin(age * 0.22F) * 0.16F * roar;
                jaw.xRot += rad(-4) * inhale + rad(37) * roar + tremble * 0.03F;
                chest.xRot += tremble * 0.006F;
                leftArm.xRot -= rad(30) * roar;
                rightArm.xRot -= rad(30) * roar;
                leftForearm.xRot += rad(25) * roar;
                rightForearm.xRot += rad(25) * roar;
                for (int i = 0; i < tail.length; i++) {
                    tail[i].xRot += rad(3 - i) * roar;
                    tail[i].yRot += Mth.sin(age * 0.5F - i * 0.8F) * 0.05F * roar;
                }
            }
            case BITE -> {
                float back = curve(t, 0, 0, 5, 1, 9, 0);
                float snap = curve(t, 5, 0, 9, 1, 12, 0.9F, 20, 0);
                float open = curve(t, 0, 0, 6, 1, 8, 1, 9.5F, 0);
                hips.xRot += rad(-4) * back + rad(11) * snap;
                neck.xRot += rad(-16) * back + rad(34) * snap;
                neck2.xRot += rad(-10) * back + rad(12) * snap;
                head.xRot += rad(6) * back - rad(26) * snap;
                jaw.xRot += rad(40) * open - rad(8) * snap;
                head.zRot += curve(t, 9, 0, 11, 0.22F, 14, -0.18F, 18, 0);
                tail[0].xRot += rad(-4) * back + rad(8) * snap;
            }
            case STUNNED -> {
                float down = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                hips.zRot += Mth.sin(age * 0.35F) * 0.05F * down;
                neck.xRot += rad(22) * down;
                head.xRot -= rad(8) * down;
                head.yRot += Mth.sin(age * 0.6F) * 0.3F * down;
                head.zRot += Mth.sin(age * 0.6F + 1) * 0.15F * down;
                jaw.xRot += rad(12) * down;
            }
            case SNIFF -> {
                float up = curve(t, 0, 0, 14, 1, 55, 1, 70, 0);
                neck.xRot -= rad(12) * up;
                head.xRot -= rad(8) * up + Mth.sin(age * 0.9F) * 0.025F * up;
                neck.yRot += Mth.sin(t * 0.09F) * 0.4F * up;
                head.yRot += Mth.sin(t * 0.09F - 0.5F) * 0.25F * up;
            }
            case NONE -> {}
        }
    }
}
