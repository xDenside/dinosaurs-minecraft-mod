package com.xdenside.dinosaurs.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import com.xdenside.dinosaurs.world.site.Sites;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * {@code dinosaurs:prehistoric_tree}: trees built from a silhouette instead of vanilla's blob on a stick.
 * Every shape varies in height, lean and branching; blocks come from the JSON feature file.
 */
public record PrehistoricTreeFeature(Shape shape, int minHeight, int maxHeight, BlockState log, BlockState wood,
                                     Holder<BlockStateProvider> leaves) implements Feature {
    public static final MapCodec<PrehistoricTreeFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Shape.CODEC.fieldOf("shape").forGetter(PrehistoricTreeFeature::shape),
            Codec.intRange(2, 70).fieldOf("min_height").forGetter(PrehistoricTreeFeature::minHeight),
            Codec.intRange(2, 70).fieldOf("max_height").forGetter(PrehistoricTreeFeature::maxHeight),
            BlockState.CODEC.fieldOf("log").forGetter(PrehistoricTreeFeature::log),
            BlockState.CODEC.fieldOf("wood").forGetter(PrehistoricTreeFeature::wood),
            BlockStateProvider.CODEC.fieldOf("leaves").forGetter(PrehistoricTreeFeature::leaves)
    ).apply(i, PrehistoricTreeFeature::new));

    public enum Shape implements StringRepresentable {
        /** Redwood: a fluted trunk up to 8 wide, bare for the first third, then shelves of foliage to a ragged top. */
        REDWOOD,
        /** Monkey puzzle: a bare pole with an umbrella of upswept arms. */
        ARAUCARIA,
        /** A dead trunk with a few broken arms. */
        SNAG,
        /** Buttressed giant with flat layered crowns. */
        GIANT,
        /** Single trunk, two or three flat crowns. */
        CANOPY,
        /** Low, wide and rounded, many limbs from near the ground. */
        SPREADING,
        /** Thin leaning trunk with a ring of drooping fronds. */
        TREE_FERN,
        /** A narrow spire in tight drooping tiers, green to the ground. */
        FIR,
        /** Ginkgo: a straight trunk with limbs that reach up steeply, small clouds of leaves along them. */
        GINKGO;

        static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    @Override
    public MapCodec<PrehistoricTreeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!level.getBlockState(origin.below()).is(BlockTags.SUPPORTS_VEGETATION) && !level.getBlockState(origin.below()).is(BlockTags.SAND)
                && !(shape == Shape.SNAG && level.getBlockState(origin.below()).is(com.xdenside.dinosaurs.registry.ModBlocks.BLACK_SAND.get()))) {
            return false;
        }
        int height = Mth.nextInt(random, minHeight, maxHeight);
        // Keep the first view of the valley open: nothing tall on the bluff or in front of it.
        if (height > 5 && DeltaWorld.terrain(level.getLevel()).sample(origin.getX(), origin.getZ()).view() > 0.35) {
            return false;
        }
        if (Sites.isClearing(DeltaWorld.terrain(level.getLevel()), origin.getX(), origin.getZ())) {
            return false;
        }
        if (shape == Shape.REDWOOD && !hasRoom(level, origin, 4)) {
            return false;
        }
        for (int y = 1; y < Math.min(height, 12); y++) {
            BlockState state = level.getBlockState(origin.above(y));
            if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LEAVES)) {
                return false;
            }
        }
        Builder tree = new Builder(level, random);
        switch (shape) {
            case REDWOOD -> redwood(tree, origin, height);
            case ARAUCARIA -> araucaria(tree, origin, height);
            case SNAG -> snag(tree, origin, height);
            case GIANT -> giant(tree, origin, height);
            case CANOPY -> canopy(tree, origin, height);
            case SPREADING -> spreading(tree, origin, height);
            case TREE_FERN -> treeFern(tree, origin, height);
            case FIR -> fir(tree, origin, height);
            case GINKGO -> ginkgo(tree, origin, height);
        }
        tree.finish();
        return true;
    }

    /** A trunk this wide needs ground under all of it and no other giant beside it. */
    private boolean hasRoom(WorldGenLevel level, BlockPos o, int reach) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * reach);
            int z = (int) Math.round(Math.sin(a) * reach);
            BlockState low = level.getBlockState(o.offset(x, -4, z));
            BlockState high = level.getBlockState(o.offset(x, 4, z));
            if (low.isAir() || !low.getFluidState().isEmpty() || !high.isAir() && !high.canBeReplaced() && !high.is(BlockTags.LEAVES)) {
                return false;
            }
        }
        return true;
    }

    private void redwood(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        double base = 1.5 + height / 34.0;
        double phase = r.nextDouble() * Math.PI * 2;
        int flutes = 5 + r.nextInt(3);
        for (int y = -5; y < height - 3; y++) {
            double f = Math.max(0, y / (double) height);
            double radius = base * (1 - 0.8 * f) + 2.1 * Math.exp(-Math.max(0, y) / 2.6);
            double flute = 0.55 * Math.exp(-Math.max(0, y) / 7.0) + 0.12;
            int b = Mth.ceil(radius + 1.2);
            for (int x = -b; x <= b; x++) {
                for (int z = -b; z <= b; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    double edge = radius * (1 + flute * 0.5 * Math.sin(Math.atan2(z, x) * flutes + phase + y * 0.03));
                    // Only the shell is bark; the core would never be seen but keeps the trunk solid to cut.
                    if (d <= Math.max(0.5, edge)) {
                        t.log(o.offset(x, y, z), Direction.Axis.Y);
                    }
                }
            }
        }
        for (int y = height - 3; y < height; y++) {
            t.log(o.above(y), Direction.Axis.Y);
        }
        double a = r.nextDouble() * Math.PI * 2;
        double from = height * (0.30 + r.nextDouble() * 0.12);
        for (double y = from; y < height - 2; y += 1.25 + r.nextDouble() * 1.1) {
            double f = (y - from) / (height - from);
            a += 2.2 + r.nextDouble() * 0.7;
            // widest just above the lowest limbs, thin at the top, with gaps so the trunk shows through
            double reach = (f < 0.15 ? 5.5 + f * 22 : 8.8 * (1 - f) + 1.6) * (0.72 + r.nextDouble() * 0.45);
            BlockPos start = o.above((int) y);
            BlockPos end = start.offset((int) Math.round(Math.cos(a) * reach), f > 0.7 ? 1 : -1 - r.nextInt(2), (int) Math.round(Math.sin(a) * reach));
            t.limb(start, end);
            double pad = Mth.clamp(reach * 0.40, 1.5, 3.4);
            t.shelf(end, pad, r.nextInt(3) == 0);
            if (reach > 5) {
                BlockPos mid = start.offset((int) Math.round(Math.cos(a + 0.2) * reach * 0.58), 0, (int) Math.round(Math.sin(a + 0.2) * reach * 0.58));
                t.shelf(mid, pad * 0.75, false);
            }
        }
        t.blob(o.above(height - 2), 2.1);
        t.leaf(o.above(height));
        t.leaf(o.above(height + 1));
        if (r.nextInt(3) > 0) {
            t.creepers(0.05F, 5, 14);
        }
    }

    private void araucaria(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        double lean = r.nextDouble() * 1.8;
        double la = r.nextDouble() * Math.PI * 2;
        boolean thick = height > 23;
        for (int y = -2; y < height; y++) {
            double f = Math.max(0, y / (double) height);
            BlockPos at = o.offset((int) Math.round(Math.cos(la) * lean * f * f), y, (int) Math.round(Math.sin(la) * lean * f * f));
            t.log(at, Direction.Axis.Y);
            if (thick && f < 0.75) {
                t.log(at.east(), Direction.Axis.Y);
                t.log(at.south(), Direction.Axis.Y);
                t.log(at.east().south(), Direction.Axis.Y);
            } else if (y < 2) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    t.wood(at.relative(d));
                }
            }
        }
        int tiers = 4 + r.nextInt(2);
        double spin = r.nextDouble() * Math.PI;
        for (int tier = 0; tier < tiers; tier++) {
            double f = tier / (double) (tiers - 1);
            BlockPos hub = o.offset((int) Math.round(Math.cos(la) * lean * 0.8), height - 1 - (int) Math.round((1 - f) * height * 0.27), (int) Math.round(Math.sin(la) * lean * 0.8));
            double reach = Mth.lerp(f, height * 0.17 + 3.2, 2.2);
            int arms = tier == tiers - 1 ? 4 : 6;
            spin += 0.5;
            for (int i = 0; i < arms; i++) {
                double a = spin + i * Math.PI * 2 / arms + (r.nextDouble() - 0.5) * 0.3;
                double long1 = reach * (0.85 + r.nextDouble() * 0.3);
                // out flat, then the tip sweeps up
                BlockPos elbow = hub.offset((int) Math.round(Math.cos(a) * long1 * 0.65), 0, (int) Math.round(Math.sin(a) * long1 * 0.65));
                BlockPos tip = hub.offset((int) Math.round(Math.cos(a) * long1), 2, (int) Math.round(Math.sin(a) * long1));
                t.limb(hub, elbow);
                t.limb(elbow, tip);
                t.blob(tip.above(), 1.75);
                t.leaf(elbow.above());
            }
        }
        t.blob(o.offset((int) Math.round(Math.cos(la) * lean), height, (int) Math.round(Math.sin(la) * lean)), 2);
    }

    private void snag(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        double a = r.nextDouble() * Math.PI * 2;
        for (int y = -2; y < height; y++) {
            int shift = (int) Math.round(Math.max(0, y) * 0.12);
            t.log(o.offset((int) Math.round(Math.cos(a) * shift), y, (int) Math.round(Math.sin(a) * shift)), Direction.Axis.Y);
        }
        for (int i = 0; i < 3; i++) {
            double b = a + 2 + i * 2.1;
            BlockPos start = o.offset((int) Math.round(Math.cos(a) * height * 0.06), height * (i + 2) / 5, (int) Math.round(Math.sin(a) * height * 0.06));
            t.limb(start, start.offset((int) Math.round(Math.cos(b) * 3), 2, (int) Math.round(Math.sin(b) * 3)));
        }
    }

    private void giant(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        // Buttress roots: fins that flare out at the base and reach into uneven ground.
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + r.nextDouble() * 0.5;
            int reach = 2 + r.nextInt(3);
            for (int d = 1; d <= reach; d++) {
                int x = (int) Math.round(0.5 + Math.cos(a) * (d + 0.6));
                int z = (int) Math.round(0.5 + Math.sin(a) * (d + 0.6));
                int top = Math.max(1, (int) ((reach - d + 1) * 1.9) + r.nextInt(2));
                for (int y = top; y >= -4; y--) {
                    if (!t.wood(o.offset(x, y, z)) && y < 0) {
                        break;
                    }
                }
            }
        }
        double leanX = (r.nextDouble() - 0.5) * 3;
        double leanZ = (r.nextDouble() - 0.5) * 3;
        for (int y = -3; y < height; y++) {
            double f = Math.max(0, y / (double) height);
            int x = (int) Math.round(leanX * f * f);
            int z = (int) Math.round(leanZ * f * f);
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 2; j++) {
                    t.log(o.offset(x + i, y, z + j), Direction.Axis.Y);
                }
            }
        }
        BlockPos top = o.offset((int) Math.round(leanX), height, (int) Math.round(leanZ));
        int limbs = 5 + r.nextInt(3);
        double spin = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < limbs; i++) {
            double a = spin + i * Math.PI * 2 / limbs + (r.nextDouble() - 0.5) * 0.5;
            double reach = 5 + r.nextDouble() * 3.5;
            int from = -3 - r.nextInt(Math.max(1, height / 5));
            BlockPos start = top.offset(0, from, 0);
            BlockPos end = start.offset((int) Math.round(Math.cos(a) * reach), 3 + r.nextInt(3), (int) Math.round(Math.sin(a) * reach));
            t.limb(start, end);
            t.crown(end.above(), 3.6 + r.nextDouble() * 1.4, 2);
        }
        t.crown(top.above(1), 5.2, 3);
        if (height > 22) {
            for (int i = 0; i < 3; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                int y = height / 2 + r.nextInt(height / 5);
                BlockPos start = o.offset((int) Math.round(leanX * 0.3), y, (int) Math.round(leanZ * 0.3));
                BlockPos end = start.offset((int) Math.round(Math.cos(a) * 5), 2, (int) Math.round(Math.sin(a) * 5));
                t.limb(start, end);
                t.crown(end.above(), 2.6, 1);
            }
        }
    }

    private void canopy(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        double a = r.nextDouble() * Math.PI * 2;
        double lean = r.nextDouble() * 2.5;
        BlockPos top = o;
        for (int y = -1; y < height; y++) {
            double f = Math.max(0, y / (double) height);
            top = o.offset((int) Math.round(Math.cos(a) * lean * f * f), y, (int) Math.round(Math.sin(a) * lean * f * f));
            t.log(top, Direction.Axis.Y);
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (r.nextInt(3) > 0) {
                t.wood(o.relative(d));
                t.wood(o.relative(d).below());
            }
        }
        if (height > 15) {      // a tall one is twice as thick
            for (int y = -1; y < height * 2 / 3; y++) {
                double f = Math.max(0, y / (double) height);
                BlockPos at = o.offset((int) Math.round(Math.cos(a) * lean * f * f), y, (int) Math.round(Math.sin(a) * lean * f * f));
                t.log(at.east(), Direction.Axis.Y);
                t.log(at.south(), Direction.Axis.Y);
                t.log(at.east().south(), Direction.Axis.Y);
            }
            t.creepers(0.03F, 4, 9);
        }
        t.crown(top.above(), 3.2 + height / 9.0 + r.nextDouble(), height > 15 ? 3 : 2);
        int limbs = 2 + r.nextInt(2) + height / 9;
        for (int i = 0; i < limbs; i++) {
            double b = a + Math.PI + (i - 0.5) * 1.7 + r.nextDouble() * 0.5;
            BlockPos start = top.below(3 + r.nextInt(3) + i);
            double out = 3 + height / 7.0;
            BlockPos end = start.offset((int) Math.round(Math.cos(b) * out), 2, (int) Math.round(Math.sin(b) * out));
            t.limb(start, end);
            t.crown(end.above(), 2.2 + height / 14.0 + r.nextDouble() * 0.8, height > 15 ? 2 : 1);
        }
    }

    private void spreading(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        int fork = Math.max(2, height / 3);
        for (int y = -1; y <= fork; y++) {
            t.log(o.above(y), Direction.Axis.Y);
        }
        int limbs = 4 + r.nextInt(2);
        double spin = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < limbs; i++) {
            double a = spin + i * Math.PI * 2 / limbs + (r.nextDouble() - 0.5) * 0.6;
            double reach = 2.2 + r.nextDouble() * 2.2;
            BlockPos end = o.offset((int) Math.round(Math.cos(a) * reach), height - 2 - r.nextInt(2), (int) Math.round(Math.sin(a) * reach));
            t.limb(o.above(fork), end);
            t.blob(end.above(), 2.3 + r.nextDouble() * 0.7);
        }
        t.limb(o.above(fork), o.above(height - 1));
        t.blob(o.above(height), 2.9);
    }

    private void fir(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        boolean thick = height > 25;
        for (int y = -3; y < height; y++) {
            t.log(o.above(y), Direction.Axis.Y);
            if (thick && y < height * 0.62) {
                t.log(o.offset(1, y, 0), Direction.Axis.Y);
                t.log(o.offset(0, y, 1), Direction.Axis.Y);
                t.log(o.offset(1, y, 1), Direction.Axis.Y);
            }
        }
        double widest = 2.1 + height * 0.105 + r.nextDouble() * 0.8;
        int low = 2 + r.nextInt(2) + height / 9;
        double y = height - 1;
        double tier = 0;
        while (y > low) {
            double f = 1 - (y - low) / (height - low);      // 0 at the top
            double radius = Math.min(widest, 1.1 + widest * 1.12 * f) * (0.86 + r.nextDouble() * 0.24);
            double cx = thick && f > 0.4 ? 0.5 : 0;
            int b = Mth.ceil(radius) + 1;
            for (int x = -b; x <= b; x++) {
                for (int z = -b; z <= b; z++) {
                    double d = Math.hypot(x - cx, z - cx) + r.nextDouble() * 0.75 - 0.2;
                    if (d > radius) {
                        continue;
                    }
                    // every tier hangs: the further out, the lower
                    int drop = (int) Math.round(d * 0.42);
                    BlockPos at = o.offset(x, (int) y - drop, z);
                    t.leaf(at);
                    if (d < radius * 0.62) {
                        t.leaf(at.above());
                    }
                }
            }
            if (radius > 3.2) {      // wood under the needles, so that they live
                for (int i = 0; i < 4; i++) {
                    double a = tier + i * Math.PI / 2;
                    t.limb(o.above((int) y - 1), o.offset((int) Math.round(Math.cos(a) * radius * 0.5), (int) y - 1, (int) Math.round(Math.sin(a) * radius * 0.5)));
                }
            }
            tier += 0.8;
            y -= f < 0.25 ? 2 : 2.6 + r.nextDouble() * 0.8;
        }
        t.leaf(o.above(height));
        t.leaf(o.above(height + 1));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            t.leaf(o.above(height - 1).relative(d));
        }
    }

    private void ginkgo(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        for (int y = -2; y < height - 1; y++) {
            t.log(o.above(y), Direction.Axis.Y);
            if (height > 15 && y < height / 2) {
                t.log(o.offset(1, y, 0), Direction.Axis.Y);
            }
        }
        double a = r.nextDouble() * Math.PI * 2;
        int low = height / 4 + 1;
        for (double y = low; y < height - 3; y += 1.15 + r.nextDouble() * 0.7) {
            a += 2.4;
            double f = (y - low) / (height - low);
            double reach = (1.2 + height * 0.24 * Math.sin(Math.min(1, f + 0.38) * Math.PI * 0.94)) * (0.8 + r.nextDouble() * 0.35);
            BlockPos start = o.above((int) y);
            BlockPos end = start.offset((int) Math.round(Math.cos(a) * reach), (int) Math.round(reach * 0.75), (int) Math.round(Math.sin(a) * reach));
            t.limb(start, end);
            t.blob(end, 1.7 + r.nextDouble() * 0.7);
            if (reach > 3.5) {
                t.blob(start.offset((int) Math.round(Math.cos(a) * reach * 0.6), (int) Math.round(reach * 0.5), (int) Math.round(Math.sin(a) * reach * 0.6)), 1.5);
            }
        }
        t.blob(o.above(height - 1), 2.2);
    }

    private void treeFern(Builder t, BlockPos o, int height) {
        RandomSource r = t.random;
        double a = r.nextDouble() * Math.PI * 2;
        double lean = height > 4 ? 0.6 + r.nextDouble() * 1.8 : 0;
        BlockPos top = o;
        for (int y = -1; y < height; y++) {
            double f = Math.max(0, y / (double) height);
            top = o.offset((int) Math.round(Math.cos(a) * lean * f * f), y, (int) Math.round(Math.sin(a) * lean * f * f));
            t.log(top, Direction.Axis.Y);
        }
        t.leaf(top.above());
        int fronds = 8;
        double spin = r.nextDouble();
        for (int i = 0; i < fronds; i++) {
            double b = spin + i * Math.PI * 2 / fronds;
            int length = (height > 4 ? 4 : 3) + r.nextInt(2);
            for (int d = 1; d <= length; d++) {
                double f = d / (double) length;
                int rise = (int) Math.round(Math.sin(Math.min(1, f * 1.15) * Math.PI) * 1.2 - f * f * 1.9) + 1;
                t.leaf(top.offset((int) Math.round(Math.cos(b) * d), rise, (int) Math.round(Math.sin(b) * d)));
            }
        }
    }

    /** Places blocks, then gives every leaf its real distance to wood so crowns decay when the tree is cut. */
    private final class Builder {
        private final WorldGenLevel level;
        private final RandomSource random;
        private final LongOpenHashSet logs = new LongOpenHashSet();
        private final LongOpenHashSet leafSet = new LongOpenHashSet();

        Builder(WorldGenLevel level, RandomSource random) {
            this.level = level;
            this.random = random;
        }

        private boolean free(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES);
        }

        boolean log(BlockPos pos, Direction.Axis axis) {
            return put(pos, log.hasProperty(RotatedPillarBlock.AXIS) ? log.setValue(RotatedPillarBlock.AXIS, axis) : log);
        }

        boolean wood(BlockPos pos) {
            return put(pos, wood);
        }

        private boolean put(BlockPos pos, BlockState state) {
            if (logs.contains(pos.asLong())) {
                return true;
            }
            if (!free(pos)) {
                return false;
            }
            level.setBlock(pos, state, 2);
            logs.add(pos.asLong());
            leafSet.remove(pos.asLong());
            return true;
        }

        void limb(BlockPos from, BlockPos to) {
            int steps = Math.max(Math.abs(to.getX() - from.getX()), Math.max(Math.abs(to.getY() - from.getY()), Math.abs(to.getZ() - from.getZ())));
            for (int i = 0; i <= steps; i++) {
                double f = steps == 0 ? 0 : i / (double) steps;
                wood(BlockPos.containing(Mth.lerp(f, from.getX(), to.getX()) + 0.5, Mth.lerp(f, from.getY(), to.getY()) + 0.5,
                        Mth.lerp(f, from.getZ(), to.getZ()) + 0.5));
            }
        }

        /** A flat-bottomed dome with a ragged rim. */
        void crown(BlockPos centre, double radius, int layers) {
            for (int y = 0; y < layers; y++) {
                double rr = radius * Math.sqrt(1 - Mth.square(y / (layers + 0.6)));
                int b = Mth.ceil(rr);
                for (int x = -b; x <= b; x++) {
                    for (int z = -b; z <= b; z++) {
                        double d = Math.sqrt(x * x + z * z);
                        if (d <= rr - 0.7 || d <= rr + 0.2 && random.nextInt(3) > 0) {
                            leaf(centre.offset(x, y, z));
                            if (y == 0 && d > rr - 1.6 && random.nextInt(5) == 0) {
                                leaf(centre.offset(x, -1, z));
                            }
                        }
                    }
                }
            }
        }

        /** One flat layer of foliage whose rim droops. */
        void shelf(BlockPos centre, double radius, boolean thick) {
            int b = Mth.ceil(radius);
            for (int x = -b; x <= b; x++) {
                for (int z = -b; z <= b; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d <= radius - 0.6 || d <= radius + 0.3 && random.nextInt(3) > 0) {
                        leaf(centre.offset(x, 0, z));
                        if (d < radius * 0.55 || thick && d < radius * 0.8) {
                            leaf(centre.offset(x, 1, z));
                        }
                        if (d > radius - 1.2 && random.nextInt(3) == 0) {
                            leaf(centre.offset(x, -1, z));
                        }
                    }
                }
            }
        }

        private float creeperChance;
        private int creeperMin;
        private int creeperMax;

        /** Ropes of creeper hanging from the rim of the crown. */
        void creepers(float chance, int min, int max) {
            creeperChance = chance;
            creeperMin = min;
            creeperMax = max;
        }

        private void hang(BlockPos leaf) {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side.getOpposite()), true);
            int length = Mth.nextInt(random, creeperMin, creeperMax);
            for (int i = 0; i < length; i++) {
                BlockPos at = leaf.relative(side).below(i);
                if (!level.getBlockState(at).isAir()) {
                    break;
                }
                level.setBlock(at, vine, 2);
            }
        }

        void blob(BlockPos centre, double radius) {
            int b = Mth.ceil(radius);
            for (int x = -b; x <= b; x++) {
                for (int y = -b; y <= b; y++) {
                    for (int z = -b; z <= b; z++) {
                        double d = Math.sqrt(x * x + y * y * 1.7 + z * z);
                        if (d <= radius - 0.5 || d <= radius && random.nextBoolean()) {
                            leaf(centre.offset(x, y, z));
                        }
                    }
                }
            }
        }

        void leaf(BlockPos pos) {
            if (!logs.contains(pos.asLong())) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty()) {
                    leafSet.add(pos.asLong());
                }
            }
        }

        void finish() {
            Long2IntOpenHashMap distance = new Long2IntOpenHashMap();
            LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
            logs.forEach(p -> {
                distance.put(p, 0);
                queue.enqueue(p);
            });
            while (!queue.isEmpty()) {
                long p = queue.dequeueLong();
                int next = distance.get(p) + 1;
                for (Direction d : Direction.values()) {
                    long q = BlockPos.offset(p, d);
                    if (leafSet.contains(q) && !distance.containsKey(q)) {
                        distance.put(q, next);
                        queue.enqueue(q);
                    }
                }
            }
            leafSet.forEach(p -> {
                BlockPos pos = BlockPos.of(p);
                BlockState state = leaves.value().getState(level, random, pos);
                if (state.hasProperty(LeavesBlock.DISTANCE)) {
                    int d = distance.getOrDefault(p, 99);
                    state = state.setValue(LeavesBlock.DISTANCE, Math.min(d, 7)).setValue(LeavesBlock.PERSISTENT, d > 6);
                }
                level.setBlock(pos, state, 2);
            });
            if (creeperChance > 0) {
                leafSet.forEach(p -> {
                    if (random.nextFloat() < creeperChance && !leafSet.contains(BlockPos.offset(p, Direction.DOWN))) {
                        hang(BlockPos.of(p));
                    }
                });
            }
        }
    }
}
