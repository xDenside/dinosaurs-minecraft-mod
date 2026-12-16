package com.xdenside.dinosaurs.client.model;

import com.mojang.blaze3d.vertex.PoseStack;

/** A model that can hold something in its teeth. */
public interface Mouth {
    /** Moves the pose to between its teeth. */
    void toMouth(PoseStack pose);

    /** How big what it carries is drawn. */
    default float carriedSize() {
        return 1.5F;
    }
}
