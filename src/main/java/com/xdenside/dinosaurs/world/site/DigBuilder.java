package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * An abandoned dig in the warm lands: a trench roped off with chain, a skeleton half out of its floor, a striped sun
 * canopy over it, and beside it the sieve, the spoil heap and the work table with the chest. In the swamp it stands on
 * boards and the trench is walled with planks.
 */
final class DigBuilder extends SiteBuilder {
    private static final BlockState POST = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState PALE_POST = Blocks.BIRCH_FENCE.defaultBlockState();
    private static final BlockState BONE = ModBlocks.ANCIENT_BONE.get().defaultBlockState();
    private static final BlockState CHAIN = Blocks.IRON_CHAIN.defaultBlockState();

    private final Direction ahead;
    private final Direction right;
    private final boolean wet;
    /** The layers the trench cuts through, top down. */
    private final BlockState[] strata;
    private final BlockState fossil;

    DigBuilder(ServerLevel level, BlockPos at) {
        super(level, at);
        ahead = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        right = ahead.getClockWise();
        DeltaTerrain.Zone zone = DeltaWorld.isPrehistoric(level) ? DeltaWorld.terrain(level).sample(at.getX(), at.getZ()).zone() : DeltaTerrain.Zone.BADLANDS;
        wet = zone == DeltaTerrain.Zone.SWAMP;
        if (zone == DeltaTerrain.Zone.CANYON) {
            strata = new BlockState[] {Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState(), Blocks.TERRACOTTA.defaultBlockState(),
                    Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE).defaultBlockState(), Blocks.DYED_TERRACOTTA.pick(DyeColor.RED).defaultBlockState()};
            fossil = ModBlocks.FOSSIL_TERRACOTTA.get().defaultBlockState();
        } else if (wet) {
            strata = new BlockState[] {Blocks.MUD.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(), Blocks.MUD.defaultBlockState(), Blocks.CLAY.defaultBlockState()};
            fossil = ModBlocks.FOSSIL_TUFF.get().defaultBlockState();
        } else {
            strata = new BlockState[] {Blocks.TUFF.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.TUFF.defaultBlockState()};
            fossil = ModBlocks.FOSSIL_TUFF.get().defaultBlockState();
        }
    }

    /** y = 1 stands on the ground; x across the trench, z along it. */
    BlockPos at(int x, int y, int z) {
        return centre.relative(right, x).relative(ahead, z).above(y);
    }

    private void put(int x, int y, int z, BlockState state) {
        set(at(x, y, z), state);
    }

    private BlockState layer(int y) {
        return strata[Math.floorMod(-y, strata.length)];
    }

    @Override
    void build() {
        flatten(11, 14);
        if (wet) {
            deck();
        }
        trench();
        skeleton();
        rope();
        canopy();
        workTable();
        sieve();
        spoil();
        flag();
        if (!wet) {
            boards();
        }
    }

    /** Planks laid on the ground for the barrows: from the gap in the rope to the spoil heap one way, the sieve the other. */
    private void boards() {
        BlockState board = Blocks.SPRUCE_SLAB.defaultBlockState();
        for (int x = -6; x <= 7; x++) {
            lay(x, -9, board);
        }
        lay(2, -8, board);
        lay(-7, -8, board);
        lay(-7, -7, board);
        lay(7, -8, board);
        lay(7, -7, board);
    }

    /** A board on the ground, if nothing stands there already. */
    private void lay(int x, int z, BlockState board) {
        if (level.getBlockState(at(x, 1, z)).isAir() && level.getBlockState(at(x, 0, z)).isSolid()) {
            put(x, 1, z, board);
        }
    }

    /** Boards over the wet ground, a little uneven, on posts at the corners. */
    private void deck() {
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        for (int x = -10; x <= 10; x++) {
            for (int z = -9; z <= 9; z++) {
                boolean rim = Math.abs(x) == 10 || Math.abs(z) == 9;
                if (rim && random.nextInt(5) == 0) {
                    continue;       // a board gone at the edge
                }
                put(x, -1, z, Blocks.MUD.defaultBlockState());
                put(x, 0, z, random.nextInt(9) == 0 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, right.getAxis()) : plank);
                for (int y = 1; y <= 2; y++) {
                    if (!level.getBlockState(at(x, y, z)).isAir()) {
                        put(x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        for (int x = -10; x <= 10; x += 20) {
            for (int z = -9; z <= 9; z += 18) {
                for (int y = -2; y <= 1; y++) {
                    put(x, y, z, Blocks.SPRUCE_LOG.defaultBlockState());
                }
            }
        }
    }

    /** Seven wide and eleven long, three deep, with a bench along one side and a ladder at the near end. */
    private void trench() {
        BlockState wall = Blocks.SPRUCE_PLANKS.defaultBlockState();
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= 6; z++) {
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 6;
                for (int y = -6; y <= 3; y++) {
                    if (edge) {
                        if (y < 0 && y > -5) {
                            put(x, y, z, wet ? wall : layer(y));
                        }
                    } else {
                        int bottom = x == 3 ? -2 : -3;      // the bench
                        if (y > bottom) {
                            put(x, y, z, Blocks.AIR.defaultBlockState());
                        } else if (y == bottom) {
                            put(x, y, z, wet ? Blocks.MUD.defaultBlockState() : strata[0]);
                        } else if (y > -6) {
                            put(x, y, z, layer(y));
                        }
                    }
                }
            }
        }
        // a few bones show in the walls, waiting for a brush
        for (int i = 0; i < 4; i++) {
            int z = random.nextInt(9) - 4;
            int side = random.nextBoolean() ? 4 : -4;
            put(side, -1 - random.nextInt(2), z, fossil);
        }
        for (int y = -2; y <= 0; y++) {
            put(2, y, -5, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ahead));
        }
        // the grid strings over the trench
        for (int z = -2; z <= 2; z += 4) {
            for (int x = -3; x <= 3; x++) {
                put(x, 0, z, CHAIN.setValue(RotatedPillarBlock.AXIS, right.getAxis()));
            }
        }
        put(-2, -2, -4, Blocks.LANTERN.defaultBlockState());
        put(3, -1, 4, Blocks.DECORATED_POT.defaultBlockState());
        put(3, -1, -3, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState());
        bury(at(3, -1, -3));
    }

    /** Something big lying on its side, head towards the far end: the back and ribs stand out of the floor, the rest is still in it. */
    private void skeleton() {
        Direction.Axis along = ahead.getAxis();
        Direction.Axis across = right.getAxis();
        int[][] spine = {{-1, -3, -5}, {-1, -3, -4}, {0, -3, -3}, {0, -2, -2}, {0, -2, -1}, {0, -2, 0}, {0, -2, 1}, {0, -3, 2}, {0, -3, 3}};
        for (int[] at : spine) {
            put(at[0], at[1], at[2], BONE.setValue(RotatedPillarBlock.AXIS, along));
        }
        put(-2, -3, -5, BONE.setValue(RotatedPillarBlock.AXIS, along));     // the end of the tail
        for (int z = -2; z <= 1; z++) {     // ribs over the floor; on the side it lies on they go down into it
            if (z == -2 && random.nextBoolean()) {
                continue;
            }
            put(-1, -2, z, BONE.setValue(RotatedPillarBlock.AXIS, across));
            put(-2, -3, z, BONE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
            if (z % 2 != 0) {
                put(1, -2, z, BONE.setValue(RotatedPillarBlock.AXIS, across));
                put(2, -3, z, BONE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
            }
        }
        // a hind leg out to the side, a front leg folded under
        put(1, -3, -3, BONE.setValue(RotatedPillarBlock.AXIS, across));
        put(2, -3, -4, BONE.setValue(RotatedPillarBlock.AXIS, along));
        put(-1, -3, 3, BONE.setValue(RotatedPillarBlock.AXIS, across));
        // the head is still in the rock
        for (int x = -1; x <= 0; x++) {
            for (int z = 4; z <= 5; z++) {
                put(x, -3, z, fossil);
            }
        }
        put(0, -2, 4, fossil);
        put(1, -3, 5, BONE.setValue(RotatedPillarBlock.AXIS, along));
        put(1, -3, 1, fossil);
        put(-2, -3, 2, fossil);
    }

    /** Short posts round the trench with chain between them, open at the ladder. */
    private void rope() {
        for (int x = -5; x <= 5; x++) {
            for (int z = -7; z <= 7; z++) {
                boolean ring = Math.abs(x) == 5 || Math.abs(z) == 7;
                if (!ring || z == -7 && x >= 1 && x <= 3) {
                    continue;
                }
                boolean post = (Math.abs(x) == 5 ? z + 7 : x + 5) % 3 == 0 || Math.abs(x) == 5 && Math.abs(z) == 7 || z == -7 && (x == 0 || x == 4);
                if (post) {
                    put(x, 1, z, POST);
                } else if (random.nextInt(11) > 0) {        // here and there it has come down
                    put(x, 1, z, CHAIN.setValue(RotatedPillarBlock.AXIS, Math.abs(x) == 5 ? ahead.getAxis() : right.getAxis()));
                }
            }
        }
    }

    /** Striped cloth on four pale poles over the head end, where the work is slow, hanging down a little at both ends. */
    private void canopy() {
        for (int x = -4; x <= 4; x += 8) {
            for (int z = 0; z <= 5; z += 5) {
                for (int y = 1; y <= 3; y++) {
                    put(x, y, z, PALE_POST);
                }
            }
        }
        for (int x = -5; x <= 5; x++) {
            BlockState cloth = Blocks.WOOL_SLAB.pick(Math.floorMod(x, 3) == 0 ? DyeColor.YELLOW : DyeColor.WHITE).defaultBlockState();
            for (int z = -1; z <= 6; z++) {
                boolean corner = (x == -4 || x == 4) && (z == 0 || z == 5);
                if (!corner && random.nextInt(14) == 0) {
                    continue;       // worn through
                }
                put(x, 4, z, cloth.setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                if ((z == -1 || z == 6) && random.nextInt(5) > 0) {
                    put(x, 3, z, cloth.setValue(SlabBlock.TYPE, SlabType.TOP));
                }
            }
        }
        put(0, 3, 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Boards on posts, a lantern, a page, and the chest. */
    private void workTable() {
        int x0 = -8;
        BlockState board = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int z = -1; z <= 1; z++) {
            put(x0, 1, z, board);
        }
        put(x0, 2, 1, Blocks.LANTERN.defaultBlockState());
        page(at(x0, 2, -1));
        put(x0, 2, 0, BONE.setValue(RotatedPillarBlock.AXIS, ahead.getAxis()));
        put(x0 + 1, 1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, right.getOpposite()));
        BlockPos chest = at(x0, 1, 3);
        set(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, right));
        RandomizableContainer.setBlockEntityLootTable(level, random, chest, Sites.DIG_LOOT);
        barrel(at(x0 - 1, 1, 3), Direction.UP);
        put(x0 - 1, 1, 2, Blocks.COMPOSTER.defaultBlockState());        // crates
        put(x0 - 1, 2, 2, Blocks.COMPOSTER.defaultBlockState());
        barrel(at(x0 - 1, 1, -2), ahead);
    }

    /** A screen on two posts over a heap of what came out of the trench, and a cauldron to wash the finds. */
    private void sieve() {
        int x0 = -8;
        int z0 = -5;
        put(x0 - 1, 1, z0, POST);
        put(x0 + 1, 1, z0, POST);
        put(x0, 1, z0, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.OPEN, false));
        put(x0, 0, z0, Blocks.GRAVEL.defaultBlockState());
        put(x0, 0, z0 - 1, Blocks.GRAVEL.defaultBlockState());
        put(x0 + 2, 1, z0 - 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
    }

    /** The earth from the trench, heaped up outside the rope; some of it still to be brushed through. */
    private void spoil() {
        int buried = 0;
        BlockState spoil = wet ? Blocks.MUD.defaultBlockState() : strata[0].is(Blocks.TUFF) ? Blocks.TUFF.defaultBlockState() : Blocks.RED_SAND.defaultBlockState();
        for (int x = 6; x <= 10; x++) {
            for (int z = -6; z <= 2; z++) {
                double e = Math.pow((x - 8) / 2.4, 2) + Math.pow((z + 2) / 4.4, 2);
                if (e > 1) {
                    continue;
                }
                int high = e < 0.35 ? 2 : 1;
                for (int y = 1; y <= high; y++) {
                    boolean top = y == high;
                    if (top && buried < 3 && random.nextInt(4) == 0) {
                        put(x, y, z, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState());
                        bury(at(x, y, z));
                        buried++;
                    } else {
                        put(x, y, z, random.nextInt(3) == 0 ? Blocks.GRAVEL.defaultBlockState() : spoil);
                    }
                }
            }
        }
    }

    private void bury(BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity gravel) {
            gravel.setLootTable(TAR_LOOT, random.nextLong());
        }
    }

    /** A red flag on a tall pole at one corner of the rope, to be seen from a distance. */
    private void flag() {
        for (int y = 1; y <= 5; y++) {
            put(5, y, 7, POST);
        }
        put(5, 6, 7, Blocks.WOOL.pick(DyeColor.RED).defaultBlockState());
        put(6, 5, 7, Blocks.WOOL.pick(DyeColor.RED).defaultBlockState());
        put(6, 6, 7, Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState());
    }
}
