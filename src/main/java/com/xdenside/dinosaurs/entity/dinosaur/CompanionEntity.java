package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** An animal that can join the players. What it thinks of them is kept in its {@link Bond}. */
public abstract class CompanionEntity extends HeavyDinosaurEntity {
    private static final EntityDataAccessor<Float> TRUST = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> TAME = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    /** Colour its saddle blanket was dyed, or {@link #UNDYED}. */
    private static final EntityDataAccessor<Integer> CLOTH = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ORDER = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ARMOURED = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);

    public static final int UNDYED = -1;
    public static final int LONGEST_NAME = 32;
    /** Set by the client: asks the player for a name. Does nothing on a server. */
    public static java.util.function.Consumer<CompanionEntity> namer = dino -> {};

    private final Bond bond = new Bond(this);

    protected CompanionEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TRUST, 0F);
        builder.define(TAME, false);
        builder.define(SADDLED, false);
        builder.define(CLOTH, UNDYED);
        builder.define(ORDER, 0);
        builder.define(COAT, 0);
        builder.define(ARMOURED, false);
    }

    public Bond bond() {
        return bond;
    }

    /** Blocks from its middle to its mouth when it is grown. */
    public abstract double mouth();

    /** Height of a step a grown one takes without jumping. */
    protected abstract float adultStep();

    /** Trust one meal from a player's hand earns with a wild one. */
    public float mealTrust() {
        return 12;
    }

    /** Whether a wild adult can be won over with food; the others have to be raised from an egg. */
    public boolean canBeWon() {
        return true;
    }

    public float trust() {
        return entityData.get(TRUST);
    }

    void setTrust(float trust) {
        entityData.set(TRUST, Mth.clamp(trust, 0, Bond.FULL));
    }

    /** It has joined the players. */
    public boolean isTame() {
        return entityData.get(TAME);
    }

    void setTame(boolean tame) {
        entityData.set(TAME, tame);
    }

    public Bond.Order order() {
        return Bond.Order.values()[entityData.get(ORDER)];
    }

    void setOrder(Bond.Order order) {
        entityData.set(ORDER, order.ordinal());
    }

    @Override
    public boolean isSaddled() {
        return entityData.get(SADDLED);
    }

    public void setSaddled(boolean saddled) {
        entityData.set(SADDLED, saddled);
    }

    /** 0xRRGGBB or {@link #UNDYED}. */
    public int cloth() {
        return entityData.get(CLOTH);
    }

    public void setCloth(int rgb) {
        entityData.set(CLOTH, rgb);
    }

    /** Size of a grown tame one, next to a wild adult. */
    public boolean isArmoured() {
        return entityData.get(ARMOURED);
    }

    public void setArmoured(boolean armoured) {
        entityData.set(ARMOURED, armoured);
    }

    /** One armour for every kind: put on a grown tame one, taken off with shears (before the saddle). */
    private boolean armoury(Player player, ItemStack held) {
        if (held.is(ModItems.DINOSAUR_ARMOUR.get()) && !isArmoured() && species() != com.xdenside.dinosaurs.entity.dinosaur.Species.MOSASAURUS) {
            if (!level().isClientSide()) {
                if (bond.adult()) {
                    setArmoured(true);
                    held.consume(1, player);
                    playSound(SoundEvents.ARMOR_EQUIP_WOLF.value(), 0.8F, 0.7F);
                } else {
                    bond.tell(player, "too_young", ChatFormatting.GRAY);
                }
            }
            return true;
        }
        if (held.is(Items.SHEARS) && isArmoured() && !isVehicle()) {
            if (level() instanceof ServerLevel level) {
                setArmoured(false);
                spawnAtLocation(level, new ItemStack(ModItems.DINOSAUR_ARMOUR.get()));
                playSound(SoundEvents.ARMOR_UNEQUIP_WOLF, 0.8F, 0.7F);
            }
            return true;
        }
        return false;
    }

    public Coat coat() {
        return Coat.of(entityData.get(COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(COAT, coat.ordinal());
    }

    /** Wild ones come in a few colours too. */
    @Override
    public net.minecraft.world.entity.@Nullable SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
                                                                       net.minecraft.world.entity.EntitySpawnReason reason, net.minecraft.world.entity.@Nullable SpawnGroupData group) {
        if (reason != net.minecraft.world.entity.EntitySpawnReason.BREEDING) {
            setCoat(Coat.wild(random));
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    public float adultSize() {
        return 1;
    }

    /** False while it is in the air. */
    public boolean grounded() {
        return true;
    }

    public boolean young() {
        return getAttributeBaseValue(Attributes.SCALE) < 0.75;
    }

    /** Whether a player this close makes it nervous. */
    public boolean mindsPlayers() {
        return !isTame() && trust() < Bond.AT_EASE;
    }

    /** Tame animals never hurt players or each other, not even by accident. */
    public boolean spares(LivingEntity other) {
        return hasPassenger(other) || isTame() && (other instanceof Player || other instanceof CompanionEntity friend && friend.isTame());
    }

    /** Someone took an egg from its nest. */
    public void betrayedBy(Player thief) {
        setTrust(0);
        setTarget(thief);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target != null && (young() || spares(target)) ? null : target);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof com.xdenside.dinosaurs.cart.CartItem) {       // the cart hitches itself
            return InteractionResult.PASS;
        }
        boolean food = bond.likes(held) && (isTame() || canBeWon());
        if (!food && (!isTame() || hand == InteractionHand.OFF_HAND)) {
            return super.mobInteract(player, hand);
        }
        if (!food && held.is(Items.NAME_TAG)) {      // one that was named on an anvil never gets here
            if (level().isClientSide()) {
                namer.accept(this);
            }
            return InteractionResult.SUCCESS;
        }
        if (!food && armoury(player, held)) {
            return InteractionResult.SUCCESS;
        }
        if (!food && seats() > 0 && saddlery(player, held)) {
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide()) {
            if (food) {
                bond.feed(player, held);
            } else if (player.isSecondaryUseActive()) {
                bond.nextOrder(player);
            } else {
                bond.pet(player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Somebody wrote a name on the tag in their hand. */
    public void christen(Player player, String text) {
        String name = net.minecraft.util.StringUtil.filterText(text).strip();
        ItemStack tag = player.getMainHandItem().is(Items.NAME_TAG) ? player.getMainHandItem() : player.getOffhandItem();
        if (!isTame() || !isAlive() || !tag.is(Items.NAME_TAG) || distanceTo(player) > 8 + getBbWidth() || name.isEmpty() || name.length() > LONGEST_NAME
                || hasCustomName() && getCustomName().getString().equals(name)) {
            return;
        }
        setCustomName(net.minecraft.network.chat.Component.literal(name));
        setPersistenceRequired();
        tag.consume(1, player);
        bond.hearts((ServerLevel) level(), 5);
        playAmbientSound();
        player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("bond.dinosaurs.named", name).withStyle(ChatFormatting.GREEN));
    }

    /** Everyone hears about the loss of one that was theirs. */
    @Override
    public void die(DamageSource source) {
        if (isTame() && !isRemoved() && level() instanceof ServerLevel level) {
            level.getServer().getPlayerList().broadcastSystemMessage(getCombatTracker().getDeathMessage(), false);
        }
        super.die(source);
    }

    // --- saddle and riders ------------------------------------------------------------------------------------------

    /** How many players it carries; 0 = it is not for riding. */
    public int seats() {
        return 0;
    }

    /** The one saddle fits every kind that can be ridden; an old saddle of its own kind still does too. */
    private boolean fits(ItemStack held) {
        var old = ModItems.SADDLES.get(species());
        return ModItems.rideable(species()) && (held.is(ModItems.DINOSAUR_SADDLE.get()) || old != null && held.is(old.get()));
    }

    /** Whether somebody can climb on right now. */
    protected boolean boardable() {
        return true;
    }

    /** The rider pressed the attack key. Runs on the server. */
    public void rideAttack() {}

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < Math.max(1, seats());
    }

    /** Saddling, unsaddling and climbing on. */
    private boolean saddlery(Player player, ItemStack held) {
        if (fits(held) && !isSaddled()) {
            if (!level().isClientSide()) {
                if (bond.adult()) {
                    setSaddled(true);
                    DyedItemColor dyed = held.get(DataComponents.DYED_COLOR);
                    setCloth(dyed == null ? UNDYED : dyed.rgb() & 0xFFFFFF);
                    held.consume(1, player);
                    playSound(SoundEvents.HORSE_SADDLE.value(), 0.8F, 0.7F);
                } else {
                    bond.tell(player, "too_young", ChatFormatting.GRAY);
                }
            }
            return true;
        }
        if (!isSaddled()) {
            return false;
        }
        DyeColor dye = held.get(DataComponents.DYE);
        if (dye != null) {
            int rgb = dye.getTextureDiffuseColor() & 0xFFFFFF;
            if (!level().isClientSide() && rgb != cloth()) {
                setCloth(rgb);
                held.consume(1, player);
                playSound(SoundEvents.DYE_USE, 0.8F, 1);
            }
            return true;
        }
        if (held.is(Items.SHEARS) && !isVehicle()) {
            if (level() instanceof ServerLevel level) {
                setSaddled(false);
                unsaddle(level);
                playSound(SoundEvents.SADDLE_UNEQUIP.value(), 0.8F, 0.7F);
            }
            return true;
        }
        if (player.isSecondaryUseActive() || getPassengers().size() >= seats() || !boardable()) {
            return false;
        }
        if (!level().isClientSide()) {
            startAction(Action.NONE);
            getNavigation().stop();
            setTarget(null);
            if (!isVehicle()) {
                player.setYRot(getYRot());
            }
            player.startRiding(this);
        }
        return true;
    }

    /** Drops the saddle and whatever was on it. */
    protected void unsaddle(ServerLevel level) {
        ItemStack saddle = new ItemStack(ModItems.DINOSAUR_SADDLE.get());
        if (cloth() != UNDYED) {
            saddle.set(DataComponents.DYED_COLOR, new DyedItemColor(cloth()));
        }
        setCloth(UNDYED);
        spawnAtLocation(level, saddle);
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isSaddled() && isTame() && getFirstPassenger() instanceof Player rider ? rider : super.getControllingPassenger();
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
            unsaddle(level);
        }
        if (isArmoured()) {
            spawnAtLocation(level, new ItemStack(ModItems.DINOSAUR_ARMOUR.get()));
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isArmoured() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            damage *= 0.55F;        // the plates take almost half of every bite, arrow and blow
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && source.getEntity() instanceof Player player) {
            bond.hurtBy(player);
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && tickCount % 20 == 0) {
            bond.tick();
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        bond.save(output);
        output.putInt("Coat", coat().ordinal());
        output.putBoolean("Armoured", isArmoured());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bond.load(input);
        setCoat(Coat.of(input.getIntOr("Coat", 0)));
        setArmoured(input.getBooleanOr("Armoured", false));
    }

    protected void fling(LivingEntity other, double speed, double up) {
        if (other.getBbWidth() < 2) {
            Vec3 away = other.position().subtract(position()).multiply(1, 0, 1).normalize();
            other.push(away.x * speed, up, away.z * speed);
            other.syncVelocity = true;
        }
    }
}
