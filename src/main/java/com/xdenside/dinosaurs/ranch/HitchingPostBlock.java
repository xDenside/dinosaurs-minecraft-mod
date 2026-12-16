package com.xdenside.dinosaurs.ranch;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A stout post with an iron ring. Lead a tame animal to it and click the post: the lead is tied to the ring (like to a
 * fence), and while it stands tied it stays put, heals and does not get hungry. Click the knot to untie it, as usual.
 * It counts as a wooden fence, so fences join it.
 */
public class HitchingPostBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.column(6, 0, 16);
    private static final VoxelShape COLLISION = Block.column(6, 0, 24);

    public HitchingPostBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        InteractionResult tied = LeadItem.bindPlayerMobs(player, level, pos);
        if (tied.consumesAction()) {
            tied(level, pos).forEach(dino -> {
                dino.setOrder(Bond.Order.STAY);
                dino.getNavigation().stop();
                dino.setTarget(null);
            });
            player.sendOverlayMessage(Component.translatable("post.dinosaurs.tied").withStyle(ChatFormatting.GREEN));
            return tied;
        }
        List<CompanionEntity> here = tied(level, pos);
        player.sendOverlayMessage((here.isEmpty() ? Component.translatable("post.dinosaurs.empty")
                : Component.translatable("post.dinosaurs.here", here.getFirst().getDisplayName(), here.size())).withStyle(ChatFormatting.GRAY));
        return InteractionResult.SUCCESS;
    }

    /** The tame animals tied to the post at pos. */
    public static List<CompanionEntity> tied(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(CompanionEntity.class, new AABB(pos).inflate(16),
                dino -> dino.isTame() && dino.getLeashHolder() instanceof LeashFenceKnotEntity knot && knot.getPos().equals(pos));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Post(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Ranch.HITCHING_POST_ENTITY.get(), Post::tick);
    }

    /** Looks after the animals tied here, once a second. */
    public static class Post extends BlockEntity {
        public Post(BlockPos pos, BlockState state) {
            super(Ranch.HITCHING_POST_ENTITY.get(), pos, state);
        }

        static void tick(Level level, BlockPos pos, BlockState state, Post post) {
            if ((level.getGameTime() + pos.hashCode()) % 20 != 0) {
                return;
            }
            for (CompanionEntity dino : tied(level, pos)) {
                if (dino.order() != Bond.Order.STAY) {
                    dino.setOrder(Bond.Order.STAY);
                }
                dino.bond().holdHunger(20);
                if (dino.getHealth() < dino.getMaxHealth() && dino.tickCount - dino.getLastHurtByMobTimestamp() > 100) {
                    dino.heal(Math.max(0.5F, dino.getMaxHealth() * 0.01F));
                    if (level.getRandom().nextInt(6) == 0) {
                        ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, dino.getX(), dino.getY() + dino.getBbHeight() * 0.8, dino.getZ(), 2,
                                dino.getBbWidth() * 0.3, 0.2, dino.getBbWidth() * 0.3, 0);
                    }
                }
                double reach = 2.5 + dino.getBbWidth() * 0.5;
                if (dino.distanceToSqr(pos.getX() + 0.5, dino.getY(), pos.getZ() + 0.5) > reach * reach && !dino.isVehicle()) {
                    dino.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);      // back to the post
                }
            }
        }
    }
}
