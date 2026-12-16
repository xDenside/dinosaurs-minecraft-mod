package com.xdenside.dinosaurs.ranch;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.SpinosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.SwimmerEntity;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A redwood trunk hollowed out: a boat for two, paddled like any other. Click it with a lead next to a tame Spinosaurus or
 * sea animal and it is towed behind that one on a rope (click it with a lead again to let go). While towed nobody paddles.
 */
public class CanoeEntity extends AbstractBoat {
    private static final EntityDataAccessor<Integer> PULLER = SynchedEntityData.defineId(CanoeEntity.class, EntityDataSerializers.INT);
    /** Blocks of rope between the animal's tail and the bow. */
    public static final double ROPE = 3.2;
    private static final double LET_GO = 28;

    private @Nullable UUID pullerId;

    public CanoeEntity(EntityType<? extends CanoeEntity> type, Level level) {
        super(type, level, () -> Ranch.CANOE_ITEM.get());
    }

    /** The animals that can tow it: tame ones that swim. */
    public static boolean tows(Entity entity) {
        return entity instanceof CompanionEntity dino && dino.isTame() && dino.isAlive() && (dino instanceof SpinosaurusEntity || dino instanceof SwimmerEntity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PULLER, -1);
    }

    public void hitch(@Nullable Entity puller) {
        pullerId = puller == null ? null : puller.getUUID();
        entityData.set(PULLER, puller == null ? -1 : puller.getId());
    }

    public @Nullable Entity puller() {
        int id = entityData.get(PULLER);
        Entity known = id < 0 ? null : level().getEntity(id);
        if (known == null && pullerId != null && level() instanceof ServerLevel level) {
            known = level.getEntity(pullerId);
            if (known != null) {
                entityData.set(PULLER, known.getId());
            }
        }
        return known;
    }

    public boolean towed() {
        return entityData.get(PULLER) >= 0;
    }

    @Override
    protected double rideHeight(EntityDimensions dimensions) {
        return 0.42;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double along = getPassengers().size() < 2 ? 0.1 : getPassengers().indexOf(passenger) == 0 ? 0.55 : -0.7;
        return new Vec3(0, rideHeight(dimensions), along).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Towed, it goes where the rope takes it; the paddles rest. */
    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return towed() ? null : super.getControllingPassenger();
    }

    @Override
    public boolean hasEnoughSpaceFor(Entity entity) {
        return entity != puller() && super.hasEnoughSpaceFor(entity);
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return entity != puller() && super.canCollideWith(entity);
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            Entity puller = puller();
            if (pullerId != null && (puller == null && entityData.get(PULLER) >= 0 || puller != null && (!tows(puller) || puller.distanceTo(this) > LET_GO))) {
                hitch(null);
                playSound(SoundEvents.LEAD_BREAK, 0.6F, 1);
            } else if (puller != null) {
                tow(puller);
            }
        }
        super.tick();
    }

    /** Sets the speed that brings it to the end of the rope, pointing at the animal. The boat's own water drag takes a tenth off. */
    private void tow(Entity puller) {
        float body = puller instanceof LivingEntity living ? living.yBodyRot : puller.getYRot();
        // the tail reaches well past the body box: keep the bow clear of it
        Vec3 tail = puller.position().add(Vec3.directionFromRotation(0, body).scale(-(puller.getBbWidth() * 1.3)));
        Vec3 to = tail.subtract(position()).multiply(1, 0, 1);
        if (to.lengthSqr() < 0.01) {
            return;
        }
        Vec3 dir = to.normalize();
        float want = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(want - getYRot()), -12, 12));
        Vec3 step = tail.subtract(dir.scale(ROPE)).subtract(position()).multiply(1, 0, 1);
        double length = step.length();
        if (length > 1.4) {
            step = step.scale(1.4 / length);
        }
        if (to.length() < ROPE) {        // the rope is slack: drift
            step = getDeltaMovement().multiply(1, 0, 1);
        }
        setDeltaMovement(step.x / 0.9, getDeltaMovement().y, step.z / 0.9);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.LEAD)) {
            if (!level().isClientSide()) {
                if (towed() || pullerId != null) {
                    hitch(null);
                    playSound(SoundEvents.LEAD_UNTIED, 0.8F, 1);
                } else {
                    Optional<CompanionEntity> near = level().getEntitiesOfClass(CompanionEntity.class, getBoundingBox().inflate(12), CanoeEntity::tows).stream()
                            .min((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this)));
                    if (near.isPresent()) {
                        hitch(near.get());
                        playSound(SoundEvents.LEAD_TIED, 0.8F, 1);
                    } else {
                        player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("canoe.dinosaurs.nobody").withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (pullerId != null) {
            output.putString("Puller", pullerId.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        pullerId = input.getString("Puller").map(UUID::fromString).orElse(null);
    }
}
