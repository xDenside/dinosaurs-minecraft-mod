package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.geom.ModelPart;

/**
 * The Deinonychus runs like the other raptors; its own moves are the kick (KICK), one foot swung up and the sickle claw
 * raked down through whatever is in front, and the pounce (POUNCE), feet first with the arms spread.
 */
public class DeinonychusModel extends BipedModel {
    public static final Kind KIND = new Kind(DeinonychusGeometry::create, 1, 32, 13, 14, 9, 2.5F, 12, -24, 1.0F);

    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftThigh;
    private final ModelPart rightThigh;
    private final ModelPart rightShin;
    private final ModelPart leftShin;

    public DeinonychusModel(ModelPart baked) {
        super(baked, KIND);
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftThigh = root.getChild("left_thigh");
        rightThigh = root.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        float t = s.actionTime;
        if (s.action == Action.KICK) {
            float lift = curve(t, 0, 0, 5, 1, 7, 1, 10, 0);
            float rake = curve(t, 6, 0, 8, 1, 12, 1, 18, 0);
            hips.xRot -= rad(14) * lift;
            rightThigh.xRot -= rad(70) * lift - rad(30) * rake;
            rightShin.xRot += rad(40) * lift;
            leftArm.zRot -= rad(30) * lift;
            rightArm.zRot += rad(30) * lift;
            neck.xRot -= rad(10) * lift;
        } else if (s.action == Action.POUNCE) {
            float leap = curve(t, 0, 0, 4, 1, 14, 1, 18, 0);
            hips.xRot -= rad(12) * leap;
            leftThigh.xRot -= rad(55) * leap;
            rightThigh.xRot -= rad(55) * leap;
            leftShin.xRot += rad(30) * leap;
            rightShin.xRot += rad(30) * leap;
            leftArm.xRot -= rad(50) * leap;
            rightArm.xRot -= rad(50) * leap;
            leftArm.zRot -= rad(40) * leap;
            rightArm.zRot += rad(40) * leap;
        }
    }
}
