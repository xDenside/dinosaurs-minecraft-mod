package com.xdenside.dinosaurs.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** One leg of a two-legged hunter, solved from where its toes should be so that feet never slide. Lengths in pixels. */
final class TheropodLeg {
    private final ModelPart thigh;
    private final ModelPart shin;
    private final ModelPart meta;
    private final ModelPart foot;
    private final float hipHeight;
    private final float thighLength;
    private final float shinLength;
    private final float metaLength;
    private final float footHeight;
    private final float reach;
    private final float standAnkle;

    /**
     * @param reach      a planted foot travels this far ahead of the hip to this far behind it
     * @param standAnkle lean of the long foot bone while standing, in degrees
     */
    TheropodLeg(ModelPart root, String side, float hipHeight, float thighLength, float shinLength, float metaLength, float footHeight,
                float reach, float standAnkle) {
        thigh = root.getChild(side + "_thigh");
        shin = thigh.getChild(side + "_shin");
        meta = shin.getChild(side + "_meta");
        foot = meta.getChild(side + "_foot");
        this.hipHeight = hipHeight;
        this.thighLength = thighLength;
        this.shinLength = shinLength;
        this.metaLength = metaLength;
        this.footHeight = footHeight;
        this.reach = reach;
        this.standAnkle = standAnkle;
    }

    /** @param tuck 0 on the ground, 1 drawn up with the claws forward, as in a leap */
    void pose(float gait, float hip, float walk, float run, float down, float standAt, float tuck) {
        float size = reach / 20;
        float p = gait - Mth.floor(gait);
        float z;
        float lift;
        float ankle;      // lean of the long foot bone; negative = ankle behind the toes
        float toes;
        if (p < down) {
            float f = p / down;
            z = Mth.lerp(f, -reach, reach);
            float push = Mth.clamp((f - 0.65F) / 0.35F, 0, 1);
            lift = push * push * 3 * size;
            ankle = Mth.lerp(f, -26, 14) + push * 8;
            toes = push * 14;
        } else {
            float f = (p - down) / (1 - down);
            float e = f * f * (3 - 2 * f);
            z = Mth.lerp(e, reach, -reach);
            float arc = Mth.sin(f * Mth.PI);
            lift = (Mth.lerp(f, 3, 0) + arc * Mth.lerp(run, 11, 19)) * size;
            ankle = Mth.lerp(e, 22, -26) + arc * Mth.lerp(run, 24, 42);
            toes = Mth.lerp(f, 14, 0) + arc * 38;
        }
        z = Mth.lerp(tuck, Mth.lerp(walk, standAt, z), -hipHeight * 0.42F);
        lift = Mth.lerp(tuck, lift * walk, hipHeight * 0.3F);
        ankle = Mth.lerp(tuck, Mth.lerp(walk, standAnkle, ankle), -50) * Mth.DEG_TO_RAD;
        toes = Mth.lerp(tuck, toes * walk, -35) * Mth.DEG_TO_RAD;

        // Solve thigh and shin so the ankle lands where it has to.
        float ankleZ = z - metaLength * Mth.sin(ankle);
        float ankleY = footHeight + lift + metaLength * Mth.cos(ankle);
        float dy = hip - ankleY;
        float distance = Math.min(Mth.sqrt(ankleZ * ankleZ + dy * dy), thighLength + shinLength - 0.05F);
        float base = (float) Math.atan2(ankleZ, dy);
        float cos = (thighLength * thighLength + distance * distance - shinLength * shinLength) / (2 * thighLength * distance);
        float upper = base - (float) Math.acos(Mth.clamp(cos, -1, 1));
        float kneeZ = thighLength * Mth.sin(upper);
        float kneeY = hip - thighLength * Mth.cos(upper);
        float lower = (float) Math.atan2(ankleZ - kneeZ, kneeY - ankleY);

        thigh.y += hipHeight - hip;
        thigh.xRot = upper;
        shin.xRot = lower - upper;
        meta.xRot = ankle - lower;
        foot.xRot = toes - ankle;
    }
}
