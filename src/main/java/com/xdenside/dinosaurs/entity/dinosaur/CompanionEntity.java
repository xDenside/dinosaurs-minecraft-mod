package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** An animal that can join the players. What it thinks of them is kept in its {@link Bond}. */
public abstract class CompanionEntity extends HeavyDinosaurEntity {
    private static final EntityDataAccessor<Float> TRUST = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> TAME = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ORDER = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);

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
        builder.define(ORDER, 0);
    }

    public Bond bond() {
        return bond;
    }

    /** Blocks from its middle to its mouth when it is grown. */
    public abstract double mouth();

    /** Height of a step a grown one takes without jumping. */
    protected abstract float adultStep();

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
        boolean food = bond.likes(held) && (isTame() || canBeWon());
        if (!food && (!isTame() || hand == InteractionHand.OFF_HAND)) {
            return super.mobInteract(player, hand);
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

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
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
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bond.load(input);
    }

    protected void fling(LivingEntity other, double speed, double up) {
        if (other.getBbWidth() < 2) {
            net.minecraft.world.phys.Vec3 away = other.position().subtract(position()).multiply(1, 0, 1).normalize();
            other.push(away.x * speed, up, away.z * speed);
            other.syncVelocity = true;
        }
    }
}
