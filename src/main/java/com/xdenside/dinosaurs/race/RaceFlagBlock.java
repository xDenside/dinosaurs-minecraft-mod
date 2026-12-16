package com.xdenside.dinosaurs.race;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pole with a red pennant. Put them down in the order you want to ride them: each takes the next number for the course
 * round its start post. Click one to give it a higher number, sneak and click for a lower one. Nothing bumps into it.
 */
public class RaceFlagBlock extends HorizontalDirectionalBlock {
    public static final int MOST = 15;
    public static final IntegerProperty NUMBER = IntegerProperty.create("number", 1, MOST);
    private static final VoxelShape SHAPE = Block.column(3, 0, 16);

    public RaceFlagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(NUMBER, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, NUMBER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getClockWise());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos,
            net.minecraft.core.Direction direction, BlockPos neighbourPos, BlockState neighbour, net.minecraft.util.RandomSource random) {
        return direction == net.minecraft.core.Direction.DOWN && !canSurvive(state, level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server && !old.is(this)) {
            RaceFlags.of(server).add(pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (!level.getBlockState(pos).is(this)) {
            RaceFlags.of(level).remove(pos);
        }
    }

    /** Takes the number after the highest one near by. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        if (level instanceof ServerLevel server) {
            int highest = RaceFlags.of(server).course(server, pos).stream().filter(other -> !other.equals(pos))
                    .mapToInt(other -> RaceFlags.number(server, other)).filter(n -> n <= MOST).max().orElse(0);
            int number = Math.min(MOST, highest + 1);
            level.setBlock(pos, state.setValue(NUMBER, number), Block.UPDATE_ALL);
            if (by instanceof Player player) {
                player.sendOverlayMessage(Component.translatable("race.dinosaurs.flag", number).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int number = Math.floorMod(state.getValue(NUMBER) - 1 + (player.isShiftKeyDown() ? -1 : 1), MOST) + 1;
        level.setBlock(pos, state.setValue(NUMBER, number), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
        player.sendOverlayMessage(Component.translatable("race.dinosaurs.flag", number).withStyle(ChatFormatting.GOLD));
        return InteractionResult.SUCCESS;
    }
}
