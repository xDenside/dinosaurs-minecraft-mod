package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A herd animal that carries two players once it is grown, tame and saddled. It is steered like the heavy thing it is:
 * it builds up speed and swings round after the rider's view. Sprint gallops, the jump key winds up a charge and the
 * attack key gores; {@link MountStyle} says what the other kinds do instead. The rider's own game moves it; the server
 * deals the damage and sets the mood everyone sees.
 */
public class MountEntity extends HerdGrazerEntity implements PlayerRideableJumping {
    private static final float CHARGE = 0.27F;
    private static final int CHARGE_REST = 70;
    private static final int BRACE_REST = 70;
    private static final double HEARS = 40;
    private static final double CALL_REACHES = 64;

    private final MountStyle style = MountStyle.of(species());
    private final Set<Entity> struck = new HashSet<>();
    private int chargeLeft;
    private int chargeRest;
    private float pace;
    private boolean gored;
    private float sink;
    private int nextCall;
    private int nextWarning;

    public MountEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        if (style.gift() == MountStyle.Gift.VOICE) {
            getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).setBaseValue(1);      // at home in rivers
        }
    }

    private Item saddle() {
        return ModItems.SADDLES.get(species()).get();
    }

    public boolean bracing() {
        return action() == Action.BRACE;
    }

    public boolean charging() {
        return chargeLeft > 0;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isTame() || hand == InteractionHand.OFF_HAND || bond().likes(held)) {
            return super.mobInteract(player, hand);
        }
        boolean server = !level().isClientSide();
        if (held.is(saddle()) && !isSaddled()) {
            if (server) {
                if (bond().adult()) {
                    setSaddled(true);
                    held.consume(1, player);
                    playSound(SoundEvents.HORSE_SADDLE.value(), 0.8F, 0.7F);
                } else {
                    bond().tell(player, "too_young", ChatFormatting.GRAY);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (isSaddled() && held.is(Items.SHEARS) && !isVehicle()) {
            if (level() instanceof ServerLevel level) {
                setSaddled(false);
                spawnAtLocation(level, new ItemStack(saddle()));
                playSound(SoundEvents.SADDLE_UNEQUIP.value(), 0.8F, 0.7F);
            }
            return InteractionResult.SUCCESS;
        }
        if (isSaddled() && !player.isSecondaryUseActive() && getPassengers().size() < style.seats().length) {
            if (server) {
                startAction(Action.NONE);
                getNavigation().stop();
                setTarget(null);
                if (!isVehicle()) {
                    player.setYRot(getYRot());
                }
                player.startRiding(this);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    // --- riding -----------------------------------------------------------------------------------------------------

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isSaddled() && isTame() && getFirstPassenger() instanceof Player rider ? rider : super.getControllingPassenger();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < style.seats().length;
    }

    @Override
    public boolean canSprint() {
        return isSaddled();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double seat = style.seats()[Mth.clamp(getPassengers().indexOf(passenger), 0, style.seats().length - 1)];
        double high = style.high() + Math.sin(gait * Mth.TWO_PI * 2) * Mth.lerp(run, style.sway() / 3, style.sway()) * stride - sink;
        double tip = Math.sin(style.rise() * Mth.DEG_TO_RAD) * run * stride;
        return new Vec3(0, high + seat * tip, seat - (high - 2.7) * tip).scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        float limit = bracing() ? 0 : charging() ? 1.8F : Mth.lerp(run, style.swing(), style.sweep());
        float yaw = getYRot() + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - getYRot()) * 0.22F, -limit, limit);
        yRotO = getYRot();
        setYRot(yaw);
        yBodyRot = yaw;
        // The head leads the way: it looks where the rider looks.
        yHeadRot = yaw + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - yaw), -40, 40);
        setXRot(rider.getXRot() * 0.4F);
        if (isInWater() && getFluidHeight(FluidTags.WATER) > 1.7) {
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
        if (bracing()) {
            return Vec3.ZERO;
        }
        return new Vec3(rider.xxa * 0.25, 0, rider.zza < 0 ? rider.zza * 0.35 : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        float care = 0.92F + 0.16F * trust() / Bond.FULL;
        float wanted = charging() ? CHARGE : rider.zza <= 0 ? style.walk() * 0.7F : rider.isSprinting() ? style.gallop() : style.walk();
        pace = Mth.approach(pace, wanted, charging() ? 0.03F : wanted > pace ? style.gather() : 0.02F);
        return pace * care;
    }

    @Override
    public void tick() {
        super.tick();
        sink = Mth.approach(sink, bracing() && actionTicks() < Action.BRACE.ticks - 10 ? 0.5F : 0, 0.07F);
        if (chargeRest > 0) {
            chargeRest--;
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
        if (chargeRest > 0 || !onGround() || bracing()) {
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
        }
    }

    private boolean getRiderMoves() {
        return getControllingPassenger() instanceof Player rider && rider.zza > 0;
    }

    /** On the server. */
    @Override
    public void handleStartJump(int amount) {
        if (chargeRest > 0 || !isVehicle() || bracing()) {
            return;
        }
        switch (style.gift()) {
            case HORNS -> {
                startCharge(Mth.clamp(amount, 0, 100) / 100F);
                startAction(Action.NONE);
                setMood(Mood.CHARGE);
                playSound(ModSounds.TRICERATOPS_WARN.get(), 1.4F, getVoicePitch());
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
        }
    }

    @Override
    public void handleStopJump() {}

    // --- the attack key ---------------------------------------------------------------------------------------------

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
            case ARMOUR -> {
                if (action() != Action.SWING) {
                    startAction(Action.SWING);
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

    /** Whoever sits on a braced Ankylosaurus is behind its armour too. */
    public static void shelterRiders(LivingIncomingDamageEvent event) {
        if (event.getEntity().getVehicle() instanceof MountEntity mount && mount.bracing() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * 0.2F);
        }
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        super.onActionTick(action, tick);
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

    /** Down its side, left or right, wherever there is room. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (double along : new double[] {0, -1.6, 1.6}) {
            for (int side : new int[] {90, -90}) {
                Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot + side).scale(getBbWidth() / 2 + passenger.getBbWidth() + 0.25))
                        .add(Vec3.directionFromRotation(0, yBodyRot).scale(along));
                for (int y = 2; y >= -3; y--) {
                    BlockPos pos = BlockPos.containing(at.x, getY() + y, at.z);
                    double floor = level().getBlockFloorHeight(pos);
                    if (net.minecraft.world.entity.vehicle.DismountHelper.isBlockFloorValid(floor)) {
                        Vec3 spot = new Vec3(at.x, pos.getY() + floor, at.z);
                        if (level().noCollision(passenger, passenger.getBoundingBox().move(spot.subtract(passenger.position())))) {
                            return spot;
                        }
                    }
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        if (isSaddled()) {
            spawnAtLocation(level, new ItemStack(saddle()));
        }
    }
}
