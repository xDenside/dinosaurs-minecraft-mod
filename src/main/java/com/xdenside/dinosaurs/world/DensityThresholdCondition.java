package com.xdenside.dinosaurs.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.MaterialRules;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;

/** {@code dinosaurs:density_threshold}: surface rules can ask any density function, e.g. "is this a lava channel". */
public record DensityThresholdCondition(DensityFunction function, float min, float max) implements MaterialCondition {
    public static final MapCodec<DensityThresholdCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.CODEC.fieldOf("function").forGetter(DensityThresholdCondition::function),
            Codec.FLOAT.optionalFieldOf("min", -1_000_000F).forGetter(DensityThresholdCondition::min),
            Codec.FLOAT.optionalFieldOf("max", 1_000_000F).forGetter(DensityThresholdCondition::max)
    ).apply(i, DensityThresholdCondition::new));

    @Override
    public MapCodec<DensityThresholdCondition> codec() {
        return CODEC;
    }

    @Override
    public ConditionEvaluator compile(MaterialRuleContext context) {
        MaterialRules.DensityGetter density = context.getDensitiesInChunk(function, false);
        return () -> {
            float value = density.get();
            return value >= min && value <= max;
        };
    }
}
