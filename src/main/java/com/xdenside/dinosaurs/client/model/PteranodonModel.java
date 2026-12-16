package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Movement for the Pteranodon: long glides, a few deep beats, and a lean into every turn. On the ground it walks on the
 * knuckles of its folded wings; s.stalk says how far they are folded.
 */
public class PteranodonModel extends EntityModel<HeavyRenderState> {
    /** Turns that fold the left wing, x y z; tools/dinos/pteranodon.py works them out and prints them. */
    private static final float[][] FOLDED = {{-131.2F, -60.8F, 35.8F}, {159.6F, -75.8F, -6.5F}, {-8.4F, -17.8F, -163.4F}, {2.4F, -24, -13.3F}};
    /** How wide the skin stays when the wing is folded. */
    private static final float[] GATHERED = {0.35F, 0.4F, 0.3F, 0.4F};

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart crest;
    private final ModelPart saddle;
    private final ModelPart tail;
    private final ModelPart[] left = new ModelPart[4];
    private final ModelPart[] right = new ModelPart[4];
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart[] leftWeb = new ModelPart[4];
    private final ModelPart[] rightWeb = new ModelPart[4];
    private final Quaternionf from = new Quaternionf();
    private final Quaternionf to = new Quaternionf();
    private final Vector3f angles = new Vector3f();

    public PteranodonModel(ModelPart baked) {
        super(baked);
        body = baked.getChild("root").getChild("body");
        neck = body.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        crest = head.getChild("crest");
        saddle = body.getChild("saddle");
        tail = body.getChild("tail");
        wing(left, leftWeb, "left_wing");
        wing(right, rightWeb, "right_wing");
        leftLeg = body.getChild("left_leg");
        rightLeg = body.getChild("right_leg");
    }

    private void wing(ModelPart[] parts, ModelPart[] webs, String name) {
        ModelPart parent = body;
        for (int i = 0; i < parts.length; i++) {
            parent = parts[i] = parent.getChild(i == 0 ? name : name + (i + 1));
            webs[i] = parent.getChild(name + "_web" + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        return PteranodonGeometry.create();
    }

    public static LayerDefinition createQuetzalcoatlus() {
        return QuetzalcoatlusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float beat = s.gait * Mth.TWO_PI;
        float fold = s.deathTime > 0 ? 0 : s.stalk * s.stalk * (3 - 2 * s.stalk);
        float fly = 1 - fold;
        float work = s.run * fly;
        float climb = s.stride * fly;
        float walk = s.stride * fold;
        float dead = s.deathTime > 0 ? Math.min(1, s.deathTime / 8) : 0;

        saddle.visible = s.saddled;
        if (s.baby > 0) {
            size(head, 1 + 0.35F * s.baby);
            size(crest, 1 - 0.65F * s.baby);
        }

        // In the air s.stride is the climb: nose up when rising, down in a dive.
        body.xRot -= climb * 1.1F + rad(24) * fold - Mth.sin(beat * 2) * 0.03F * walk;
        body.zRot += (Mth.sin(age * 0.03F) * 0.03F - s.turn * 0.16F) * fly + Mth.sin(beat) * 0.05F * walk;
        body.y -= Mth.cos(beat) * 2.2F * work + 6 * fold + Mth.sin(beat * 2) * 0.7F * walk;
        neck.xRot += climb * 0.5F - Mth.cos(beat) * 0.05F * work - rad(4) * fold + Mth.sin(beat * 2 - 0.6F) * 0.05F * walk;
        neck2.xRot += rad(2) * fold;
        if (s.saddled) {        // keeps its crest out of the rider's view
            neck.xRot += rad(20);
            head.xRot -= rad(13);
        }
        neck2.yRot += s.turn * 0.05F;
        head.yRot += s.turn * 0.05F + Mth.sin(age * 0.041F) * 0.12F;
        head.xRot += Mth.sin(age * 0.033F) * 0.05F + rad(34) * fold;
        neck.yRot += s.yRot * Mth.DEG_TO_RAD * 0.35F * fold;
        neck2.yRot += s.yRot * Mth.DEG_TO_RAD * 0.35F * fold;
        jaw.xRot += Math.max(0, Mth.sin(age * 0.023F) - 0.8F) * 0.9F;
        tail.xRot += Mth.sin(age * 0.06F) * 0.05F + rad(6) * fold;
        leftLeg.xRot += Mth.sin(age * 0.05F) * 0.05F * fly - rad(36) * fold - Mth.sin(beat) * rad(24) * walk;
        rightLeg.xRot += Mth.sin(age * 0.05F + 1) * 0.05F * fly - rad(36) * fold + Mth.sin(beat) * rad(24) * walk;
        foot(leftLeg, "left", fold);
        foot(rightLeg, "right", fold);

        float flutter = Mth.sin(age * 0.31F) * 0.012F;
        float[] spread = {-7, 3, 4, 5};         // a gliding wing: up from the shoulder, drooping to the tip
        float[] swing = {30, 17, 13, 9};
        for (int i = 0; i < left.length; i++) {
            float up = rad(spread[i]) - Mth.sin(beat - i * 0.65F) * rad(swing[i]) * work + flutter * i;
            float sweep = rad(i == 0 ? 5 : i == 1 ? -9 : 6) * (1 + 0.6F * Math.max(0, Mth.cos(beat - 0.5F)) * work);
            up = Mth.lerp(dead, up, rad(i == 0 ? -25 : 20));
            pose(left[i], i, 1, -sweep, up, fold, Mth.sin(beat) * walk);
            pose(right[i], i, -1, -sweep, up, fold, -Mth.sin(beat) * walk);
            leftWeb[i].zScale = rightWeb[i].zScale = Mth.lerp(fold, 1, GATHERED[i]);
        }
    }

    private static void foot(ModelPart leg, String side, float fold) {
        ModelPart shin = leg.getChild(side + "_shin");
        shin.xRot += rad(2) * fold;
        shin.getChild(side + "_foot").xRot -= rad(110) * fold;
    }

    /** Between spread and folded; a straight blend of angles would spin the wing round, so it goes the short way. */
    private void pose(ModelPart part, int i, int side, float yaw, float roll, float fold, float step) {
        from.rotationZYX(roll * side, yaw * side, 0);
        if (fold > 0) {
            float[] f = FOLDED[i];
            to.rotationZYX(rad(f[2]) * side, rad(f[1]) * side, rad(f[0]));
            if (i == 0) {
                to.rotateLocalX(step * rad(20));
            }
            from.slerp(to, fold);
        }
        from.getEulerAnglesZYX(angles);
        part.setRotation(angles.x, angles.y, angles.z);
    }
}
