package com.xdenside.dinosaurs.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A giant dragonfly. Darts low over open water by day, hangs still for a moment, darts again; anyone who comes close
 * sends it off the other way. Nothing to tame or eat: it is there to be looked at.
 */
public class MeganeuraEntity extends AmbientCreature {
    /** How high over the water (or ground) it keeps. */
    private static final int LOW = 1;
    private static final int HIGH = 4;
    private static final double SHY = 5;

    private @Nullable Vec3 target;
    private int hover;

    public MeganeuraEntity(EntityType<? extends MeganeuraEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 2).add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // They are day fliers: after dark, out of sight, they are simply gone.
        if (level.isDarkOutside() && random.nextInt(200) == 0 && level.getNearestPlayer(this, 24) == null) {
            discard();
            return;
        }
        Player near = level.getNearestPlayer(getX(), getY(), getZ(), SHY, player -> !player.isSpectator());
        if (near != null) {
            // Away from them, fast, and a little up.
            Vec3 away = position().subtract(near.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5) : away;
            target = position().add(away.normalize().scale(10)).add(0, 1.5, 0);
            hover = 0;
        } else if (hover > 0) {
            hover--;
            target = null;
        } else if (target == null || target.distanceToSqr(position()) < 1 || random.nextInt(60) == 0) {
            target = pick(level);
            if (random.nextInt(3) == 0) {
                hover = 8 + random.nextInt(25);      // stops dead in the air for a moment, the way they do
            }
        }
        Vec3 move = getDeltaMovement();
        if (target == null) {
            setDeltaMovement(move.scale(0.6));
            return;
        }
        double fast = near != null ? 0.75 : 0.45;
        Vec3 to = target.subtract(position());
        Vec3 want = to.lengthSqr() > 1e-4 ? to.normalize().scale(fast) : Vec3.ZERO;
        Vec3 next = move.add(want.subtract(move).scale(0.25));
        setDeltaMovement(next);
        float yaw = (float) (Mth.atan2(next.z, next.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(getYRot() + Mth.wrapDegrees(yaw - getYRot()) * 0.6F);
        yBodyRot = yHeadRot = getYRot();
    }

    /** Somewhere a few blocks off, low over the surface below it, never into anything solid. */
    private Vec3 pick(ServerLevel level) {
        for (int i = 0; i < 6; i++) {
            double x = getX() + (random.nextDouble() - 0.5) * 14;
            double z = getZ() + (random.nextDouble() - 0.5) * 14;
            BlockPos column = BlockPos.containing(x, 0, z);
            if (!level.hasChunkAt(column)) {
                continue;
            }
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            double y = ground + LOW + random.nextDouble() * (HIGH - LOW);
            BlockPos at = BlockPos.containing(x, y, z);
            // Over water they stay; over dry land they turn back towards it if they can.
            boolean water = level.getFluidState(new BlockPos(column.getX(), ground - 1, column.getZ())).is(FluidTags.WATER);
            if (level.getBlockState(at).getCollisionShape(level, at).isEmpty() && (water || i >= 4)) {
                return new Vec3(x, y, z);
            }
        }
        return position().add(0, random.nextDouble() - 0.5, 0);
    }

    @Override
    public void tick() {
        super.tick();
        // Never sinks: a wing-beat lifts it out of anything it brushed.
        if (!level().isClientSide() && (isInWater() || isInLava())) {
            setDeltaMovement(getDeltaMovement().add(0, 0.2, 0));
        }
    }

    @Override
    public boolean isFlapping() {
        return tickCount % 6 == 0;
    }

    @Override
    protected float getSoundVolume() {
        return 0.15F;
    }

    @Override
    public float getVoicePitch() {
        return 1.8F;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEE_DEATH;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }
}
