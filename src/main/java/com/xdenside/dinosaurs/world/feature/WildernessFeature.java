package com.xdenside.dinosaurs.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import com.xdenside.dinosaurs.world.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** {@code dinosaurs:wilderness}: the big things that are not trees. */
public record WildernessFeature(Kind kind) implements Feature {
    public static final MapCodec<WildernessFeature> CODEC =
            Kind.CODEC.fieldOf("kind").xmap(WildernessFeature::new, WildernessFeature::kind);

    public enum Kind implements StringRepresentable {
        /** A stream that leaps off a cliff into its own pool. */
        WATERFALL,
        /** Mossy rocks from chair-sized to house-sized. */
        BOULDERS,
        /** A fallen giant, hollow enough to walk through. */
        FALLEN_GIANT,
        /** Ribs and spine of something very large. */
        BONES,
        /** Terraced pools of warm water, the one friendly spot in the snow. */
        HOT_SPRING,
        /** Slabs of old ice, broken off and stranded. */
        ICE_BLOCKS,
        /** A low mound of dark rock round a crack that smokes. */
        HOT_VENT,
        /** A shallow washed-out hollow in pale rock with a skeleton showing in its floor. */
        FOSSIL_BED,
        /** A few fossils showing in the foot of a canyon wall. */
        CANYON_FOSSILS,
        /** A natural arch of banded rock standing on the canyon floor. */
        STONE_ARCH,
        /** A cave in the rock under the sea, or at the waterline under a headland, with a chest at the back. */
        SEA_CAVE;

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    @Override
    public MapCodec<WildernessFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (kind != Kind.WATERFALL && Sites.isClearing(DeltaWorld.terrain(level.getLevel()), origin.getX(), origin.getZ())) {
            return false;
        }
        return switch (kind) {
            case WATERFALL -> waterfall(level, random, origin);
            case BOULDERS -> boulders(level, random, origin);
            case FALLEN_GIANT -> fallenGiant(level, random, origin);
            case BONES -> bones(level, random, origin);
            case HOT_SPRING -> hotSpring(level, random, origin);
            case ICE_BLOCKS -> iceBlocks(level, random, origin);
            case HOT_VENT -> FarLandFeatures.vent(level, random, origin);
            case FOSSIL_BED -> FarLandFeatures.fossilBed(level, random, origin);
            case CANYON_FOSSILS -> FarLandFeatures.canyonFossils(level, random, origin);
            case STONE_ARCH -> FarLandFeatures.arch(level, random, origin);
            case SEA_CAVE -> FarLandFeatures.seaCave(level, random, origin);
        };
    }

    private static int ground(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
    }

    private static boolean open(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }

    private static boolean waterfall(WorldGenLevel level, RandomSource random, BlockPos o) {
        int top = ground(level, o.getX(), o.getZ());
        if (top < 95) {
            return false;
        }
        // Look for a lip: level ground here, a long drop within a few steps.
        for (Direction way : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            int lip = -1;
            for (int d = 1; d <= 9; d++) {
                int h = ground(level, o.getX() + way.getStepX() * d, o.getZ() + way.getStepZ() * d);
                if (h > top + 2) {
                    break;
                }
                if (h < top - 5) {
                    lip = d;
                    break;
                }
            }
            if (lip < 2) {
                continue;
            }
            // Only the chunks around this one may be touched, so know how far out the water can go.
            int inChunk = way.getAxis() == Direction.Axis.X ? o.getX() & 15 : o.getZ() & 15;
            int reach = (way.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 31 - inChunk : 16 + inChunk) - lip - 12;
            if (reach < 4) {
                continue;
            }
            int beyond = ground(level, o.getX() + way.getStepX() * (lip + 8), o.getZ() + way.getStepZ() * (lip + 8));
            if (beyond > top - 26) {
                continue;
            }
            pour(level, random, o.atY(top - 1), way, lip, reach);
            return true;
        }
        return false;
    }

    private static void pour(WorldGenLevel level, RandomSource random, BlockPos spring, Direction way, int lip, int reach) {
        Direction side = way.getClockWise();
        int half = 1 + random.nextInt(2);
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState falling = water.setValue(LiquidBlock.LEVEL, 8);
        int surface = spring.getY();
        for (int s = -half; s <= half; s++) {
            surface = Math.min(surface, ground(level, spring.relative(way, lip - 1).relative(side, s).getX(), spring.relative(way, lip - 1).relative(side, s).getZ()) - 1);
        }
        surface -= 1;
        // The stream bed: one block deep, sealed underneath and at the sides.
        for (int d = -5; d < lip; d++) {
            int wide = half + (d < -2 ? 1 : 0);
            for (int s = -wide - 1; s <= wide + 1; s++) {
                BlockPos at = spring.relative(way, d).relative(side, s).atY(surface);
                boolean wet = Math.abs(s) <= wide && d > -5;
                level.setBlock(at, wet ? water : ModBlocks.MOSSY_LIMESTONE.get().defaultBlockState(), 2);
                level.setBlock(at.below(), ModBlocks.DELTA_LIMESTONE.get().defaultBlockState(), 2);
                if (wet) {
                    for (int up = 1; up < 5; up++) {
                        level.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        // Each strand falls on its own, stepping out whenever a ledge catches it.
        BlockPos foot = null;
        for (int s = -half; s <= half; s++) {
            BlockPos at = spring.relative(way, lip).relative(side, s).atY(surface);
            int out = 0;
            while (at.getY() > 60 && out < reach) {
                if (!open(level, at) && level.getFluidState(at).isEmpty()) {
                    BlockPos next = at.above().relative(way);
                    out++;
                    if (open(level, next)) {
                        at = next;
                        continue;
                    }
                    // blocked on all levels: this is the foot
                    at = at.above();
                    break;
                }
                if (!level.getFluidState(at).isEmpty() && level.getFluidState(at).isSource()) {
                    break;
                }
                level.setBlock(at, falling, 2);
                at = at.below();
            }
            if (s == 0) {
                foot = at;
            }
        }
        if (foot == null || foot.getY() <= 62) {
            return;
        }
        // The plunge pool.
        BlockPos middle = foot.relative(way, 2);
        int level0 = middle.getY() - 1;
        double radius = 4 + half + random.nextDouble() * 1.5;
        int b = Mth.ceil(radius) + 1;
        for (int x = -b; x <= b; x++) {
            for (int z = -b; z <= b; z++) {
                double d = Math.sqrt(x * x + z * z) + random.nextDouble() * 0.7;
                BlockPos at = middle.offset(x, 0, z).atY(level0);
                if (d > radius + 1 || ground(level, at.getX(), at.getZ()) > level0 + 7) {
                    continue;
                }
                if (d > radius) {       // a rim of stones holds the water in
                    for (int y = 0; y > -5 && (y == 0 || open(level, at.above(y))); y--) {
                        level.setBlock(at.above(y), ModBlocks.MOSSY_LIMESTONE.get().defaultBlockState(), 2);
                    }
                    continue;
                }
                for (int up = 1; up < 8; up++) {
                    if (!level.getBlockState(at.above(up)).isAir() && level.getFluidState(at.above(up)).isEmpty()) {
                        level.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                int deep = d < radius * 0.6 ? 2 : 1;
                for (int y = 0; y < deep; y++) {
                    level.setBlock(at.below(y), water, 2);
                }
                for (int y = deep; y < deep + 3; y++) {
                    level.setBlock(at.below(y), d < 3 && y == deep ? ModBlocks.WET_LIMESTONE.get().defaultBlockState()
                            : ModBlocks.DELTA_LIMESTONE.get().defaultBlockState(), 2);
                }
            }
        }
    }

    private static boolean hotSpring(WorldGenLevel level, RandomSource random, BlockPos o) {
        int y0 = ground(level, o.getX(), o.getZ());
        if (y0 < 64) {
            return false;
        }
        for (int i = 0; i < 8; i++) {
            BlockPos at = o.offset((int) Math.round(Math.cos(i * Math.PI / 4) * 9), 0, (int) Math.round(Math.sin(i * Math.PI / 4) * 9));
            int h = ground(level, at.getX(), at.getZ());
            if (Math.abs(h - y0) > 3 || !level.getFluidState(at.atY(h)).isEmpty()) {
                return false;
            }
        }
        double turn = random.nextDouble() * Math.PI * 2;
        // The highest pool in the middle, two or three lower ones leaning against it.
        int lower = 2 + random.nextInt(2);
        for (int i = lower; i >= 0; i--) {
            double far = i == 0 ? 0 : 5.2;
            double a = turn + i * 1.5;
            pool(level, random, o.offset((int) Math.round(Math.cos(a) * far), 0, (int) Math.round(Math.sin(a) * far)).atY(y0 + (i == 0 ? 1 : 0)), i == 0 ? 3.8 : 2.6 + random.nextDouble() * 0.8);
        }
        return true;
    }

    /** @param at the water's surface is in this layer */
    private static void pool(WorldGenLevel level, RandomSource random, BlockPos at, double radius) {
        BlockState sinter = ModBlocks.SINTER.get().defaultBlockState();
        int b = Mth.ceil(radius) + 2;
        double phase = random.nextDouble() * 6;
        for (int x = -b; x <= b; x++) {
            for (int z = -b; z <= b; z++) {
                double d = Math.hypot(x, z) + 0.45 * Math.sin(Math.atan2(z, x) * 3 + phase);
                BlockPos here = at.offset(x, 0, z);
                if (d > radius + 1.6) {
                    continue;
                }
                boolean rim = d > radius;
                boolean step = d > radius + 0.8;
                for (int up = rim ? 1 : 0; up < 6; up++) {
                    if (!level.getBlockState(here.above(up)).isAir()) {
                        level.setBlock(here.above(up), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                int deep = d < radius * 0.55 ? 2 : 1;
                for (int y = 0; y < 6; y++) {
                    BlockPos low = here.below(y);
                    if (!rim && y < deep) {
                        level.setBlock(low, Blocks.WATER.defaultBlockState(), 2);
                    } else if (step && y == 0) {
                        if (level.getBlockState(low).is(Blocks.SNOW)) {
                            level.setBlock(low, Blocks.AIR.defaultBlockState(), 2);
                        }
                    } else if (y < deep + 2 || open(level, low)) {
                        level.setBlock(low, sinter, 2);
                    }
                }
            }
        }
    }

    private static boolean iceBlocks(WorldGenLevel level, RandomSource random, BlockPos o) {
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            int x = o.getX() + random.nextInt(15) - 7;
            int z = o.getZ() + random.nextInt(15) - 7;
            BlockPos at = new BlockPos(x, ground(level, x, z), z);
            double wide = 0.9 + random.nextDouble() * 1.7;
            double tall = wide * (1.3 + random.nextDouble() * 1.6);
            double tiltX = (random.nextDouble() - 0.5) * 1.1;
            double tiltZ = (random.nextDouble() - 0.5) * 1.1;
            double turn = random.nextDouble() * Math.PI;
            int b = Mth.ceil(wide + tall);
            for (int dy = -2; dy <= tall; dy++) {
                for (int dx = -b; dx <= b; dx++) {
                    for (int dz = -b; dz <= b; dz++) {
                        double px = dx - dy * tiltX;
                        double pz = dz - dy * tiltZ;
                        double u = Math.abs(px * Math.cos(turn) + pz * Math.sin(turn)) / wide;
                        double v = Math.abs(pz * Math.cos(turn) - px * Math.sin(turn)) / (wide * 0.7);
                        double thin = 1 - 0.45 * Math.max(0, dy) / tall;
                        BlockPos pos = at.offset(dx, dy, dz);
                        if (Math.max(u, v) <= thin && open(level, pos)) {
                            level.setBlock(pos, (random.nextInt(5) == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        return true;
    }

    private static boolean boulders(WorldGenLevel level, RandomSource random, BlockPos o) {
        int count = 1 + random.nextInt(4);
        double size = 1.2 + random.nextDouble() * random.nextDouble() * 4.2;
        if (DeltaWorld.terrain(level.getLevel()).sample(o.getX(), o.getZ()).view() > 0.35) {
            size = Math.min(size, 1.6);
        }
        boolean cold = DeltaWorld.terrain(level.getLevel()).sample(o.getX(), o.getZ()).zone().cold();
        for (int i = 0; i < count; i++) {
            int x = o.getX() + (i == 0 ? 0 : random.nextInt(13) - 6);
            int z = o.getZ() + (i == 0 ? 0 : random.nextInt(13) - 6);
            rock(level, random, new BlockPos(x, ground(level, x, z), z), i == 0 ? size : size * (0.3 + random.nextDouble() * 0.4), cold);
        }
        return true;
    }

    private static void rock(WorldGenLevel level, RandomSource random, BlockPos at, double size, boolean cold) {
        double rx = size * (0.8 + random.nextDouble() * 0.5);
        double ry = size * (0.65 + random.nextDouble() * 0.4);
        double rz = size * (0.8 + random.nextDouble() * 0.5);
        double tilt = (random.nextDouble() - 0.5) * 0.9;
        int b = Mth.ceil(size * 1.5);
        for (int x = -b; x <= b; x++) {
            for (int y = -b; y <= b; y++) {
                for (int z = -b; z <= b; z++) {
                    double yy = y + x * tilt;
                    // between a ball and a box, so it has faces and corners
                    double d = Math.pow(Math.abs(x / rx), 3) + Math.pow(Math.abs(yy / ry), 3) + Math.pow(Math.abs(z / rz), 3);
                    if (d < 1 - random.nextDouble() * 0.16) {
                        BlockPos pos = at.offset(x, y, z);
                        if (open(level, pos) || !level.getFluidState(pos).isEmpty()) {
                            boolean moss = yy > ry * 0.35 - 0.6 && random.nextInt(6) > 0 || random.nextInt(5) == 0;
                            level.setBlock(pos, (cold ? moss && random.nextInt(3) > 0 ? Blocks.MOSSY_COBBLESTONE : random.nextInt(3) == 0 ? Blocks.STONE : Blocks.ANDESITE
                                    : moss ? ModBlocks.MOSSY_LIMESTONE.get() : ModBlocks.DELTA_LIMESTONE.get()).defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
    }

    private static boolean fallenGiant(WorldGenLevel level, RandomSource random, BlockPos o) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = way.getClockWise();
        int length = 11 + random.nextInt(9);
        int from = -length / 2;
        int y0 = ground(level, o.getX(), o.getZ());
        for (int d = from; d <= from + length; d += 3) {
            BlockPos at = o.relative(way, d);
            if (Math.abs(ground(level, at.getX(), at.getZ()) - y0) > 2) {
                return false;
            }
        }
        BlockState log = ModBlocks.REDWOOD_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis());
        double radius = 2.3 + random.nextDouble() * 0.5;
        for (int d = from; d <= from + length; d++) {
            double r = radius - 0.04 * (d - from);
            boolean ragged = d < from + 2 || d > from + length - 2;
            for (int s = -3; s <= 3; s++) {
                for (int y = -1; y <= 5; y++) {
                    double q = Math.hypot(s, y - 1.6);
                    BlockPos at = o.relative(way, d).relative(side, s).atY(y0 + y);
                    if (q > r + 0.35) {
                        continue;
                    }
                    if (q > r - 1.05) {
                        if (ragged && random.nextInt(3) == 0 || random.nextInt(26) == 0) {
                            continue;
                        }
                        level.setBlock(at, log, 2);
                        if (y > 2 && random.nextInt(3) > 0 && level.getBlockState(at.above()).isAir() && Math.hypot(s, y + 1 - 1.6) > r + 0.35) {
                            level.setBlock(at.above(), Blocks.MOSS_CARPET.defaultBlockState(), 2);
                        }
                    } else if (y > 0 || open(level, at)) {
                        level.setBlock(at, y <= 0 ? ModBlocks.FOREST_FLOOR.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        return true;
    }

    private static boolean bones(WorldGenLevel level, RandomSource random, BlockPos o) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = way.getClockWise();
        int y0 = ground(level, o.getX(), o.getZ());
        for (int d = -12; d <= 12; d += 4) {
            BlockPos at = o.relative(way, d);
            if (Math.abs(ground(level, at.getX(), at.getZ()) - y0) > 1) {
                return false;
            }
        }
        BlockState along = ModBlocks.ANCIENT_BONE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis());
        BlockState up = ModBlocks.ANCIENT_BONE.get().defaultBlockState();
        BlockState across = up.setValue(RotatedPillarBlock.AXIS, side.getAxis());
        for (int d = -12; d <= 13; d++) {
            // the spine arches over the ribs and sinks into the ground at both ends
            double f = d / 12.5;
            int high = (int) Math.round(4.2 * (1 - f * f) - 0.4);
            if (random.nextInt(9) > 0) {
                level.setBlock(o.relative(way, d).atY(y0 + high), along, 2);
            }
            if (Math.abs(d) <= 6 && d % 2 == 0) {
                for (int s = -1; s <= 1; s += 2) {
                    int broken = random.nextInt(4) == 0 ? 2 + random.nextInt(2) : 0;
                    level.setBlock(o.relative(way, d).relative(side, s).atY(y0 + high), across, 2);
                    level.setBlock(o.relative(way, d).relative(side, s * 2).atY(y0 + high), across, 2);
                    for (int y = high - 1; y >= broken - 1; y--) {
                        int out = y < 1 ? 2 : 3;
                        level.setBlock(o.relative(way, d).relative(side, s * out).atY(y0 + y), up, 2);
                    }
                }
            }
        }
        BlockPos skull = o.relative(way, 14).atY(y0);      // a small head on a long neck
        for (int d = 0; d < 3; d++) {
            for (int s = -1; s <= 1; s++) {
                level.setBlock(skull.relative(way, d).relative(side, s), along, 2);
                if (d < 2 && s != 0 || d == 0) {
                    level.setBlock(skull.relative(way, d).relative(side, s).above(), along, 2);
                }
            }
        }
        return true;
    }
}
