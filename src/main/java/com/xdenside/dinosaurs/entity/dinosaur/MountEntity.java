package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A herd animal that carries two players once it is grown, tame and saddled. It is steered like the heavy thing it is:
 * it builds up speed and swings round after the rider's view. Sprint gallops, the jump key winds up a charge and the
 * attack key gores; {@link MountStyle} says what the other kinds do instead. The rider's own game moves it; the server
 * deals the damage and sets the mood everyone sees.
 */
public class MountEntity extends HerdGrazerEntity implements PlayerRideableJumping {
    private static final float CHARGE = 0.27F;
    private static final int CHARGE_REST = 70;
    private static final float BURST = 0.47F;
    private static final int BURST_REST = 60;
    private static final int KICK_HIT_TICK = 7;
    private static final int BRACE_REST = 70;
    private static final double HEARS = 40;
    private static final double CALL_REACHES = 64;

    protected final MountStyle style = MountStyle.of(species());
    private final Set<Entity> struck = new HashSet<>();
    private int chargeLeft;
    private int burstLeft;
    protected int chargeRest;
    private float pace;
    private boolean gored;
    private float sink;
    private int nextCall;
    private int nextWarning;

    public MountEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        if (style.gift() == MountStyle.Gift.VOICE || style.gift() == MountStyle.Gift.TOWER || style.gift() == MountStyle.Gift.WHIP) {
            getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).setBaseValue(1);      // at home in rivers
        }
    }

    @Override
    public int seats() {
        return style.seats().length;
    }

    public boolean bracing() {
        return action() == Action.BRACE;
    }

    /** In the middle of something it has to stand still for. */
    protected boolean rooted() {
        return bracing();
    }

    /** Running faster than it can for long. */
    public boolean bursting() {
        return burstLeft > 0;
    }

    public boolean charging() {
        return chargeLeft > 0;
    }

    // --- riding -----------------------------------------------------------------------------------------------------

    @Override
    public boolean canSprint() {
        return isSaddled();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int place = Mth.clamp(getPassengers().indexOf(passenger), 0, style.seats().length - 1);
        double seat = style.seats()[place];
        double high = style.high() + Math.sin(gait * Mth.TWO_PI * 2) * Mth.lerp(run, style.sway() / 3, style.sway()) * stride - sink;
        double tip = Math.sin(style.rise() * Mth.DEG_TO_RAD) * run * stride;
        return new Vec3(place == 0 ? style.aside() : -style.aside(), high + seat * tip, seat - (high - 2.7) * tip).scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        float limit = rooted() ? 0 : charging() ? 1.8F : Mth.lerp(run, style.swing(), style.sweep());
        float yaw = getYRot() + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - getYRot()) * 0.22F, -limit, limit);
        yRotO = getYRot();
        setYRot(yaw);
        yBodyRot = yaw;
        // The head leads the way: it looks where the rider looks.
        yHeadRot = yaw + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - yaw), -40, 40);
        setXRot(rider.getXRot() * 0.4F);
        if (isInWater() && getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.58) {
            setDeltaMovement(getDeltaMovement().add(0, 0.05, 0));
        }
        if (charging() && horizontalCollision && chargeRest < CHARGE_REST + 50) {
            chargeLeft = Math.min(chargeLeft, 2);
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 self) {
        if (charging()) {
            return new Vec3(0, 0, 1);
        }
        if (rooted()) {
            return Vec3.ZERO;
        }
        return new Vec3(rider.xxa * 0.25, 0, rider.zza < 0 ? rider.zza * 0.35 : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        float care = 0.92F + 0.16F * trust() / Bond.FULL;
        float wanted = charging() ? CHARGE : bursting() && rider.zza > 0 ? BURST : rider.zza <= 0 ? style.walk() * 0.7F : rider.isSprinting() ? style.gallop() : style.walk();
        pace = Mth.approach(pace, wanted, charging() || bursting() ? 0.03F : wanted > pace ? style.gather() : 0.02F);
        return pace * care * com.xdenside.dinosaurs.registry.ModEffects.pace(rider);
    }

    @Override
    public void tick() {
        super.tick();
        sink = Mth.approach(sink, bracing() && actionTicks() < Action.BRACE.ticks - 10 ? 0.5F : 0, 0.07F);
        if (chargeRest > 0) {
            chargeRest--;
        }
        if (burstLeft > 0) {
            burstLeft--;
            if (level().isClientSide() && onGround() && tickCount % 2 == 0) {       // dust behind its feet
                Vec3 behind = Vec3.directionFromRotation(0, yBodyRot).scale(-0.8);
                level().addParticle(net.minecraft.core.particles.ParticleTypes.POOF, getX() + behind.x, getY() + 0.15, getZ() + behind.z, behind.x * 0.06, 0.03, behind.z * 0.06);
            }
        }
        if (chargeLeft > 0) {
            chargeLeft--;
            if (level() instanceof ServerLevel level) {
                trample(level);
                if (chargeLeft == 0 || !isVehicle()) {
                    chargeLeft = 0;
                    setMood(Mood.CALM);
                }
            }
        }
        if (!level().isClientSide() && isVehicle() && chargeLeft == 0 && mood() != Mood.CALM) {
            setMood(Mood.CALM);
        }
    }

    /** Everything the horns reach during a charge is hit once and thrown aside. */
    private void trample(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        AABB horns = getBoundingBox().inflate(0.4, 0, 0.4).expandTowards(ahead.scale(2.6));
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, horns, this::mayHit)) {
            if (struck.add(other)) {
                doHurtTarget(level, other);
                fling(other, 1.1, 0.5);
                playSound(ModSounds.TRICERATOPS_GORE.get(), 1.8F, getVoicePitch());
                startAction(Action.GORE);
                gored = true;
            }
        }
    }

    private boolean mayHit(LivingEntity other) {
        return other.isAlive() && !spares(other);
    }

    // --- the jump key -----------------------------------------------------------------------------------------------

    private void startCharge(float power) {
        struck.clear();
        chargeLeft = (int) (16 + 34 * power);
        chargeRest = chargeLeft + CHARGE_REST;
    }

    private void startBurst(float power) {
        burstLeft = (int) (24 + 40 * power);
        chargeRest = burstLeft + BURST_REST;
    }

    @Override
    public boolean canJump() {
        return isSaddled() && !isInWater();
    }

    @Override
    public int getJumpCooldown() {
        return chargeRest;
    }

    /** On the rider's side. */
    @Override
    public void onPlayerJump(int amount) {
        if (chargeRest > 0 || !onGround() || rooted()) {
            return;
        }
        float power = Mth.clamp(amount, 0, 100) / 100F;
        switch (style.gift()) {
            case HORNS -> startCharge(power);
            case VOICE -> {
                chargeRest = 24;
                Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(getRiderMoves() ? 0.15 + 0.4 * power : 0);
                setDeltaMovement(getDeltaMovement().x + ahead.x, 0.46 + 0.46 * power, getDeltaMovement().z + ahead.z);
                needsSync = true;
            }
            case ARMOUR -> chargeRest = Action.BRACE.ticks + BRACE_REST;
            case TOWER, WHIP -> chargeRest = Action.STOMP.ticks + BRACE_REST;
            case SPRINT -> startBurst(power);
        }
    }

    private boolean getRiderMoves() {
        return getControllingPassenger() instanceof Player rider && rider.zza > 0;
    }

    /** On the server. */
    @Override
    public void handleStartJump(int amount) {
        if (chargeRest > 0 || !isVehicle() || rooted()) {
            return;
        }
        switch (style.gift()) {
            case HORNS -> {
                startCharge(Mth.clamp(amount, 0, 100) / 100F);
                startAction(Action.NONE);
                setMood(Mood.CHARGE);
                playSound(style().warn().get(), 1.4F, getVoicePitch());
            }
            case VOICE -> {
                chargeRest = 24;
                playSound(SoundEvents.HORSE_JUMP, 0.5F, 0.7F);
            }
            case ARMOUR -> {
                chargeRest = Action.BRACE.ticks + BRACE_REST;
                startAction(Action.BRACE);
                playSound(ModSounds.GIANT_STEP.get(), 1, 1.1F);
            }
            case TOWER, WHIP -> {
                chargeRest = Action.STOMP.ticks + BRACE_REST;
                startAction(Action.STOMP);
            }
            case SPRINT -> {
                startBurst(Mth.clamp(amount, 0, 100) / 100F);
                playSound(ModSounds.GALLIMIMUS_WARN.get(), 0.8F, getVoicePitch());
            }
        }
    }

    @Override
    public void handleStopJump() {}

    // --- the attack key ---------------------------------------------------------------------------------------------

    @Override
    public void rideAttack() {
        switch (style.gift()) {
            case HORNS -> {
                if (action() != Action.GORE && !charging()) {
                    gored = false;
                    startAction(Action.GORE);
                }
            }
            case VOICE -> {
                if (tickCount >= nextCall) {
                    nextCall = tickCount + 140;
                    report(CALL_REACHES, true);
                }
            }
            case ARMOUR, WHIP -> {
                if (action() != Action.SWING) {
                    startAction(Action.SWING);
                }
            }
            case TOWER -> {}
            case SPRINT -> {
                if (action() != Action.KICK) {
                    startAction(Action.KICK);
                }
            }
        }
    }

    // --- sharp ears -------------------------------------------------------------------------------------------------

    /** Calls out, and for a while every hunter in earshot can be seen through trees and hills. */
    private void report(double range, boolean always) {
        Map<Component, Integer> found = new LinkedHashMap<>();
        for (HeavyDinosaurEntity hunter : level().getEntitiesOfClass(HeavyDinosaurEntity.class, getBoundingBox().inflate(range, 24, range),
                other -> other.isAlive() && other.species().behaviorClass().hunts() && !(other instanceof FlyerEntity) && !spares(other))) {
            hunter.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
            found.merge(hunter.getType().getDescription(), 1, Integer::sum);
        }
        if (found.isEmpty() && !always) {
            return;
        }
        startAction(Action.WARN);
        nextWarning = tickCount + 1800;
        MutableComponent names = Component.empty();
        found.forEach((name, count) -> names.append(names.getSiblings().isEmpty() ? "" : ", ").append(count > 1 ? count + " × " : "").append(name));
        Component news = found.isEmpty() ? Component.translatable("bond.dinosaurs.no_hunters").withStyle(ChatFormatting.GREEN)
                : Component.translatable("bond.dinosaurs.hunters", getDisplayName(), names).withStyle(ChatFormatting.RED);
        for (Player player : level().players()) {
            if (hasPassenger(player) || player == bond().friend() && distanceTo(player) < 32) {
                player.sendOverlayMessage(news);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && style.gift() == MountStyle.Gift.VOICE && isTame() && !young() && tickCount % 20 == 7 && tickCount > nextWarning
                && (isVehicle() || bond().friend() != null && distanceTo(bond().friend()) < 32)) {
            report(HEARS, false);
        }
    }

    // --- armour -----------------------------------------------------------------------------------------------------

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!bracing() || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return super.hurtServer(level, source, damage);
        }
        if (source.getDirectEntity() instanceof LivingEntity attacker && !spares(attacker) && source.isDirect()) {
            attacker.hurtServer(level, damageSources().thorns(this), 5);
        }
        return super.hurtServer(level, source, damage * 0.2F);
    }

    /** Whoever sits on a braced animal is behind its armour too. */
    public static void shelterRiders(LivingIncomingDamageEvent event) {
        if (event.getEntity().getVehicle() instanceof MountEntity mount && mount.bracing() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * 0.2F);
        }
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        super.onActionTick(action, tick);
        if (action == Action.KICK && tick == KICK_HIT_TICK && level() instanceof ServerLevel level) {
            Vec3 front = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.8)).add(0, 1, 0);
            boolean hit = false;
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, new AABB(front, front).inflate(1.3, 1.2, 1.3), this::mayHit)) {
                doHurtTarget(level, other);
                fling(other, 1.2, 0.35);
                hit = true;
            }
            playSound(hit ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_SWEEP, hit ? 1 : 0.6F, 0.7F);
        }
        if (action == Action.GORE && tick == GORE_HIT_TICK && isVehicle() && !gored && level() instanceof ServerLevel level) {
            gored = true;
            Vec3 front = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(3.1)).add(0, 1.5, 0);
            boolean hit = false;
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, new AABB(front, front).inflate(1.9, 2, 1.9), this::mayHit)) {
                doHurtTarget(level, other);
                fling(other, 0.5, 0.6);
                hit = true;
            }
            playSound(hit ? ModSounds.TRICERATOPS_GORE.get() : SoundEvents.PLAYER_ATTACK_SWEEP, hit ? 1.6F : 0.7F, hit ? getVoicePitch() : 0.6F);
        }
    }
}
