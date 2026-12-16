package com.xdenside.dinosaurs.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Rivers and the swamp rise a little in the rain. Near players, bank blocks at the water's own level whose neighbour is
 * river water turn to water; every block it took is written down (and saved), and given back, the same block, once the rain
 * stops. Only plain natural ground is taken, only at sea level, and never more than {@link #MOST} blocks at a time.
 */
public final class Flood extends SavedData {
    static final int MOST = 600;
    private static final int LEVEL = DeltaTerrain.SEA_LEVEL - 1;

    private record Taken(BlockPos pos, BlockState was) {
        static final Codec<Taken> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Taken::pos), BlockState.CODEC.fieldOf("was").forGetter(Taken::was)).apply(i, Taken::new));
    }

    private static final Codec<Flood> CODEC = Taken.CODEC.listOf().xmap(Flood::new, flood -> List.copyOf(flood.taken.values()));
    private static final SavedDataType<Flood> TYPE = new SavedDataType<>(DinosaursMod.id("flood"), () -> new Flood(List.of()), CODEC);

    private final Map<BlockPos, Taken> taken = new LinkedHashMap<>();

    private Flood(List<Taken> list) {
        list.forEach(t -> taken.put(t.pos, t));
    }

    public static Flood of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public int size() {
        return taken.size();
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD || level.getGameTime() % 20 != 7
                || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        Flood flood = of(level);
        if (level.isRaining()) {
            for (ServerPlayer player : level.players()) {
                flood.rise(level, player.blockPosition(), level.getRandom(), level.isThundering() ? 24 : 12);
            }
        } else if (!flood.taken.isEmpty()) {
            flood.recede(level, 24);
        }
    }

    /** Tries a few bank blocks round this place. */
    public void rise(ServerLevel level, BlockPos around, RandomSource random, int tries) {
        for (int i = 0; i < tries && taken.size() < MOST; i++) {
            BlockPos pos = new BlockPos(around.getX() + random.nextInt(49) - 24, LEVEL, around.getZ() + random.nextInt(49) - 24);
            if (!level.isLoaded(pos) || !level.isRainingAt(pos.above(2)) && !level.canSeeSky(pos.above())) {
                continue;
            }
            DeltaTerrain.Zone zone = DeltaWorld.terrain(level).sample(pos.getX(), pos.getZ()).zone();
            if (zone != DeltaTerrain.Zone.RIVER && zone != DeltaTerrain.Zone.SWAMP && zone != DeltaTerrain.Zone.FLATS && zone != DeltaTerrain.Zone.GROVE) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!bank(state) || !level.getBlockState(pos.above()).isAir() || level.getBlockEntity(pos) != null || !besideWater(level, pos)) {
                continue;
            }
            taken.put(pos.immutable(), new Taken(pos.immutable(), state));
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            setDirty();
        }
    }

    /** Gives some blocks back: only where the water still is, and the chunk is there. */
    public void recede(ServerLevel level, int most) {
        Iterator<Taken> all = taken.values().iterator();
        int done = 0;
        while (all.hasNext() && done < most) {
            Taken t = all.next();
            if (!level.isLoaded(t.pos)) {
                continue;
            }
            if (level.getFluidState(t.pos).isSourceOfType(Fluids.WATER) && level.getBlockState(t.pos).is(Blocks.WATER)) {
                level.setBlock(t.pos, t.was, Block.UPDATE_ALL);
            }
            all.remove();
            done++;
        }
        if (done > 0) {
            setDirty();
        }
    }

    /** At the end of a session everything that can be given back is. */
    public static void onStopping(ServerStoppingEvent event) {
        ServerLevel level = event.getServer().overworld();
        if (level != null) {
            of(level).recede(level, Integer.MAX_VALUE);
        }
    }

    /** Plain soft ground by the water, never anything built or farmed. */
    private static boolean bank(BlockState state) {
        return state.is(Blocks.MUD) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.SAND)
                || state.is(Blocks.CLAY) || state.is(Blocks.GRAVEL) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.PODZOL);
    }

    private static boolean besideWater(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.relative(side)).isSourceOfType(Fluids.WATER)) {
                return true;
            }
        }
        return false;
    }
}
