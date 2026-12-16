package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.client.renderer.MicroraptorRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** The Microraptor runs like a little raptor with its wings folded; gliding, all four wings go out flat and the legs trail behind. */
public class MicroraptorModel extends BipedModel {
    public static final Kind KIND = new Kind(MicroraptorGeometry::create, 0.5F, 14, 6, 6.5F, 4.5F, 1, 5, -22, 1.2F);

    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftFore;
    private final ModelPart rightFore;
    private final ModelPart leftHand;
    private final ModelPart rightHand;
    private final ModelPart leftThigh;
    private final ModelPart rightThigh;
    private final ModelPart leftShin;
    private final ModelPart rightShin;

    public MicroraptorModel(ModelPart baked) {
        super(baked, KIND);
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftFore = leftArm.getChild("left_forearm");
        rightFore = rightArm.getChild("right_forearm");
        leftHand = leftFore.getChild("left_hand");
        rightHand = rightFore.getChild("right_hand");
        leftThigh = root.getChild("left_thigh");
        rightThigh = root.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        if (!(s instanceof MicroraptorRenderer.State glider) || glider.glide <= 0) {
            return;
        }
        float g = glider.glide;
        float flap = Mth.sin(s.ageInTicks * 0.5F) * 0.06F;
        hips.xRot = Mth.lerp(g, hips.xRot, rad(4));
        // Wings straight out to the sides, flat.
        for (ModelPart[] wing : new ModelPart[][] {{leftArm, leftFore, leftHand}, {rightArm, rightFore, rightHand}}) {
            float side = wing[0] == leftArm ? -1 : 1;
            wing[0].xRot = Mth.lerp(g, wing[0].xRot, rad(-4));
            wing[0].yRot = Mth.lerp(g, wing[0].yRot, 0);
            wing[0].zRot = Mth.lerp(g, wing[0].zRot, side * (rad(86) + flap));
            wing[1].xRot = Mth.lerp(g, wing[1].xRot, 0);
            wing[2].xRot = Mth.lerp(g, wing[2].xRot, 0);
        }
        // Legs trail behind, the leg wings spread like a second pair.
        for (ModelPart[] leg : new ModelPart[][] {{leftThigh, leftShin}, {rightThigh, rightShin}}) {
            float side = leg[0] == leftThigh ? -1 : 1;
            leg[0].xRot = Mth.lerp(g, leg[0].xRot, rad(80));
            leg[0].zRot = Mth.lerp(g, leg[0].zRot, side * rad(18));
            leg[1].xRot = Mth.lerp(g, leg[1].xRot, rad(10));
        }
    }
}
