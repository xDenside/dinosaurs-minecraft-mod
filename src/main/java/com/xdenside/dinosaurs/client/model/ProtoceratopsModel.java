package com.xdenside.dinosaurs.client.model;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The Protoceratops moves like a small Triceratops; its bones carry the same names (the cheek bumps stand in for horns).
 * Built at twice its size and shrunk here.
 */
public class ProtoceratopsModel extends TriceratopsModel {
    public static final float SIZE = 0.5F;
    private final ModelPart root;

    public ProtoceratopsModel(ModelPart baked) {
        super(baked, Build.PROTOCERATOPS);
        root = baked.getChild("root");
    }

    public static LayerDefinition createBodyLayer() {
        return ProtoceratopsGeometry.create();
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        super.setupAnim(s);
        Motion.size(root, SIZE);
    }
}
