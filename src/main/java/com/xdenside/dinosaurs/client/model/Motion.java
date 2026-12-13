package com.xdenside.dinosaurs.client.model;

import net.minecraft.util.Mth;

/** Small helpers for animating in code. */
final class Motion {
    private Motion() {}

    static float rad(float degrees) {
        return degrees * Mth.DEG_TO_RAD;
    }

    /** Smooth curve through (time, value) pairs. */
    static float curve(float t, float... keys) {
        if (t <= keys[0]) {
            return keys[1];
        }
        for (int i = 2; i < keys.length; i += 2) {
            if (t < keys[i]) {
                float f = (t - keys[i - 2]) / (keys[i] - keys[i - 2]);
                return Mth.lerp(f * f * (3 - 2 * f), keys[i - 1], keys[i + 1]);
            }
        }
        return keys[keys.length - 1];
    }

    /** Scales one part and everything that hangs on it. */
    static void size(net.minecraft.client.model.geom.ModelPart part, float size) {
        part.xScale = part.yScale = part.zScale = size;
    }
}
