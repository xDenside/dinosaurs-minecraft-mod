package com.xdenside.dinosaurs.client.model;

import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** One leg of a four-legged animal, solved from where its foot should be so that feet never slide. Lengths in pixels. */
final class QuadrupedLeg {
    private final ModelPart upper;
    private final ModelPart lower;
    private final ModelPart foot;
    private final float height;
    private final float upperLength;
    private final float lowerLength;
    private final float footHeight;
    private final float knee;

    /** @param knee -1 bends forwards like a knee, 1 backwards like an elbow */
    QuadrupedLeg(ModelPart root, String name, float height, float upperLength, float lowerLength, float footHeight, float knee) {
        this.upper = root.getChild(name);
        this.lower = upper.getChild(name + "_low");
        this.foot = lower.getChild(name + "_foot");
        this.height = height;
        this.upperLength = upperLength;
        this.lowerLength = lowerLength;
        this.footHeight = footHeight;
        this.knee = knee;
    }

    /**
     * @param bob     how far the joint is above its normal height
     * @param reach   a planted foot sweeps this far ahead of and behind the joint
     * @param standAt where the foot rests when standing
     * @param raise   how high the foot is held off the ground
     */
    void pose(float gait, float bob, float walk, float run, float reach, float standAt, float raise) {
        float size = height / 33;
        float p = gait - Mth.floor(gait);
        float down = HerdGrazerEntity.footDown(run);
        float z;
        float lift = 0;
        float tilt = 0;
        if (p < down) {
            float f = p / down;
            z = Mth.lerp(f, -reach, reach);
            tilt = Mth.clamp((f - 0.75F) / 0.25F, 0, 1) * 16;
            lift = tilt * 0.07F * size;
        } else {
            float f = (p - down) / (1 - down);
            float arc = Mth.sin(f * Mth.PI);
            z = Mth.lerp(f * f * (3 - 2 * f), reach, -reach);
            lift = (arc * Mth.lerp(run, 5, 8) + (1 - f) * 1.1F) * size;
            tilt = (1 - f) * 16 + arc * 30;
        }
        z = Mth.lerp(walk, standAt, z) - raise * 0.35F;
        lift = lift * walk + raise;
        tilt = (tilt * walk + Math.min(raise * 3 / size, 45)) * Mth.DEG_TO_RAD;

        float hip = height + bob;
        float dy = hip - footHeight - lift;
        float distance = Mth.clamp(Mth.sqrt(z * z + dy * dy), Math.abs(upperLength - lowerLength) + 0.5F, upperLength + lowerLength - 0.05F);
        float cos = (upperLength * upperLength + distance * distance - lowerLength * lowerLength) / (2 * upperLength * distance);
        float a = (float) (Math.atan2(z, dy) + knee * Math.acos(Mth.clamp(cos, -1, 1)));
        float b = (float) Math.atan2(z - upperLength * Mth.sin(a), dy - upperLength * Mth.cos(a));
        upper.y -= bob;
        upper.xRot = a;
        lower.xRot = b - a;
        foot.xRot = tilt - b;
    }
}
