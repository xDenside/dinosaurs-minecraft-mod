package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.client.renderer.TroodonRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** The Troodon walks like an Oviraptor and carries things in its mouth; asleep it lies down with its head tucked in. */
public class TroodonModel extends BipedModel.Mouthed {
    public static final Kind KIND = new Kind(TroodonGeometry::create, 0.5F, 20, 8, 9, 7, 1.5F, 8, -22, 1.2F);
    private static final float LYING = 7;

    private final TheropodLeg left;
    private final TheropodLeg right;
    private final ModelPart[] legParts;

    public TroodonModel(ModelPart baked) {
        super(baked, KIND);
        left = new TheropodLeg(root, "left", KIND.hip(), KIND.thigh(), KIND.shin(), KIND.meta(), KIND.foot(), KIND.reach(), KIND.ankle());
        right = new TheropodLeg(root, "right", KIND.hip(), KIND.thigh(), KIND.shin(), KIND.meta(), KIND.foot(), KIND.reach(), KIND.ankle());
        legParts = new ModelPart[8];
        int i = 0;
        for (String side : new String[] {"left", "right"}) {
            ModelPart thigh = root.getChild(side + "_thigh");
            ModelPart shin = thigh.getChild(side + "_shin");
            ModelPart meta = shin.getChild(side + "_meta");
            legParts[i++] = thigh;
            legParts[i++] = shin;
            legParts[i++] = meta;
            legParts[i++] = meta.getChild(side + "_foot");
        }
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        if (!(s instanceof TroodonRenderer.State state) || !state.napping) {
            return;
        }
        // Curled up on the ground: legs folded under, neck bent round, head down on its back, tail wrapped forward.
        for (ModelPart part : legParts) {
            part.resetPose();
        }
        float breath = Mth.sin(s.ageInTicks * 0.06F);
        hips.resetPose();
        hips.y += KIND.hip() - LYING;
        hips.xRot += rad(4);
        left.pose(0, LYING, 0, 0, 0.5F, 0, 1);
        right.pose(0.5F, LYING, 0, 0, 0.5F, 0, 1);
        torso.xRot += breath * 0.02F;
        neck.xRot += rad(34);
        neck.yRot += rad(45);
        neck2.xRot += rad(20);
        neck2.yRot += rad(55);
        head.xRot += rad(10);
        head.yRot += rad(35);
        for (ModelPart part : new ModelPart[] {neck, neck2, head}) {      // asleep it does not follow anything with its eyes
            part.yRot -= Mth.clamp(s.yRot, -90, 90) * Mth.DEG_TO_RAD * 0.3F;
        }
    }
}
