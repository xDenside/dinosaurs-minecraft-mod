package com.xdenside.dinosaurs.world.delta;

import com.xdenside.dinosaurs.DinosaursMod;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

/** Hands out the {@link DeltaTerrain} that belongs to a world, so terrain, plants and spawning all agree. */
public final class DeltaWorld {
    static final Identifier SEED_NAME = DinosaursMod.id("delta");
    private static final Map<Long, DeltaTerrain> BY_SEED = new ConcurrentHashMap<>();

    private DeltaWorld() {}

    static DeltaTerrain terrain(PositionalRandomFactory random) {
        long seed = random.at(0, 0, 0).nextLong();
        if (BY_SEED.size() > 8) {
            BY_SEED.clear();
        }
        return BY_SEED.computeIfAbsent(seed, DeltaTerrain::new);
    }

    public static DeltaTerrain terrain(ServerLevel level) {
        return terrain(level.getChunkSource().randomState().getOrCreateRandomFactory(SEED_NAME));
    }

    public static boolean isPrehistoric(ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                && generator.generatorSettings().unwrapKey()
                        .filter(key -> key.identifier().getNamespace().equals(DinosaursMod.MOD_ID)).isPresent();
    }
}
