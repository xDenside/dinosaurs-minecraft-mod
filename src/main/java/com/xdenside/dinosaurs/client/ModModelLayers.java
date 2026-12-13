package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ModModelLayers {
    public static final ModelLayerLocation TEST_THEROPOD =
            new ModelLayerLocation(DinosaursMod.id("test_theropod"), "main");

    private ModModelLayers() {}
}
