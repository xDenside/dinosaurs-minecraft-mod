package com.xdenside.dinosaurs.world;

import com.mojang.serialization.MapCodec;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.world.delta.DeltaDensityFunction;
import com.xdenside.dinosaurs.world.feature.PrehistoricTreeFeature;
import com.xdenside.dinosaurs.world.feature.WildernessFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Code-side building blocks for the world generation files in {@code data/dinosaurs/worldgen}. The files decide what
 * goes where; these types only add shapes the game cannot describe in JSON.
 */
public final class ModWorldgen {
    public static final ResourceKey<WorldPreset> PREHISTORIC =
            ResourceKey.create(Registries.WORLD_PRESET, DinosaursMod.id("prehistoric"));

    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, DinosaursMod.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends MaterialCondition>> CONDITIONS =
            DeferredRegister.create(Registries.MATERIAL_CONDITION_TYPE, DinosaursMod.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends Feature>> FEATURES =
            DeferredRegister.create(Registries.FEATURE_TYPE, DinosaursMod.MOD_ID);

    static {
        DENSITY_FUNCTIONS.register("delta", () -> DeltaDensityFunction.CODEC);
        CONDITIONS.register("density_threshold", () -> DensityThresholdCondition.CODEC);
        FEATURES.register("prehistoric_tree", () -> PrehistoricTreeFeature.CODEC);
        FEATURES.register("wilderness", () -> WildernessFeature.CODEC);
    }

    private ModWorldgen() {}

    public static void register(IEventBus modBus) {
        DENSITY_FUNCTIONS.register(modBus);
        CONDITIONS.register(modBus);
        FEATURES.register(modBus);
    }
}
