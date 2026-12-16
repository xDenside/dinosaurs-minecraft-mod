package com.xdenside.dinosaurs.cart;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.registry.ModItems;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A cart a grown, tame Triceratops (or Pachyrhinosaurus) pulls: two seats side by side and a chest behind them. Whoever
 * rides the animal steers; the cart follows on its shafts. Click it to sit in it, sneak and click to open the chest, click
 * it with a lead to hitch it to the nearest friendly puller or to unhitch it. Break it and it drops itself and what it holds.
 */
public class CartEntity extends VehicleEntity implements HasCustomInventoryScreen, ContainerEntity {
    private static final EntityDataAccessor<Integer> PULLER = SynchedEntityData.defineId(CartEntity.class, EntityDataSerializers.INT);
    /** Blocks from the cart's middle to the end of its shafts. */
    private static final double SHAFTS = 3.2;

    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    private @Nullable ResourceKey<LootTable> lootTable;
    private long lootTableSeed;
    private @Nullable UUID pullerId;
    public float wheel;
    public float wheelO;

    public CartEntity(EntityType<? extends CartEntity> type, Level level) {
        super(type, level);
    }

    /** Animals strong enough to pull it. */
    public static boolean pulls(Entity entity) {
        return entity instanceof CompanionEntity dino && dino.isTame() && dino.bond().adult() && pullers(dino.species());
    }

    public static boolean pullers(DinosaurSpecies species) {
        return species == Species.TRICERATOPS || species == Species.PACHYRHINOSAURUS;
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

    @Override
    protected Item getDropItem() {
        return ModItems.DINOSAUR_CART.get();
    }

    @Override
    public void tick() {
        if (getHurtTime() > 0) {
            setHurtTime(getHurtTime() - 1);
        }
        if (getDamage() > 0) {
            setDamage(getDamage() - 1);
        }
        super.tick();
        wheelO = wheel;
        Vec3 before = position();
        if (!level().isClientSide()) {
            Entity puller = puller();
            if (puller != null && (!puller.isAlive() || puller.distanceTo(this) > 14)) {
                hitch(null);
                puller = null;
            }
            double fall = onGround() ? 0 : getDeltaMovement().y - 0.08;
            if (puller != null) {
                float body = puller instanceof CompanionEntity dino ? dino.yBodyRot : puller.getYRot();
                Vec3 hitch = puller.position().add(Vec3.directionFromRotation(0, body).scale(-(puller.getBbWidth() * 0.6)));
                Vec3 to = hitch.subtract(position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 0.01) {
                    Vec3 dir = to.normalize();
                    setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
                    Vec3 want = hitch.subtract(dir.scale(SHAFTS));
                    Vec3 step = want.subtract(position());
                    setDeltaMovement(step.x, fall, step.z);
                } else {
                    setDeltaMovement(0, fall, 0);
                }
            } else {
                setDeltaMovement(getDeltaMovement().x * 0.6, fall, getDeltaMovement().z * 0.6);
            }
            move(MoverType.SELF, getDeltaMovement());
            if (onGround() && getDeltaMovement().y < 0) {
                setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
            }
            double moved = position().subtract(before).horizontalDistance();
            if (moved > 0.05 && tickCount % 8 == 0) {
                playSound(SoundEvents.WOOD_STEP, 0.25F, 0.7F + random.nextFloat() * 0.2F);
            }
        } else {
            double moved = Math.hypot(getX() - xo, getZ() - zo);
            wheel += (float) moved / 0.5F;
        }
    }

    // --- riding -----------------------------------------------------------------------------------------------------

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat = getPassengers().indexOf(passenger);
        double side = getPassengers().size() < 2 ? 0 : seat == 0 ? 0.5 : -0.5;
        return new Vec3(side, 1.45, 0.3).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.LEAD)) {
            if (!level().isClientSide()) {
                if (puller() != null) {
                    hitch(null);
                    playSound(SoundEvents.LEAD_UNTIED, 0.8F, 1);
                } else {
                    Optional<CompanionEntity> near = level().getEntitiesOfClass(CompanionEntity.class, getBoundingBox().inflate(8), CartEntity::pulls).stream()
                            .min((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this)));
                    near.ifPresent(dino -> {
                        hitch(dino);
                        if (player instanceof net.minecraft.server.level.ServerPlayer driver) {
                            com.xdenside.dinosaurs.journal.Achievements.award(driver, "heavy_haul");
                        }
                        playSound(SoundEvents.LEAD_TIED, 0.8F, 1);
                    });
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            InteractionResult result = interactWithContainerVehicle(player);
            return result;
        }
        if (canAddPassenger(player) && !level().isClientSide()) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return !(other instanceof CompanionEntity);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // --- the chest --------------------------------------------------------------------------------------------------

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        addChestVehicleSaveData(output);
        if (pullerId != null) {
            output.putString("Puller", pullerId.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        readChestVehicleSaveData(input);
        pullerId = input.getString("Puller").map(UUID::fromString).orElse(null);
    }

    @Override
    public void destroy(ServerLevel level, DamageSource source) {
        destroy(level, getDropItem());
        chestVehicleDestroyed(source, level, this);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy()) {
            Containers.dropContents(level(), this, this);
        }
        super.remove(reason);
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        player.openMenu(this);
    }

    @Override
    public void clearContent() {
        clearChestVehicleContent();
    }

    @Override
    public int getContainerSize() {
        return 27;
    }

    @Override
    public ItemStack getItem(int slot) {
        return getChestVehicleItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return removeChestVehicleItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeChestVehicleItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        setChestVehicleItem(slot, stack);
    }

    @Override
    public SlotAccess getSlot(int slot) {
        return getChestVehicleSlot(slot);
    }

    @Override
    public void setChanged() {}

    @Override
    public boolean stillValid(Player player) {
        return isChestVehicleStillValid(player);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    public @Nullable ResourceKey<LootTable> getContainerLootTable() {
        return lootTable;
    }

    @Override
    public void setContainerLootTable(@Nullable ResourceKey<LootTable> table) {
        lootTable = table;
    }

    @Override
    public long getContainerLootTableSeed() {
        return lootTableSeed;
    }

    @Override
    public void setContainerLootTableSeed(long seed) {
        lootTableSeed = seed;
    }

    @Override
    public NonNullList<ItemStack> getItemStacks() {
        return items;
    }

    @Override
    public void clearItemStacks() {
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    }
}
