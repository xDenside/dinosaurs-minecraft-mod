package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Movement for the two-legged animals of the river swamp, the badlands and the canyon: the Baryonyx, the Dilophosaurus, the
 * Oviraptor and the Pachycephalosaurus. Their bones share names (tools/dinos/biped.py); {@link Kind} holds what differs.
 */
public class BipedModel extends EntityModel<HeavyRenderState> {
    /**
     * @param size   share of the size it was built at
     * @param reach  pixels a planted foot sweeps ahead of and behind the hip
     * @param ankle  lean of the long foot bone while standing, degrees
     * @param bob    how much the body rises and falls with each step
     */
    public record Kind(Supplier<LayerDefinition> geometry, float size, float hip, float thigh, float shin, float meta, float foot, float reach, float ankle, float bob) {
        public static final Kind BARYONYX = new Kind(BaryonyxGeometry::create, 1, 36, 15, 15, 10, 3, 13, -22, 1.0F);
        public static final Kind DILOPHOSAURUS = new Kind(DilophosaurusGeometry::create, 1, 32, 13, 14, 10, 2.5F, 11.5F, -24, 1.1F);
        public static final Kind OVIRAPTOR = new Kind(OviraptorGeometry::create, 0.5F, 22, 9, 10, 7, 1.5F, 8, -22, 1.2F);
        public static final Kind PACHYCEPHALOSAURUS = new Kind(PachycephalosaurusGeometry::create, 1, 26, 11, 11, 7, 2.5F, 10, -20, 0.9F);
    }

    protected final Kind kind;
    protected final ModelPart root;
    final ModelPart hips;
    final ModelPart torso;
    final ModelPart chest;
    final ModelPart neck;
    final ModelPart neck2;
    final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final @Nullable ModelPart leftFrill;
    private final @Nullable ModelPart rightFrill;
    private final @Nullable ModelPart saddle;
    private final ModelPart[] tail;
    private final TheropodLeg left;
    private final TheropodLeg right;

    public BipedModel(ModelPart baked, Kind kind) {
        super(baked);
        this.kind = kind;
        root = baked.getChild("root");
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        neck = chest.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftFrill = head.hasChild("left_frill") ? head.getChild("left_frill") : null;
        rightFrill = head.hasChild("right_frill") ? head.getChild("right_frill") : null;
        saddle = torso.hasChild("saddle") ? torso.getChild("saddle") : null;
        List<ModelPart> bones = new ArrayList<>();
        ModelPart parent = hips;
        while (parent.hasChild("tail" + (bones.size() + 1))) {
            parent = parent.getChild("tail" + (bones.size() + 1));
            bones.add(parent);
        }
        tail = bones.toArray(ModelPart[]::new);
        left = new TheropodLeg(root, "left", kind.hip, kind.thigh, kind.shin, kind.meta, kind.foot, kind.reach, kind.ankle);
        right = new TheropodLeg(root, "right", kind.hip, kind.thigh, kind.shin, kind.meta, kind.foot, kind.reach, kind.ankle);
    }

    public static LayerDefinition create(Kind kind) {
        return kind.geometry.get();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        if (kind.size != 1) {
            size(root, kind.size);
        }
        if (saddle != null) {
            saddle.visible = s.saddled;
        }
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float fast = s.run * walk;
        float breath = Mth.sin(age * 0.12F);
        if (s.baby > 0) {
            size(head, 1 + 0.45F * s.baby);
            if (tail.length > 0) {
                size(tail[0], 1 - 0.25F * s.baby);
            }
        }

        float bob = (-Mth.cos(step * 2 - 0.6F) * Mth.lerp(s.run, 0.6F, 1.4F) - 0.5F) * walk * kind.bob + breath * 0.15F;
        hips.zRot += Mth.sin(step) * 0.045F * walk;
        hips.yRot += Mth.cos(step) * 0.04F * walk;
        hips.xRot += rad(6) * fast;
        chest.xRot += breath * 0.015F;
        float pump = Mth.sin(step * 2 + 0.8F) * walk * (1 - s.run);
        neck.xRot += 0.08F * pump + rad(14) * fast;
        head.xRot -= 0.06F * pump + rad(18) * fast;

        // Creeping up on something: low, neck out, tail level.
        float low = s.stalk;
        hips.xRot += rad(6) * low;
        neck.xRot += rad(22) * low;
        head.xRot -= rad(16) * low;

        // Head down for a charge: the Pachycephalosaurus leads with its dome.
        neck.xRot += rad(30) * s.charge;
        neck2.xRot += rad(16) * s.charge;
        head.xRot += rad(34) * s.charge;
        hips.xRot += rad(6) * s.charge;

        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.3F;
        neck2.yRot += yaw * 0.3F;
        head.yRot += yaw * 0.35F;
        head.xRot += Mth.clamp(s.xRot, -30, 30) * Mth.DEG_TO_RAD * 0.45F;
        head.zRot += Mth.sin(age * 0.031F) * 0.03F;

        float turn = Mth.clamp(s.turn, -12, 12) * Mth.DEG_TO_RAD;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.07F - i * 0.7F) * 0.05F + Mth.cos(step - 0.5F - i * 0.65F) * 0.06F * walk - turn * (0.4F + i * 0.25F);
            tail[i].xRot += Mth.sin(step * 2 - i * 0.8F) * 0.025F * walk + Mth.sin(age * 0.05F - i) * 0.015F - rad(2) * fast;
        }
        float swing = Mth.sin(step) * 0.12F * walk;
        leftArm.xRot += breath * 0.04F + swing;
        rightArm.xRot += breath * 0.03F - swing;

        float bow = act(s, s.action, s.actionTime, age);
        hips.xRot += rad(12) * bow;
        neck.xRot += rad(40) * bow;
        neck2.xRot += rad(24) * bow;
        head.xRot -= rad(30) * bow;

        hips.y -= bob - 2 * bow;
        float down = PackHunterEntity.footDown(s.run);
        left.pose(s.gait, kind.hip + bob - 2 * bow, walk, s.run, down, 1 - 2 * bow, 0);
        right.pose(s.gait + 0.5F, kind.hip + bob - 2 * bow, walk, s.run, down, -1 - 2 * bow, 0);
    }

    /** One-off moves. Returns how far down the head goes, 0 to 1. */
    private float act(HeavyRenderState s, Action action, float t, float age) {
        float flare = 0;
        float bow = 0;
        switch (action) {
            case GRAZE -> {
                bow = curve(t, 0, 0, 10, 1, 96, 1, 110, 0);
                float peck = Math.max(0, Mth.sin(t * 0.35F)) * bow;
                neck2.xRot += 0.15F * peck;
                jaw.xRot += rad(10) * peck;
            }
            case DRINK -> {
                bow = curve(t, 0, 0, 14, 1, 104, 1, 118, 0);
                jaw.xRot += rad(4 + 4 * Mth.sin(t * 0.6F)) * bow;
            }
            case WARN -> {
                float up = curve(t, 0, 0, 6, 1, 38, 1, 48, 0);
                flare = up;
                if (saddle != null) {        // the dome down, a stamp
                    neck.xRot += rad(26) * up;
                    head.xRot += rad(26) * up;
                    head.yRot += Mth.sin(t * 0.5F) * 0.12F * up;
                } else {                     // up tall, mouth wide, arms out
                    neck.xRot -= rad(14) * up;
                    head.xRot += rad(6) * up;
                    jaw.xRot += rad(32) * curve(t, 2, 0, 6, 1, 34, 0.8F, 44, 0);
                    head.zRot += Mth.sin(t * 0.9F) * 0.08F * up;
                    leftArm.zRot -= rad(40) * up;
                    rightArm.zRot += rad(40) * up;
                    leftArm.xRot -= rad(30) * up;
                    rightArm.xRot -= rad(30) * up;
                }
            }
            case SPIT -> {
                flare = curve(t, 0, 0.6F, 4, 1, 18, 1, 24, 0);
                float back = curve(t, 0, 0, 7, 1, 10, 0, 16, 0);
                float throwOut = curve(t, 8, 0, 11, 1, 18, 0);
                neck.xRot += -rad(20) * back + rad(26) * throwOut;
                head.xRot += rad(10) * back - rad(10) * throwOut;
                jaw.xRot += rad(40) * curve(t, 6, 0, 9, 1, 16, 0.6F, 22, 0);
            }
            case BITE -> {
                float snap = curve(t, 0, 0, 4, 1, 8, 0.8F, 16, 0);
                neck.xRot += rad(26) * snap;
                neck2.xRot += rad(8) * snap;
                head.xRot -= rad(8) * snap;
                jaw.xRot += rad(32) * curve(t, 0, 0, 4, 1, 7, 0, 10, 0);
                leftArm.xRot -= rad(50) * snap;     // the thumb claws come up too
                rightArm.xRot -= rad(50) * snap;
            }
            case GORE -> {                          // dome first, then the head comes up
                float dip = curve(t, 0, 0, 5, 1, 9, 1, 14, 0);
                float toss = curve(t, 8, 0, 11, 1, 18, 0);
                neck.xRot += rad(34) * dip - rad(10) * toss;
                head.xRot += rad(30) * dip - rad(20) * toss;
                hips.xRot += rad(6) * dip;
            }
            case STUNNED -> {
                float daze = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                neck.xRot += rad(12) * daze;
                head.zRot += Mth.sin(age * 0.7F) * 0.22F * daze;
                head.yRot += Mth.sin(age * 0.5F + 1) * 0.2F * daze;
            }
            default -> {}
        }
        if (leftFrill != null && rightFrill != null) {
            frill(leftFrill, flare);
            frill(rightFrill, flare);
        }
        return bow;
    }

    /** Lies folded along the neck and fans out to the side; drawn open, so folding scales it down. */
    private static void frill(ModelPart part, float open) {
        part.visible = open > 0.04F;
        part.yRot *= open;
        size(part, 0.35F + 0.65F * open);
    }

    /** The Oviraptor carries eggs in its beak. */
    public static class Mouthed extends BipedModel implements Mouth {
        public Mouthed(ModelPart baked, Kind kind) {
            super(baked, kind);
        }

        @Override
        public void toMouth(PoseStack pose) {
            for (ModelPart part : new ModelPart[] {root, hips, torso, chest, neck, neck2, head}) {
                part.translateAndRotate(pose);
            }
            pose.translate(0, 1F / 16, -10F / 16);
        }

        @Override
        public float carriedSize() {
            return 0.9F;
        }
    }
}
