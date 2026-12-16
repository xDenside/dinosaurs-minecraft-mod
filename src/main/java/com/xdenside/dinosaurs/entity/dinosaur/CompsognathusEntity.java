package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Compsognathus: chicken-sized, quick and nosy. Flocks trail the players at a safe distance, steal whatever food is left
 * lying about and scatter at the first fright. A tame one brings food it finds to its friend instead of eating it.
 */
public class CompsognathusEntity extends HerdGrazerEntity {
    /** When a wild one finishes off what it carries. */
    private int eatAt;

    public CompsognathusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(5);
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(4);
        xpReward = 2;
    }

    /** Food it would steal: meat most of all, then anything else that can be eaten. */
    public static boolean food(ItemStack stack) {
        return stack.has(DataComponents.FOOD) || stack.is(ItemTags.MEAT);
    }

    public static boolean meat(ItemStack stack) {
        return stack.is(ItemTags.MEAT) || stack.is(Bond.food(Species.COMPSOGNATHUS));
    }

    public ItemStack carried() {
        return getMainHandItem();
    }

    /** Picks one up from a stack on the ground. */
    public void snatch(ItemEntity item) {
        ItemStack one = item.getItem().split(1);
        if (item.getItem().isEmpty()) {
            item.discard();
        }
        hold(one, 70 + random.nextInt(90));
        playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.6F + random.nextFloat() * 0.3F);
    }

    /** Takes this in its mouth; a wild one eats it after so many ticks. */
    protected void hold(ItemStack one, int eatIn) {
        setItemSlot(EquipmentSlot.MAINHAND, one);
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
        eatAt = tickCount + eatIn;
    }

    /** Whether a wild one eats this once it has carried it long enough; a Troodon keeps what it stole. */
    protected boolean eats(ItemStack held) {
        return true;
    }

    /** Lets go of what it carries. */
    public void dropCarried() {
        if (level() instanceof ServerLevel level && !carried().isEmpty()) {
            spawnAtLocation(level, carried().copy());
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    @Override
    public float mealTrust() {
        return 21;      // about five meals
    }

    @Override
    public double frightRange(Player player) {
        if (!player.isSprinting()) {
            return 0;       // curious, not shy: only someone running at them scares them off
        }
        var toward = position().subtract(player.position()).normalize();
        return player.getDeltaMovement().multiply(1, 0, 1).normalize().dot(toward) > 0.5 ? 9 : 4;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        ItemStack held = carried();
        if (!held.isEmpty() && eatAt == 0 && tickCount > 200) {
            eatAt = tickCount + 100;        // brought back from a save with something in its mouth
        }
        if (!held.isEmpty() && !isTame() && eatAt > 0 && tickCount >= eatAt && alarm() == null && eats(held)) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, held.getItem()), getX(), getY() + 0.5, getZ(), 6, 0.1, 0.1, 0.1, 0.05);
            playSound(SoundEvents.GENERIC_EAT.value(), 0.35F, 1.7F);
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            heal(2);
            eatAt = 0;
        }
        // Little hops on the spot, the way small birds do.
        if (onGround() && action() == Action.NONE && getNavigation().isDone() && random.nextInt(260) == 0) {
            setDeltaMovement(getDeltaMovement().add((random.nextFloat() - 0.5F) * 0.15F, 0.32, (random.nextFloat() - 0.5F) * 0.15F));
        }
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.GRAZE) {
            if (!level().isClientSide() && tick % 22 == 10 && tick < 96) {
                playSound(SoundEvents.CHICKEN_STEP.value(), 0.15F, 1.6F + random.nextFloat() * 0.3F);
            }
            return;
        }
        if (action == Action.WARN) {
            if (!level().isClientSide() && tick == 4) {
                playSound(style().warn().get(), isTame() ? 0.4F : 0.6F, getVoicePitch());
            }
            return;
        }
        super.onActionTick(action, tick);
    }

    @Override
    protected float adultStep() {
        return 1.0F;
    }

    /** The model is drawn at half the size it was built at, and so are its strides. */
    @Override
    protected float strideBlocks(float run) {
        return super.strideBlocks(run) * 0.5F;
    }

    @Override
    protected void footfall(float weight) {
        // Too light to be heard.
    }

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return true;
    }

    @Override
    protected float turnLimit() {
        return 24;
    }

    @Override
    public int getMaxHeadYRot() {
        return 80;
    }

    @Override
    public int getHeadRotSpeed() {
        return 25;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.3F : 1F) + random.nextFloat() * 0.15F;
    }
}
