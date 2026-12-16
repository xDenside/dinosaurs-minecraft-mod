package com.xdenside.dinosaurs.fossil;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An old field map with a skull drawn on it. Read it and it becomes a real map with a red cross where a skull lies. */
public class FossilMapItem extends Item {
    public FossilMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        Optional<ItemStack> map = FossilMaps.read(server, player.blockPosition());
        if (map.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("item.dinosaurs.fossil_map.faded"));
            return InteractionResult.FAIL;
        }
        stack.consume(1, player);
        server.playSound(null, player, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, player.getSoundSource(), 1.0F, 0.9F);
        player.sendOverlayMessage(Component.translatable("item.dinosaurs.fossil_map.read"));
        if (stack.isEmpty()) {
            return InteractionResult.SUCCESS.heldItemTransformedTo(map.get());
        }
        if (!player.getInventory().add(map.get().copy())) {
            player.drop(map.get(), false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        return InteractionResult.SUCCESS;
    }
}
