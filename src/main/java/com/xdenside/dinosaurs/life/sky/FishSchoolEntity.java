package com.xdenside.dinosaurs.life.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A school of small silvery fish in the shallows and over the reefs. One entity is the whole school: the server only moves
 * its middle about the water, and away (fast, all together) from anyone swimming, a boat, or a big swimming animal; the
 * renderer draws the ten to seventeen fish round that middle. Cannot be hit or caught; it is there to be swum through.
 */
public class FishSchoolEntity extends WaterAnimal {
    static final double FLEE = 6;
    private static final double CRUISE = 0.07;
    private static final double DART = 0.34;

    private @Nullable Vec3 target;
    private int fleeing;
    /** Where the last fright came from, so every turn while fleeing keeps away from it. */
    private @Nullable Vec3 scare;

    public FishSchoolEntity(EntityType<? extends FishSchoolEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4);
    }

    /** How many fish there are: fixed by the school's UUID, the same on the client. */
    public int fishCount() {
        return 10 + Math.floorMod(getUUID().hashCode(), 8);
    }

    public boolean fleeing() {
        return fleeing > 0;
    }

    /** People in the water, boats, and anything big that swims. */
    public static boolean scares(Entity entity) {
        if (entity instanceof FishSchoolEntity || entity instanceof AbstractFish || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (entity instanceof AbstractBoat) {
            return true;
        }
        if (entity instanceof Player) {
            return entity.isInWater();
        }
        return entity instanceof LivingEntity && entity.isInWater() && entity.getBbWidth() >= 0.5F;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if ((tickCount + getId()) % 4 == 0) {
            Entity threat = null;
            double best = FLEE * FLEE;
            for (Entity other : level.getEntities(this, getBoundingBox().inflate(FLEE, 3, FLEE), FishSchoolEntity::scares)) {
                double d = other.distanceToSqr(this);
                if (d < best) {
                    best = d;
                    threat = other;
                }
            }
            if (threat != null) {
                Vec3 away = position().subtract(threat.position()).multiply(1, 0.3, 1);
                away = away.lengthSqr() < 1e-3 ? new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5) : away;
                // Off to one side as well as away, the way a school swerves.
                Vec3 side = new Vec3(-away.z, 0, away.x).scale(random.nextBoolean() ? 0.5 : -0.5);
                scare = threat.position();
                fleeing = 24;
                target = water(level, position().add(away.normalize().add(side).normalize().scale(7)));
                if (target == null) {
                    target = pick(level);
                }
            }
        }
        if (fleeing > 0) {
            fleeing--;
        }
        if (target == null || target.distanceToSqr(position()) < 0.6 || random.nextInt(fleeing > 0 ? 400 : 90) == 0) {
            target = pick(level);
        }
        Vec3 move = getDeltaMovement();
        Vec3 want = Vec3.ZERO;
        if (target != null) {
            Vec3 to = target.subtract(position());
            want = to.lengthSqr() > 1e-4 ? to.normalize().scale(fleeing > 0 ? DART : CRUISE) : Vec3.ZERO;
        }
        Vec3 next = move.add(want.subtract(move).scale(fleeing > 0 ? 0.35 : 0.06));
        // never out of the water: what lies ahead must be water too
        BlockPos ahead = BlockPos.containing(position().add(0, 0.25, 0).add(next.scale(4)));
        if (!level.getFluidState(ahead).is(FluidTags.WATER)) {
            next = next.scale(0.2);
            target = pick(level);
        }
        setDeltaMovement(next);
        if (next.horizontalDistanceSqr() > 1e-5) {
            float yaw = (float) (Math.atan2(next.z, next.x) * (180 / Math.PI)) - 90;
            setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - getYRot()) * (fleeing > 0 ? 0.6F : 0.2F));
            yBodyRot = yHeadRot = getYRot();
        }
    }

    /** A place in the water near here, with water above it, so the school stays under the surface. */
    private @Nullable Vec3 pick(ServerLevel level) {
        for (int i = 0; i < 8; i++) {
            Vec3 at = water(level, position().add((random.nextDouble() - 0.5) * 14, (random.nextDouble() - 0.5) * 4, (random.nextDouble() - 0.5) * 14));
            // while fleeing, only somewhere further from the fright than here
            if (at != null && (fleeing <= 0 || scare == null || at.distanceToSqr(scare) > distanceToSqr(scare))) {
                return at;
            }
        }
        return null;
    }

    private static @Nullable Vec3 water(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        if (!level.hasChunkAt(pos) || !level.getFluidState(pos).is(FluidTags.WATER)) {
            return null;
        }
        if (!level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            pos = pos.below();
            if (!level.getFluidState(pos).is(FluidTags.WATER)) {
                return null;
            }
        }
        return new Vec3(at.x, pos.getY() + 0.3, at.z);
    }

    @Override
    public void travel(Vec3 input) {
        if (isInWater()) {
            move(MoverType.SELF, getDeltaMovement());
        } else {
            // stranded: it drops and flops back towards the water as the fish do
            setDeltaMovement(getDeltaMovement().add(0, -0.04, 0).multiply(0.9, 0.98, 0.9));
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    @Override
    public boolean isPickable() {
        return false;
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
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // only lack of water, the void and commands
        return (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(net.minecraft.world.damagesource.DamageTypes.DRY_OUT))
                && super.hurtServer(level, source, damage);
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return true;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }
}
