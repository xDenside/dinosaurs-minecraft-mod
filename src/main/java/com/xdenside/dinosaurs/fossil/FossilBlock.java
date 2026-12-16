package com.xdenside.dinosaurs.fossil;

import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Bone in the rock. A bone brush takes it out a stroke at a time: the bone shows more with every few strokes, and after
 * {@link #STROKES} the rock is plain and the finds drop out. Left alone, the dust settles back.
 */
public class FossilBlock extends Block {
    public static final int STROKES = 12;
    public static final IntegerProperty DUSTED = IntegerProperty.create("dusted", 0, STROKES - 1);
    /** Skulls by the land they lie in. */
    private static final List<String> BADLANDS = List.of("tyrannosaurus", "triceratops", "spinosaurus", "velociraptor");
    private static final List<String> CANYON = List.of("triceratops", "velociraptor", "tyrannosaurus");
    private static final List<String> SEA = List.of("mosasaurus");

    private final Supplier<Block> plain;
    private final float skullChance;

    public FossilBlock(Supplier<Block> plain, float skullChance, Properties properties) {
        super(properties);
        this.plain = plain;
        this.skullChance = skullChance;
        registerDefaultState(stateDefinition.any().setValue(DUSTED, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DUSTED);
    }

    /** One stroke of the brush. Returns true when the fossil came out. */
    public boolean brush(ServerLevel level, BlockPos pos, BlockState state, Player player, Direction face) {
        int done = state.getValue(DUSTED) + 1;
        if (done < STROKES) {
            level.setBlock(pos, state.setValue(DUSTED, done), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, 50);
            if (done % 3 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()),
                        pos.getX() + 0.5 + face.getStepX() * 0.55, pos.getY() + 0.5 + face.getStepY() * 0.55, pos.getZ() + 0.5 + face.getStepZ() * 0.55, 6, 0.2, 0.2, 0.2, 0.02);
            }
            return false;
        }
        level.setBlock(pos, plain.get().defaultBlockState(), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BRUSH_GRAVEL_COMPLETED, SoundSource.BLOCKS, 0.6F, 0.8F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.05);
        for (ItemStack find : finds(level, pos, level.getRandom())) {
            if (find.getItem() instanceof net.minecraft.world.item.BlockItem block && block.getBlock() instanceof FossilSkullBlock skull) {
                FieldJournal.fossil(player, skull.kind());
            }
            Block.popResourceFromFace(level, pos, face, find);
        }
        FieldJournal.fossil(player, "first");
        return true;
    }

    /** Bone pieces always; now and then a tooth or a shell; rarely a whole skull of something that lived in this land. */
    List<ItemStack> finds(ServerLevel level, BlockPos pos, RandomSource random) {
        List<ItemStack> found = new java.util.ArrayList<>();
        found.add(new ItemStack(Items.BONE, 1 + random.nextInt(3)));
        if (random.nextFloat() < 0.3F) {
            found.add(new ItemStack(ModItems.FOSSIL_TOOTH.get()));
        }
        if (random.nextFloat() < 0.15F) {
            found.add(new ItemStack(ModItems.AMMONITE_FOSSIL.get()));
        }
        if (random.nextFloat() < 0.25F) {
            found.add(new ItemStack(Items.BONE_MEAL, 1 + random.nextInt(3)));
        }
        if (random.nextFloat() < skullChance) {
            List<String> kinds = skulls(level, pos);
            found.add(new ItemStack(ModBlocks.SKULLS.get(kinds.get(random.nextInt(kinds.size()))).get()));
        }
        return found;
    }

    private List<String> skulls(ServerLevel level, BlockPos pos) {
        if (DeltaWorld.isPrehistoric(level)) {
            DeltaTerrain.Zone zone = DeltaWorld.terrain(level).sample(pos.getX(), pos.getZ()).zone();
            if (zone.sea()) {
                return SEA;
            }
            if (zone == DeltaTerrain.Zone.CANYON) {
                return CANYON;
            }
        }
        return this == ModBlocks.FOSSIL_STONE.get() ? SEA : this == ModBlocks.FOSSIL_TERRACOTTA.get() ? CANYON : BADLANDS;
    }

    /** Dust settles back slowly once nobody is brushing it any more. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int done = state.getValue(DUSTED);
        if (done == 0) {
            return;
        }
        boolean brushing = !level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(pos).inflate(6),
                p -> p.isUsingItem() && p.getUseItem().getItem() instanceof BrushItem).isEmpty();
        if (!brushing) {
            level.setBlock(pos, state.setValue(DUSTED, done - 1), Block.UPDATE_CLIENTS);
        }
        if (brushing || done > 1) {
            level.scheduleTick(pos, this, 40);
        }
    }
}
