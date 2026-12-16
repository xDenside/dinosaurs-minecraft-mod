package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Starts every Prehistoric world on the bluff, already facing the river and the volcano. */
public final class SpawnVista {
    private SpawnVista() {}

    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        DeltaTerrain terrain = DeltaWorld.terrain(level);
        int x = (int) Math.round(terrain.facingX() * terrain.lookout());
        int z = (int) Math.round(terrain.facingZ() * terrain.lookout());
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        float yaw = (float) Math.toDegrees(Math.atan2(-terrain.facingX(), terrain.facingZ()));
        event.getSettings().setSpawn(LevelData.RespawnData.of(level.dimension(), new BlockPos(x, y, z), yaw, 1));
        // Both players land together on the bluff, not scattered down its sides.
        level.getGameRules().set(GameRules.RESPAWN_RADIUS, 1, level.getServer());
        event.setCanceled(true);
    }

    /** A brand new world gets its first animals between the bluff and the volcano, in full view of the spawn. */
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() != 0 || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        DeltaTerrain t = DeltaWorld.terrain(level);
        clearView(level, t);
        RandomSource random = RandomSource.create(level.getSeed());
        // Parasaurs, a flock of Gallimimus and Triceratops on this bank, giants across the water, Pteranodons over the river.
        herd(level, t, random, Species.TRICERATOPS, 6, 50, 68, 26);
        herd(level, t, random, Species.BRACHIOSAURUS, 3, 92, 150, 44);
        herd(level, t, random, Species.PARASAUROLOPHUS, 5, 56, 125, 30);
        herd(level, t, random, Species.GALLIMIMUS, 7, 60, 130, 34);
        herd(level, t, random, Species.DIPLODOCUS, 4, 120, 190, 46);      // passing through, far off
        for (int i = 0; i < 4; i++) {
            Wildlife.place(level, Species.PTERANODON, column(t, 60 + random.nextInt(30), random.nextInt(50) - 25), random, false);
        }
    }

    /** Tries many places between the two distances and keeps the one with room for the most animals. */
    private static void herd(ServerLevel level, DeltaTerrain t, RandomSource random, DinosaurSpecies species, int size, double near, double far, double spread) {
        double gap = Math.max(22, species.width() * species.width() * 4);
        List<BlockPos> places = List.of();
        for (int attempt = 0; attempt < 70 && places.size() < size; attempt++) {
            double u = near + random.nextDouble() * (far - near) * (attempt < 40 ? 1 : 1.4);
            double v = (random.nextDouble() - 0.5) * (40 + u * 0.4);
            List<BlockPos> here = room(t, random, u, v, size, spread, gap, species.height());
            if (here.size() > places.size()) {
                places = here;
            }
        }
        List<DinosaurEntity> members = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            DinosaurEntity dino = Wildlife.place(level, species, places.get(i), random, i % 3 == 2);
            if (dino != null) {
                members.add(dino);
            }
        }
        if (ModBlocks.NESTS.containsKey(species) && !members.isEmpty()) {
            Wildlife.nest(level, members.getFirst().blockPosition(), 12, members, random);
        }
    }

    private static BlockPos column(DeltaTerrain t, double u, double v) {
        return new BlockPos((int) Math.round(u * t.facingX() - v * t.facingZ()), 0, (int) Math.round(u * t.facingZ() + v * t.facingX()));
    }

    private static List<BlockPos> room(DeltaTerrain t, RandomSource random, double u, double v, int size, double spread, double gap, double tall) {
        List<BlockPos> found = new ArrayList<>();
        for (int i = 0; i < 60 && found.size() < size; i++) {
            double du = u + (random.nextDouble() - 0.5) * spread;
            double dv = v + (random.nextDouble() - 0.5) * spread * 1.3;
            BlockPos pos = column(t, du, dv);
            double height = t.sample(pos.getX(), pos.getZ()).height();
            if (du > 44 && height > 64.5 && height < 80 && t.slope(pos.getX(), pos.getZ()) < 0.8 && inSight(t, du, dv, height + tall - 2.5)
                    && found.stream().allMatch(other -> other.distSqr(pos) > gap)) {
                found.add(pos);
            }
        }
        return found;
    }

    /** Whether the ground there shows over the cliff edge and the hills, seen from the spawn point. */
    private static boolean inSight(DeltaTerrain t, double u, double v, double height) {
        double eye = heightAt(t, t.lookout(), 0) + 2.6;
        for (double f = 0.02; f < 0.97; f += 0.01) {
            double ray = eye + (height + 2 - eye) * f;
            if (heightAt(t, t.lookout() + (u - t.lookout()) * f, v * f) + 1 > ray) {
                return false;
            }
        }
        return true;
    }

    private static double heightAt(DeltaTerrain t, double u, double v) {
        return t.sample((int) Math.round(u * t.facingX() - v * t.facingZ()), (int) Math.round(u * t.facingZ() + v * t.facingX())).height();
    }

    /** Pulls out the ferns and tall grass that would stand right in front of a new player's eyes. */
    private static void clearView(ServerLevel level, DeltaTerrain t) {
        for (int x = -34; x <= 34; x++) {
            for (int z = -34; z <= 34; z++) {
                double u = x * t.facingX() + z * t.facingZ();
                double v = -x * t.facingZ() + z * t.facingX();
                if (u < t.lookout() - 2 || u > t.lookout() + 11 || Math.abs(v) > 4 + (u - t.lookout() + 2)) {
                    continue;
                }
                level.getChunk(x >> 4, z >> 4);
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
                for (int up = 4; up >= 0; up--) {
                    BlockPos pos = ground.above(up);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }
}
