package com.xdenside.dinosaurs.client.life;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.life.sky.AmmoniteEntity;
import com.xdenside.dinosaurs.life.sky.FishSchoolEntity;
import com.xdenside.dinosaurs.life.sky.HorseshoeCrabEntity;
import com.xdenside.dinosaurs.life.sky.RhamphorhynchusEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The coast's small life, built by hand in pixels. Their skins come from tools/gen_sky_art.py, which paints the same boxes at
 * the same texture offsets: change both together.
 */
public final class SkyModels {
    public static final ModelLayerLocation RHAMPHORHYNCHUS = new ModelLayerLocation(DinosaursMod.id("rhamphorhynchus"), "main");
    public static final ModelLayerLocation FISH = new ModelLayerLocation(DinosaursMod.id("fish_school"), "main");
    public static final ModelLayerLocation AMMONITE = new ModelLayerLocation(DinosaursMod.id("ammonite"), "main");
    public static final ModelLayerLocation HORSESHOE_CRAB = new ModelLayerLocation(DinosaursMod.id("horseshoe_crab"), "main");

    private SkyModels() {}

    // --- Rhamphorhynchus ---------------------------------------------------------------------------------------------

    public static final class FlyerState extends LivingEntityRenderState {
        public boolean fish;
        public float bank;
        public float climb;
        public float phase;
    }

    public static final class Rhamphorhynchus extends EntityModel<FlyerState> {
        private final ModelPart body;
        private final ModelPart head;
        private final ModelPart fish;
        private final ModelPart tail;
        private final ModelPart tailTip;
        private final ModelPart[] inner;
        private final ModelPart[] outer;

        public Rhamphorhynchus(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            body = root.getChild("body");
            head = body.getChild("head");
            fish = head.getChild("beak").getChild("fish");
            tail = body.getChild("tail");
            tailTip = tail.getChild("tail2");
            inner = new ModelPart[] {body.getChild("left_wing"), body.getChild("right_wing")};
            outer = new ModelPart[] {inner[0].getChild("left_tip"), inner[1].getChild("right_tip")};
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -3, 3, 3, 6), PartPose.offset(0, 20, 0));
            PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(20, 0).addBox(-1, -1.2F, -3, 2, 2, 3), PartPose.offset(0, -0.6F, -3));
            PartDefinition beak = head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(32, 0).addBox(-0.5F, -0.5F, -5, 1, 1, 5), PartPose.offset(0, 0.2F, -2.6F));
            beak.addOrReplaceChild("fish", CubeListBuilder.create().texOffs(46, 6).addBox(-1.5F, -0.5F, -0.5F, 3, 1, 1), PartPose.offset(0, 0.4F, -4));
            PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 10).addBox(-0.5F, -0.5F, 0, 1, 1, 8), PartPose.offset(0, -0.2F, 2.8F));
            PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(18, 10).addBox(-0.5F, -0.5F, 0, 1, 1, 6), PartPose.offset(0, 0, 7.8F));
            tail2.addOrReplaceChild("vane", CubeListBuilder.create().texOffs(34, 10).addBox(0, -2, 0, 0, 4, 4), PartPose.offset(0, 0, 5.6F));
            PartDefinition left = body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 22).addBox(0, 0, -2, 7, 0, 4), PartPose.offset(1.4F, -1, -1));
            left.addOrReplaceChild("left_tip", CubeListBuilder.create().texOffs(22, 22).addBox(0, 0, -2, 9, 0, 3), PartPose.offset(7, 0, 0));
            PartDefinition right = body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 26).addBox(-7, 0, -2, 7, 0, 4), PartPose.offset(-1.4F, -1, -1));
            right.addOrReplaceChild("right_tip", CubeListBuilder.create().texOffs(22, 26).addBox(-9, 0, -2, 9, 0, 3), PartPose.offset(-7, 0, 0));
            body.addOrReplaceChild("feet", CubeListBuilder.create().texOffs(46, 0).addBox(-1.5F, 0, 0, 3, 1, 2), PartPose.offsetAndRotation(0, 1.2F, 1.8F, 0.5F, 0, 0));
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(FlyerState state) {
            super.setupAnim(state);
            float t = state.ageInTicks + state.phase;
            body.xRot = state.xRot * Mth.DEG_TO_RAD;
            body.zRot = state.bank;
            // Glides with the wings out and a slight lift; beats them in bursts and whenever it climbs.
            boolean beating = state.climb > 0.03F || Mth.sin(t * 0.05F) > 0.55F;
            float beat = beating ? Mth.sin(t * 0.85F) * 0.75F : Mth.sin(t * 0.12F) * 0.05F;
            float fold = beating ? Mth.sin(t * 0.85F - 0.9F) * 0.45F : 0.06F;
            inner[0].zRot = -0.08F - beat;
            inner[1].zRot = 0.08F + beat;
            outer[0].zRot = -fold;
            outer[1].zRot = fold;
            head.xRot = -body.xRot * 0.5F + Mth.sin(t * 0.07F) * 0.05F;
            head.yRot = Mth.sin(t * 0.04F) * 0.15F;
            tail.yRot = Mth.sin(t * 0.11F) * 0.06F - state.bank * 0.2F;
            tail.xRot = 0.04F;
            tailTip.yRot = Mth.sin(t * 0.11F - 0.7F) * 0.1F;
            fish.visible = state.fish;
        }
    }

    public static final class RhamphorhynchusRenderer extends MobRenderer<RhamphorhynchusEntity, FlyerState, Rhamphorhynchus> {
        private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/rhamphorhynchus.png");

        public RhamphorhynchusRenderer(EntityRendererProvider.Context context) {
            super(context, new Rhamphorhynchus(context.bakeLayer(RHAMPHORHYNCHUS)), 0.15F);
        }

        @Override
        protected void scale(FlyerState state, PoseStack pose) {
            pose.scale(0.75F, 0.75F, 0.75F);
        }

        @Override
        public Identifier getTextureLocation(FlyerState state) {
            return TEXTURE;
        }

        @Override
        public FlyerState createRenderState() {
            return new FlyerState();
        }

        @Override
        public void extractRenderState(RhamphorhynchusEntity bird, FlyerState state, float partial) {
            super.extractRenderState(bird, state, partial);
            state.fish = bird.fish() > 0;
            state.bank = Mth.clamp(Mth.wrapDegrees(bird.getYRot() - bird.yRotO) * -0.09F, -0.9F, 0.9F);
            state.climb = (float) (bird.getY() - bird.yo);
            state.phase = (bird.getId() * 37) % 100;
        }
    }

    // --- fish school -------------------------------------------------------------------------------------------------

    public static final class SchoolState extends EntityRenderState {
        public float yaw;
        public float speed;
        public int count;
        public int seed;
    }

    public static LayerDefinition fish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -1, -2.5F, 1, 2, 5), PartPose.ZERO);
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 8).addBox(0, -1, 0, 0, 2, 2), PartPose.offset(0, 0, 2.5F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    /**
     * Ten to seventeen fish round the school's middle, each at its own place in the school and wavering about it, all heading
     * the school's way. When it darts the school stretches out along its course and closes up sideways.
     */
    public static final class FishSchoolRenderer extends EntityRenderer<FishSchoolEntity, SchoolState> {
        private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/fish_school.png");
        private final ModelPart fish;

        public FishSchoolRenderer(EntityRendererProvider.Context context) {
            super(context);
            fish = context.bakeLayer(FISH);
            shadowRadius = 0;
        }

        @Override
        public SchoolState createRenderState() {
            return new SchoolState();
        }

        @Override
        public void extractRenderState(FishSchoolEntity school, SchoolState state, float partial) {
            super.extractRenderState(school, state, partial);
            state.yaw = school.getYRot(partial);
            state.speed = (float) Math.min(1, Math.hypot(school.getX() - school.xo, school.getZ() - school.zo) / 0.34);
            state.count = school.fishCount();
            state.seed = school.getUUID().hashCode();
        }

        @Override
        public void submit(SchoolState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            var type = RenderTypes.entityCutout(TEXTURE);
            float t = state.ageInTicks;
            float stretch = 1 + state.speed * 1.6F;
            float narrow = 1 - state.speed * 0.45F;
            pose.pushPose();
            pose.translate(0, 0.25, 0);
            pose.rotateDegrees(Axis.YP, 180 - state.yaw);
            for (int i = 0; i < state.count; i++) {
                int h = Mth.murmurHash3Mixer(state.seed * 31 + i);
                float ox = ((h & 255) / 255F - 0.5F) * 2.2F * narrow;
                float oy = (((h >> 8) & 255) / 255F - 0.5F) * 0.7F;
                float oz = (((h >> 16) & 255) / 255F - 0.5F) * 2.4F * stretch;
                float wob = t * (0.07F + ((h >> 24) & 15) * 0.004F) + i;
                pose.pushPose();
                pose.translate(ox + Mth.sin(wob) * 0.18F, oy + Mth.sin(wob * 1.3F) * 0.06F, oz + Mth.cos(wob * 0.8F) * 0.15F);
                pose.rotateDegrees(Axis.YP, Mth.sin(t * 0.5F + i * 1.7F) * (10 + state.speed * 12));
                float size = 0.85F + ((h >> 4) & 7) * 0.04F;
                pose.scale(-size, -size, size);
                collector.submitModelPart(fish, pose, type, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
                pose.popPose();
            }
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }
    }

    // --- ammonite ----------------------------------------------------------------------------------------------------

    public static final class AmmoniteState extends LivingEntityRenderState {
        public boolean jetting;
    }

    public static final class Ammonite extends EntityModel<AmmoniteState> {
        private final ModelPart shell;
        private final ModelPart arms;
        private final ModelPart armsSide;

        public Ammonite(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            shell = root.getChild("shell");
            arms = shell.getChild("head").getChild("arms");
            armsSide = shell.getChild("head").getChild("arms_side");
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            // The coil seen from the side is an octagon: a long low box and a short tall one through it, the tall one narrower.
            PartDefinition shell = root.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -2, -3, 3, 4, 6)
                    .texOffs(0, 10).addBox(-1, -3, -2, 2, 6, 4), PartPose.offset(0, 19, 0.5F));
            PartDefinition head = shell.addOrReplaceChild("head", CubeListBuilder.create().texOffs(18, 0).addBox(-1, -1, -1.5F, 2, 2, 2), PartPose.offset(0, 1.2F, -3.2F));
            head.addOrReplaceChild("arms", CubeListBuilder.create().texOffs(18, 6).addBox(-1.5F, 0, -4, 3, 0, 4), PartPose.offset(0, 0.3F, -1.4F));
            head.addOrReplaceChild("arms_side", CubeListBuilder.create().texOffs(18, 12).addBox(0, -1.5F, -4, 0, 3, 4), PartPose.offset(0, 0.3F, -1.4F));
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(AmmoniteState state) {
            super.setupAnim(state);
            float t = state.ageInTicks;
            shell.xRot = Mth.sin(t * 0.06F) * 0.08F;
            shell.y = 19 + Mth.sin(t * 0.09F) * 0.5F;
            if (state.jetting) {
                // arms swept forward together, the shell leaning back into the jet
                arms.xRot = 0.05F;
                armsSide.yRot = 0;
                shell.xRot = -0.25F;
            } else {
                arms.xRot = 0.25F + Mth.sin(t * 0.2F) * 0.2F;
                armsSide.yRot = Mth.sin(t * 0.17F) * 0.25F;
            }
        }
    }

    public static final class AmmoniteRenderer extends MobRenderer<AmmoniteEntity, AmmoniteState, Ammonite> {
        private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/ammonite.png");

        public AmmoniteRenderer(EntityRendererProvider.Context context) {
            super(context, new Ammonite(context.bakeLayer(AMMONITE)), 0.2F);
        }

        @Override
        protected void scale(AmmoniteState state, PoseStack pose) {
            pose.scale(1.15F, 1.15F, 1.15F);
        }

        @Override
        public Identifier getTextureLocation(AmmoniteState state) {
            return TEXTURE;
        }

        @Override
        public AmmoniteState createRenderState() {
            return new AmmoniteState();
        }

        @Override
        public void extractRenderState(AmmoniteEntity ammonite, AmmoniteState state, float partial) {
            super.extractRenderState(ammonite, state, partial);
            state.jetting = Math.hypot(ammonite.getX() - ammonite.xo, ammonite.getZ() - ammonite.zo) > 0.12;
        }
    }

    // --- horseshoe crab ----------------------------------------------------------------------------------------------

    public static final class CrabState extends LivingEntityRenderState {
        /** 0 the right way up, 1 on its back. */
        public float over;
        public boolean struggling;
    }

    public static final class HorseshoeCrab extends EntityModel<CrabState> {
        private final ModelPart shell;
        private final ModelPart tail;
        private final ModelPart[] legs = new ModelPart[6];

        public HorseshoeCrab(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            shell = root.getChild("shell");
            tail = shell.getChild("back").getChild("tail");
            for (int i = 0; i < 6; i++) {
                legs[i] = shell.getChild("leg" + i);
            }
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition shell = root.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -1, -4, 6, 1, 5)
                    .texOffs(0, 7).addBox(-2, -2, -3.5F, 4, 1, 4), PartPose.offset(0, 23, 0));
            PartDefinition back = shell.addOrReplaceChild("back", CubeListBuilder.create().texOffs(22, 0).addBox(-2, -1, 0, 4, 1, 3), PartPose.offset(0, 0.05F, 1));
            back.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 13).addBox(-0.5F, -0.5F, 0, 1, 1, 7), PartPose.offsetAndRotation(0, -0.4F, 3, -0.06F, 0, 0));
            for (int i = 0; i < 6; i++) {
                boolean left = i % 2 == 0;
                shell.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(36, 0).addBox(-0.5F, 0, -0.5F, 1, 1, 1),
                        PartPose.offset(left ? 1.3F : -1.3F, -0.2F, -2.6F + (i / 2) * 1.4F));
            }
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(CrabState state) {
            super.setupAnim(state);
            float t = state.ageInTicks;
            shell.zRot = state.over * Mth.PI;
            // it rests upside down on its dome, a pixel lower
            shell.y = 23 - state.over * 2.2F;
            float walk = state.walkAnimationPos * 3;
            float amount = Math.min(1, state.walkAnimationSpeed * 2);
            for (int i = 0; i < 6; i++) {
                float wave = state.struggling ? Mth.sin(t * 1.1F + i * 1.3F) * 0.9F : Mth.sin(walk + i * 1.6F) * 0.7F * amount;
                legs[i].xRot = wave;
                legs[i].zRot = (i % 2 == 0 ? -1 : 1) * (state.struggling ? 0.6F + Mth.sin(t * 0.9F + i) * 0.3F : 0.2F);
            }
            // the tail sweeps as it walks; on its back it digs it in to lever itself over
            tail.yRot = state.struggling ? Mth.sin(t * 0.3F) * 0.4F : Mth.sin(walk * 0.5F) * 0.15F * amount;
            tail.xRot = -0.06F + (state.over > 0 && state.over < 1 ? 0.8F * Mth.sin(state.over * Mth.PI) : 0);
        }
    }

    public static final class HorseshoeCrabRenderer extends MobRenderer<HorseshoeCrabEntity, CrabState, HorseshoeCrab> {
        private static final Identifier TEXTURE = DinosaursMod.id("textures/entity/horseshoe_crab.png");

        public HorseshoeCrabRenderer(EntityRendererProvider.Context context) {
            super(context, new HorseshoeCrab(context.bakeLayer(HORSESHOE_CRAB)), 0.25F);
        }

        @Override
        protected void scale(CrabState state, PoseStack pose) {
            pose.scale(0.8F, 0.8F, 0.8F);
        }

        @Override
        public Identifier getTextureLocation(CrabState state) {
            return TEXTURE;
        }

        @Override
        public CrabState createRenderState() {
            return new CrabState();
        }

        @Override
        public void extractRenderState(HorseshoeCrabEntity crab, CrabState state, float partial) {
            super.extractRenderState(crab, state, partial);
            int left = crab.flipped();
            state.struggling = left > HorseshoeCrabEntity.RIGHTING;
            state.over = left <= 0 ? 0 : left > HorseshoeCrabEntity.RIGHTING ? 1 : Mth.clamp((left - partial) / HorseshoeCrabEntity.RIGHTING, 0, 1);
        }
    }
}
