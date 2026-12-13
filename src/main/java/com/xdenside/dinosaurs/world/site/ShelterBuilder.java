package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The hut beside the lake where the last one of them stayed. The fire is still burning. */
final class ShelterBuilder extends SiteBuilder {
    private final Direction ahead;
    private final Direction right;

    ShelterBuilder(ServerLevel level, BlockPos at) {
        super(level, at);
        ahead = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        right = ahead.getClockWise();
    }

    private BlockPos at(int x, int y, int z) {
        return centre.relative(right, x).relative(ahead, z).above(y);
    }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(at(x, y, z), Block.updateFromNeighbourShapes(state, level, at(x, y, z)), Block.UPDATE_ALL);
    }

    @Override
    void build() {
        flatten(7, 10);
        BlockState trunk = ModBlocks.REDWOOD_LOG.get().defaultBlockState();
        // The hut: x -3..3, z -5..0, open towards the fire.
        for (int x = -3; x <= 3; x++) {
            for (int z = -5; z <= 0; z++) {
                set(at(x, 0, z), (random.nextInt(4) == 0 ? ModBlocks.MOSSY_LIMESTONE.get() : Blocks.SPRUCE_PLANKS).defaultBlockState());
                boolean wall = Math.abs(x) == 3 || z == -5;
                boolean corner = Math.abs(x) == 3 && (z == -5 || z == 0);
                for (int y = 1; y <= 3; y++) {
                    if (corner) {
                        set(at(x, y, z), trunk);
                    } else if (wall && !(y == 2 && (z == -3 || x == 0))) {
                        set(at(x, y, z), (y == 1 ? ModBlocks.MOSSY_LIMESTONE.get() : Blocks.SPRUCE_PLANKS).defaultBlockState());
                    } else if (wall) {
                        put(x, y, z, Blocks.SPRUCE_FENCE.defaultBlockState());      // a window
                    }
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            set(at(x, 3, 0), trunk.setValue(RotatedPillarBlock.AXIS, right.getAxis()));
        }
        // A steep roof with moss and leaves on it.
        for (int z = -6; z <= 1; z++) {
            for (int step = 0; step <= 4; step++) {
                for (int hand = -1; hand <= 1; hand += 2) {
                    int x = hand * (4 - step);
                    BlockState tile = step == 4 ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                            : Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, hand > 0 ? right.getOpposite() : right);
                    set(at(x, 3 + step, z), tile);
                    if ((z == -5 || z == 0) && step > 0) {      // the gables
                        for (int y = 4; y < 3 + step; y++) {
                            set(at(x, y, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                        }
                    }
                }
            }
            if (random.nextInt(3) > 0) {
                set(at(0, 8, z), Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
        // Inside.
        set(at(-2, 1, -4), Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, ahead.getAxis()));
        set(at(-2, 1, -3), Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, ahead.getAxis()));
        set(at(-2, 2, -4), Blocks.CARPET.pick(DyeColor.WHITE).defaultBlockState());
        set(at(-2, 2, -3), Blocks.CARPET.pick(DyeColor.ORANGE).defaultBlockState());
        set(at(0, 1, -4), Blocks.SPRUCE_PLANKS.defaultBlockState());
        page(at(0, 2, -4));
        set(at(1, 1, -4), Blocks.CRAFTING_TABLE.defaultBlockState());
        barrel(at(2, 1, -4), Direction.UP);
        barrel(at(2, 1, -2), Direction.UP);
        set(at(0, 6, -3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Outside: the fire, a bench, and a garden.
        for (int x = -1; x <= 1; x++) {
            set(at(x, 0, 3), ModBlocks.MOSSY_LIMESTONE.get().defaultBlockState());
            set(at(0, 0, 3 + x), ModBlocks.MOSSY_LIMESTONE.get().defaultBlockState());
            set(at(x, 1, 6), trunk.setValue(RotatedPillarBlock.AXIS, right.getAxis()));
        }
        set(at(0, 1, 3), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        page(at(1, 2, 6));
        for (int x = 5; x <= 8; x++) {
            for (int z = -4; z <= 0; z++) {
                boolean edge = x == 5 || x == 8 || z == -4 || z == 0;
                for (int y = 1; y < 4; y++) {
                    set(at(x, y, z), Blocks.AIR.defaultBlockState());
                }
                if (edge) {
                    set(at(x, 0, z), trunk.setValue(RotatedPillarBlock.AXIS, x == 5 || x == 8 ? ahead.getAxis() : right.getAxis()));
                } else {
                    set(at(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
                    set(at(x, 1, z), (z == -2 ? Blocks.WHEAT : Blocks.CARROTS).defaultBlockState().setValue(CropBlock.AGE, 4 + random.nextInt(4)));
                }
            }
        }
        set(at(5, 0, -2), Blocks.WATER.defaultBlockState());
    }
}
