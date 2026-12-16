package com.xdenside.dinosaurs.ranch;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The egg inside: its parents' coats, whether it came from the lab, and how long it has been kept warm. */
public class IncubatorBlockEntity extends BlockEntity {
    private int warmSeconds;
    private int mother = -1;
    private int father = -1;
    private boolean lab;

    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(Ranch.INCUBATOR_ENTITY.get(), pos, state);
    }

    void put(ItemStack egg) {
        net.minecraft.nbt.CompoundTag tag = egg.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        mother = tag.getIntOr("Mother", -1);
        father = tag.getIntOr("Father", -1);
        lab = tag.getBooleanOr("Lab", false);
        warmSeconds = 0;
        setChanged();
    }

    /** The egg as an item again, with what it carries. */
    ItemStack take(DinosaurSpecies kind) {
        ItemStack stack = new ItemStack(ModBlocks.EGGS.get(kind).get());
        EggBlockEntity.toItem(stack, mother, father, lab);
        mother = father = -1;
        lab = false;
        warmSeconds = 0;
        setChanged();
        return stack;
    }

    public int minutesLeft() {
        return Math.max(1, Mth.ceil((EggBlockEntity.needed() - warmSeconds) / 60F));
    }

    public int mother() {
        return mother;
    }

    public int father() {
        return father;
    }

    public boolean lab() {
        return lab;
    }

    /** For tests. */
    public void warmFor(int seconds) {
        warmSeconds += seconds;
    }

    static void tick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity incubator) {
        DinosaurSpecies kind = IncubatorBlock.kind(state);
        if (kind == null || (level.getGameTime() + pos.hashCode()) % 20 != 0) {
            return;
        }
        ServerLevel server = (ServerLevel) level;
        incubator.warmSeconds++;
        incubator.setChanged();
        int needed = EggBlockEntity.needed();
        int cracks = incubator.warmSeconds > needed * 0.85 ? 2 : incubator.warmSeconds > needed * 0.5 ? 1 : 0;
        if (incubator.warmSeconds >= needed) {
            incubator.hatch(server, pos, state, kind);
        } else if (cracks > state.getValue(IncubatorBlock.CRACKS)) {
            level.setBlock(pos, state.setValue(IncubatorBlock.CRACKS, cracks), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 0.6F, 0.8F);
        } else if (level.getRandom().nextInt(12) == 0) {       // a breath of warm air under the glass
            server.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 3, 0.25, 0.15, 0.25, 0);
        }
    }

    private @Nullable CompanionEntity hatch(ServerLevel level, BlockPos pos, BlockState state, DinosaurSpecies kind) {
        int mother = this.mother;
        int father = this.father;
        boolean lab = this.lab;
        this.mother = this.father = -1;
        this.lab = false;
        warmSeconds = 0;
        setChanged();
        level.setBlock(pos, state.setValue(IncubatorBlock.EGG, 0).setValue(IncubatorBlock.CRACKS, 0), Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.01);
        return EggBlockEntity.hatchAt(level, out(level, pos), kind, mother, father, lab);
    }

    /** On top if there is room, else beside it. */
    private static BlockPos out(Level level, BlockPos pos) {
        if (free(level, pos.above())) {
            return pos.above();
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (free(level, pos.relative(side))) {
                return pos.relative(side);
            }
        }
        return pos.above();
    }

    private static boolean free(Level level, BlockPos at) {
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        DinosaurSpecies kind = IncubatorBlock.kind(state);
        if (kind != null && level != null) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, take(kind));
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Mother", mother);
        output.putInt("Father", father);
        output.putInt("WarmSeconds", warmSeconds);
        output.putBoolean("Lab", lab);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        mother = input.getIntOr("Mother", -1);
        father = input.getIntOr("Father", -1);
        warmSeconds = input.getIntOr("WarmSeconds", 0);
        lab = input.getBooleanOr("Lab", false);
    }
}
