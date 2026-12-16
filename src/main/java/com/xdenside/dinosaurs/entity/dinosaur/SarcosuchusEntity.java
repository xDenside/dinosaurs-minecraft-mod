package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Sarcosuchus: a crocodile as long as a house. It lies still at the edge of the water for minutes on end, half under.
 * Whatever comes close to the bank it lunges at, grabs and rolls with; on land it is slow and soon gives up. It cannot be won.
 */
public class SarcosuchusEntity extends CompanionEntity {
    /** Ticks into a bite when the jaws shut. */
    public static final int BITE_TICK = 6;
    private static final int ROLL_BITES = 3;

    private @Nullable LivingEntity held;
    private int fullUntil;

    public SarcosuchusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
        getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).setBaseValue(1);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(adultStep());
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(6);
        xpReward = 14;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    public boolean canBeWon() {
        return false;
    }

    @Override
    public double mouth() {
        return 3.2;
    }

    @Override
    protected float adultStep() {
        return 1.1F;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** Ate not long ago: leaves everything alone for a while. */
    public boolean full() {
        return tickCount < fullUntil;
    }

    /** Lies at the edge: in water with dry ground within a block or two, or on the ground with water right beside it. */
    public boolean atBank() {
        return bank(blockPosition(), level());
    }

    /** Whether there is water close to this spot. */
    public static boolean nearWater(BlockPos pos, Level level, int reach) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-reach, -1, -reach), pos.offset(reach, 1, reach))) {
            if (level.getFluidState(near).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Shallow water beside dry ground, or dry ground beside water. */
    public static boolean bank(BlockPos pos, Level level) {
        boolean wet = level.getFluidState(pos).is(FluidTags.WATER);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side, 2);
            boolean nextWet = level.getFluidState(next).is(FluidTags.WATER) || level.getFluidState(next.below()).is(FluidTags.WATER) && level.getBlockState(next).isAir();
            if (wet != nextWet) {
                return true;
            }
        }
        return false;
    }

    /** Whether this is something it goes for: anything smaller than itself that comes to the water, players included. */
    public boolean prey(LivingEntity other) {
        if (other == this || !other.isAlive() || other instanceof SarcosuchusEntity || spares(other) || other.getBbWidth() > 2.2F || other.getBbHeight() > 3.2F) {
            return false;
        }
        if (other instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        return !(other instanceof CompanionEntity friend && friend.isTame() && friend.young());
    }

    /** Something in its jaws right now, or null. */
    public @Nullable LivingEntity held() {
        return held != null && held.isAlive() && !held.isRemoved() ? held : null;
    }

    /** The bite has landed: whatever it caught is held and rolled. */
    public void grab(LivingEntity prey) {
        if (prey.getBbWidth() < 1.6F && prey.getBbHeight() < 2.6F) {
            held = prey;
            prey.stopRiding();
            prey.ejectPassengers();
            startAction(Action.ROLL);
        }
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (level().isClientSide()) {
            if (action == Action.ROLL && isInWater() && tick % 3 == 0) {
                for (int i = 0; i < 4; i++) {
                    level().addParticle(ParticleTypes.SPLASH, getX() + random.nextGaussian() * 1.2, getY() + 0.8, getZ() + random.nextGaussian() * 1.2, 0, 0.1, 0);
                }
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (action == Action.BITE && tick == BITE_TICK) {
            LivingEntity target = getTarget();
            playSound(ModSounds.SARCOSUCHUS_BITE.get(), 1.4F, 0.8F + random.nextFloat() * 0.1F);
            if (target != null && inJaws(target)) {
                doHurtTarget(level, target);
                grab(target);
            }
        }
        if (action == Action.ROLL) {
            LivingEntity prey = held();
            if (prey == null) {
                return;
            }
            // Held in front of the jaws, and pulled down into the water with it.
            Vec3 jaws = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2.6 * getScale())).add(0, 0.2, 0);
            prey.setDeltaMovement(jaws.subtract(prey.position()).scale(0.5));
            prey.syncVelocity = true;
            if (tick % 12 == 6 && tick / 12 < ROLL_BITES) {
                prey.hurtServer(level, damageSources().mobAttack(this), 2.5F);
                playSound(ModSounds.SARCOSUCHUS_BITE.get(), 0.9F, 0.7F);
            }
            if (tick >= Action.ROLL.ticks - 1) {
                let(prey);
            }
        }
    }

    private boolean inJaws(LivingEntity target) {
        Vec3 jaws = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2.2 * getScale()));
        return target.position().distanceTo(jaws) < 2.4 + target.getBbWidth() / 2 && Math.abs(target.getY() - getY()) < 2.5;
    }

    /** Lets go and turns away for a while; whatever got away is thrown aside. */
    private void let(LivingEntity prey) {
        held = null;
        Vec3 away = prey.position().subtract(position()).multiply(1, 0, 1).normalize();
        prey.push(away.x * 0.6, 0.35, away.z * 0.6);
        prey.syncVelocity = true;
        if (!prey.isAlive()) {
            fullUntil = tickCount + 2400;
            heal(20);
        }
        setTarget(null);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        // Hit hard enough while it rolls, it lets go.
        if (hurt && held() != null && source.getEntity() != null && damage > 3) {
            startAction(Action.NONE);
            let(held);
        }
        return hurt;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target != null && !prey(target) ? null : target);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
        fullUntil = tickCount + 2400;
        return super.killedEntity(level, victim, source);
    }

    // --- body ------------------------------------------------------------------------------------------------------

    @Override
    protected float strideBlocks(float run) {
        return 2.2F;
    }

    @Override
    protected int feet() {
        return 4;
    }

    @Override
    protected float footWeight(float run) {
        return 0;
    }

    @Override
    protected void footfall(float weight) {}

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected float turnLimit() {
        return action() == Action.BITE ? 14 : 4;
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 20;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return action() == Action.NONE ? ModSounds.SARCOSUCHUS_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 1400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SARCOSUCHUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SARCOSUCHUS_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.2F;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.5F : 0.9F) + random.nextFloat() * 0.1F;
    }

    /** Blocks to the water, looking around this spot; -1 if there is none. */
    public static double toWater(LivingEntity from, int reach) {
        BlockPos at = from.blockPosition();
        double best = -1;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-reach, -2, -reach), at.offset(reach, 1, reach))) {
            if (from.level().getFluidState(pos).is(FluidTags.WATER)) {
                double d = Math.sqrt(pos.distToCenterSqr(from.position()));
                if (best < 0 || d < best) {
                    best = d;
                }
            }
        }
        return best < 0 ? -1 : Mth.clamp(best, 0, reach * 2);
    }
}
