package com.xdenside.dinosaurs.fossil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A brush of string and hide on a bone handle. Brushes like the game's own brush, and also takes fossils out of the rock. */
public class BoneBrushItem extends BrushItem {
    public BoneBrushItem(Properties properties) {
        super(properties);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksRemaining) {
        super.onUseTick(level, user, stack, ticksRemaining);
        if (ticksRemaining < 0 || !(user instanceof Player player) || !(level instanceof ServerLevel server)) {
            return;
        }
        int elapsed = getUseDuration(stack, user) - ticksRemaining + 1;
        if (elapsed % 10 != 5) {
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, EntitySelector.CAN_BE_PICKED, player.blockInteractionRange());
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = level.getBlockState(block.getBlockPos());
            if (state.getBlock() instanceof FossilBlock fossil) {
                fossil.brush(server, block.getBlockPos(), state, player, block.getDirection());
                if (state.getValue(FossilBlock.DUSTED) % 4 == 3) {
                    stack.hurtAndBreak(1, player, stack.equals(player.getItemBySlot(EquipmentSlot.OFFHAND)) ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
                }
            }
        }
    }
}
