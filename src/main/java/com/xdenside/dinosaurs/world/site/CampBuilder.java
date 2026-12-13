package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** What the last expedition left behind: two tents, a lookout, a work table, and a fence that did not hold. */
final class CampBuilder extends SiteBuilder {
    private static final BlockState POST = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState LOG = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
    private static final BlockState CLOTH = Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState();
    private static final BlockState STRIPE = Blocks.WOOL.pick(DyeColor.ORANGE).defaultBlockState();

    private final Direction ahead;
    private final Direction right;

    CampBuilder(ServerLevel level, BlockPos at) {
        super(level, at);
        ahead = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        right = ahead.getClockWise();
    }

    /** y = 1 stands on the ground. */
    private BlockPos at(int x, int y, int z) {
        return centre.relative(right, x).relative(ahead, z).above(y);
    }

    /** Placed with its neighbours looking at it, so that fences join up. */
    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(at(x, y, z), Block.updateFromNeighbourShapes(state, level, at(x, y, z)), Block.UPDATE_ALL);
    }

    @Override
    void build() {
        flatten(12, 15);
        for (int x = -12; x <= 12; x++) {       // trodden ground
            for (int z = -12; z <= 12; z++) {
                double far = Math.hypot(x, z);
                if (far < 4 + random.nextInt(6)) {
                    int pick = random.nextInt(6);
                    set(at(x, 0, z), (pick < 3 ? Blocks.COARSE_DIRT : pick < 5 ? ModBlocks.FOREST_FLOOR.get() : Blocks.DIRT_PATH).defaultBlockState());
                } else if (far < 12 && random.nextInt(4) == 0) {
                    set(at(x, 1, z), (random.nextInt(3) > 0 ? Blocks.SHORT_GRASS : Blocks.FERN).defaultBlockState());
                }
            }
        }
        fence();
        fire();
        tent(-7, -3, false);
        tent(6, 2, true);
        lookout(3, -8);
        workTable(-6, 6);
        mast(8, -5);
        for (int i = 0; i < 3; i++) {
            footprint(1 + (i % 2) * 3, 12 - i * 4);
        }
    }

    private void fire() {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(at(x, 1, z), Blocks.AIR.defaultBlockState());
                set(at(x, 0, z), (x == 0 || z == 0 ? Blocks.COBBLESTONE : Blocks.GRAVEL).defaultBlockState());
            }
        }
        set(at(0, 1, 0), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        for (int i = -1; i <= 1; i++) {
            set(at(-3, 1, i), LOG.setValue(RotatedPillarBlock.AXIS, ahead.getAxis()));
            if (i < 1) {
                set(at(i, 1, 3), LOG.setValue(RotatedPillarBlock.AXIS, right.getAxis()));
            }
        }
    }

    /** A ridge tent along the z axis, seven blocks long; the torn one has lost its far half. */
    private void tent(int x0, int z0, boolean torn) {
        for (int z = 0; z < 7; z++) {
            boolean gone = torn && z > 3;
            for (int x = -2; x <= 2; x++) {
                int y = 3 - Math.abs(x);
                for (int clear = 1; clear < 4; clear++) {
                    set(at(x0 + x, clear, z0 + z), Blocks.AIR.defaultBlockState());
                }
                BlockState cloth = x == 0 ? STRIPE : CLOTH;
                if (gone) {     // the cloth lies where it fell
                    if (random.nextInt(3) > 0) {
                        set(at(x0 + x, 1, z0 + z), Blocks.CARPET.pick(x == 0 ? DyeColor.ORANGE : DyeColor.WHITE).defaultBlockState());
                    }
                } else if (random.nextInt(torn ? 5 : 11) > 0 || x == 0) {
                    set(at(x0 + x, y, z0 + z), cloth);
                }
            }
            if (z == 0 || z == 6 && !torn || z == 3 && torn) {
                put(x0, 1, z0 + z, POST);
                put(x0, 2, z0 + z, POST);
            }
        }
        for (int z = 1; z < (torn ? 3 : 6); z++) {
            set(at(x0, 1, z0 + z), Blocks.CARPET.pick(DyeColor.BROWN).defaultBlockState());
        }
        if (torn) {
            barrel(at(x0 - 1, 1, z0 + 2), Direction.UP);
            set(at(x0 + 1, 1, z0 + 3), Blocks.COBWEB.defaultBlockState());
        } else {
            barrel(at(x0 + 1, 1, z0 + 5), Direction.UP);
            page(at(x0 - 1, 1, z0 + 3));
        }
    }

    private void lookout(int x0, int z0) {
        int top = 9;
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                for (int y = 1; y <= top + 3; y++) {
                    if (y <= top) {
                        set(at(x0 + x, y, z0 + z), LOG);
                    } else {
                        put(x0 + x, y, z0 + z, POST);
                    }
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                set(at(x0 + x, top, z0 + z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                if ((Math.abs(x) == 2) != (Math.abs(z) == 2) && random.nextInt(7) > 0) {
                    put(x0 + x, top + 1, z0 + z, POST);
                }
                if (random.nextInt(8) > 0 || Math.abs(x) == 2 && Math.abs(z) == 2) {
                    set(at(x0 + x, top + 4, z0 + z), x == 0 || z == 0 ? STRIPE : CLOTH);
                }
            }
        }
        // the way up, against a pole in the middle of the back
        for (int y = 1; y <= top; y++) {
            set(at(x0, y, z0 - 1), LOG);
            set(at(x0, y, z0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ahead));
        }
        barrel(at(x0 + 1, top + 1, z0 - 1), Direction.UP);
        page(at(x0 - 1, top + 1, z0 - 1));
        set(at(x0 + 1, top + 3, z0 + 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void workTable(int x0, int z0) {
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -1; z <= 1; z += 2) {
                for (int y = 1; y <= 3; y++) {
                    put(x0 + x, y, z0 + z, POST);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                if (random.nextInt(6) > 0) {
                    set(at(x0 + x, 4, z0 + z), x % 2 == 0 ? STRIPE : CLOTH);
                }
            }
        }
        BlockState board = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = -1; x <= 1; x++) {
            set(at(x0 + x, 1, z0), x == 1 ? Blocks.CARTOGRAPHY_TABLE.defaultBlockState() : board);
        }
        page(at(x0, 2, z0));
        barrel(at(x0 - 1, 2, z0), ahead);
        barrel(at(x0 + 2, 1, z0), right);
        set(at(x0 - 1, 1, z0 - 1), ModBlocks.ANCIENT_BONE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, right.getAxis()));
    }

    /** The radio mast: snapped in the middle. */
    private void mast(int x0, int z0) {
        for (int y = 1; y <= 7; y++) {
            put(x0, y, z0, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int i = 1; i <= 4; i++) {
            put(x0 - 1 - i, 1, z0 + 1, Blocks.IRON_BARS.defaultBlockState());
        }
        put(x0 + 1, 1, z0, Blocks.REDSTONE_LAMP.defaultBlockState());
    }

    private void fence() {
        for (int i = 0; i < 88; i++) {
            double angle = i / 88.0 * Math.PI * 2;
            int x = (int) Math.round(Math.sin(angle) * 12.4);
            int z = (int) Math.round(Math.cos(angle) * 12.4);
            if (z > 9) {
                continue;       // here something came through
            }
            int y = ground(at(x, 0, z).getX(), at(x, 0, z).getZ(), floor) - floor + 1;
            if (i % 11 > 1 && level.getBlockState(at(x, y, z)).canBeReplaced()) {
                put(x, y, z, POST);
                if (i % 4 == 0) {
                    put(x, y + 1, z, POST);
                }
            }
        }
        for (int i = 0; i < 5; i++) {       // splinters
            set(at(random.nextInt(9) - 4, 1, 9 + random.nextInt(3)), LOG.setValue(RotatedPillarBlock.AXIS, random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z));
        }
    }

    /** Three toes, pressed into the ground, coming in through the gap. */
    private void footprint(int x0, int z0) {
        int[][] shape = {{0, 0}, {0, 1}, {-1, 1}, {1, 1}, {0, -1}, {-2, 0}, {2, 0}, {0, -2}, {-2, -1}, {2, -1}};
        for (int[] part : shape) {
            BlockPos top = at(x0 + part[0], 0, z0 + part[1]);
            int y = ground(top.getX(), top.getZ(), floor);
            set(top.atY(y + 1), Blocks.AIR.defaultBlockState());
            set(top.atY(y), Blocks.AIR.defaultBlockState());
            set(top.atY(y - 1), Blocks.PACKED_MUD.defaultBlockState());
        }
    }
}
