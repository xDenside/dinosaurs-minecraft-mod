package com.xdenside.dinosaurs.client.life;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.life.MeganeuraEntity;
import com.xdenside.dinosaurs.life.ZalambdalestesEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The two small animals, built by hand in half pixels and drawn at half size or less. Their skins come from
 * tools/gen_life_art.py, which paints the same boxes at the same texture offsets: change both together.
 */
public final class LifeModels {
    public static final ModelLayerLocation MEGANEURA = new ModelLayerLocation(DinosaursMod.id("meganeura"), "main");
    public static final ModelLayerLocation ZALAMBDALESTES = new ModelLayerLocation(DinosaursMod.id("zalambdalestes"), "main");

    private LifeModels() {}

    // --- Meganeura ----------------------------------------------------------------------------------------------------

    public static final class Meganeura extends EntityModel<LivingEntityRenderState> {
        private final ModelPart thorax;
        private final ModelPart abdomen;
        private final ModelPart tail;
        private final ModelPart[] wings;

        public Meganeura(ModelPart root) {
            super(root, RenderTypes::entityTranslucent);
            thorax = root.getChild("thorax");
            abdomen = thorax.getChild("abdomen");
            tail = abdomen.getChild("abdomen2");
            wings = new ModelPart[] {thorax.getChild("left_fore"), thorax.getChild("right_fore"), thorax.getChild("left_hind"), thorax.getChild("right_hind")};
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition thorax = root.addOrReplaceChild("thorax", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -2, 3, 3, 4)
                    .texOffs(44, 0).addBox(-1.5F, 1.5F, -1, 3, 1, 2), PartPose.offset(0, 20, 0));
            thorax.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 8).addBox(-2, -1.5F, -3, 4, 3, 3), PartPose.offset(0, 0, -2));
            PartDefinition abdomen = thorax.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(16, 0).addBox(-1, -1, 0, 2, 2, 7), PartPose.offset(0, 0, 2));
            abdomen.addOrReplaceChild("abdomen2", CubeListBuilder.create().texOffs(16, 10).addBox(-1, -1, 0, 2, 2, 7)
                    .texOffs(36, 0).addBox(-0.5F, -0.5F, 7, 1, 1, 2), PartPose.offset(0, 0, 6.8F));
            thorax.addOrReplaceChild("left_fore", CubeListBuilder.create().texOffs(0, 20).addBox(0, 0, -1.5F, 9, 0, 3), PartPose.offset(1.2F, -1.5F, -0.8F));
            thorax.addOrReplaceChild("right_fore", CubeListBuilder.create().texOffs(0, 23).addBox(-9, 0, -1.5F, 9, 0, 3), PartPose.offset(-1.2F, -1.5F, -0.8F));
            thorax.addOrReplaceChild("left_hind", CubeListBuilder.create().texOffs(0, 26).addBox(0, 0, -1.5F, 9, 0, 3), PartPose.offset(1.2F, -1.45F, 1.4F));
            thorax.addOrReplaceChild("right_hind", CubeListBuilder.create().texOffs(0, 29).addBox(-9, 0, -1.5F, 9, 0, 3), PartPose.offset(-1.2F, -1.45F, 1.4F));
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            float t = state.ageInTicks;
            // Wings beat fast, the hind pair a little behind the fore pair; seen in a game frame they look like a blur.
            float beat = Mth.sin(t * 2.6F) * 0.55F;
            float hind = Mth.sin(t * 2.6F - 1.2F) * 0.55F;
            wings[0].zRot = -beat;
            wings[1].zRot = beat;
            wings[2].zRot = -hind;
            wings[3].zRot = hind;
            wings[0].yRot = 0.12F;
            wings[1].yRot = -0.12F;
            wings[2].yRot = -0.18F;
            wings[3].yRot = 0.18F;
            thorax.y = 20 + Mth.sin(t * 0.21F) * 0.6F;
            abdomen.xRot = Mth.sin(t * 0.13F) * 0.06F + 0.04F;
            tail.xRot = Mth.sin(t * 0.13F + 0.6F) * 0.08F;
        }
    }

    public static final class MeganeuraRenderer extends MobRenderer<MeganeuraEntity, LivingEntityRenderState, Meganeura> {
        private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/meganeura.png");

        public MeganeuraRenderer(EntityRendererProvider.Context context) {
            super(context, new Meganeura(context.bakeLayer(MEGANEURA)), 0.1F);
        }

        @Override
        protected void scale(LivingEntityRenderState state, PoseStack pose) {
            pose.scale(0.55F, 0.55F, 0.55F);
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return TEXTURE;
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }
    }

    // --- Zalambdalestes -----------------------------------------------------------------------------------------------

    public static final class Zalambdalestes extends EntityModel<LivingEntityRenderState> {
        private final ModelPart body;
        private final ModelPart head;
        private final ModelPart tail;
        private final ModelPart[] legs;

        public Zalambdalestes(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            body = root.getChild("body");
            head = root.getChild("head");
            tail = root.getChild("tail");
            legs = new ModelPart[] {root.getChild("left_front"), root.getChild("right_front"), root.getChild("left_hind"), root.getChild("right_hind")};
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2, -4, 5, 4, 8), PartPose.offset(0, 20, 0));
            PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(28, 0).addBox(-2, -2, -3.5F, 4, 4, 4), PartPose.offset(0, 19.5F, -4));
            head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(46, 0).addBox(-1, -0.5F, -3, 2, 2, 3), PartPose.offset(0, 0.5F, -3.4F));
            head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(46, 6).addBox(-1, -2, 0, 2, 2, 0), PartPose.offsetAndRotation(1.5F, -1.8F, -1, 0, -0.4F, 0.3F));
            head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(50, 6).addBox(-1, -2, 0, 2, 2, 0), PartPose.offsetAndRotation(-1.5F, -1.8F, -1, 0, 0.4F, -0.3F));
            root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 14).addBox(-0.5F, -0.5F, 0, 1, 1, 9), PartPose.offsetAndRotation(0, 19.5F, 3.6F, -0.25F, 0, 0));
            CubeListBuilder leg = CubeListBuilder.create().texOffs(22, 14).addBox(-1, 0, -1, 2, 2, 2);
            root.addOrReplaceChild("left_front", leg, PartPose.offset(1.6F, 22, -2.6F));
            root.addOrReplaceChild("right_front", leg, PartPose.offset(-1.6F, 22, -2.6F));
            root.addOrReplaceChild("left_hind", leg, PartPose.offset(1.6F, 22, 2.6F));
            root.addOrReplaceChild("right_hind", leg, PartPose.offset(-1.6F, 22, 2.6F));
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            float pos = state.walkAnimationPos * 2.2F;
            float speed = Math.min(1, state.walkAnimationSpeed * 1.5F);
            float swing = Mth.cos(pos) * 1.2F * speed;
            legs[0].xRot = swing;
            legs[1].xRot = -swing;
            legs[2].xRot = -swing;
            legs[3].xRot = swing;
            // A scurry: the back humps with each bound; standing, the nose twitches.
            body.y = 20 - Math.abs(Mth.sin(pos)) * 0.8F * speed;
            head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
            head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F + (speed < 0.1F ? Mth.sin(state.ageInTicks * 1.7F) * 0.04F : 0);
            tail.yRot = Mth.sin(state.ageInTicks * 0.2F + pos) * 0.25F;
            tail.xRot = -0.25F + speed * 0.2F;
        }
    }

    public static final class ZalambdalestesRenderer extends MobRenderer<ZalambdalestesEntity, LivingEntityRenderState, Zalambdalestes> {
        private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/zalambdalestes.png");

        public ZalambdalestesRenderer(EntityRendererProvider.Context context) {
            super(context, new Zalambdalestes(context.bakeLayer(ZALAMBDALESTES)), 0.15F);
        }

        @Override
        protected void scale(LivingEntityRenderState state, PoseStack pose) {
            pose.scale(0.45F, 0.45F, 0.45F);
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return TEXTURE;
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }
    }
}
