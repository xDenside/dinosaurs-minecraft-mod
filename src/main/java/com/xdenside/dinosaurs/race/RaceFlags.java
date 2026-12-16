package com.xdenside.dinosaurs.race;

import com.mojang.serialization.Codec;
import com.xdenside.dinosaurs.DinosaursMod;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Where every race flag stands, so a race never has to search the land for them. Overworld only. */
public final class RaceFlags extends SavedData {
    private static final Codec<RaceFlags> CODEC = BlockPos.CODEC.listOf().xmap(RaceFlags::new, flags -> List.copyOf(flags.flags));
    private static final SavedDataType<RaceFlags> TYPE = new SavedDataType<>(DinosaursMod.id("race_flags"), () -> new RaceFlags(List.of()), CODEC);
    /** A course is every flag this close to its start post. */
    public static final int REACH = 256;

    private final Set<BlockPos> flags;

    private RaceFlags(List<BlockPos> flags) {
        this.flags = new LinkedHashSet<>(flags);
    }

    public static RaceFlags of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    void add(BlockPos pos) {
        if (flags.add(pos.immutable())) {
            setDirty();
        }
    }

    void remove(BlockPos pos) {
        if (flags.remove(pos)) {
            setDirty();
        }
    }

    /** The flags still standing within reach of here, in race order: by number, then the nearer first. */
    public List<BlockPos> course(ServerLevel level, BlockPos from) {
        flags.removeIf(pos -> level.isLoaded(pos) && !level.getBlockState(pos).is(Races.RACE_FLAG.get()));
        return flags.stream()
                .filter(pos -> Math.abs(pos.getX() - from.getX()) <= REACH && Math.abs(pos.getZ() - from.getZ()) <= REACH)
                .filter(pos -> !level.isLoaded(pos) || level.getBlockState(pos).is(Races.RACE_FLAG.get()))
                .sorted(Comparator.<BlockPos>comparingInt(pos -> number(level, pos)).thenComparingDouble(pos -> pos.distSqr(from)))
                .toList();
    }

    /** The number painted on a flag; unloaded ones keep their place at the end. */
    static int number(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(Races.RACE_FLAG.get()) ? level.getBlockState(pos).getValue(RaceFlagBlock.NUMBER) : RaceFlagBlock.MOST + 1;
    }
}
