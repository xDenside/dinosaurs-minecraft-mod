package com.xdenside.dinosaurs.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * Placeholder blocky theropod: body, neck, head with jaw, two-part tail, two-part legs with feet, small arms.
 * Animated in code (walk cycle, tail sway, head look). It only exists to prove the pipeline;
 * Phase 1 replaces it with detailed Blockbench models.
 */
public class TestTheropodModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftArm;
    private final ModelPart rightArm;

    public TestTheropodModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
        this.leftArm = body.getChild("left_arm");
        this.rightArm = body.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.leftShin = leftLeg.getChild("shin");
        this.rightLeg = root.getChild("right_leg");
        this.rightShin = rightLeg.getChild("shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -6.0F, 8, 8, 13),
                PartPose.offset(0.0F, 10.0F, 0.0F));

        PartDefinition neck = body.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(64, 0).addBox(-2.5F, -7.0F, -3.0F, 5, 7, 5),
                PartPose.offsetAndRotation(0.0F, -1.0F, -5.0F, 0.35F, 0.0F, 0.0F));

        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(64, 14).addBox(-3.0F, -4.0F, -7.0F, 6, 5, 8),
                PartPose.offsetAndRotation(0.0F, -6.0F, -0.5F, -0.35F, 0.0F, 0.0F));

        head.addOrReplaceChild("jaw",
                CubeListBuilder.create().texOffs(88, 0).addBox(-2.5F, 0.0F, -6.5F, 5, 2, 6),
                PartPose.offset(0.0F, 1.0F, 0.0F));

        PartDefinition tail = body.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(0, 22).addBox(-3.0F, -2.5F, 0.0F, 6, 6, 10),
                PartPose.offsetAndRotation(0.0F, -2.0F, 7.0F, -0.1F, 0.0F, 0.0F));

        tail.addOrReplaceChild("tail_tip",
                CubeListBuilder.create().texOffs(34, 22).addBox(-2.0F, -2.0F, 0.0F, 4, 4, 10),
                PartPose.offsetAndRotation(0.0F, 0.5F, 9.5F, 0.08F, 0.0F, 0.0F));

        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(56, 40).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
                PartPose.offsetAndRotation(3.5F, 2.0F, -5.0F, -0.7F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(56, 40).mirror().addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
                PartPose.offsetAndRotation(-3.5F, 2.0F, -5.0F, -0.7F, 0.0F, 0.0F));

        addLeg(root, "left_leg", 3.5F, false);
        addLeg(root, "right_leg", -3.5F, true);

        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void addLeg(PartDefinition root, String name, float x, boolean mirror) {
        CubeListBuilder thigh = CubeListBuilder.create().texOffs(0, 40);
        CubeListBuilder shinAndFoot = CubeListBuilder.create().texOffs(22, 40);
        if (mirror) {
            thigh.mirror();
            shinAndFoot.mirror();
        }
        PartDefinition leg = root.addOrReplaceChild(name,
                thigh.addBox(-2.0F, -2.0F, -3.0F, 4, 8, 6),
                PartPose.offset(x, 12.0F, 1.0F));
        leg.addOrReplaceChild("shin",
                shinAndFoot.addBox(-1.5F, 0.0F, -1.0F, 3, 5, 3)
                        .texOffs(36, 40).addBox(-2.0F, 5.0F, -4.0F, 4, 1, 5),
                PartPose.offset(0.0F, 6.0F, 1.0F));
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);

        float pos = state.walkAnimationPos;
        float speed = Math.min(state.walkAnimationSpeed, 1.0F);
        float t = state.ageInTicks;
        float stride = pos * 0.6662F;

        // Legs swing opposite each other; shins bend as the leg comes forward.
        leftLeg.xRot = Mth.cos(stride) * 1.0F * speed;
        rightLeg.xRot = Mth.cos(stride + Mth.PI) * 1.0F * speed;
        leftShin.xRot = Math.max(0.0F, -Mth.sin(stride)) * 0.8F * speed;
        rightShin.xRot = Math.max(0.0F, Mth.sin(stride)) * 0.8F * speed;

        // Body bobs with each step and rolls slightly from side to side.
        body.y += Math.abs(Mth.cos(stride)) * 1.2F * speed;
        body.zRot = Mth.cos(stride) * 0.04F * speed;

        // Tail counter-sways for balance, plus a slow idle sway.
        float idle = Mth.sin(t * 0.08F) * 0.08F;
        tail.yRot = idle + Mth.cos(stride) * 0.2F * speed;
        tailTip.yRot = idle * 1.5F + Mth.cos(stride - 0.6F) * 0.25F * speed;

        // Head follows where the dinosaur is looking.
        head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
        neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;

        // Breathing jaw and twitchy little arms.
        jaw.xRot = 0.05F + Mth.sin(t * 0.1F) * 0.05F;
        leftArm.xRot += Mth.sin(t * 0.15F) * 0.08F;
        rightArm.xRot += Mth.sin(t * 0.15F + 1.0F) * 0.08F;
    }
}
