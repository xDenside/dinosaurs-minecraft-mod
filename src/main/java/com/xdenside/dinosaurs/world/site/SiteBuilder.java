package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Puts one site into the finished land. */
abstract class SiteBuilder {
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    static final ResourceKey<LootTable> CAMP_LOOT = ResourceKey.create(Registries.LOOT_TABLE, DinosaursMod.id("chests/research_camp"));
    static final ResourceKey<LootTable> TAR_LOOT = ResourceKey.create(Registries.LOOT_TABLE, DinosaursMod.id("archaeology/tar_pit"));

    final ServerLevel level;
    final BlockPos centre;
    final RandomSource random;
    /** The y of the topmost ground block in the middle. */
    final int floor;

    SiteBuilder(ServerLevel level, BlockPos at) {
        this.level = level;
        if (DeltaWorld.isPrehistoric(level)) {
            mend(level, at, 16);        // the holes it closes follow the prehistoric land
        }
        this.random = RandomSource.create(at.asLong() ^ level.getSeed());
        this.floor = ground(at.getX(), at.getZ(), at.getY());
        this.centre = at.atY(floor);
    }

    static void build(ServerLevel level, Site site, BlockPos at) {
        (switch (site) {
            case LAIR -> new LairBuilder(level, at);
            case CAMP -> new CampBuilder(level, at);
            case TAR_PIT -> new TarPitBuilder(level, at);
            case TITAN -> new TitanBuilder(level, at);
            case VALLEY -> new ShelterBuilder(level, at);
            case DIG -> new DigBuilder(level, at);
        }).build();
    }

    abstract void build();

    /** Closes the mouths of caves under a site; nobody wants to lose the nest down a hole. */
    static void mend(ServerLevel level, BlockPos middle, int reach) {
        DeltaTerrain terrain = DeltaWorld.terrain(level);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int x = middle.getX() + dx;
                int z = middle.getZ() + dz;
                int top = Mth.floor(terrain.sample(x, z).height()) - 1;
                if (dx * dx + dz * dz > reach * reach || top < DeltaTerrain.SEA_LEVEL) {
                    continue;
                }
                int open = top + 1;
                while (open > top - 14 && !level.getBlockState(pos.set(x, open, z)).isFaceSturdy(level, pos, Direction.UP)) {
                    open--;
                }
                if (open > top - 3) {
                    continue;       // only the unevenness of the ground
                }
                for (int y = Math.max(open, top - 9) + 1; y <= top; y++) {
                    level.setBlock(pos.set(x, y, z), (y == top ? Blocks.GRASS_BLOCK : y > top - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), QUIET);
                }
            }
        }
    }

    /** The topmost block of real ground in this column, ignoring trees and plants. */
    final int ground(int x, int z, int about) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = about + 12; y > about - 12; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.is(Blocks.BONE_BLOCK) && !state.is(ModBlocks.ANCIENT_BONE.get()) && state.isFaceSturdy(level, pos, Direction.UP)) {
                return y;
            }
        }
        return about;
    }

    final void set(BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    final void set(int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, QUIET);
    }

    /** Takes away plants and trees, then brings the ground to the floor's height, less and less towards the edge. */
    final void flatten(double full, double edge) {
        int reach = Mth.ceil(edge);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.hypot(dx, dz);
                if (far > edge) {
                    continue;
                }
                int x = centre.getX() + dx;
                int z = centre.getZ() + dz;
                int top = ground(x, z, floor);
                int wanted = (int) Math.round(Mth.lerp(Mth.clamp((far - full) / (edge - full), 0, 1), floor, top));
                BlockState cover = level.getBlockState(pos.set(x, top, z));
                for (int y = Math.max(top, wanted) + 30; y > Math.min(top, wanted); y--) {
                    if (y > top && far > full && !tall(level.getBlockState(pos.set(x, y, z)))) {
                        continue;       // leave the grass at the edge
                    }
                    if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
                        set(pos, Blocks.AIR.defaultBlockState());
                    }
                }
                for (int y = Math.min(top, wanted) - 1; y < wanted; y++) {
                    set(pos.set(x, y, z), Blocks.DIRT.defaultBlockState());
                }
                if (wanted != top) {
                    set(pos.set(x, wanted, z), cover);
                }
            }
        }
    }

    private static boolean tall(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
    }

    final void barrel(BlockPos pos, Direction facing) {
        set(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing));
        RandomizableContainer.setBlockEntityLootTable(level, random, pos, CAMP_LOOT);
    }

    final void page(BlockPos pos) {
        set(pos, ModBlocks.LOOSE_PAGE.get().defaultBlockState());
    }

    // --- old bones --------------------------------------------------------------------------------------------------

    /** Collects a skeleton before any of it is placed, so that thick and thin parts can overlap. */
    final class Bones {
        private final Map<BlockPos, Direction.Axis> blocks = new HashMap<>();

        /** A bone that bends from one point over another to a third. */
        void tube(Vec3 from, Vec3 over, Vec3 to, double r0, double r1) {
            int steps = Mth.ceil((from.distanceTo(over) + over.distanceTo(to)) * 2.5) + 1;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                Vec3 at = from.lerp(over, t).lerp(over.lerp(to, t), t);
                Vec3 way = over.subtract(from).scale(1 - t).add(to.subtract(over).scale(t));
                ball(at, Mth.lerp(t, r0, r1), axis(way));
            }
        }

        void ball(Vec3 at, double radius, Direction.Axis axis) {
            int b = Mth.ceil(radius);
            BlockPos middle = BlockPos.containing(at);
            blocks.putIfAbsent(middle, axis);
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-b, -b, -b), middle.offset(b, b, b))) {
                if (Vec3.atCenterOf(pos).distanceToSqr(at) < radius * radius) {
                    blocks.putIfAbsent(pos.immutable(), axis);
                }
            }
        }

        void block(Vec3 at, Direction.Axis axis) {
            blocks.put(BlockPos.containing(at), axis);
        }

        void remove(Vec3 at) {
            blocks.remove(BlockPos.containing(at));
        }

        boolean has(BlockPos pos) {
            return blocks.containsKey(pos);
        }

        void place(double moss) {
            BlockState bone = ModBlocks.ANCIENT_BONE.get().defaultBlockState();
            blocks.forEach((pos, axis) -> set(pos, bone.setValue(RotatedPillarBlock.AXIS, axis)));
            for (BlockPos pos : blocks.keySet().stream().sorted().toList()) {
                if (random.nextDouble() < moss && level.getBlockState(pos.above()).isAir()) {
                    set(pos.above(), Blocks.MOSS_CARPET.defaultBlockState());
                }
            }
        }
    }

    static Direction.Axis axis(Vec3 way) {
        double x = Math.abs(way.x);
        double y = Math.abs(way.y);
        double z = Math.abs(way.z);
        return y > x && y > z ? Direction.Axis.Y : x > z ? Direction.Axis.X : Direction.Axis.Z;
    }
}
