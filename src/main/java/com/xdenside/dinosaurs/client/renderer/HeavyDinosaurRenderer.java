package com.xdenside.dinosaurs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xdenside.dinosaurs.client.model.Mouth;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

public class HeavyDinosaurRenderer<M extends EntityModel<HeavyRenderState>> extends MobRenderer<DinosaurEntity, HeavyRenderState, M> {
    private final Identifier texture;
    private final ItemModelResolver items;

    public HeavyDinosaurRenderer(EntityRendererProvider.Context context, M model, Identifier texture, float shadowRadius) {
        super(context, model, shadowRadius);
        this.texture = texture;
        this.items = context.getItemModelResolver();
        if (model instanceof Mouth mouth) {
            addLayer(new MouthLayer<>(this, mouth));
        } else {
            addLayer(new ClothLayer<>(this, texture.withPath(path -> path.replace(".png", "_cloth.png"))));
        }
        addLayer(new FlagLayer<>(this, texture.withPath(path -> path.replace(".png", "_alpha.png")), 1, state -> state.alpha));
        addLayer(new ArmourLayer<>(this, texture.withPath(path -> path.replace(".png", "_armour.png"))));
        addLayer(new FlagLayer<>(this, texture.withPath(path -> path.replace(".png", "_bags.png")), 3, state -> state.bags && state.saddled));      // over the dyed blanket
    }

    @Override
    public HeavyRenderState createRenderState() {
        return new HeavyRenderState();
    }

    @Override
    public void extractRenderState(DinosaurEntity entity, HeavyRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        HeavyDinosaurEntity dino = (HeavyDinosaurEntity) entity;
        state.gait = Mth.lerp(partialTicks, dino.gaitOld, dino.gait);
        state.stride = Mth.lerp(partialTicks, dino.strideOld, dino.stride);
        state.run = Mth.lerp(partialTicks, dino.runOld, dino.run);
        state.turn = Mth.lerp(partialTicks, dino.turnOld, dino.turn);
        state.ridden = Mth.lerp(partialTicks, dino.riddenOld, dino.ridden);
        state.stalk = Mth.lerp(partialTicks, dino.stalkOld, dino.stalk);
        state.charge = Mth.lerp(partialTicks, dino.chargeOld, dino.charge);
        state.baby = Mth.clamp((1 - dino.getScale()) / 0.8F, 0, 1);
        state.saddled = dino.isSaddled();
        state.cloth = dino instanceof CompanionEntity companion ? companion.cloth() : CompanionEntity.UNDYED;
        state.armoured = dino instanceof CompanionEntity companion && companion.isArmoured();
        state.coat = dino instanceof CompanionEntity companion ? companion.coat().tint : -1;
        state.alpha = dino instanceof CompanionEntity companion && companion.isAlpha();
        state.bags = dino instanceof CompanionEntity companion && companion.hasBags();
        items.updateForLiving(state.carried, dino.getMainHandItem(), ItemDisplayContext.GROUND, dino);
        state.action = dino.action();
        state.actionTime = dino.actionAnimation.isStarted() ? dino.actionAnimation.getTimeInMillis(state.ageInTicks) / 50F : 0;
        state.rest = com.xdenside.dinosaurs.client.alive.RestPose.depth(dino, partialTicks);
    }

    /** Dead animals tip over on their side; raised by half their width so they lie on the ground and not in it. */
    @Override
    protected void setupRotations(HeavyRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        if (state.deathTime > 0) {
            float fall = Math.min(1, Mth.sqrt(Math.max(0, state.deathTime - 1) / 20 * 1.6F));
            poseStack.translate(0, fall * state.boundingBoxWidth * 0.42F / entityScale, 0);
        }
        if (state.rest > 0) {
            poseStack.translate(0, -state.rest, 0);
        }
        super.setupRotations(state, poseStack, bodyRot, entityScale);
    }

    /** The head and tail reach far outside the hit box; without this the animal vanishes at the screen edge. */
    @Override
    protected AABB getBoundingBoxForCulling(DinosaurEntity entity, float partialTicks) {
        return super.getBoundingBoxForCulling(entity, partialTicks).inflate(7, 2, 7);
    }

    /** Its coat colour, laid over the species texture. */
    @Override
    protected int getModelTint(HeavyRenderState state) {
        return state.alpha ? net.minecraft.util.ARGB.multiply(state.coat, ALPHA_TINT) : state.coat;
    }

    /** An alpha is darker than the rest of its kind, a little towards red. */
    private static final int ALPHA_TINT = 0xFFC4ACA4;

    /** Up close, an alpha's name says what it is. */
    @Override
    protected boolean shouldShowName(DinosaurEntity entity, double distanceToCameraSq) {
        return super.shouldShowName(entity, distanceToCameraSq) || entity instanceof CompanionEntity companion && companion.isAlpha() && !companion.isInvisible()
                && distanceToCameraSq < 24 * 24 && entity == entityRenderDispatcher.crosshairPickEntity && !net.minecraft.client.Minecraft.getInstance().gui.hud.isHidden() && !entity.isVehicle();
    }

    @Override
    public Identifier getTextureLocation(HeavyRenderState state) {
        return texture;
    }
}
