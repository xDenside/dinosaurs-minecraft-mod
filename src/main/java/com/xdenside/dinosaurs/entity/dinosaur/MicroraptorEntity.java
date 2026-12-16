package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Microraptor: crow-sized, black with a blue-green sheen, four feathered wings. It cannot fly, but it scrambles up a
 * tree trunk to the canopy, sits there, and glides down and across to the next tree. Skittish; won with meat or fish.
 * A tame one follows its friend on foot and glides after it from wherever it sits.
 */
public class MicroraptorEntity extends HerdGrazerEntity {
    private static final EntityDataAccessor<Boolean> GLIDING = SynchedEntityData.defineId(MicroraptorEntity.class, EntityDataSerializers.BOOLEAN);
    /** Fastest it sinks while gliding, blocks per tick, before gravity. */
    public static final double SINK = 0.1;
    /** Its speed through the air while gliding, blocks per tick. */
    public static final double GLIDE = 0.3;
    private static final double CLIMB = 0.16;

    private @Nullable BlockPos climbTo;
    private int climbTicks;
    private float glideYaw = Float.NaN;

    public MicroraptorEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(64);
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(4);
        getAttribute(Attributes.ARMOR).setBaseValue(0);
        xpReward = 2;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GLIDING, false);
    }

    /** Spread out in the air, wings wide. */
    public boolean gliding() {
        return entityData.get(GLIDING);
    }

    public boolean climbing() {
        return climbTo != null;
    }

    /** Sitting up in a tree, on the leaves. */
    public boolean perched() {
        return onGround() && level().getBlockState(BlockPos.containing(getX(), getY() - 0.2, getZ())).is(BlockTags.LEAVES);
    }

    /**
     * The top of a tree close by worth climbing, standing on its leaves: at least three blocks above the ground under it
     * and not more than twenty above this one. Null when there is none.
     */
    public @Nullable BlockPos findTree() {
        for (int i = 0; i < 16; i++) {
            int x = Mth.floor(getX()) + random.nextInt(21) - 10;
            int z = Mth.floor(getZ()) + random.nextInt(21) - 10;
            int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (top - ground >= 3 && top - getY() >= 3 && top - getY() <= 20 && level().getBlockState(new BlockPos(x, top - 1, z)).is(BlockTags.LEAVES)
                    && level().getBlockState(new BlockPos(x, top, z)).isAir() && level().getBlockState(new BlockPos(x, top + 1, z)).isAir()) {
                return new BlockPos(x, top, z);
            }
        }
        return null;
    }

    /** Scrambles straight up the trunk and through the leaves to this spot on the top of the tree. */
    public void climb(BlockPos top) {
        climbTo = top;
        climbTicks = 0;
        getNavigation().stop();
        startAction(Action.NONE);
        noPhysics = true;
    }

    private void stopClimbing(boolean arrived) {
        BlockPos top = climbTo;
        climbTo = null;
        noPhysics = false;
        setDeltaMovement(Vec3.ZERO);
        if (arrived && top != null) {
            snapTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, getYRot(), 0);
        }
    }

    /** Pushes off from where it sits and glides this way. */
    public void launch(float yaw) {
        glideYaw = yaw;
        setYRot(yaw);
        yBodyRot = yaw;
        Vec3 ahead = Vec3.directionFromRotation(0, yaw).scale(GLIDE);
        setDeltaMovement(ahead.x, 0.32, ahead.z);
        needsSync = true;
        getNavigation().stop();
        playSound(net.minecraft.sounds.SoundEvents.PARROT_FLY, 0.25F, 1.4F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || climbTo == null) {
            return;
        }
        // Up the trunk: straight up first, then over to the spot once it is level with the top.
        climbTicks++;
        Vec3 to = Vec3.atBottomCenterOf(climbTo);
        double up = Math.min(CLIMB, to.y - getY());
        double flat = getY() > to.y - 1.2 ? 0.12 : 0.03;
        Vec3 across = to.subtract(position()).multiply(1, 0, 1);
        Vec3 step = across.length() > flat ? across.normalize().scale(flat) : across;
        setDeltaMovement(Vec3.ZERO);
        setPos(getX() + step.x, getY() + Math.max(0, up), getZ() + step.z);
        resetFallDistance();
        if (getY() >= to.y - 0.01 && across.length() < 0.2) {
            stopClimbing(true);
        } else if (climbTicks > 240 || hurtTime > 0) {
            stopClimbing(false);
        }
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide() && climbTo == null) {
            boolean air = !onGround() && !isInWater() && !isPassenger() && getDeltaMovement().y < -0.06;
            if (air) {
                // Wings out: it sinks slowly and keeps its speed, heading where it pushed off to, or just ahead.
                float yaw = Float.isNaN(glideYaw) ? getYRot() : Mth.approachDegrees(getYRot(), glideYaw, 8);
                setYRot(yaw);
                yBodyRot = yaw;
                Vec3 ahead = Vec3.directionFromRotation(0, yaw).scale(GLIDE);
                Vec3 v = getDeltaMovement();
                setDeltaMovement(Mth.lerp(0.25, v.x, ahead.x), Math.max(v.y, -SINK), Mth.lerp(0.25, v.z, ahead.z));
                resetFallDistance();
            } else if (onGround() || isInWater()) {
                glideYaw = Float.NaN;
            }
            if (air != gliding() && (air || onGround() || isInWater())) {
                entityData.set(GLIDING, air);
            }
        }
        super.aiStep();
    }

    /** No gravity while it climbs; nothing of that is saved, so it never wakes up floating. */
    @Override
    public boolean isNoGravity() {
        return climbTo != null || super.isNoGravity();
    }

    /** A trunk or the leaves it scrambles through do not choke it. */
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return climbTo != null && source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (climbTo != null) {
            stopClimbing(false);
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public float mealTrust() {
        return 21;      // about five meals
    }

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected boolean breaks(net.minecraft.world.level.block.state.BlockState state) {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 2.0F : 1.6F) + random.nextFloat() * 0.15F;
    }
}
