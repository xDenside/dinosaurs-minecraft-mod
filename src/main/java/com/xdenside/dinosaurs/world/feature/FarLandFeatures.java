package com.xdenside.dinosaurs.world.feature;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

/** The {@link WildernessFeature} kinds of the far lands and the sea caves. Each stays within the chunks next to its own. */
final class FarLandFeatures {
    static final ResourceKey<LootTable> SEA_CAVE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, DinosaursMod.id("chests/sea_cave"));
    /** The rock bands of the canyon walls from the top down: thickness and block. The same list as CANYON_BANDS in tools/gen_delta_data.py. */
    private static final Object[][] BANDS = {{4, Blocks.TERRACOTTA}, {2, Blocks.DYED_TERRACOTTA.orange()}, {5, Blocks.TERRACOTTA}, {1, Blocks.DYED_TERRACOTTA.yellow()},
            {3, Blocks.DYED_TERRACOTTA.red()}, {6, Blocks.TERRACOTTA}, {2, Blocks.DYED_TERRACOTTA.white()}, {4, Blocks.DYED_TERRACOTTA.orange()}, {1, Blocks.DYED_TERRACOTTA.brown()},
            {5, Blocks.TERRACOTTA}, {3, Blocks.DYED_TERRACOTTA.lightGray()}, {2, Blocks.DYED_TERRACOTTA.red()}, {7, Blocks.DYED_TERRACOTTA.orange()}, {1, Blocks.DYED_TERRACOTTA.white()},
            {4, Blocks.TERRACOTTA}, {2, Blocks.DYED_TERRACOTTA.brown()}};
    static final int BANDS_TOP = 150;

    private FarLandFeatures() {}

    /** The canyon rock at this height. */
    static Block band(int y) {
        int depth = BANDS_TOP - y;
        if (depth < 0) {
            return Blocks.TERRACOTTA;
        }
        int total = 0;
        for (Object[] b : BANDS) {
            total += (int) b[0];
        }
        depth %= total;
        for (Object[] b : BANDS) {
            depth -= (int) b[0];
            if (depth < 0) {
                return (Block) b[1];
            }
        }
        return Blocks.TERRACOTTA;
    }

    private static int ground(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
    }

    private static boolean open(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    private static boolean hot(WorldGenLevel level, BlockPos centre, int reach) {
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -2, -reach), centre.offset(reach, 2, reach))) {
            if (level.getFluidState(pos).is(FluidTags.LAVA) || level.getFluidState(pos).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    // ---- the badlands ----------------------------------------------------------------------------------------------

    /** A low cone of dark rock with a glowing crack at the top that smokes; now and then a second crack beside it. */
    static boolean vent(WorldGenLevel level, RandomSource random, BlockPos o) {
        int y0 = ground(level, o.getX(), o.getZ());
        BlockPos top = new BlockPos(o.getX(), y0, o.getZ());
        if (y0 < 64 || hot(level, top, 3)) {
            return false;
        }
        double radius = 2.6 + random.nextDouble() * 1.2;
        int rise = 1 + random.nextInt(2);
        int b = Mth.ceil(radius);
        int peak = y0;
        for (int x = -b; x <= b; x++) {
            for (int z = -b; z <= b; z++) {
                double d = Math.hypot(x, z) + random.nextDouble() * 0.5;
                if (d > radius) {
                    continue;
                }
                int h = ground(level, o.getX() + x, o.getZ() + z);
                int surface = Math.max(h - 1, y0 - 1 + (int) Math.round(rise * (1 - d / radius) + 0.2));
                for (int y = h - 2; y <= surface; y++) {
                    BlockPos pos = new BlockPos(o.getX() + x, y, o.getZ() + z);
                    if (y >= h && !open(level, pos)) {
                        continue;
                    }
                    BlockState rock = (d < 1.6 && y == surface ? (random.nextBoolean() ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE)
                            : d > radius - 1 ? (random.nextInt(3) == 0 ? Blocks.TUFF : Blocks.BLACKSTONE) : Blocks.BASALT).defaultBlockState();
                    level.setBlock(pos, rock, 2);
                }
                if (x == 0 && z == 0) {
                    peak = surface;
                }
            }
        }
        level.setBlock(o.atY(peak), ModBlocks.VENT.get().defaultBlockState(), 2);
        if (random.nextInt(3) == 0) {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos second = o.relative(side, 2);
            for (int y = peak; y > peak - 4; y--) {
                if (level.getBlockState(second.atY(y)).isSolid() && level.getBlockState(second.atY(y + 1)).isAir()) {
                    level.setBlock(second.atY(y), ModBlocks.VENT.get().defaultBlockState(), 2);
                    break;
                }
            }
        }
        return true;
    }

    /** An old dig: a shallow oval hollow in pale layered rock, with the bones of something big lying in the floor. */
    static boolean fossilBed(WorldGenLevel level, RandomSource random, BlockPos o) {
        int y0 = ground(level, o.getX(), o.getZ());
        if (y0 < 64 || hot(level, o.atY(y0), 9)) {
            return false;
        }
        for (int i = 0; i < 8; i++) {
            int h = ground(level, o.getX() + (int) Math.round(Math.cos(i * Math.PI / 4) * 8), o.getZ() + (int) Math.round(Math.sin(i * Math.PI / 4) * 8));
            if (Math.abs(h - y0) > 2) {
                return false;
            }
        }
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = way.getClockWise();
        double long_ = 7 + random.nextDouble() * 2;
        double wide = 4.5 + random.nextDouble() * 1.5;
        int deep = 2 + random.nextInt(2);
        int floor = y0 - deep;
        BlockState[] layers = {Blocks.TUFF.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.TUFF.defaultBlockState()};
        int reach = Mth.ceil(long_) + 2;
        for (int d = -reach; d <= reach; d++) {
            for (int s = -reach; s <= reach; s++) {
                BlockPos column = o.relative(way, d).relative(side, s);
                double e = Math.pow(d / long_, 2) + Math.pow(s / wide, 2) + random.nextDouble() * 0.08;
                if (e > 1.6) {
                    continue;
                }
                int h = ground(level, column.getX(), column.getZ());
                // the walls step down in pale bands; outside the hollow they show at the rim
                int bottom = e < 1 ? floor : e < 1.25 ? floor + 1 : h - 1;
                for (int y = floor - 2; y <= Math.max(h, y0) + 1; y++) {
                    BlockPos pos = column.atY(y);
                    if (y > bottom) {
                        if (!level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    } else if (y == bottom && e < 1) {
                        level.setBlock(pos, Blocks.TUFF.defaultBlockState(), 2);     // a plain floor, so the bones in it show
                    } else if (y > bottom - 3) {
                        level.setBlock(pos, layers[Math.floorMod(y, layers.length)], 2);
                    }
                }
            }
        }
        // spine along the hollow, ribs off it, a skull at one end; more bone a layer down
        BlockState bone = ModBlocks.FOSSIL_TUFF.get().defaultBlockState();
        int length = (int) long_ - 2;
        for (int d = -length; d <= length; d++) {
            if (random.nextInt(5) > 0) {
                level.setBlock(o.relative(way, d).atY(floor), bone, 2);
            }
            if (random.nextInt(3) == 0) {
                level.setBlock(o.relative(way, d).atY(floor - 1), bone, 2);
            }
            if (Math.floorMod(d, 2) == 0 && Math.abs(d) < length - 1) {
                for (int s = 1; s <= 2; s++) {
                    if (random.nextInt(4) > 0) {
                        level.setBlock(o.relative(way, d).relative(side, s).atY(floor), bone, 2);
                    }
                    if (random.nextInt(4) > 0) {
                        level.setBlock(o.relative(way, d).relative(side, -s).atY(floor), bone, 2);
                    }
                }
            }
        }
        BlockPos skull = o.relative(way, length + 1);
        for (int s = -1; s <= 1; s++) {
            level.setBlock(skull.relative(side, s).atY(floor), bone, 2);
            level.setBlock(skull.relative(way, 1).relative(side, s).atY(floor), bone, 2);
        }
        // a few more half buried in the wall
        for (int i = 0; i < 3; i++) {
            int d = random.nextInt(length * 2 + 1) - length;
            int s = (int) Math.round(wide * 0.95) * (random.nextBoolean() ? 1 : -1);
            BlockPos at = o.relative(way, d).relative(side, s + Integer.signum(s)).atY(floor + 1);
            if (!level.getBlockState(at).isAir()) {
                level.setBlock(at, bone, 2);
            }
        }
        return true;
    }

    // ---- the canyons -----------------------------------------------------------------------------------------------

    /** Finds the foot of a wall near by and sets a small cluster of bone into its face. */
    static boolean canyonFossils(WorldGenLevel level, RandomSource random, BlockPos o) {
        for (Direction way : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            int before = ground(level, o.getX(), o.getZ());
            for (int d = 1; d <= 12; d++) {
                BlockPos column = o.relative(way, d);
                int h = ground(level, column.getX(), column.getZ());
                if (h - before >= 5) {
                    int count = 3 + random.nextInt(4);
                    for (int i = 0; i < count; i++) {
                        BlockPos at = column.relative(way.getClockWise(), random.nextInt(3) - 1).atY(before + 1 + random.nextInt(4));
                        if (level.getBlockState(at).is(BlockTags.TERRACOTTA)) {
                            level.setBlock(at, ModBlocks.FOSSIL_TERRACOTTA.get().defaultBlockState(), 2);
                        }
                    }
                    return true;
                }
                before = h;
            }
        }
        return false;
    }

    /** Half an oval of banded rock, thick at the feet, with the sky through it. */
    static boolean arch(WorldGenLevel level, RandomSource random, BlockPos o) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = way.getClockWise();
        int half = 6 + random.nextInt(5);
        int y0 = ground(level, o.getX(), o.getZ());
        int a = ground(level, o.relative(way, -half).getX(), o.relative(way, -half).getZ());
        int c = ground(level, o.relative(way, half).getX(), o.relative(way, half).getZ());
        if (y0 < 64 || Math.abs(a - y0) > 3 || Math.abs(c - y0) > 3) {
            return false;
        }
        double tall = half * (0.8 + random.nextDouble() * 0.4) + 3;
        double thick = 2.4 + random.nextDouble() * 0.8;
        double across = 1.6 + random.nextDouble() * 0.9;
        double lean = (random.nextDouble() - 0.5) * 0.25;
        for (int d = -half - 2; d <= half + 2; d++) {
            for (int y = -3; y <= tall + 1; y++) {
                double outer = Math.pow(d / (double) half, 2) + Math.pow(Math.max(0, y) / tall, 2);
                double inner = Math.pow(d / (half - thick), 2) + Math.pow(Math.max(0, y) / (tall - thick * 0.8), 2);
                if (outer > 1.05 || inner < 1 && y >= 0) {
                    continue;
                }
                double width = across * (1 + 0.6 * Math.max(0, 1 - y / tall * 2.2)) + 0.3 * Math.sin(d * 0.9 + y);
                for (int s = -3; s <= 3; s++) {
                    if (Math.abs(s - lean * y) > width) {
                        continue;
                    }
                    BlockPos pos = o.relative(way, d).relative(side, s).atY(y0 + y);
                    if (y < 0 && !open(level, pos)) {
                        continue;
                    }
                    level.setBlock(pos, band(pos.getY()).defaultBlockState(), 2);
                }
            }
        }
        return true;
    }

    // ---- the sea ---------------------------------------------------------------------------------------------------

    /**
     * Finds rock rising out of the water near by and hollows a cave into its foot, opening to the sea; out on the deep flat
     * floor now and then a sunken hollow instead, a hole in the floor with a chamber under it.
     */
    static boolean seaCave(WorldGenLevel level, RandomSource random, BlockPos o) {
        int floor = ground(level, o.getX(), o.getZ());
        if (!level.getFluidState(o.atY(floor)).is(FluidTags.WATER) || floor > 61 || floor < 24) {
            return false;
        }
        for (Direction way : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            for (int d = 2; d <= 12; d++) {
                BlockPos column = o.relative(way, d);
                if (!within(o, column.relative(way, 3), 9)) {
                    break;
                }
                if (ground(level, column.getX(), column.getZ()) - floor >= 5) {
                    hollow(level, random, o.atY(floor + 1), column.relative(way, 3).atY(floor + 2), way);
                    return true;
                }
            }
        }
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (floor < 50 && random.nextInt(4) == 0 && within(o, o.relative(way, 5), 9)) {
            hollow(level, random, o.atY(floor + 1), o.relative(way, 5).atY(floor - 6), way);
            return true;
        }
        return false;
    }

    /** Whether a block and everything up to this far round it lies in the chunks a feature started at that place may touch. */
    private static boolean within(BlockPos origin, BlockPos pos, int margin) {
        int cx = origin.getX() >> 4;
        int cz = origin.getZ() >> 4;
        return pos.getX() - margin >= (cx - 1) << 4 && pos.getX() + margin < (cx + 2) << 4 && pos.getZ() - margin >= (cz - 1) << 4 && pos.getZ() + margin < (cz + 2) << 4;
    }

    private static void hollow(WorldGenLevel level, RandomSource random, BlockPos mouth, BlockPos middle, Direction way) {
        Direction side = way.getClockWise();
        double rx = 5 + random.nextDouble() * 2;
        double ry = 3 + random.nextDouble();
        double rz = 4 + random.nextDouble() * 2;
        java.util.Set<BlockPos> carved = new java.util.HashSet<>();
        // the chamber, and the passage from the open water to it
        for (int d = -7; d <= 7; d++) {
            for (int s = -6; s <= 6; s++) {
                for (int y = -4; y <= 5; y++) {
                    double e = Math.pow(d / rx, 2) + Math.pow(s / rz, 2) + Math.pow(y / ry, 2) + random.nextDouble() * 0.12;
                    BlockPos pos = middle.relative(way, d).relative(side, s).above(y);
                    if (e < 1) {
                        carved.add(pos);
                    }
                }
            }
        }
        int run = (int) Math.ceil(Math.sqrt(mouth.distSqr(middle)));
        for (int i = 0; i <= run; i++) {
            double t = i / (double) Math.max(1, run);
            BlockPos at = BlockPos.containing(mouth.getX() + (middle.getX() - mouth.getX()) * t, mouth.getY() + (middle.getY() - mouth.getY()) * t,
                    mouth.getZ() + (middle.getZ() - mouth.getZ()) * t);
            for (int s = -2; s <= 2; s++) {
                for (int y = -1; y <= 2; y++) {
                    for (int f = -1; f <= 1; f++) {
                        if (Math.abs(s) + Math.abs(f) + Math.max(0, y - 1) <= 2) {
                            carved.add(at.relative(side, s).relative(way, f).above(y));
                        }
                    }
                }
            }
        }
        // keep a roof two blocks thick under the land above
        carved.removeIf(pos -> !within(mouth, pos, 1) || pos.getY() > ground(level, pos.getX(), pos.getZ()) - 3 && pos.getY() > 62 || level.getBlockState(pos).is(Blocks.BEDROCK));
        BlockState water = Blocks.WATER.defaultBlockState();
        for (BlockPos pos : carved) {
            level.setBlock(pos, pos.getY() <= 62 ? water : Blocks.AIR.defaultBlockState(), 2);
        }
        // chalk and grey stone walls, a floor of sand and gravel
        BlockState chalk = ModBlocks.DELTA_LIMESTONE.get().defaultBlockState();
        for (BlockPos pos : carved) {
            for (Direction to : Direction.values()) {
                BlockPos wall = pos.relative(to);
                if (carved.contains(wall) || !level.getFluidState(wall).isEmpty() || level.getBlockState(wall).isAir()) {
                    continue;
                }
                BlockState rock = to == Direction.DOWN ? (random.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState()
                        : random.nextInt(5) == 0 ? Blocks.CALCITE.defaultBlockState() : random.nextInt(4) == 0 ? Blocks.STONE.defaultBlockState() : chalk;
                if (to != Direction.DOWN && random.nextInt(40) == 0) {
                    rock = ModBlocks.FOSSIL_STONE.get().defaultBlockState();
                }
                level.setBlock(wall, rock, 2);
            }
        }
        // kelp from the floor, glow lichen on the roof and walls
        for (BlockPos pos : carved) {
            boolean wet = pos.getY() <= 62;
            if (carved.contains(pos.below()) || level.getBlockState(pos.below()).isAir()) {
                if (!carved.contains(pos.above()) && random.nextInt(4) == 0) {
                    level.setBlock(pos, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.UP), true)
                            .setValue(BlockStateProperties.WATERLOGGED, wet), 2);
                }
                continue;
            }
            if (wet && random.nextInt(5) == 0) {
                int tall = 1 + random.nextInt(4);
                for (int y = 0; y < tall; y++) {
                    BlockPos at = pos.above(y);
                    if (!carved.contains(at.above()) || at.above().getY() > 62) {
                        break;
                    }
                    level.setBlock(at, y == tall - 1 ? Blocks.KELP.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, 20 + random.nextInt(4)) : Blocks.KELP_PLANT.defaultBlockState(), 2);
                }
            } else if (wet && random.nextInt(4) == 0) {
                level.setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), 2);
            }
        }
        for (BlockPos pos : carved) {
            if (random.nextInt(14) == 0) {
                for (Direction to : Direction.Plane.HORIZONTAL) {
                    if (!carved.contains(pos.relative(to)) && level.getBlockState(pos).is(pos.getY() <= 62 ? Blocks.WATER : Blocks.AIR)
                            && level.getBlockState(pos.relative(to)).isSolid()) {
                        level.setBlock(pos, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(to), true)
                                .setValue(BlockStateProperties.WATERLOGGED, pos.getY() <= 62), 2);
                        break;
                    }
                }
            }
        }
        // the chest stands at the back, on the floor
        BlockPos chest = middle.relative(way, (int) rx - 2);
        while (carved.contains(chest.below()) && chest.getY() > middle.getY() - 5) {
            chest = chest.below();
        }
        if (carved.contains(chest)) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, way.getOpposite()).setValue(ChestBlock.WATERLOGGED, chest.getY() <= 62), 2);
            RandomizableContainer.setBlockEntityLootTable(level, random, chest, SEA_CAVE_LOOT);
        }
    }
}
