package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Animals of the sea. They steer themselves through the water instead of walking a path: the Plesiosaurus roams the shallows
 * and the open sea in small groups, comes up to breathe and can be won over with fish and ridden, two at a time, under water.
 * The Mosasaurus keeps to deep water: it circles below whoever swims or rows out there, then comes up fast. After a bite it
 * backs off for a while, so there is a chance to get away; it never follows anyone into the shallows.
 * Ichthyosaurus pods race alongside boats and leap clear of the water. The Archelon, the giant turtle, drifts slowly near
 * the surface; its back is firm enough to stand on, and it keeps still while somebody does.
 */
public class SwimmerEntity extends CompanionEntity {
    /** Blocks of water a Mosasaurus needs under it; shallower than this it turns back. */
    public static final int DEEP = 7;
    /** Seats, blocks ahead of the middle of its back, and how high the back is over the body's middle: as in plesiosaurus.py. */
    private static final double[] SEATS = {10.0 / 16, -2.0 / 16};
    private static final double PIVOT = 14.0 / 16, BACK = 13.0 / 16;

    private enum Hunt { NONE, CIRCLE, STRIKE, BACK_OFF }

    private @Nullable Vec3 goal;
    private int goalUntil;
    private int breatheAt;
    private Hunt hunt = Hunt.NONE;
    private int huntUntil;
    private int hungryAt;
    private float circleWay = 1;
    private int nextBite;
    private int beached;
    private int nextLeap;
    /** An Archelon holds still until this tick: somebody is standing on it. */
    private int stillUntil;

    public SwimmerEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(hunter() ? 14 : 8);
        breatheAt = 400 + random.nextInt(800);
        hungryAt = 100 + random.nextInt(200);
        circleWay = random.nextBoolean() ? 1 : -1;
        xpReward = hunter() ? 20 : 6;
        // It keeps the pitch it swims at; a land animal's eyes level out every tick.
        lookControl = new net.minecraft.world.entity.ai.control.LookControl(this) {
            @Override
            protected boolean resetXRotOnTick() {
                return !isInWater();
            }
        };
    }

    /** Ichthyosaurus: races boats in pods and leaps. */
    public boolean pod() {
        return species() == Species.ICHTHYOSAURUS;
    }

    /** Archelon: slow, near the surface, a raft for anyone who climbs on. */
    public boolean turtle() {
        return species() == Species.ARCHELON;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        if (!turtle() || young() || !isAlive()) {
            return false;
        }
        return level().isClientSide() && other instanceof Player && other.getY() >= getBoundingBox().maxY - 0.05 || tickCount < stillUntil;
    }

    @Override
    public boolean isPushable() {
        return !turtle() && super.isPushable();
    }

    /** The Mosasaurus; the Plesiosaurus is the gentle one. */
    public boolean hunter() {
        return species() == Species.MOSASAURUS;
    }

    public boolean swimming() {
        return isInWater();
    }

    @Override
    public boolean grounded() {
        return !isInWater();
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return isInWater() && isAlive();
    }

    @Override
    public boolean canBeWon() {
        return !hunter();
    }

    @Override
    public double mouth() {
        return hunter() ? 4.6 : pod() ? 1.8 : turtle() ? 2.0 : 3.4;
    }

    @Override
    protected float adultStep() {
        return 1.1F;
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return entity instanceof SwimmerEntity || entity instanceof AbstractBoat;
    }

    @Override
    protected float turnLimit() {
        return hunter() ? 4 : turtle() ? 3 : pod() ? 10 : 7;
    }

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

    // --- where the water is -----------------------------------------------------------------------------------------

    private boolean water(BlockPos pos) {
        return level().getFluidState(pos).is(FluidTags.WATER);
    }

    /** Height of the water's surface over this column, or NaN if the spot is not in water. */
    private double surface(Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
        if (!water(pos)) {
            return Double.NaN;
        }
        for (int k = 0; k < 64 && water(pos.above()); k++) {
            pos.move(0, 1, 0);
        }
        return pos.getY() + level().getFluidState(pos).getHeight(level(), pos);
    }

    /** Blocks of water in this column, from the floor to the surface. */
    public int depth(Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
        if (!water(pos)) {
            return 0;
        }
        int deep = 1;
        BlockPos.MutableBlockPos down = pos.mutable();
        for (int k = 0; k < 64 && water(down.move(0, -1, 0)); k++) {
            deep++;
        }
        for (int k = 0; k < 64 && water(pos.move(0, 1, 0)); k++) {
            deep++;
        }
        return deep;
    }

    private double floor(Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
        for (int k = 0; k < 64 && water(pos); k++) {
            pos.move(0, -1, 0);
        }
        return pos.getY() + 1;
    }

    // --- swimming by itself -----------------------------------------------------------------------------------------

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isVehicle() && getControllingPassenger() instanceof Player) {
            return;
        }
        if (!isInWater()) {
            if (pod() && !onGround()) {       // mid-leap: tip the nose down for the dive
                setXRot(Mth.approach(getXRot(), 40, 6));
                return;
            }
            ashore(level);
            return;
        }
        beached = 0;
        if (hunter() ? hunt(level) : flee(level)) {
            return;
        }
        if (turtle() && raft(level)) {
            return;
        }
        if (isTame() && tameSwim(level)) {
            return;
        }
        if (pod() && escort(level)) {
            return;
        }
        roam(level);
    }

    /** Somebody standing on its back: it holds still with its shell just out of the water. */
    private boolean raft(ServerLevel level) {
        AABB top = getBoundingBox();
        boolean carrying = !level.getEntitiesOfClass(Player.class, new AABB(top.minX, top.maxY - 0.2, top.minZ, top.maxX, top.maxY + 0.6, top.maxZ), Entity::isAlive).isEmpty();
        if (!carrying) {
            return false;
        }
        stillUntil = tickCount + 30;
        double surface = surface(position());
        double want = Double.isNaN(surface) ? getY() : surface - getBbHeight() + 0.3;
        setDeltaMovement(getDeltaMovement().multiply(0.6, 0, 0.6).add(0, Mth.clamp((want - getY()) * 0.2, -0.05, 0.05), 0));
        return true;
    }

    /** A pod races a boat that is rowed out over open water, on either side of it, and the bold ones leap. */
    private boolean escort(ServerLevel level) {
        AbstractBoat boat = level.getEntitiesOfClass(AbstractBoat.class, getBoundingBox().inflate(28, 12, 28), b -> b.isVehicle() && b.getDeltaMovement().horizontalDistanceSqr() > 0.01)
                .stream().findFirst().orElse(null);
        if (boat == null || depth(position()) < 3) {
            return false;
        }
        Vec3 heading = boat.getDeltaMovement().multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-heading.z, 0, heading.x).scale((getId() % 2 == 0 ? 1 : -1) * (2.5 + getId() % 3));
        double surface = surface(position());
        Vec3 spot = boat.position().add(heading.scale(1.5 + getId() % 4)).add(side);
        spot = new Vec3(spot.x, Double.isNaN(surface) ? getY() : surface - 1.2, spot.z);
        double speed = Math.max(0.22, boat.getDeltaMovement().horizontalDistance() * 1.15);
        swimTo(spot, speed, 10);
        if (tickCount >= nextLeap && distanceTo(boat) < 10 && !Double.isNaN(surface) && surface - getY() < 2) {
            nextLeap = tickCount + 60 + random.nextInt(100);
            Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(0.5);
            setDeltaMovement(ahead.x, 0.6, ahead.z);
            setXRot(-35);
            level.sendParticles(ParticleTypes.SPLASH, getX(), surface, getZ(), 20, 0.4, 0.1, 0.4, 0.2);
            playSound(SoundEvents.DOLPHIN_JUMP, 0.5F, 1.0F);
        }
        return true;
    }

    /** Out of the water it can only shove itself along on its belly, back towards the sea. */
    private void ashore(ServerLevel level) {
        if (!onGround() || ++beached % 20 != 0) {
            return;
        }
        Vec3 best = null;
        for (int k = 0; k < 24; k++) {
            Vec3 at = position().add(random.nextInt(25) - 12, random.nextInt(5) - 3, random.nextInt(25) - 12);
            if (water(BlockPos.containing(at)) && (best == null || at.distanceToSqr(position()) < best.distanceToSqr(position()))) {
                best = at;
            }
        }
        if (best != null) {
            Vec3 way = best.subtract(position()).multiply(1, 0, 1).normalize();
            face(way, 30);
            setDeltaMovement(way.x * 0.28, 0.32, way.z * 0.28);
            playSound(SoundEvents.GENERIC_SPLASH, 0.3F, 0.6F);
        }
    }

    /** Steers towards a point at this speed; turns at most so far per tick. */
    private void swimTo(Vec3 to, double speed, float limit) {
        swimTo(to, speed, limit, 50);
    }

    private void swimTo(Vec3 to, double speed, float limit, float steepest) {
        Vec3 way = to.subtract(position());
        if (way.lengthSqr() < 1e-4) {
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        way = way.normalize();
        face(way, limit, steepest);
        Vec3 ahead = Vec3.directionFromRotation(getXRot(), getYRot());
        Vec3 want = ahead.scale(speed);
        double top = surface(position());
        if (!Double.isNaN(top) && getY() + getBbHeight() * 0.55 > top && want.y > 0) {
            want = new Vec3(want.x, 0, want.z);      // stays in the water
        }
        setDeltaMovement(getDeltaMovement().lerp(want, hunter() ? 0.06 : 0.1));
    }

    private void face(Vec3 way, float limit) {
        face(way, limit, 50);
    }

    private void face(Vec3 way, float limit, float steepest) {
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -limit, limit));
        setXRot(Mth.clamp(getXRot() + Mth.clamp(pitch - getXRot(), -limit * 0.8F, limit * 0.8F), -steepest, steepest));
        yBodyRot = yHeadRot = getYRot();
    }

    /** Somewhere in open water nearby, at a comfortable depth; it comes up to breathe now and then. */
    private void roam(ServerLevel level) {
        if (tickCount >= breatheAt && !hunter()) {
            double top = surface(position());
            if (!Double.isNaN(top)) {
                goal = new Vec3(getX() + Vec3.directionFromRotation(0, getYRot()).x * 6, top - getBbHeight() * 0.5, getZ() + Vec3.directionFromRotation(0, getYRot()).z * 6);
                goalUntil = tickCount + 160;
                breatheAt = tickCount + 900 + random.nextInt(900);
            }
        }
        if (goal == null || tickCount > goalUntil || goal.distanceToSqr(position()) < 9 || horizontalCollision && random.nextInt(10) == 0) {
            goal = pick(hunter() ? 28 : 18, hunter() ? DEEP + 1 : 2);
            goalUntil = tickCount + 300 + random.nextInt(300);
        }
        if (goal == null) {
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        if (pod() && tickCount % 40 == 0) {          // keeps with the rest of the pod
            level.getEntitiesOfClass(SwimmerEntity.class, getBoundingBox().inflate(24), o -> o != this && o.pod() && o.getId() < getId()).stream().findFirst()
                    .ifPresent(lead -> goal = lead.position().add(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3));
        }
        if (turtle() && goal != null) {
            double top = surface(goal);
            if (!Double.isNaN(top)) {
                goal = new Vec3(goal.x, top - getBbHeight() - 0.5 - random.nextInt(2), goal.z);
            }
        }
        swimTo(goal, hunter() ? 0.13 : turtle() ? 0.05 : pod() ? 0.16 : 0.11, turtle() ? 2 : 3);
        double top = surface(position());
        if (!hunter() && !Double.isNaN(top) && top - getY() < getBbHeight() && tickCount % 20 == 0 && random.nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.SPLASH, getX() + Vec3.directionFromRotation(0, getYRot()).x * mouth(), top, getZ() + Vec3.directionFromRotation(0, getYRot()).z * mouth(), 12, 0.3, 0.2, 0.3, 0.1);
        }
    }

    /** A spot in water at least so deep, in the middle part of the column. */
    private @Nullable Vec3 pick(int range, int least) {
        for (int k = 0; k < 16; k++) {
            float yaw = getYRot() + (random.nextFloat() - 0.5F) * (k < 8 ? 120 : 360);
            double far = range * (0.5 + random.nextDouble() * 0.5);
            Vec3 at = position().add(Vec3.directionFromRotation(0, yaw).scale(far));
            BlockPos top = BlockPos.containing(at.x, getY(), at.z);
            double surface = surface(Vec3.atCenterOf(top));
            if (Double.isNaN(surface)) {
                surface = surface(Vec3.atCenterOf(top.below(3)));
                if (Double.isNaN(surface)) {
                    continue;
                }
            }
            double bottom = floor(new Vec3(at.x, surface - 0.5, at.z));
            if (surface - bottom < least) {
                continue;
            }
            double y = Mth.lerp(0.25 + random.nextDouble() * 0.5, bottom + 1, surface - getBbHeight());
            return new Vec3(at.x, Math.max(bottom + 0.5, y), at.z);
        }
        return null;
    }

    /** A Plesiosaurus that has been hurt, or sees a Mosasaurus, swims away fast. */
    private boolean flee(ServerLevel level) {
        LivingEntity from = getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 120 ? getLastHurtByMob() : null;
        if (from == null && tickCount % 10 == 0) {
            List<SwimmerEntity> near = level.getEntitiesOfClass(SwimmerEntity.class, getBoundingBox().inflate(16), SwimmerEntity::hunter);
            from = near.isEmpty() ? null : near.getFirst();
        }
        if (from == null || isTame() && from instanceof Player) {
            return false;
        }
        Vec3 away = position().subtract(from.position()).multiply(1, 0.3, 1).normalize();
        swimTo(position().add(away.scale(8)), 0.3, 9);
        return true;
    }

    /** Follow, stay or wander, like the ones on land; in the water, of course. */
    private boolean tameSwim(ServerLevel level) {
        Player friend = bond().friend();
        switch (order()) {
            case STAY -> {
                setDeltaMovement(getDeltaMovement().scale(0.85));
                return true;
            }
            case FOLLOW -> {
                if (friend == null || friend.isSpectator() || distanceTo(friend) > 64) {
                    return false;
                }
                double far = distanceTo(friend);
                Vec3 to = friend.position().add(Vec3.directionFromRotation(0, friend.getYRot() + 120).scale(3)).add(0, -1, 0);
                if (far < 5) {
                    setDeltaMovement(getDeltaMovement().scale(0.88));
                    face(friend.position().subtract(position()), 4);
                } else {
                    swimTo(to, Mth.clampedLerp(far / 20, 0.12, 0.32), 8);
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // --- the Mosasaurus hunts ---------------------------------------------------------------------------------------

    /** Whoever is out on deep water: swimming in it or in a boat on it. */
    private boolean outThere(Entity prey) {
        if (!prey.isAlive() || prey instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        Entity on = prey.getVehicle() instanceof AbstractBoat boat ? boat : prey;
        Vec3 under = on.position().add(0, on instanceof AbstractBoat ? 0.1 : 0.3, 0);
        return (on.isInWater() || on instanceof AbstractBoat) && depth(under) >= DEEP;
    }

    private boolean hunt(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target != null && (!outThere(target) || distanceTo(target) > 48)) {
            setTarget(null);
            target = null;
            hunt = Hunt.NONE;
            hungryAt = tickCount + 300;
            setMood(Mood.CALM);
        }
        if (target == null && tickCount >= hungryAt && tickCount % 10 == 0) {
            Player prey = level.getNearestPlayer(getX(), getY(), getZ(), 30, player -> outThere(player));
            if (prey != null) {
                setTarget(prey);
                target = prey;
            } else if (tickCount % 200 == 0) {       // a fish or a squid, now and then
                List<LivingEntity> food = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20),
                        e -> e instanceof AbstractFish || e instanceof net.minecraft.world.entity.animal.squid.Squid);
                if (!food.isEmpty()) {
                    setTarget(food.getFirst());
                    target = food.getFirst();
                }
            }
            if (target != null) {
                hunt = Hunt.CIRCLE;
                huntUntil = tickCount + (target instanceof Player ? 140 + random.nextInt(120) : 40);
            }
        }
        if (target == null) {
            if (depth(position()) < DEEP - 2) {      // too shallow: back out to sea
                goal = pick(32, DEEP + 2);
                goalUntil = tickCount + 200;
            }
            return false;
        }
        Vec3 at = target.getVehicle() instanceof AbstractBoat boat ? boat.position() : target.position();
        switch (hunt) {
            case CIRCLE -> {
                setMood(Mood.STALK);
                // Round and round below, close enough to be seen as a shadow.
                double angle = Math.atan2(getZ() - at.z, getX() - at.x) + circleWay * 0.35;
                double radius = 11;
                Vec3 round = new Vec3(at.x + Math.cos(angle) * radius, Math.max(floor(at) + 1.5, at.y - 6), at.z + Math.sin(angle) * radius);
                swimTo(round, 0.2, 5);
                if (tickCount >= huntUntil) {
                    hunt = Hunt.STRIKE;
                    huntUntil = tickCount + 100;
                    playSound(ModSounds.MOSASAURUS_AMBIENT.get(), 2.5F, 0.8F);
                }
            }
            case STRIKE -> {
                setMood(Mood.CHARGE);
                swimTo(at.add(0, target.getVehicle() instanceof AbstractBoat ? -0.8 : 0, 0), 0.62, 9, 80);
                Vec3 mouthAt = position().add(0, getBbHeight() * 0.5, 0).add(Vec3.directionFromRotation(getXRot(), getYRot()).scale(mouth() * getScale() * 0.8));
                AABB prey = (target.getVehicle() instanceof AbstractBoat boat ? boat.getBoundingBox().minmax(target.getBoundingBox()) : target.getBoundingBox()).inflate(1.2);
                if (prey.contains(mouthAt) || prey.intersects(getBoundingBox().inflate(0.6))) {
                    bite(level, target);
                } else if (tickCount >= huntUntil) {
                    hunt = Hunt.BACK_OFF;
                    huntUntil = tickCount + 60;
                }
            }
            case BACK_OFF -> {
                setMood(Mood.CALM);
                Vec3 away = position().subtract(at).multiply(1, 0, 1).normalize();
                swimTo(position().add(away.scale(10)).add(0, -4, 0), 0.22, 6);
                if (tickCount >= huntUntil) {
                    hunt = Hunt.CIRCLE;
                    circleWay = -circleWay;
                    huntUntil = tickCount + 160 + random.nextInt(140);
                }
            }
            default -> hunt = Hunt.CIRCLE;
        }
        return true;
    }

    private void bite(ServerLevel level, LivingEntity target) {
        if (tickCount < nextBite) {
            return;
        }
        nextBite = tickCount + 30;
        startAction(Action.BITE);
        if (target.getVehicle() instanceof AbstractBoat boat) {
            boat.hurtServer(level, damageSources().mobAttack(this), 100);      // the boat breaks; whoever was in it is in the water now
        }
        doHurtTarget(level, target);
        level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 0.5, target.getZ(), 40, 1, 0.5, 1, 0.3);
        level.sendParticles(ParticleTypes.BUBBLE, target.getX(), target.getY(), target.getZ(), 30, 1, 1, 1, 0.2);
        if (!(target instanceof Player) || !target.isAlive()) {
            setTarget(null);
            hunt = Hunt.NONE;
            hungryAt = tickCount + 600 + random.nextInt(600);
            setMood(Mood.CALM);
            return;
        }
        hunt = Hunt.BACK_OFF;
        huntUntil = tickCount + 120 + random.nextInt(80);
        Vec3 shove = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        target.push(shove.x * 0.8, 0.4, shove.z * 0.8);
        target.needsSync = true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && hunter() && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof Player player && player.isCreative())) {
            setTarget(attacker);
            hunt = Hunt.CIRCLE;
            huntUntil = tickCount + 40;
        }
        return hurt;
    }

    // --- moving -----------------------------------------------------------------------------------------------------

    @Override
    public void travel(Vec3 input) {
        if (!isInWater() || !isAlive()) {
            super.travel(getControllingPassenger() instanceof Player ? Vec3.ZERO : input);
            return;
        }
        if (getControllingPassenger() instanceof Player rider) {
            swimWith(rider);
        }
        move(MoverType.SELF, getDeltaMovement());
        if (!(getControllingPassenger() instanceof Player)) {
            setDeltaMovement(getDeltaMovement().scale(0.96));
        }
    }

    // --- in the saddle ----------------------------------------------------------------------------------------------

    @Override
    public int seats() {
        return species() == Species.PLESIOSAURUS ? SEATS.length : 0;
    }

    @Override
    public boolean canSprint() {
        return isSaddled();
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        float off = Mth.wrapDegrees(rider.getYRot() - getYRot());
        yRotO = getYRot();
        setYRot(getYRot() + Mth.clamp(off * 0.2F, -7, 7));
        yBodyRot = yHeadRot = getYRot();
        setXRot(isInWater() ? Mth.clamp(rider.getXRot(), -50, 50) : 0);
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 self) {
        return isInWater() ? Vec3.ZERO : new Vec3(0, 0, Math.max(0, rider.zza) * 0.3);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return 0.05F;      // on land it can only drag itself along
    }

    /** One tick under a rider: forward goes where the rider looks, jump comes up, sprint is a burst of speed. */
    private void swimWith(Player rider) {
        boolean forward = rider.zza > 0;
        boolean back = rider.zza < 0;
        float pitch = Mth.clamp(rider.getXRot(), -50, 50);
        double speed = forward ? (rider.isSprinting() ? 0.5 : 0.32) : 0;
        Vec3 want = Vec3.directionFromRotation(pitch, getYRot()).scale(speed);
        if (rider.isJumping()) {
            want = new Vec3(want.x, Math.max(want.y, 0.22), want.z);
        }
        if (back) {
            want = want.scale(0.2);
        }
        double top = surface(position());
        if (!Double.isNaN(top) && getY() + getBbHeight() * 0.75 > top && want.y > 0) {
            want = new Vec3(want.x, Math.min(want.y, (top - getBbHeight() * 0.75 - getY()) * 0.3), want.z);      // rides along the surface
        }
        setDeltaMovement(getDeltaMovement().lerp(want, forward || rider.isJumping() ? 0.12 : 0.06));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount % 20 == 0) {
            for (Entity passenger : getPassengers()) {
                if (passenger instanceof Player player && player.isEyeInFluid(FluidTags.WATER)) {
                    player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, true, false, true));       // breath from the saddle
                }
            }
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double ahead = SEATS[Mth.clamp(getPassengers().indexOf(passenger), 0, SEATS.length - 1)];
        double nose = getXRot() * Mth.DEG_TO_RAD;          // the body tips round its middle, nose down for positive pitch
        Vec3 at = new Vec3(0, PIVOT + BACK * Math.cos(nose) - ahead * Math.sin(nose), ahead * Math.cos(nose) + BACK * Math.sin(nose));
        return at.scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** A snap of the jaws at whatever is in front. */
    @Override
    public void rideAttack() {
        if (tickCount < nextBite || !(level() instanceof ServerLevel level)) {
            return;
        }
        nextBite = tickCount + 14;
        startAction(Action.BITE);
        Vec3 ahead = Vec3.directionFromRotation(getXRot(), getYRot()).scale(mouth() * getScale());
        boolean hit = false;
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, new AABB(position().add(ahead), position().add(ahead)).inflate(1.6).move(0, getBbHeight() * 0.5, 0),
                e -> e.isAlive() && e != this && !spares(e))) {
            doHurtTarget(level, other);
            hit = true;
        }
        playSound(hit ? ModSounds.VELOCIRAPTOR_BITE.get() : SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 0.7F);
    }

    // --- body -------------------------------------------------------------------------------------------------------

    /** gait counts flipper strokes (or tail beats), stride is how fast it swims, run how hard, stalk whether it is out of the water. */
    @Override
    protected void tickBody() {
        gaitOld = gait;
        strideOld = stride;
        runOld = run;
        turnOld = turn;
        riddenOld = ridden;
        stalkOld = stalk;
        chargeOld = charge;
        ridden = Mth.lerp(0.12F, ridden, isVehicle() ? 1 : 0);
        float moved = (float) Math.sqrt(Math.pow(getX() - xo, 2) + Math.pow(getY() - yo, 2) + Math.pow(getZ() - zo, 2));
        stride = Mth.lerp(0.1F, stride, isAlive() ? Mth.clamp(moved / 0.2F, 0, 1) : 0);
        run = Mth.lerp(0.1F, run, Mth.clamp((moved - 0.25F) / 0.2F, 0, 1));
        turn = Mth.lerp(0.15F, turn, Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO), -6, 6));
        stalk = Mth.lerp(0.1F, stalk, isInWater() ? 0 : 1);
        charge = Mth.lerp(0.12F, charge, mood() == Mood.CHARGE ? 1 : 0);
        gait += (hunter() ? 0.012F : 0.009F) + moved * (hunter() ? 0.05F : 0.09F) / getScale();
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
        return hunter() ? ModSounds.MOSASAURUS_AMBIENT.get() : pod() ? ModSounds.ICHTHYOSAURUS_AMBIENT.get() : turtle() ? ModSounds.ARCHELON_AMBIENT.get() : ModSounds.PLESIOSAURUS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return hunter() ? ModSounds.MOSASAURUS_HURT.get() : pod() ? ModSounds.ICHTHYOSAURUS_HURT.get() : turtle() ? ModSounds.ARCHELON_HURT.get() : ModSounds.PLESIOSAURUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return hunter() ? ModSounds.MOSASAURUS_DEATH.get() : pod() ? ModSounds.ICHTHYOSAURUS_HURT.get() : turtle() ? ModSounds.ARCHELON_HURT.get() : ModSounds.PLESIOSAURUS_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return hunter() ? 1400 : 900;
    }

    @Override
    protected float getSoundVolume() {
        return hunter() ? 2.2F : pod() ? 0.8F : 1.2F;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.4F : 1) + random.nextFloat() * 0.1F;
    }
}
