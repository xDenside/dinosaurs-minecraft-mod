package com.xdenside.dinosaurs.home;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import java.util.OptionalDouble;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A nest to sleep in. Two side by side lose the wall between them and become one nest for two. Tame dinosaurs that spend
 * the night close by are better in the morning.
 */
public class NestBedBlock extends AbstractBedBlock {
    /** Whether the nest goes on to the left and to the right of a sleeper's head. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    private static final VoxelShape OUTLINE = Block.column(16, 0, 8);
    private static final VoxelShape FLOOR = Block.column(16, 0, 5);
    private static final double CLOSE = 20;

    public NestBedBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LEFT, false).setValue(RIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEFT, RIGHT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FLOOR;
    }

    @Override
    public OptionalDouble getSleepHeight(BlockState state, Level level, BlockPos pos) {
        return state.is(this) ? OptionalDouble.of(5 / 16.0) : OptionalDouble.empty();
    }

    private BlockState joined(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return state.setValue(LEFT, goesOn(state, level.getBlockState(pos.relative(facing.getCounterClockWise())))).setValue(RIGHT, goesOn(state, level.getBlockState(pos.relative(facing.getClockWise()))));
    }

    private boolean goesOn(BlockState state, BlockState other) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING) && other.getValue(PART) == state.getValue(PART);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : joined(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        BlockPos head = pos.relative(state.getValue(FACING));
        level.setBlockAndUpdate(head, joined(state.setValue(PART, BedPart.HEAD), level, head));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        BlockState next = super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
        return next.is(this) ? joined(next, level, pos) : next;
    }

    @Override
    protected EnvironmentAttribute<BedRule> getBedEnvironmentAttribute() {
        return EnvironmentAttributes.BED_RULE;
    }

    /** Where nobody can sleep it only falls apart; there is nothing in it that could explode. */
    @Override
    protected InteractionResult destroyOnUse(BlockState state, Level level, BlockPos pos, Player player) {
        level.destroyBlock(pos, true, player);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void destroyOnLeave(Level level, BlockPos pos) {}

    @Override
    public void onStopSleeping(Level level, BlockPos pos) {
        super.onStopSleeping(level, pos);
        if (!level.isClientSide() && level.getOverworldClockTime() % 24000 < 1000) {
            morning(level, pos);
        }
    }

    /** Everyone who slept around the nest feels better. */
    public static void morning(Level level, BlockPos pos) {
        for (CompanionEntity dino : level.getEntitiesOfClass(CompanionEntity.class, new AABB(pos).inflate(CLOSE, 8, CLOSE), dino -> dino.isAlive() && dino.isTame())) {
            dino.bond().rest();
        }
    }
}
