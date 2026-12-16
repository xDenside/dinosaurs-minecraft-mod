package com.xdenside.dinosaurs.ranch;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.nest.EggBlock;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A straw bed under a glass cover on a bone frame. Click it with an egg and the egg goes in; it keeps the egg warm
 * without a fire, and the hatchling climbs out on top. Sneak and click with an empty hand to take the egg back out.
 */
public class IncubatorBlock extends BaseEntityBlock {
    /** Room for more kinds than nest today; the block states list them in the order of {@link ModBlocks#EGGS}. */
    public static final int KINDS = 32;
    /** 0 = empty, else 1 + the kind's place in {@link ModBlocks#EGGS}. */
    public static final IntegerProperty EGG = IntegerProperty.create("egg", 0, KINDS);
    public static final IntegerProperty CRACKS = IntegerProperty.create("cracks", 0, 2);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);

    public IncubatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EGG, 0).setValue(CRACKS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGG, CRACKS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    static List<DinosaurSpecies> kinds() {
        return new ArrayList<>(ModBlocks.EGGS.keySet());
    }

    /** The kind of egg in it, or null. */
    public static @Nullable DinosaurSpecies kind(BlockState state) {
        int egg = state.getValue(EGG);
        List<DinosaurSpecies> kinds = kinds();
        return egg > 0 && egg <= kinds.size() ? kinds.get(egg - 1) : null;
    }

    static @Nullable EggBlock egg(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof EggBlock egg ? egg : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        EggBlock egg = egg(stack);
        if (egg == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            if (state.getValue(EGG) > 0 || !(level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator)) {
                player.sendOverlayMessage(Component.translatable("incubator.dinosaurs.full").withStyle(ChatFormatting.GRAY));
            } else {
                incubator.put(stack);
                level.setBlock(pos, state.setValue(EGG, kinds().indexOf(egg.species()) + 1).setValue(CRACKS, 0), Block.UPDATE_ALL);
                if (!player.hasInfiniteMaterials()) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.sendOverlayMessage(Component.translatable("incubator.dinosaurs.in", Component.translatable(ModBlocks.EGGS.get(egg.species()).get().getDescriptionId()),
                        Math.max(1, EggBlockEntity.needed() / 60)).withStyle(ChatFormatting.GOLD));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator) {
            DinosaurSpecies kind = kind(state);
            if (kind == null) {
                player.sendOverlayMessage(Component.translatable("incubator.dinosaurs.empty").withStyle(ChatFormatting.GRAY));
            } else if (player.isSecondaryUseActive()) {
                Ranch.give(player, incubator.take(kind));
                level.setBlock(pos, state.setValue(EGG, 0).setValue(CRACKS, 0), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 0.8F);
            } else {
                player.sendOverlayMessage(Component.translatable("egg.dinosaurs.warm", incubator.minutesLeft()).withStyle(ChatFormatting.GOLD));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IncubatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Ranch.INCUBATOR_ENTITY.get(), IncubatorBlockEntity::tick);
    }
}
