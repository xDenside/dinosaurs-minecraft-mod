package com.xdenside.dinosaurs.ranch;

import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A paddock gate three blocks wide, so that the big animals fit through: one item puts down all three pieces, and they open,
 * close and break together. It swings away from whoever put it down, both leaves at once.
 */
public class PaddockGateBlock extends FenceGateBlock {
    public enum Part implements StringRepresentable {
        LEFT, MIDDLE, RIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final SoundEvent OPEN_SOUND = SoundEvents.FENCE_GATE_OPEN;
    private static final SoundEvent CLOSE_SOUND = SoundEvents.FENCE_GATE_CLOSE;

    public PaddockGateBlock(Properties properties) {
        super(properties, OPEN_SOUND, CLOSE_SOUND);
        registerDefaultState(defaultBlockState().setValue(PART, Part.MIDDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    private static Direction left(BlockState state) {
        return state.getValue(FACING).getCounterClockWise();
    }

    /** Where the middle piece of this gate is. */
    public static BlockPos middle(BlockPos pos, BlockState state) {
        return switch (state.getValue(PART)) {
            case LEFT -> pos.relative(left(state).getOpposite());
            case RIGHT -> pos.relative(left(state));
            case MIDDLE -> pos;
        };
    }

    /** The three pieces, left to right. */
    public static List<BlockPos> pieces(BlockPos pos, BlockState state) {
        BlockPos middle = middle(pos, state);
        return List.of(middle.relative(left(state)), middle, middle.relative(left(state).getOpposite()));
    }

    private boolean ours(BlockState there, BlockState state, Part part) {
        return there.is(this) && there.getValue(FACING) == state.getValue(FACING) && there.getValue(PART) == part;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (BlockPos side : List.of(pos.relative(facing.getCounterClockWise()), pos.relative(facing.getClockWise()))) {
            if (!level.getBlockState(side).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(side)) {
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing).setValue(PART, Part.MIDDLE);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (!level.isClientSide()) {
            level.setBlock(pos.relative(left(state)), state.setValue(PART, Part.LEFT), Block.UPDATE_ALL);
            level.setBlock(pos.relative(left(state).getOpposite()), state.setValue(PART, Part.RIGHT), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (direction.getAxis() != state.getValue(FACING).getClockWise().getAxis()) {
            return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
        }
        Part part = state.getValue(PART);
        boolean toLeft = direction == left(state);
        Part wanted = part == Part.MIDDLE ? (toLeft ? Part.LEFT : Part.RIGHT) : (part == Part.LEFT) != toLeft ? Part.MIDDLE : null;
        return wanted != null && !ours(neighbour, state, wanted) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : state;
    }

    /** Breaking one piece takes the whole gate down, and it drops once. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            for (BlockPos piece : pieces(pos, state)) {
                if (!piece.equals(pos) && level.getBlockState(piece).is(this)) {
                    level.setBlock(piece, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                    level.levelEvent(player, 2001, piece, Block.getId(state));
                }
            }
            if (state.getValue(PART) != Part.MIDDLE && !player.preventsBlockDrops()) {
                popResource(level, pos, new ItemStack(this));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Opens or closes all three. */
    public void swing(Level level, BlockPos pos, BlockState state, boolean open, @Nullable Player player) {
        for (BlockPos piece : pieces(pos, state)) {
            BlockState there = level.getBlockState(piece);
            if (there.is(this)) {
                level.setBlock(piece, there.setValue(OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
            }
        }
        level.playSound(player, pos, open ? OPEN_SOUND : CLOSE_SOUND, SoundSource.BLOCKS, 1.0F, 0.75F + level.getRandom().nextFloat() * 0.1F);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        swing(level, pos, state, !state.getValue(OPEN), player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        boolean power = pieces(pos, state).stream().anyMatch(level::hasNeighborSignal);
        if (state.getValue(POWERED) != power) {
            for (BlockPos piece : pieces(pos, state)) {
                BlockState there = level.getBlockState(piece);
                if (there.is(this)) {
                    level.setBlock(piece, there.setValue(POWERED, power).setValue(OPEN, power), Block.UPDATE_CLIENTS);
                }
            }
            if (state.getValue(OPEN) != power) {
                level.playSound(null, pos, power ? OPEN_SOUND : CLOSE_SOUND, SoundSource.BLOCKS, 1.0F, 0.8F);
                level.gameEvent(null, power ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            }
        }
    }
}
