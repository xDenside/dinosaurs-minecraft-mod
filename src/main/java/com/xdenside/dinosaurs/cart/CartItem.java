package com.xdenside.dinosaurs.cart;

import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** Put down on the ground, or click a grown tame Triceratops with it and it is hitched at once. */
public class CartItem extends Item {
    public CartItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        place(level, Vec3.atBottomCenterOf(at), context.getRotation(), context.getItemInHand(), context.getPlayer());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!CartEntity.pulls(target)) {
            return InteractionResult.PASS;
        }
        if (player.level() instanceof ServerLevel level) {
            Vec3 behind = target.position().add(Vec3.directionFromRotation(0, target.yBodyRot).scale(-(target.getBbWidth() * 0.6 + 3.2)));
            CartEntity cart = place(level, behind, target.yBodyRot, stack, player);
            if (cart != null) {
                cart.hitch(target);
                if (player instanceof net.minecraft.server.level.ServerPlayer driver) {
                    com.xdenside.dinosaurs.journal.Achievements.award(driver, "heavy_haul");
                }
                level.playSound(null, target.blockPosition(), SoundEvents.LEAD_TIED, target.getSoundSource(), 0.8F, 1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static CartEntity place(ServerLevel level, Vec3 at, float yaw, ItemStack stack, Player player) {
        CartEntity cart = ModEntities.CART.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (cart == null) {
            return null;
        }
        cart.snapTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(cart);
        level.playSound(null, BlockPos.containing(at), SoundEvents.WOOD_PLACE, cart.getSoundSource(), 1, 0.8F);
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return cart;
    }
}
