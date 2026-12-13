package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Black pools that have been swallowing animals for a very long time. The mud around them is full of bones. */
final class TarPitBuilder extends SiteBuilder {
    private final double[][] pools = new double[4][];

    TarPitBuilder(ServerLevel level, BlockPos at) {
        super(level, at);
        pools[0] = new double[] {0, 0, 6.2};
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 1; i < pools.length; i++) {
            double angle = turn + i * 2.1;
            double far = i == 3 ? 10 : 6.5;
            pools[i] = new double[] {Math.cos(angle) * far, Math.sin(angle) * far, i == 3 ? 2.1 : 3.2 + random.nextDouble()};
        }
    }

    /** Blocks from the edge of the tar, negative inside it. */
    private double edge(double x, double z) {
        double best = 99;
        for (double[] pool : pools) {
            best = Math.min(best, Math.hypot(x - pool[0], z - pool[1]) - pool[2]);
        }
        return best + Math.sin(x * 0.9) * 0.35 + Math.sin(z * 1.1 + x * 0.4) * 0.45;
    }

    @Override
    void build() {
        flatten(13, 15.5);
        int buried = 0;
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                double edge = edge(x, z);
                BlockPos top = centre.offset(x, 0, z);
                if (Math.hypot(x, z) > 14.5 || edge > 3.6 + random.nextDouble() * 1.5) {
                    continue;
                }
                set(top.above(), Blocks.AIR.defaultBlockState());
                set(top.below(), (edge < 1 ? Blocks.MUD : Blocks.DIRT).defaultBlockState());
                if (edge < 0) {
                    set(top, ModBlocks.TAR.get().defaultBlockState());
                } else if (edge > 0.8 && edge < 3.4 && buried < 14 && random.nextInt(9) == 0) {
                    buried++;
                    set(top, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState());
                    if (level.getBlockEntity(top) instanceof BrushableBlockEntity gravel) {
                        gravel.setLootTable(TAR_LOOT, random.nextLong());
                    }
                } else {
                    int pick = random.nextInt(10);
                    set(top, (edge < 1.1 ? pick < 7 ? Blocks.MUD : Blocks.BLACKSTONE : pick < 4 ? Blocks.GRAVEL : pick < 7 ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT).defaultBlockState());
                    if (edge > 2 && random.nextInt(14) == 0) {
                        set(top.above(), Blocks.DEAD_BUSH.defaultBlockState());
                    }
                }
            }
        }
        carcass();
        for (int i = 1; i < 3; i++) {
            snag(pools[i][0] * 1.75, pools[i][1] * 1.75);
        }
        // The expedition dug here.
        double back = Math.atan2(pools[1][1], pools[1][0]) + Math.PI + 0.35;
        BlockPos crate = centre.offset((int) Math.round(Math.cos(back) * 10), 1, (int) Math.round(Math.sin(back) * 10));
        barrel(crate, Direction.UP);
        page(crate.above());
        set(crate.offset(1, 0, 0), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(crate.offset(1, 1, 0), Blocks.LANTERN.defaultBlockState());
    }

    /** Something with a long neck went in and never came out. */
    private void carcass() {
        Bones bones = new Bones();
        double a = random.nextDouble() * Math.PI * 2;
        Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
        Vec3 side = new Vec3(-way.z, 0, way.x);
        Vec3 o = Vec3.atCenterOf(centre);
        for (int i = -2; i <= 2; i++) {     // ribs, standing out of the tar like the bars of a cage
            for (int s = -1; s <= 1; s += 2) {
                double tall = i == 1 && s == 1 ? 2 : 5.4 - Math.abs(i) * 0.7;
                Vec3 foot = o.add(way.scale(i * 2)).add(side.scale(s * 2.4));
                Vec3 before = foot.add(0, -1, 0);
                for (double y = 0; y <= tall; y += 0.5) {
                    double out = 1.3 * Math.sin(Math.min(1, y / 5) * Math.PI) - 1.6 * Math.max(0, y - 3.4) / 2;
                    Vec3 here = foot.add(side.scale(s * out)).add(0, y, 0);
                    bones.tube(before, before.lerp(here, 0.5), here, 0.55, 0.55);
                    before = here;
                }
            }
        }
        bones.tube(o.add(way.scale(5.4)), o.add(way.scale(7.2)).add(0, 5, 0), o.add(way.scale(9.6)).add(side.scale(1.5)).add(0, 0.6, 0), 0.8, 0.6);      // the neck, arched back to the shore
        Vec3 skull = o.add(way.scale(10.6)).add(side.scale(2)).add(0, 0.9, 0);
        bones.ball(skull, 1.35, axis(way));
        bones.ball(skull.add(way.scale(1.6)), 0.9, axis(way));
        bones.tube(o.add(way.scale(-4)), o.add(way.scale(-6)).add(side.scale(-1)).add(0, 0.6, 0), o.add(way.scale(-8.5)).add(side.scale(-2.5)), 0.6, 0.5);
        bones.place(0.06);
    }

    /** A dead tree, black at the foot. */
    private void snag(double x, double z) {
        BlockPos foot = centre.offset((int) Math.round(x), 1, (int) Math.round(z));
        BlockState wood = ModBlocks.ARAUCARIA_WOOD.get().defaultBlockState();
        int tall = 5 + random.nextInt(4);
        for (int y = 0; y < tall; y++) {
            set(foot.above(y), wood);
        }
        for (int i = 0; i < 3; i++) {
            Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int y = 2 + random.nextInt(tall - 2);
            for (int d = 1; d <= 1 + random.nextInt(2); d++) {
                set(foot.above(y + d - 1).relative(way, d), wood.setValue(RotatedPillarBlock.AXIS, way.getAxis()));
            }
        }
    }
}
