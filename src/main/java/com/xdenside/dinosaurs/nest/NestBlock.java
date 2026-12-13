package com.xdenside.dinosaurs.nest;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The nest of one kind of dinosaur, with up to three eggs. Eggs do not hatch in it; the herd lives around it and does not share. */
public class NestBlock extends Block {
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, 3);
    private static final VoxelShape OUTLINE = Block.column(16, 0, 8);
    private static final VoxelShape FLOOR = Block.column(16, 0, 3);
    private static final double SMELLED = 9;
    private static final double SEEN = 26;

    private final DinosaurSpecies species;

    public NestBlock(DinosaurSpecies species, Properties properties) {
        super(properties);
        this.species = species;
        registerDefaultState(stateDefinition.any().setValue(EGGS, 0));
    }

    public DinosaurSpecies species() {
        return species;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGGS);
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int eggs = state.getValue(EGGS);
        if (eggs == 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.setValue(EGGS, eggs - 1));
            ItemStack egg = new ItemStack(ModBlocks.EGGS.get(species).get());
            if (!player.getInventory().add(egg)) {
                popResource(level, player.blockPosition(), egg);
            }
            level.playSound(null, pos, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.7F, 0.8F);
            FieldJournal.note(player, species, Note.NEST);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            alarm(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int eggs = state.getValue(EGGS);
        if (!stack.is(ModBlocks.EGGS.get(species).get().asItem()) || eggs == 3) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.setValue(EGGS, eggs + 1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.7F, 0.7F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && state.getValue(EGGS) > 0) {
            alarm(level, pos, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Every wild adult that notices goes after the thief. The trust of those that saw it is gone. */
    public int alarm(Level level, BlockPos pos, Player thief) {
        if (thief.isCreative() || thief.isSpectator()) {
            return 0;
        }
        int angry = 0;
        boolean aloft = species.behaviorClass() == com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass.FLYER;
        for (CompanionEntity parent : level.getEntitiesOfClass(CompanionEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(SEEN + (aloft ? 30 : 0), aloft ? 70 : 10, SEEN + (aloft ? 30 : 0)),
                dino -> dino.species() == species && dino.isAlive() && !dino.isTame() && !dino.young())) {
            if (parent.distanceTo(thief) < SMELLED || parent.hasLineOfSight(thief)) {
                parent.betrayedBy(thief);
                angry++;
            }
        }
        return angry;
    }
}
