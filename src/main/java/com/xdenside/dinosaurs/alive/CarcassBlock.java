package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What is left after a hunt: ribs, spine and red meat on the ground. STAGE goes from FRESH (meat all over the ribs) to PICKED
 * (scraps) to BONES (bare white ribs), then the bones sink away. About ten minutes to bare bones, ten more until they are gone.
 * Anyone can cut meat from it while there is some (each cut takes it one stage on), and take the bones at the end.
 * FACING is the way the animal's head lies.
 */
public class CarcassBlock extends HorizontalDirectionalBlock {
    public static final int FRESH = 0;
    public static final int PICKED = 1;
    public static final int BONES = 2;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", FRESH, BONES);
    /** Ticks each stage lasts: fresh 4 minutes, picked 6, bones 10. */
    public static final int[] LASTS = {4800, 7200, 12000};
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 7, 15);
    private static final VoxelShape LOW = Block.box(1, 0, 1, 15, 2, 15);

    public CarcassBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, FRESH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Low enough to walk over; the ribs give way. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(STAGE) == BONES ? Shapes.empty() : LOW;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos from, BlockState neighbour,
                                     RandomSource random) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel server) {
            server.scheduleTick(pos, this, LASTS[state.getValue(STAGE)]);
            Carcasses.remember(server, pos);
        }
    }

    /** One stage on, or gone. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        age(level, pos, state);
    }

    /** Takes it one stage on (and schedules the next), or takes the bones away; returns the new state. */
    public static BlockState age(ServerLevel level, BlockPos pos, BlockState state) {
        int stage = state.getValue(STAGE);
        if (stage >= BONES) {
            level.removeBlock(pos, false);
            Carcasses.forget(pos);
            return level.getBlockState(pos);
        }
        BlockState next = state.setValue(STAGE, stage + 1);
        level.setBlock(pos, next, Block.UPDATE_CLIENTS);
        level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos));
        level.scheduleTick(pos, next.getBlock(), LASTS[stage + 1]);
        return next;
    }

    /** Meat while there is any (each cut moves it one stage on), then the bones, and it is gone. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            harvest(server, pos, state).forEach(stack -> Block.popResourceFromFace(level, pos, hit.getDirection() == Direction.DOWN ? Direction.UP : hit.getDirection(), stack));
        }
        return InteractionResult.SUCCESS;
    }

    /** What one cut gives; changes the block. */
    public static java.util.List<ItemStack> harvest(ServerLevel level, BlockPos pos, BlockState state) {
        int stage = state.getValue(STAGE);
        RandomSource random = level.getRandom();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stage == BONES ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()),
                pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 10, 0.3, 0.15, 0.3, 0.05);
        if (stage == BONES) {
            level.playSound(null, pos, SoundEvents.SKELETON_STEP, SoundSource.BLOCKS, 0.8F, 0.8F);
            level.removeBlock(pos, false);
            Carcasses.forget(pos);
            return java.util.List.of(new ItemStack(Items.BONE, 2 + random.nextInt(3)));
        }
        level.playSound(null, pos, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 0.7F, 0.6F);
        age(level, pos, state);
        return java.util.List.of(new ItemStack(ModItems.DINOSAUR_MEAT.get(), stage == FRESH ? 2 + random.nextInt(2) : 1));
    }
}
