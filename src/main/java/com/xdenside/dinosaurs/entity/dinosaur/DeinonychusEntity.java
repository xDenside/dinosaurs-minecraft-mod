package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Deinonychus: a head taller than a Velociraptor, in packs of three or four in the red canyons. They do not come at
 * you head on: one holds your eye while the others swing out wide and come in from the sides. Its weapon is the sickle
 * claw on each foot. Only one that hatched beside a player is ever won; grown, it carries one rider: jump leaps, attack
 * kicks with the sickle claw.
 */
public class DeinonychusEntity extends PackHunterEntity implements PlayerRideableJumping {
    /** Ticks into a kick (Action.KICK) when the claw comes down. */
    public static final int KICK_TICK = 7;
    private static final int LEAP_REST = 26;
    private static final float WALK = 0.13F;
    private static final float RUN = 0.3F;

    private int leapRest;
    private float pace;

    public DeinonychusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.35);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(6);
        xpReward = 10;
    }

    @Override
    public double mouth() {
        return 1.8;
    }

    /** How far the sickle claw reaches from its middle. */
    public double kickReach() {
        return 2.4 * getScale();
    }

    /** The sickle claw: whatever stands in front within reach is hurt. A wild one kicks only its prey. */
    public void kick(ServerLevel level) {
        boolean hit = false;
        double reach = kickReach();
        LivingEntity prey = getTarget();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 1, reach),
                other -> other != this && other.isAlive() && !spares(other) && !getPassengers().contains(other))) {
            if (near.distanceTo(this) > reach + near.getBbWidth() / 2 || !isVehicle() && near != prey) {
                continue;
            }
            Vec3 to = near.position().subtract(position());
            float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
            if (angle < 60) {
                doHurtTarget(level, near);
                hit = true;
            }
        }
        playSound(hit ? ModSounds.VELOCIRAPTOR_BITE.get() : net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, hit ? 1.0F : 0.6F, getVoicePitch());
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.KICK) {
            if (!level().isClientSide() && tick == KICK_TICK) {
                kick((ServerLevel) level());
            }
            return;
        }
        super.onActionTick(action, tick);
    }

    @Override
    public void tick() {
        super.tick();
        if (leapRest > 0) {
            leapRest--;
        }
    }

    // --- in the saddle ----------------------------------------------------------------------------------------------

    @Override
    public int seats() {
        return 1;
    }

    @Override
    public boolean canSprint() {
        return isSaddled();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double bob = Math.sin(gait * Mth.TWO_PI * 2) * Mth.lerp(run, 0.03, 0.08) * stride;
        return new Vec3(0, 2.0 + bob, 0.3).scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        float limit = Mth.lerp(run, 9F, 5.5F);
        yRotO = getYRot();
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - getYRot()) * 0.25F, -limit, limit));
        yBodyRot = getYRot();
        yHeadRot = yBodyRot + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - yBodyRot), -45, 45);
        setXRot(rider.getXRot() * 0.4F);
        if (isInWater() && getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.58) {
            setDeltaMovement(getDeltaMovement().add(0, 0.05, 0));
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 self) {
        return new Vec3(rider.xxa * 0.25, 0, rider.zza < 0 ? rider.zza * 0.35 : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        float wanted = rider.zza <= 0 ? WALK * 0.7F : rider.isSprinting() ? RUN : WALK;
        pace = Mth.approach(pace, wanted, wanted > pace ? 0.01F : 0.02F);
        return pace * (0.92F + 0.16F * trust() / Bond.FULL) * com.xdenside.dinosaurs.registry.ModEffects.pace(rider);
    }

    /** The rider's attack key: a kick with the sickle claw. */
    @Override
    public void rideAttack() {
        if (action() != Action.KICK) {
            startAction(Action.KICK);
        }
    }

    @Override
    public boolean canJump() {
        return isSaddled() && !isInWater();
    }

    @Override
    public int getJumpCooldown() {
        return leapRest;
    }

    /** The jump key: a pounce, far and low, the way it leaps on prey. */
    @Override
    public void onPlayerJump(int amount) {
        if (leapRest > 0 || !onGround()) {
            return;
        }
        leapRest = LEAP_REST;
        float power = Mth.clamp(amount, 0, 100) / 100F;
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(0.35 + 0.65 * power);
        setDeltaMovement(getDeltaMovement().x + ahead.x, 0.42 + 0.3 * power, getDeltaMovement().z + ahead.z);
        needsSync = true;
        startAction(Action.POUNCE);
    }

    @Override
    public void handleStartJump(int amount) {
        if (leapRest <= 0 && isVehicle()) {
            playSound(net.minecraft.sounds.SoundEvents.HORSE_JUMP, 0.4F, 0.8F);
        }
    }

    @Override
    public void handleStopJump() {}

    @Override
    public float getVoicePitch() {
        return (young() ? 1.4F : 0.78F) + random.nextFloat() * 0.08F;
    }
}
