package com.xdenside.dinosaurs.home;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Nine slots of food, which hoppers can fill. */
public class TroughBlockEntity extends BaseContainerBlockEntity {
    private static final int SLOTS = 9;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public TroughBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TROUGH_ENTITY.get(), pos, state);
    }

    /** Whether any dinosaur eats it. */
    public static boolean edible(ItemStack stack) {
        return !stack.isEmpty() && Species.ALL.stream().anyMatch(species -> stack.is(Bond.food(species)));
    }

    /** Puts in as much as fits. Returns whether anything did. */
    public boolean add(ItemStack stack, boolean keep) {
        ItemStack rest = stack.copy();
        for (int pass = 0; pass < 2; pass++) {       // fills up started stacks first
            for (int i = 0; i < SLOTS && !rest.isEmpty(); i++) {
                ItemStack there = items.get(i);
                if (pass == 0 ? !there.isEmpty() && ItemStack.isSameItemSameComponents(there, rest) : there.isEmpty()) {
                    int moved = Math.min(rest.getCount(), rest.getMaxStackSize() - there.getCount());
                    if (moved > 0) {
                        items.set(i, rest.copyWithCount(there.getCount() + moved));
                        rest.shrink(moved);
                    }
                }
            }
        }
        if (rest.getCount() == stack.getCount()) {
            return false;
        }
        if (!keep) {
            stack.setCount(rest.getCount());
        }
        setChanged();
        return true;
    }

    public boolean feeds(Bond bond) {
        return items.stream().anyMatch(stack -> !stack.isEmpty() && bond.likes(stack));
    }

    /** Takes out one mouthful this animal likes, or nothing. */
    public ItemStack mouthful(Bond bond) {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.get(i).isEmpty() && bond.likes(items.get(i))) {
                return removeItem(i, 1);
            }
        }
        return ItemStack.EMPTY;
    }

    /** What lies in it shows from outside. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level == null || level.isClientSide() || isRemoved() || !level.getBlockState(worldPosition).is(ModBlocks.TROUGH.get())) {
            return;
        }
        float full = 0;
        float meat = 0;
        for (ItemStack stack : items) {
            if (edible(stack)) {
                float part = (float) stack.getCount() / stack.getMaxStackSize();
                full += part;
                meat += stack.is(Bond.food(Species.PTERANODON)) ? part : 0;
            }
        }
        BlockState before = level.getBlockState(worldPosition);
        BlockState after = before.setValue(TroughBlock.FILL, full <= 0 ? 0 : Mth.clamp(Mth.ceil(full * 1.5F), 1, 3)).setValue(TroughBlock.MEAT, meat > full / 2);
        if (before != after) {
            level.setBlock(worldPosition, after, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return edible(stack);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.dinosaurs.trough");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }
}
