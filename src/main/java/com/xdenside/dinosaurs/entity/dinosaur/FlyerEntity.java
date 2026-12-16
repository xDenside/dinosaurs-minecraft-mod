package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.entity.ai.CompanionGoals;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Soars in wide circles over one place for a while, then the flock moves on. Now and then one drops to skim the
 * ground or the water and climbs back. The leader picks the place; the others circle it at their own distance. Whoever
 * takes an egg is dived at. One that hatched beside a player walks on its folded wings until it is big enough to fly,
 * then follows its friend on the ground or through the air and carries two.
 *
 * <p>In the saddle it glides where the rider looks: diving gathers speed, climbing spends it, forward beats the wings,
 * sprint beats them harder, jump climbs and back slows it down to land.
 *
 * <p>The Quetzalcoatlus is the same animal drawn far bigger: it circles higher and wider, flies faster and turns slower,
 * and now and then lands on open ground to stalk about on its folded wings, snapping up small animals like a stork.
 */
public class FlyerEntity extends CompanionEntity {
    private static final EntityDataAccessor<Boolean> AIR = SynchedEntityData.defineId(FlyerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 0.46;
    private static final int SWOOPS = 4;
    private static final double[] SEATS = {3.5 / 16, -5.5 / 16};

    private FlyerEntity leader = this;
    private Vec3 centre;
    private double radius;
    private double height;
    private int way;
    private int moveOn;
    private int lowUntil;
    private int nextDive;

    private boolean air;
    /** A wild Quetzalcoatlus on the ground walks about until this tick, then takes off again. */
    private int strollUntil;
    private int airTicks;
    private int offGround;
    private double pace;
    private int swoops;
    private int pullOut;
    private int roamUntil;
    private int nextClaw;

    public FlyerEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(adultStep());
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.3);
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(8);
        setAir(true);
        radius = giant() ? 30 + random.nextInt(30) : 16 + random.nextInt(22);
        height = giant() ? 44 + random.nextInt(30) : 26 + random.nextInt(26);
        way = random.nextBoolean() ? 1 : -1;
        nextDive = 500 + random.nextInt(900);
        xpReward = 4;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AIR, false);
    }

    // --- on the ground or not ---------------------------------------------------------------------------------------

    public boolean flying() {
        return air;
    }

    @Override
    public boolean grounded() {
        return !air;
    }

    private void setAir(boolean flies) {
        if (air != flies) {
            air = flies;
            airTicks = 0;
            fallDistance = 0;
        }
        if (!level().isClientSide()) {
            entityData.set(AIR, flies);
        }
    }

    /** Off the ground with one big push. */
    public void launch() {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(0.3);
        getNavigation().stop();
        setAir(true);
        pace = 0.4;
        setDeltaMovement(ahead.x, 0.72, ahead.z);
        needsSync = true;
    }

    @Override
    public boolean isNoGravity() {
        return air;
    }

    @Override
    public void tick() {
        boolean steered = getControllingPassenger() instanceof Player;
        if (level().isClientSide()) {
            if (!steered || !canSimulateMovement()) {
                air = entityData.get(AIR);
            }
        } else if (air && young()) {
            setAir(false);
        } else if (steered) {      // the rider's game flies it; the server only sees where it is
            offGround = onGround() || isInWater() ? 0 : offGround + 1;
            if (air && offGround == 0 || !air && offGround > 3) {
                setAir(!air);
            }
        }
        airTicks++;
        super.tick();
    }

    @Override
    public double mouth() {
        return giant() ? 2.8 : 1.6;
    }

    @Override
    protected float adultStep() {
        return 1.1F;
    }

    @Override
    public float adultSize() {
        return giant() ? 2.5F : 1.45F;
    }

    @Override
    public boolean canBeWon() {
        return false;
    }

    @Override
    public boolean isFlyingVehicle() {
        return true;
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return !air;
    }

    @Override
    protected float turnLimit() {
        return 14;
    }

    @Override
    public void betrayedBy(Player thief) {
        super.betrayedBy(thief);
        swoops = 0;
        pullOut = tickCount + random.nextInt(50);
    }

    /** The Quetzalcoatlus: bigger, higher, faster, and it likes to walk. */
    public boolean giant() {
        return species() == Species.QUETZALCOATLUS;
    }

    // --- flying by itself -------------------------------------------------------------------------------------------

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (isTame()) {
            if (air) {
                tameFlight(level);
            } else if (!young()) {
                considerTakingOff(level);
            }
            return;
        }
        if (!air) {
            if (giant()) {
                stroll(level);
            } else if (perchUntil != 0 && (tickCount > perchUntil || isInWater() || getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 40)) {
                perchUntil = 0;
                perchAt = null;
                launch();
            }
            return;
        }
        if (perchAt != null && glideDown(level)) {
            return;
        }
        if (giant() && tickCount % 200 == 0 && random.nextInt(6) == 0 && !young() && land(level)) {
            return;
        }
        if (swoop(level)) {
            return;
        }
        circle(level);
    }

    /** Down on whoever robbed the nest, claws first, and up again; a few times, then it calms down. */
    private boolean swoop(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null) {
            return false;
        }
        if (!target.isAlive() || swoops >= SWOOPS || distanceTo(target) > 90) {
            setTarget(null);
            return false;
        }
        if (tickCount < pullOut) {
            return false;
        }
        Vec3 to = target.position().subtract(position());
        double far = to.horizontalDistance();
        steer(to, target.getY() + (far > 24 ? 12 : 0.9), 0.78, 8, 0.5);
        if (far < 24) {      // one straight line down to it
            double sink = Mth.clamp((target.getY() + 0.7 - getY()) / Math.max(far / 0.78, 2), -0.8, 0.4);
            setDeltaMovement(getDeltaMovement().x, Mth.lerp(0.4, getDeltaMovement().y, sink), getDeltaMovement().z);
        }
        if (distanceTo(target) < 2.4) {
            doHurtTarget(level, target);
            fling(target, 0.5, 0.3);
            playAmbientSound();
            swoops++;
            pullOut = tickCount + 70;
        } else if (far < 8 && to.dot(getDeltaMovement().multiply(1, 0, 1)) < 0) {      // missed
            swoops++;
            pullOut = tickCount + 70;
        }
        return true;
    }

    /** Turns and moves towards a point, at most this fast. */
    private void steer(Vec3 to, double wantedY, double speed, float limit, double sink) {
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float off = Mth.wrapDegrees(yaw - getYRot());
        setYRot(getYRot() + Mth.clamp(off, -limit, limit));
        yBodyRot = yHeadRot = getYRot();
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(speed * (Math.abs(off) > 70 ? 0.45 : 1));
        double climb = Mth.clamp((wantedY - getY()) * 0.09, -sink, 0.4);
        setDeltaMovement(getDeltaMovement().lerp(new Vec3(ahead.x, horizontalCollision ? 0.35 : climb, ahead.z), 0.18));
        setXRot((float) -Math.toDegrees(Math.atan2(getDeltaMovement().y, Math.max(speed, 0.2))));
    }

    private @Nullable Player company() {
        Player friend = order() == Bond.Order.FOLLOW ? bond().friend() : null;
        return friend == null || friend.isSpectator() || !friend.isAlive() ? null : friend;
    }

    private static boolean aloft(Player friend) {
        Entity vehicle = friend.getRootVehicle();
        return vehicle instanceof FlyerEntity flyer && flyer.air || friend.isFallFlying();
    }

    private void considerTakingOff(ServerLevel level) {
        Player friend = company();
        if (friend != null && friend.getRootVehicle() != this && (distanceTo(friend) > 18 || aloft(friend)) || order() == Bond.Order.WANDER && random.nextInt(500) == 0) {
            BlockPos above = blockPosition().above(2);
            if (onGround() && level.noCollision(this, getBoundingBox().expandTowards(0, 3, 0)) || isInWater() && level.getBlockState(above).isAir()) {
                roamUntil = tickCount + 700 + random.nextInt(600);
                launch();
            }
        }
    }

    private void tameFlight(ServerLevel level) {
        if (order() == Bond.Order.WANDER && tickCount < roamUntil) {
            circle(level);
            return;
        }
        Player friend = company();
        if (friend != null && aloft(friend)) {      // wing to wing
            Vec3 side = Vec3.directionFromRotation(0, friend.getRootVehicle().getYRot()).scale(-5).add(Vec3.directionFromRotation(0, friend.getRootVehicle().getYRot() + (getId() % 2 == 0 ? 90 : -90)).scale(9));
            Vec3 to = friend.getRootVehicle().position().add(side).subtract(position());
            steer(to.horizontalDistance() < 6 ? friend.getRootVehicle().getLookAngle() : to, friend.getRootVehicle().getY() + 1, Mth.clamp(0.35 + to.horizontalDistance() * 0.03, 0.4, 1.15), 7, 0.6);
            return;
        }
        Vec3 spot = friend != null ? friend.position() : order() == Bond.Order.WANDER && hasHome() ? Vec3.atBottomCenterOf(getHomePosition()) : position();
        Vec3 to = spot.subtract(position()).multiply(1, 0, 1);
        double far = Math.max(0, to.length() - (friend != null ? 5 : 0));
        if (friend != null && far > 110 && friend.getRootVehicle().onGround() && CompanionGoals.join(this, friend)) {
            setAir(false);
            return;
        }
        if (far < 2.5) {
            steer(Vec3.directionFromRotation(0, getYRot()), getY() - 4, 0.05, 2, 0.26);
        } else {
            int ground = Math.max(groundAt(level, position()), groundAt(level, position().add(to.normalize().scale(8))));
            double high = far > 12 ? Math.max(ground + 5, spot.y + 7) : Math.max(spot.y, ground) + far * 0.6;
            steer(to, high, Mth.clamp(far * 0.05, 0.14, 0.9), 8, 0.3);
        }
        if (airTicks > 12 && (onGround() || isInWater())) {
            setAir(false);
            setDeltaMovement(Vec3.ZERO);
            if (friend != null && Math.abs(friend.getY() - getY()) > 4 && friend.getRootVehicle().onGround()) {      // it sits in a treetop
                CompanionGoals.join(this, friend);
            }
        }
    }

    private void circle(ServerLevel level) {
        if (tickCount % 60 == 1) {
            leader = level.getEntitiesOfClass(FlyerEntity.class, getBoundingBox().inflate(90), other -> other.isAlive() && other.getType() == getType() && other.isTame() == isTame())
                    .stream().min(Comparator.comparingInt(Entity::getId)).orElse(this);
            way = leader == this ? way : leader.way;
        }
        if (centre == null || leader == this && tickCount > moveOn) {
            moveOn = tickCount + 700 + random.nextInt(900);
            double angle = random.nextDouble() * Math.PI * 2;
            double far = centre == null ? 0 : 45 + random.nextInt(60);
            Vec3 from = hasHome() ? Vec3.atCenterOf(getHomePosition()) : centre == null ? position() : centre;
            far = hasHome() ? random.nextInt(45) : far;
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

    // --- scavenging (see alive/Carcasses) ----------------------------------------------------------------------------

    private @Nullable Vec3 perchAt;
    private int perchUntil;

    /** A wild one circles over this spot for a while. */
    public void circleOver(Vec3 spot, int ticks) {
        if (!isTame()) {
            centre = spot;
            moveOn = tickCount + ticks;
        }
    }

    /** A wild one glides down to this spot, stands about there until the time is up, and takes off again. */
    public void perch(Vec3 spot, int ticks) {
        if (!isTame() && !young()) {
            perchAt = spot;
            perchUntil = tickCount + ticks;
        }
    }

    /** Whether it is down on the ground beside a carcass, or on its way there. */
    public boolean perching() {
        return perchUntil != 0;
    }

    /** A long glide down to the perch; true while it is on the way. */
    private boolean glideDown(ServerLevel level) {
        if (tickCount > perchUntil) {
            perchAt = null;
            perchUntil = 0;
            return false;
        }
        Vec3 to = perchAt.subtract(position());
        double far = to.horizontalDistance();
        steer(to, perchAt.y + Math.min(far * 0.45, 30), Mth.clamp(far * 0.04, 0.18, 0.6), 6, 0.35);
        if (far < 2.5 && getY() - perchAt.y < 2.5 || airTicks > 40 && onGround()) {
            setAir(false);
            setDeltaMovement(getDeltaMovement().multiply(0.3, 0, 0.3));
        }
        return true;
    }

    /** Comes down on open dry ground below, if there is any, for a walk. */
    private boolean land(ServerLevel level) {
        BlockPos below = BlockPos.containing(getX(), groundAt(level, position()), getZ());
        if (!level.getFluidState(below.below()).isEmpty() || !level.getBlockState(below.below()).isSolid() || level.getBlockState(below.below()).is(net.minecraft.tags.BlockTags.LEAVES)) {
            return false;
        }
        centre = Vec3.atBottomCenterOf(below);
        strollUntil = tickCount + 600 + random.nextInt(900);
        setAir(false);
        setDeltaMovement(getDeltaMovement().multiply(0.3, 0, 0.3).add(0, -0.25, 0));
        return true;
    }

    /** Stalks about on its folded wings and snaps up anything small; then runs a few steps and is off. */
    private void stroll(ServerLevel level) {
        if (tickCount > strollUntil || isInWater() || getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 60) {
            launch();
            return;
        }
        if (tickCount % 40 == 0) {
            net.minecraft.world.entity.LivingEntity prey = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, getBoundingBox().inflate(10, 3, 10),
                    e -> e.isAlive() && e != this && e.getBbHeight() < 0.9F && !(e instanceof Player) && !(e instanceof CompanionEntity c && c.isTame())).stream().findFirst().orElse(null);
            if (prey != null && distanceTo(prey) < mouth() + 1) {
                doHurtTarget(level, prey);
                playSound(SoundEvents.FOX_BITE, 0.6F, 0.6F);
            } else if (prey != null) {
                getNavigation().moveTo(prey, 1.0);
            } else if (getNavigation().isDone()) {
                Vec3 to = net.minecraft.world.entity.ai.util.LandRandomPos.getPos(this, 12, 4);
                if (to != null) {
                    getNavigation().moveTo(to.x, to.y, to.z, 0.8);
                }
            }
        }
    }

    private static int groundAt(Level level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return level.hasChunkAt(pos) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) : 80;
    }

    @Override
    public void travel(Vec3 input) {
        if (!isAlive()) {
            air = false;
        }
        if (!air) {
            super.travel(input);
            return;
        }
        if (getControllingPassenger() instanceof Player rider) {
            soar(rider);
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    // --- in the saddle ----------------------------------------------------------------------------------------------

    @Override
    public int seats() {
        return SEATS.length;
    }

    @Override
    protected boolean boardable() {
        return !air || onGround();
    }

    @Override
    public boolean canSprint() {
        return isSaddled();
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        float off = Mth.wrapDegrees(rider.getYRot() - getYRot());
        float limit = (air ? (float) Mth.clampedLerp(pace, 7, 4) : 9) * (giant() ? 0.75F : 1);
        yRotO = getYRot();
        setYRot(getYRot() + Mth.clamp(off * 0.16F, -limit, limit));
        yBodyRot = yHeadRot = getYRot();
        setXRot(rider.getXRot());
        if (!canSimulateMovement()) {
            return;
        }
        if (!air) {
            offGround = onGround() ? 0 : offGround + 1;
            if (rider.isJumping() && (onGround() || isInWater())) {
                launch();
            } else if (offGround > 5 && !isInWater()) {      // walked off an edge: that is what wings are for
                setAir(true);
                pace = 0.3;
            }
            if (isInWater()) {
                setDeltaMovement(getDeltaMovement().add(0, 0.05, 0));
            }
        } else if (airTicks > 8 && (onGround() || isInWater())) {
            setAir(false);
            setDeltaMovement(getDeltaMovement().multiply(0.4, 0, 0.4));
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 self) {
        return air ? Vec3.ZERO : new Vec3(rider.xxa * 0.4, 0, rider.zza < 0 ? rider.zza * 0.4 : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return rider.isSprinting() ? 0.15F : 0.1F;
    }

    /** One tick of flight: speed is kept along the way it looks and traded for height. */
    private void soar(Player rider) {
        boolean beats = rider.zza > 0;
        boolean brakes = rider.zza < 0;
        boolean climbs = rider.isJumping();
        float pitch = Mth.clamp(rider.getXRot(), -55, 75);
        double fast = giant() ? 1.3 : 1;
        double wanted = (brakes ? 0.1 : beats && rider.isSprinting() ? 0.95 : beats ? 0.62 : climbs ? 0.45 : 0.36) * fast;
        pace += Math.sin(pitch * Mth.DEG_TO_RAD) * (pitch > 0 ? 0.032 : 0.012);
        pace = pace < wanted ? Math.min(wanted, pace + (beats ? 0.02 : 0.006)) : Math.max(wanted, pace - (brakes ? 0.035 : 0.0025 + (pace - wanted) * 0.012));
        pace = Mth.clamp(pace, 0.06, 1.5 * fast);
        if (horizontalCollision && airTicks > 5) {
            pace = Math.min(pace, 0.25);
        }
        Vec3 way = Vec3.directionFromRotation(brakes ? Math.max(pitch * 0.3F, 0) : pitch, getYRot()).scale(pace);
        double lift = climbs ? 0.3 : brakes ? -0.17 : beats ? -0.005 : -0.06;
        double y = way.y + lift;
        if (getY() > level().getMaxY() + 40) {
            y = Math.min(y, 0);
        }
        setDeltaMovement(getDeltaMovement().lerp(new Vec3(way.x, y, way.z), airTicks < 10 ? 0.08 : 0.2));
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double ahead = SEATS[Mth.clamp(getPassengers().indexOf(passenger), 0, SEATS.length - 1)];
        double fold = level().isClientSide() ? stalk : air ? 0 : 1;
        double fly = 1 - fold;
        // The same moves as in PteranodonModel.
        double joint = Mth.lerp(fold, 14, 20) / 16 + Math.cos(gait * Mth.TWO_PI) * 2.2 / 16 * run * fly;
        double nose = fly * stride * 1.1 + fold * 24 * Mth.DEG_TO_RAD;
        double bank = fly * turn * 0.16;
        double up = 9 / 16.0;
        Vec3 at = new Vec3(-Math.sin(bank) * up, joint + up * Math.cos(nose) * Math.cos(bank) + ahead * Math.sin(nose), ahead * Math.cos(nose) - up * Math.sin(nose));
        return at.scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** Claws: whatever is right below or in front. */
    @Override
    public void rideAttack() {
        if (tickCount < nextClaw || !(level() instanceof ServerLevel level)) {
            return;
        }
        nextClaw = tickCount + 14;
        boolean hit = false;
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(2.6);
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.8, 0.2, 0.8).expandTowards(ahead.x, air ? -2.4 : 0, ahead.z), e -> e.isAlive() && !spares(e))) {
            doHurtTarget(level, other);
            fling(other, 0.6, 0.35);
            hit = true;
        }
        playSound(hit ? ModSounds.VELOCIRAPTOR_BITE.get() : SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 0.8F);
    }

    /** Nobody falls to their death because they let go: they float down. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (air && !level().isClientSide() && passenger instanceof Player player && !isRemoved()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 500, 0, false, false));
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return air ? passenger.position() : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Flying", air);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setAir(input.getBooleanOr("Flying", true));
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean onClimbable() {
        return false;
    }

    /**
     * In the air gait counts wing beats, run is how hard it beats (0 is a still glide) and stride is the climb. On the
     * ground gait and stride are steps as usual. stalk says how far the wings are folded.
     */
    @Override
    protected void tickBody() {
        gaitOld = gait;
        runOld = run;
        turnOld = turn;
        strideOld = stride;
        stalkOld = stalk;
        stalk = Mth.approach(stalk, air ? 0 : 1, 0.1F);
        float moved = (float) Math.hypot(getX() - xo, getZ() - zo);
        float rise = (float) (getY() - yo);
        turn = Mth.lerp(0.1F, turn, Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO), -4, 4));
        if (!air && isAlive()) {
            stride = Mth.lerp(0.25F, stride, Mth.clamp(moved / 0.05F, 0, 1));
            run = Mth.lerp(0.15F, run, 0);
            gait += moved / (1.5F * getScale());
            return;
        }
        boolean rests = Mth.sin((tickCount + getId() * 37) * 0.021F) <= 0.55F;
        float work = rise * 7 + 0.1F + (rests ? 0 : 0.7F) + (isVehicle() && rise > -0.12F ? Mth.clamp((moved - 0.5F) * 2.2F, 0, 0.8F) : 0) + (moved < 0.2F ? 0.7F : 0);
        run = Mth.lerp(0.08F, run, isAlive() ? Mth.clamp(work, 0, 1) : 0);
        gait += 0.028F + run * 0.034F;
        stride = Mth.lerp(0.1F, stride, Mth.clamp(rise, -0.4F, 0.4F));
        if (isTame() && run > 0.3F && Mth.floor(gait) != Mth.floor(gaitOld)) {
            stepper.step(this, SoundEvents.ENDER_DRAGON_FLAP, 0.05F + run * 0.1F, 1.5F + random.nextFloat() * 0.15F);
        }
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
        return giant() ? ModSounds.QUETZALCOATLUS_AMBIENT.get() : ModSounds.PTERANODON_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return giant() ? ModSounds.QUETZALCOATLUS_HURT.get() : ModSounds.PTERANODON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return giant() ? ModSounds.QUETZALCOATLUS_HURT.get() : ModSounds.PTERANODON_HURT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return isTame() ? 1200 : 600;
    }

    @Override
    protected float getSoundVolume() {
        return isTame() ? 1.2F : 3.2F;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.6F : giant() ? 0.75F : 0.9F) + random.nextFloat() * 0.2F;
    }
}
