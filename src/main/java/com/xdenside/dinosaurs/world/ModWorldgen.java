package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

/**
 * Keys for the data-driven world generation in {@code data/dinosaurs/worldgen}.
 * The Prehistoric world type and its biomes are JSON, so new regions are mostly data, not code.
 */
public final class ModWorldgen {
    public static final ResourceKey<WorldPreset> PREHISTORIC =
            ResourceKey.create(Registries.WORLD_PRESET, DinosaursMod.id("prehistoric"));

    /** Phase 0 placeholder region. Phase 1 turns this into the real delta with its own terrain and trees. */
    public static final ResourceKey<Biome> CRETACEOUS_DELTA =
            ResourceKey.create(Registries.BIOME, DinosaursMod.id("cretaceous_delta"));

    private ModWorldgen() {}
}
