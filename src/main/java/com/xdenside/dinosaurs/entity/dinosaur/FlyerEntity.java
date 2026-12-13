package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Soars in wide circles over one place for a while, then the flock moves on. Now and then one drops to skim the
 * ground or the water and climbs back. The leader picks the place; the others circle it at their own distance.
 */
public class FlyerEntity extends HeavyDinosaurEntity {
    private static final double SPEED = 0.46;

    private FlyerEntity leader = this;
    private Vec3 centre;
    private double radius;
    private double height;
    private int way;
    private int moveOn;
    private int lowUntil;
    private int nextDive;

    public FlyerEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        radius = 16 + random.nextInt(22);
        height = 26 + random.nextInt(26);
        way = random.nextBoolean() ? 1 : -1;
        nextDive = 500 + random.nextInt(900);
        xpReward = 4;
    }

    @Override
    protected void registerGoals() {
        // Steers itself in customServerAiStep().
    }

    @Override
    protected void customServerAiStep(net.minecraft.server.level.ServerLevel level) {
        if (tickCount % 60 == 1) {
            leader = level.getEntitiesOfClass(FlyerEntity.class, getBoundingBox().inflate(90), other -> other.isAlive() && other.getType() == getType())
                    .stream().min(Comparator.comparingInt(Entity::getId)).orElse(this);
            way = leader == this ? way : leader.way;
        }
        if (centre == null || leader == this && tickCount > moveOn) {
            moveOn = tickCount + 700 + random.nextInt(900);
            double angle = random.nextDouble() * Math.PI * 2;
            double far = centre == null ? 0 : 45 + random.nextInt(60);
            Vec3 from = centre == null ? position() : centre;
            Vec3 next = from.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
            if (level.hasChunkAt(BlockPos.containing(next))) {
                centre = next;
            }
        }
        if (leader != this && leader.centre != null) {
            centre = leader.centre;
        }
        if (centre == null) {
            centre = position();
        }
        if (tickCount > nextDive) {
            nextDive = tickCount + 700 + random.nextInt(1200);
            lowUntil = tickCount + 130;
        }

        // Aim a little way ahead round the circle.
        double angle = Math.atan2(getZ() - centre.z, getX() - centre.x) + way * 12 / radius;
        Vec3 goal = new Vec3(centre.x + Math.cos(angle) * radius, 0, centre.z + Math.sin(angle) * radius);
        Vec3 flat = new Vec3(goal.x - getX(), 0, goal.z - getZ()).normalize();
        Vec3 look = position().add(flat.scale(14));
        int ground = Math.max(groundAt(level, position()), Math.max(groundAt(level, look), groundAt(level, position().add(flat.scale(26)))));
        boolean low = tickCount < lowUntil;
        double wantedY = ground + (low ? 2.2 : height);
        double climb = Mth.clamp((wantedY - getY()) * 0.03, low ? -0.34 : -0.12, 0.26);

        float yaw = (float) Math.toDegrees(Math.atan2(-flat.x, flat.z));
        float turn = Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -3.2F, 3.2F);
        setYRot(getYRot() + turn);
        yBodyRot = yHeadRot = getYRot();
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        double speed = SPEED * (climb < -0.15 ? 1.35 : 1);
        Vec3 wanted = new Vec3(ahead.x * speed, climb, ahead.z * speed);
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.12));
        setXRot((float) -Math.toDegrees(Math.atan2(getDeltaMovement().y, speed)));
        if (horizontalCollision) {      // up and over
            setDeltaMovement(getDeltaMovement().x, 0.32, getDeltaMovement().z);
        }
    }

    private static int groundAt(Level level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return level.hasChunkAt(pos) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) : 80;
    }

    @Override
    public void travel(Vec3 input) {
        if (!isAlive()) {
            setNoGravity(false);
            super.travel(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean onClimbable() {
        return false;
    }

    /** gait counts wing beats; run is how hard it beats: 0 is a still glide. */
    @Override
    protected void tickBody() {
        gaitOld = gait;
        runOld = run;
        turnOld = turn;
        strideOld = stride;
        float work = Mth.clamp((float) (getY() - yo) * 7 + 0.1F + (Mth.sin((tickCount + getId() * 37) * 0.021F) > 0.55F ? 0.7F : 0), 0, 1);
        run = Mth.lerp(0.08F, run, isAlive() ? work : 0);
        gait += 0.028F + run * 0.034F;
        turn = Mth.lerp(0.1F, turn, Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO), -4, 4));
        stride = Mth.lerp(0.1F, stride, (float) Mth.clamp(getY() - yo, -0.4, 0.4));
    }

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected float strideBlocks(float run) {
        return 1;
    }

    @Override
    protected int feet() {
        return 1;
    }

    @Override
    protected float footWeight(float run) {
        return 0;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.PTERANODON_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.PTERANODON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.PTERANODON_HURT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected float getSoundVolume() {
        return 3.2F;
    }

    @Override
    public float getVoicePitch() {
        return 0.9F + random.nextFloat() * 0.2F;
    }
}
