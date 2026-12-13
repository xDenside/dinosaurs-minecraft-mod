package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.Wildlife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.gamerules.GameRules;

/** A trampled clearing in the jungle, littered with the bones of old meals, with the nest on a mound in the middle. */
final class LairBuilder extends SiteBuilder {
    LairBuilder(ServerLevel level, BlockPos lair) {
        super(level, lair);
    }

    @Override
    void build() {
        boolean guarded = level.getGameRules().get(GameRules.SPAWN_MOBS);
        double a = random.nextDouble() * 6;
        double b = random.nextDouble() * 6;
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                double angle = Math.atan2(z, x);
                double edge = 13 + Math.sin(angle * 3 + a) * 1.1 + Math.sin(angle * 5 + b) * 0.8;
                double far = Math.hypot(x, z);
                if (far < edge) {
                    column(centre.getX() + x, centre.getZ() + z, far, edge);
                }
            }
        }
        mound();
        double turn = random.nextDouble() * Math.PI * 2;
        ribs(turn);
        ribs(turn + 2 + random.nextDouble());
        for (int i = 0; i < 8; i++) {
            bone();
        }
        BlockPos nest = centre.above(2);
        level.setBlock(nest, ModBlocks.NESTS.get(Species.TYRANNOSAURUS).get().defaultBlockState().setValue(NestBlock.EGGS, 2), Block.UPDATE_ALL);
        for (int tries = 0; guarded && tries < 40; tries++) {
            double angle = random.nextDouble() * Math.PI * 2;
            DinosaurEntity parent = Wildlife.place(level, Species.TYRANNOSAURUS, centre.offset((int) Math.round(Math.cos(angle) * 7), 0, (int) Math.round(Math.sin(angle) * 7)), random, false);
            if (parent != null) {
                parent.setHomeTo(nest, 26);
                return;
            }
        }
    }

    private void column(int x, int z, double far, double edge) {
        int top = ground(x, z, floor);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top + 36; y > top; y--) {
            if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
        double out = Mth.clamp((far - 8) / (edge - 8), 0, 1);
        int wanted = (int) Math.round(Mth.lerp(out, floor, top));
        for (int y = top; y > wanted; y--) {
            level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), QUIET);
        }
        for (int y = Math.min(top, wanted) - 2; y < wanted; y++) {
            level.setBlock(pos.set(x, y, z), Blocks.DIRT.defaultBlockState(), QUIET);
        }
        if (out < 0.75 || random.nextInt(3) > 0) {
            int pick = random.nextInt(10);
            Block cover = pick < 4 ? Blocks.COARSE_DIRT : pick < 7 ? ModBlocks.FOREST_FLOOR.get() : pick < 9 ? Blocks.PACKED_MUD : Blocks.ROOTED_DIRT;
            level.setBlock(pos.set(x, wanted, z), cover.defaultBlockState(), QUIET);
        } else {
            level.setBlock(pos.set(x, wanted, z), Blocks.GRASS_BLOCK.defaultBlockState(), QUIET);
        }
    }

    private void mound() {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                double far = Math.hypot(x, z);
                if (far < 2.9 || far < 4.2 && random.nextInt(5) < 2) {
                    level.setBlock(centre.offset(x, 1, z), (random.nextInt(3) == 0 ? Blocks.COARSE_DIRT : Blocks.PACKED_MUD).defaultBlockState(), QUIET);
                }
            }
        }
    }

    private void bone(int x, int y, int z, Direction.Axis axis) {
        level.setBlock(new BlockPos(x, y, z), Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), QUIET);
    }

    /** What is left of something big: a spine and the ribs that still stand. */
    private void ribs(double angle) {
        int x = centre.getX() + (int) Math.round(Math.cos(angle) * 8.5);
        int z = centre.getZ() + (int) Math.round(Math.sin(angle) * 8.5);
        boolean alongX = Math.abs(Math.sin(angle)) > 0.7;
        Direction.Axis spine = alongX ? Direction.Axis.X : Direction.Axis.Z;
        for (int d = -4; d <= 4; d++) {
            int cx = x + (alongX ? d : 0);
            int cz = z + (alongX ? 0 : d);
            int high = Math.abs(d) > 3 ? 1 : Math.abs(d) > 2 ? 2 : 3;
            if (Math.abs(d) == 4 || random.nextInt(6) > 0) {
                bone(cx, floor + high, cz, spine);
            }
            if (Math.abs(d) == 2 || d == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    int broken = random.nextInt(3) == 0 ? 1 : high - 1;
                    for (int y = 1; y <= broken; y++) {
                        bone(cx + (alongX ? 0 : side * 2), floor + y, cz + (alongX ? side * 2 : 0), Direction.Axis.Y);
                    }
                    if (broken == high - 1) {
                        bone(cx + (alongX ? 0 : side), floor + high, cz + (alongX ? side : 0), alongX ? Direction.Axis.Z : Direction.Axis.X);
                    }
                }
            }
        }
    }

    private void bone() {
        double angle = random.nextDouble() * Math.PI * 2;
        double far = 5 + random.nextDouble() * 7;
        int x = centre.getX() + (int) Math.round(Math.cos(angle) * far);
        int z = centre.getZ() + (int) Math.round(Math.sin(angle) * far);
        boolean alongX = random.nextBoolean();
        for (int i = 0, length = 1 + random.nextInt(3); i < length; i++) {
            int bx = x + (alongX ? i : 0);
            int bz = z + (alongX ? 0 : i);
            int y = ground(bx, bz, floor);
            BlockPos at = new BlockPos(bx, y + 1, bz);
            if (level.getBlockState(at).isAir() && y - floor < 3) {
                bone(bx, y + (i == 0 && random.nextInt(3) == 0 ? 0 : 1), bz, alongX ? Direction.Axis.X : Direction.Axis.Z);
            }
        }
    }
}
