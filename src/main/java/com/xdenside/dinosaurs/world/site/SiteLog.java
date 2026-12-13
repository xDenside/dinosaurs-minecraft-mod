package com.xdenside.dinosaurs.world.site;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xdenside.dinosaurs.DinosaursMod;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Which sites lie on new land and still have to be built, and which are there. Saved, because players may turn back halfway. */
public final class SiteLog extends SavedData {
    private static final Codec<SiteLog> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.listOf().fieldOf("planned").forGetter(log -> List.copyOf(log.planned)),
            BlockPos.CODEC.listOf().fieldOf("built").forGetter(log -> List.copyOf(log.built))).apply(i, SiteLog::new));
    private static final SavedDataType<SiteLog> TYPE = new SavedDataType<>(DinosaursMod.id("sites"), () -> new SiteLog(List.of(), List.of()), CODEC);

    private final Set<BlockPos> planned;
    private final Set<BlockPos> built;

    private SiteLog(List<BlockPos> planned, List<BlockPos> built) {
        this.planned = new HashSet<>(planned);
        this.built = new HashSet<>(built);
    }

    public static SiteLog of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    void plan(BlockPos at) {
        if (!built.contains(at) && planned.add(at)) {
            setDirty();
        }
    }

    boolean isPlanned(BlockPos at) {
        return planned.contains(at);
    }

    void done(BlockPos at) {
        planned.remove(at);
        built.add(at);
        setDirty();
    }

    public boolean isBuilt(BlockPos at) {
        return built.contains(at);
    }
}
