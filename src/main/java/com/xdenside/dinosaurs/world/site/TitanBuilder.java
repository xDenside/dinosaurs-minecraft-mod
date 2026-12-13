package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The skeleton of an animal far bigger than any that still lives, ninety blocks from nose to tail. The ribs stand like
 * the pillars of a hall: a Pteranodon fits through from end to end, and so does a house.
 */
final class TitanBuilder extends SiteBuilder {
    private static final double FRONT = 17;      // where the ribs end and the neck begins
    private static final double BACK = -13;

    private final DeltaTerrain terrain;
    private final Vec3 way;
    private final Vec3 side;
    private final double bend;
    private final Bones bones = new Bones();

    TitanBuilder(ServerLevel level, BlockPos at) {
        super(level, at);
        terrain = DeltaWorld.terrain(level);
        double angle = random.nextDouble() * Math.PI * 2;
        way = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        side = new Vec3(-way.z, 0, way.x);
        bend = random.nextBoolean() ? 1 : -1;
    }

    /** A point along the animal, to its side, and above the ground there. */
    private Vec3 at(double along, double out, double up) {
        double sway = bend * (along > FRONT ? Math.pow((along - FRONT) / 27, 2) * 9 : along < BACK ? Math.pow((BACK - along) / 31, 2) * 13 : 0);
        double x = centre.getX() + 0.5 + way.x * along + side.x * (out + sway);
        double z = centre.getZ() + 0.5 + way.z * along + side.z * (out + sway);
        double ground = 0;
        for (int i = -1; i <= 1; i++) {     // an even line over uneven ground
            ground += terrain.sample(Mth.floor(x + way.x * i * 7), Mth.floor(z + way.z * i * 7)).height() / 3;
        }
        return new Vec3(x, ground + up, z);
    }

    private double spine(double along) {
        if (along > FRONT) {
            return Mth.lerp(smooth((along - FRONT) / 17), 17, 3.5);
        }
        if (along < BACK) {
            return Mth.lerp(smooth((BACK - along) / 24), 17, 0.4);
        }
        return 17 + 1.8 * Math.cos((along - 2) / 15 * Math.PI / 2);
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override
    void build() {
        mend(level, centre, 46);
        for (double s = -44; s < 33; s++) {
            double thick = s > FRONT ? 1.25 : s < BACK ? Mth.lerp((BACK - s) / 31, 1.5, 0.55) : 1.6;
            bones.tube(at(s, 0, spine(s)), at(s + 0.5, 0, spine(s + 0.5)), at(s + 1, 0, spine(s + 1)), thick, thick);
            if (Math.floorMod((int) s, 3) == 0 && s > -34 && s < 30) {       // a spike on every vertebra
                double tall = s > BACK && s < FRONT ? 2.6 : 1.7;
                bones.tube(at(s, 0, spine(s)), at(s - 0.6, 0, spine(s) + tall / 2), at(s - 1.2, 0, spine(s) + tall), 0.8, 0.5);
            }
        }
        int pair = 0;
        for (double s = BACK + 3; s <= FRONT - 1; s += 4.3, pair++) {
            double wide = 11.5 * Math.sqrt(1 - Math.pow((s - 2) / 23, 2));
            for (int hand = -1; hand <= 1; hand += 2) {
                boolean broken = pair == 2 && hand == 1 || pair == 5 && hand == -1;
                rib(s, hand, wide, broken ? 74 : 158);
            }
        }
        // one of the broken ribs lies where it fell
        bones.tube(at(-3, 13, 0.3), at(1, 18, 0.9), at(7, 17, 0.2), 0.9, 0.6);
        hips();
        for (int hand = -1; hand <= 1; hand += 2) {     // shoulder blades and the front legs, folded under
            bones.tube(at(FRONT - 5, hand * 5, spine(FRONT - 5) - 1), at(FRONT - 3, hand * 12, 12), at(FRONT + 1, hand * 13, 6), 1.5, 1.2);
            bones.tube(at(FRONT + 1, hand * 13, 6), at(FRONT + 2, hand * 14, 3), at(FRONT - 4, hand * 17, 0.2), 1.3, 1.0);
        }
        skull();
        bones.place(0.13);
        lastCamp();
    }

    private void rib(double s, int hand, double wide, double degrees) {
        double top = spine(s);
        double middle = top * 0.47;
        Vec3 before = null;
        for (double d = 0; d <= degrees; d += 4) {
            double a = Math.toRadians(d);
            double lean = -2.4 * (d / 158);      // swept back, as ribs are
            Vec3 here = at(s + lean, hand * wide * Math.sin(a), middle + (top - middle) * Math.cos(a));
            if (before != null) {
                double thick = Mth.lerp(d / 158, 1.05, 0.62);
                bones.tube(before, before.lerp(here, 0.5), here, thick, thick);
            }
            before = here;
        }
    }

    private void hips() {
        for (int hand = -1; hand <= 1; hand += 2) {
            bones.tube(at(BACK, 0, 17), at(BACK - 2, hand * 5, 18), at(BACK - 1, hand * 8, 12), 1.9, 1.7);
            bones.tube(at(BACK - 1, hand * 8, 12), at(BACK + 3, hand * 10, 7), at(BACK - 1, hand * 11, 1), 1.7, 1.4);     // thigh
            bones.tube(at(BACK - 1, hand * 11, 1), at(BACK - 5, hand * 12, 0.6), at(BACK - 9, hand * 13, 0), 1.3, 1.0);
        }
    }

    /** Thirteen blocks long, jaw on the ground, hollow: there is room for two inside. */
    private void skull() {
        double from = 32;
        for (double a = 0; a <= 13; a += 0.5) {
            double wide = a < 5 ? 3.9 : Mth.lerp((a - 5) / 8, 3.9, 2.3);
            double high = a < 5 ? 7.4 - 0.2 * Math.pow(a - 3, 2) * 0.5 : Mth.lerp((a - 5) / 8, 7.0, 4.2);
            for (double b = -4.5; b <= 4.5; b += 0.5) {
                for (double y = 0; y <= 8; y += 0.5) {
                    double q = Math.pow(Math.abs(b) / wide, 2.6) + Math.pow(Math.max(0, y - 2.2) / (high - 2.2), 2.6);
                    boolean shell = q <= 1 && (Math.pow(Math.abs(b) / (wide - 1.15), 2.6) + Math.pow(Math.max(0, y - 2.2) / (high - 3.3), 2.6) > 1 || a > 12.2 && y > 2.6);
                    boolean eye = a >= 3 && a <= 5.5 && y >= 4 && y <= 5.8 && Math.abs(b) > 2;
                    boolean nose = a >= 10 && a <= 11.2 && y > 3 && Math.abs(b) > 0.9 && Math.abs(b) < 2;
                    boolean mouth = y > 1 && y < 2.6 && a > 4.5;
                    if (shell && !eye && !nose && !mouth) {
                        bones.block(at(from + a, b, y), axis(way));
                    }
                }
            }
            if (a > 4.5 && a % 1.5 < 0.4) {     // teeth
                for (int hand = -1; hand <= 1; hand += 2) {
                    bones.block(at(from + a, hand * (wide - 0.4), 2), Direction.Axis.Y);
                }
            }
        }
    }

    /** Somebody slept here for a while, between the ribs. */
    private void lastCamp() {
        BlockPos crate = stand(at(6, 4, 0));
        barrel(crate, Direction.UP);
        page(crate.above());
        set(stand(at(6, 6, 0)), Blocks.BARREL.defaultBlockState());
        set(stand(at(4, 0, 0)), Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        Vec3 roof = at(4, 0, spine(4) - 2.4);
        BlockPos hook = BlockPos.containing(roof);
        while (!bones.has(hook.above()) && hook.getY() < roof.y + 4) {
            hook = hook.above();
        }
        if (bones.has(hook.above())) {
            set(hook, Blocks.IRON_CHAIN.defaultBlockState());
            set(hook.below(), Blocks.IRON_CHAIN.defaultBlockState());
            set(hook.below(2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        page(stand(at(35, 0, 0)));      // inside the skull
    }

    private BlockPos stand(Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        BlockPos on = pos.atY(ground(pos.getX(), pos.getZ(), pos.getY()) + 1);
        for (int up = 0; up < 2; up++) {
            set(on.above(up), Blocks.AIR.defaultBlockState());
        }
        return on;
    }
}
