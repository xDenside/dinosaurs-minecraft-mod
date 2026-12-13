package com.xdenside.dinosaurs.tool;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Hold and let go. Throws small stones that hurt, or food that lands where a dinosaur will find it. */
public class SlingItem extends Item {
    public static final TagKey<Item> STONES = TagKey.create(Registries.ITEM, DinosaursMod.id("sling_stones"));
    public static final TagKey<Item> BAIT = TagKey.create(Registries.ITEM, DinosaursMod.id("sling_bait"));
    private static final int FULL = 16;

    public SlingItem(Properties properties) {
        super(properties);
    }

    /** What is in the other hand goes first, then the first stone in the bag. */
    public static ItemStack load(Player player, InteractionHand hand) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (other.is(STONES) || other.is(BAIT)) {
            return other;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(STONES)) {
                return player.getInventory().getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (load(player, hand).isEmpty()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("tool.dinosaurs.sling.empty"));
            }
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack sling, int left) {
        int held = getUseDuration(sling, user) - left;
        if (!level.isClientSide() && held % 7 == 4) {       // round it goes
            level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.18F, 0.8F + Math.min(held, FULL) * 0.02F);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack sling, Level level, LivingEntity user, int left) {
        if (!(user instanceof Player player)) {
            return false;
        }
        float power = Mth.clamp((getUseDuration(sling, user) - left) / (float) FULL, 0, 1);
        ItemStack load = load(player, player.getUsedItemHand());
        if (power < 0.2F || load.isEmpty()) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            SlingShot shot = new SlingShot(server, player, load);
            shot.power = power;
            Projectile.spawnProjectile(shot, server, load, s -> s.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 0.5F + 1.3F * power, 1));
            load.consume(1, player);
            sling.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.6F + 0.3F * power);
        }
        return true;
    }

    @Override
    public int getUseDuration(ItemStack sling, LivingEntity user) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack sling) {
        return ItemUseAnimation.BOW;
    }
}
