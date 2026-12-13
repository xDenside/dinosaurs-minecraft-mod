package com.xdenside.dinosaurs.tool;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Two tunes: rising calls every tame dinosaur in earshot, falling (sneaking) tells those close by to stay. */
public class WhistleItem extends Item {
    private static final int TUNE = 14;
    private static final double CARRIES = 96;
    private static final double CLOSE = 32;
    private static final float[] NOTES = {0.94F, 1.19F, 1.41F};

    public WhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack whistle, int left) {
        int played = TUNE - left;
        if (!level.isClientSide() && played % 5 == 0 && played / 5 < NOTES.length) {
            int note = user.isShiftKeyDown() ? NOTES.length - 1 - played / 5 : played / 5;
            level.playSound(null, user.getX(), user.getEyeY(), user.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.2F, NOTES[note]);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack whistle, Level level, LivingEntity user) {
        if (!level.isClientSide() && user instanceof Player player) {
            boolean stay = player.isSecondaryUseActive();
            int heard = order(player, stay ? Bond.Order.STAY : Bond.Order.FOLLOW);
            player.sendOverlayMessage(Component.translatable("tool.dinosaurs.whistle." + (heard == 0 ? "none" : stay ? "stay" : "come"), heard)
                    .withStyle(heard == 0 ? ChatFormatting.GRAY : ChatFormatting.GREEN));
            player.getCooldowns().addCooldown(whistle, 30);
        }
        return whistle;
    }

    /** @return how many listened; whoever carries somebody has other things to do */
    public static int order(Player player, Bond.Order order) {
        double range = order == Bond.Order.STAY ? CLOSE : CARRIES;
        List<CompanionEntity> listening = player.level().getEntitiesOfClass(CompanionEntity.class, player.getBoundingBox().inflate(range),
                dino -> dino.isTame() && dino.isAlive() && !dino.isVehicle());
        listening.forEach(dino -> dino.bond().hear(player, order));
        return listening.size();
    }

    @Override
    public int getUseDuration(ItemStack whistle, LivingEntity user) {
        return TUNE;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack whistle) {
        return ItemUseAnimation.TOOT_HORN;
    }
}
