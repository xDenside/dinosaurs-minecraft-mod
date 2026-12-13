package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;
import static com.xdenside.dinosaurs.client.model.Motion.size;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Movement for the Ankylosaurus: a low, swaying tank with a tail that does the talking. */
public class AnkylosaurusModel extends EntityModel<HeavyRenderState> {
    protected final ModelPart body;
    protected final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart saddle;
    private final ModelPart club;
    protected final ModelPart[] tail = new ModelPart[5];
    private final QuadrupedLeg leftFront;
    private final QuadrupedLeg rightFront;
    private final QuadrupedLeg leftBack;
    private final QuadrupedLeg rightBack;

    private final float reachWalk;
    private final float reachRun;

    public AnkylosaurusModel(ModelPart baked) {
        this(baked, new float[] {22, 10, 9}, new float[] {26, 12, 11}, 7, 10);      // same numbers as tools/dinos/ankylosaurus.py
    }

    /** Legs: height of the joint, upper bone, lower bone, in pixels. */
    protected AnkylosaurusModel(ModelPart baked, float[] front, float[] back, float reachWalk, float reachRun) {
        super(baked);
        this.reachWalk = reachWalk;
        this.reachRun = reachRun;
        ModelPart root = baked.getChild("root");
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        ModelPart parent = body;
        for (int i = 0; i < tail.length; i++) {
            parent = tail[i] = parent.getChild("tail" + (i + 1));
        }
        saddle = body.getChild("saddle");
        club = parent.getChild("club");
        leftFront = new QuadrupedLeg(root, "left_front", front[0], front[1], front[2], 5, 1);
        rightFront = new QuadrupedLeg(root, "right_front", front[0], front[1], front[2], 5, 1);
        leftBack = new QuadrupedLeg(root, "left_back", back[0], back[1], back[2], 5, -1);
        rightBack = new QuadrupedLeg(root, "right_back", back[0], back[1], back[2], 5, -1);
    }

    public static LayerDefinition createBodyLayer() {
        return AnkylosaurusGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float walk = s.stride;
        float step = s.gait * Mth.TWO_PI;
        float breath = Mth.sin(age * 0.06F);

        saddle.visible = s.saddled;
        if (s.baby > 0) {       // the club grows last
            size(head, 1 + 0.45F * s.baby);
            size(club, 1 - 0.6F * s.baby);
            size(tail[0], 1 - 0.15F * s.baby);
        }

        float bob = Mth.sin(step * 2) * 0.5F * walk - 1.1F * walk + breath * 0.2F;
        body.zRot += Mth.sin(step) * 0.05F * walk;
        body.yRot += Mth.cos(step) * 0.045F * walk;
        neck.xRot += breath * 0.015F + Mth.sin(step * 2) * 0.03F * walk;
        head.zRot -= Mth.sin(step) * 0.05F * walk;

        float yaw = s.yRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.35F;
        head.yRot += yaw * 0.4F;
        head.xRot += Mth.clamp(s.xRot, -20, 20) * Mth.DEG_TO_RAD * 0.4F;
        float turn = s.turn * Mth.DEG_TO_RAD;
        float t = s.actionTime;
        float angry = 0;
        float sweep = 0;
        float flat = 0;
        switch (s.action) {
            case GRAZE -> {
                float down = curve(t, 0, 0, 14, 1, 96, 1, 110, 0);
                reachDown(down);
                neck.yRot += Mth.sin(t * 0.06F) * 0.25F * down;
                neck.xRot -= Math.max(0, Mth.sin(t * 0.26F)) * 0.08F * down;
                jaw.xRot += rad(6 + 6 * Mth.sin(t * 0.8F)) * down;
            }
            case DRINK -> {
                float down = curve(t, 0, 0, 16, 1, 103, 1, 119, 0);
                reachDown(down);
                jaw.xRot += rad(3 + 3 * Mth.sin(t * 0.6F)) * down;
            }
            case WARN -> {
                angry = curve(t, 0, 0, 8, 1, 38, 1, 48, 0);
                jaw.xRot += rad(16) * curve(t, 3, 0, 7, 1, 16, 1, 24, 0);
                head.zRot += Mth.sin(t * 0.5F) * 0.12F * angry;
            }
            case SWING -> {
                // Winds up to one side and comes round; the club passes behind it at tick 14.
                sweep = curve(t, 0, 0, 8, -1, 18, 1.15F, 28, 0);
                angry = curve(t, 0, 0, 6, 1, 18, 1, 28, 0);
                body.yRot -= rad(13) * sweep;
            }
            case BRACE -> {
                // Drops flat, head tucked in, tail up and ready.
                flat = curve(t, 0, 0, 6, 1, 80, 1, 90, 0);
                neck.xRot += rad(10) * flat;
                head.xRot -= rad(6) * flat;
                tail[0].xRot += rad(5) * flat;
            }
            case STUNNED -> {
                float down = curve(t, 0, 0, 5, 1, 30, 0.8F, 44, 0);
                head.zRot += Mth.sin(age * 0.6F) * 0.2F * down;
            }
            default -> {}
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.045F - i * 0.5F) * 0.05F + Mth.cos(step - i * 0.6F) * 0.05F * walk - turn * (1 + i * 0.4F)
                    + Mth.sin(t * 0.3F - i * 0.35F) * 0.16F * (s.action == com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action.WARN ? angry : 0)
                    + rad(19) * sweep;
            tail[i].xRot += Mth.sin(age * 0.03F - i) * 0.015F - (i < 2 ? rad(-6) * angry : 0);
        }
        bob -= 2.5F * angry + 8 * flat;

        body.y -= bob;
        float reach = Mth.lerp(s.run, reachWalk, reachRun);
        leftFront.pose(s.gait + 0.25F, bob, walk, s.run, reach, 0, 0);
        rightFront.pose(s.gait + 0.75F, bob, walk, s.run, reach, -1, 0);
        leftBack.pose(s.gait, bob, walk, s.run, reach, 1, 0);
        rightBack.pose(s.gait + 0.5F, bob, walk, s.run, reach, 0, 0);
    }

    private void reachDown(float f) {
        neck.xRot += rad(26) * f;
        head.xRot += rad(5) * f;
    }
}
