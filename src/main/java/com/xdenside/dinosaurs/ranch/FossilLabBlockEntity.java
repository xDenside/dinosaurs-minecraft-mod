package com.xdenside.dinosaurs.ranch;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.fossil.FossilSkullBlock;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What lies on the lab bench and how far the work has come. */
public class FossilLabBlockEntity extends BlockEntity {
    /** Half a minute of work. */
    public static final int WORK = 600;

    private String skull = "";
    private boolean amber;
    private boolean bone;
    private int work;

    public FossilLabBlockEntity(BlockPos pos, BlockState state) {
        super(Ranch.FOSSIL_LAB_ENTITY.get(), pos, state);
    }

    static @Nullable String skullKind(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof FossilSkullBlock skull ? skull.kind() : null;
    }

    static boolean bone(ItemStack stack) {
        return stack.is(Items.BONE_BLOCK) || stack.is(ModBlocks.ANCIENT_BONE.get().asItem());
    }

    /** Anything the bench takes. */
    static boolean part(ItemStack stack) {
        return skullKind(stack) != null || stack.is(ModItems.INSECT_AMBER.get()) || bone(stack);
    }

    /** The kind a skull brings back, or null when no egg can come of it (the sea reptiles bore live young). */
    public static @Nullable DinosaurSpecies hatches(String kind) {
        return Species.ALL.stream().filter(species -> species.id().equals(kind) && ModBlocks.EGGS.containsKey(species)).findFirst().orElse(null);
    }

    public boolean working() {
        return getBlockState().getValue(FossilLabBlock.WORKING);
    }

    /** Lays the thing in hand on the bench, if it is wanted there. */
    public void offer(ItemStack stack, Player player) {
        if (working()) {
            status(player);
            return;
        }
        String kind = skullKind(stack);
        if (kind != null) {
            if (!skull.isEmpty()) {
                tell(player, "lab.dinosaurs.has_skull", ChatFormatting.GRAY);
                return;
            }
            if (hatches(kind) == null) {
                tell(player, "lab.dinosaurs.no_egg", ChatFormatting.AQUA);
                return;
            }
            skull = kind;
        } else if (stack.is(ModItems.INSECT_AMBER.get())) {
            if (amber) {
                tell(player, "lab.dinosaurs.has_amber", ChatFormatting.GRAY);
                return;
            }
            amber = true;
        } else if (bone(stack)) {
            if (bone) {
                tell(player, "lab.dinosaurs.has_bone", ChatFormatting.GRAY);
                return;
            }
            bone = true;
        } else {
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        level.playSound(null, worldPosition, SoundEvents.BONE_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
        if (!skull.isEmpty() && amber && bone) {
            work = 0;
            tell(player, "lab.dinosaurs.start", ChatFormatting.GOLD);
            level.playSound(null, worldPosition, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 0.5F, 0.8F);
        } else {
            status(player);
        }
        show();
    }

    public void status(Player player) {
        if (working()) {
            player.sendOverlayMessage(Component.translatable("lab.dinosaurs.working", Math.max(1, (WORK - work) / 20)).withStyle(ChatFormatting.GOLD));
            return;
        }
        List<Component> missing = new ArrayList<>();
        if (skull.isEmpty()) {
            missing.add(Component.translatable("lab.dinosaurs.part.skull"));
        }
        if (!amber) {
            missing.add(Component.translatable("lab.dinosaurs.part.amber"));
        }
        if (!bone) {
            missing.add(Component.translatable("lab.dinosaurs.part.bone"));
        }
        MutableComponent list = Component.empty();
        for (int i = 0; i < missing.size(); i++) {
            list.append(i == 0 ? Component.empty() : Component.literal(", ")).append(missing.get(i));
        }
        player.sendOverlayMessage(Component.translatable("lab.dinosaurs.needs", list).withStyle(ChatFormatting.GRAY));
    }

    private static void tell(Player player, String key, ChatFormatting colour) {
        player.sendOverlayMessage(Component.translatable(key).withStyle(colour));
    }

    /** Sneak-click: what lies on the bench goes back to the player. Not once the work has begun. */
    public void giveBack(Player player) {
        if (working()) {
            status(player);
            return;
        }
        for (ItemStack stack : contents()) {
            Ranch.give(player, stack);
        }
        skull = "";
        amber = bone = false;
        show();
    }

    private List<ItemStack> contents() {
        List<ItemStack> out = new ArrayList<>();
        if (!skull.isEmpty() && ModBlocks.SKULLS.containsKey(skull)) {
            out.add(new ItemStack(ModBlocks.SKULLS.get(skull).get()));
        }
        if (amber) {
            out.add(new ItemStack(ModItems.INSECT_AMBER.get()));
        }
        if (bone) {
            out.add(new ItemStack(Items.BONE_BLOCK));
        }
        return out;
    }

    private void show() {
        setChanged();
        BlockState state = getBlockState().setValue(FossilLabBlock.SKULL, !skull.isEmpty()).setValue(FossilLabBlock.AMBER, amber).setValue(FossilLabBlock.BONE, bone)
                .setValue(FossilLabBlock.WORKING, !skull.isEmpty() && amber && bone);
        if (state != getBlockState()) {
            level.setBlock(worldPosition, state, Block.UPDATE_ALL);
        }
    }

    /** For tests: the work is all but done. */
    public void hurry() {
        work = WORK - 1;
    }

    static void tick(Level level, BlockPos pos, BlockState state, FossilLabBlockEntity lab) {
        if (!state.getValue(FossilLabBlock.WORKING)) {
            return;
        }
        ServerLevel server = (ServerLevel) level;
        lab.work++;
        if (lab.work % 8 == 0) {
            server.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.3, 0.2, 0.3, 0.4);
        }
        if (lab.work % 60 == 30) {
            level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 0.25F, 0.7F + level.getRandom().nextFloat() * 0.2F);
        }
        if (lab.work < WORK) {
            return;
        }
        DinosaurSpecies species = hatches(lab.skull);
        lab.skull = "";
        lab.amber = lab.bone = false;
        lab.work = 0;
        lab.show();
        if (species != null) {
            ItemStack egg = new ItemStack(ModBlocks.EGGS.get(species).get());
            EggBlockEntity.toItem(egg, -1, -1, true);
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, egg, 0, 0.18, 0);
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
            level.playSound(null, pos, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.8F, 1.1F);
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            contents().forEach(stack -> Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, stack));
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("Skull", skull);
        output.putBoolean("Amber", amber);
        output.putBoolean("Bone", bone);
        output.putInt("Work", work);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        skull = input.getStringOr("Skull", "");
        amber = input.getBooleanOr("Amber", false);
        bone = input.getBooleanOr("Bone", false);
        work = input.getIntOr("Work", 0);
    }
}
