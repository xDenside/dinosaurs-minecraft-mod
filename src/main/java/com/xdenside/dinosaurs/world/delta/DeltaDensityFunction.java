package com.xdenside.dinosaurs.world.delta;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.ToDoubleFunction;
import net.minecraft.util.Interval;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import org.jspecify.annotations.Nullable;

/** {@code dinosaurs:delta}: exposes one channel of {@link DeltaTerrain} to the JSON world generation files. */
public record DeltaDensityFunction(Channel channel) implements DensityFunction {
    public static final MapCodec<DeltaDensityFunction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Channel.CODEC.fieldOf("channel").forGetter(DeltaDensityFunction::channel)).apply(i, DeltaDensityFunction::new));

    public enum Channel implements StringRepresentable {
        HEIGHT("height", 0, 320, DeltaTerrain.Sample::height),
        /** -1, -0.875, -0.75 ... in the order of {@link DeltaTerrain.Zone}. */
        ZONE("zone", -1, 1.5F, s -> s.zone().ordinal() * 0.125 - 1),
        LAVA("lava", 0, 1, DeltaTerrain.Sample::lava),
        SHORE("shore", 0, 1, DeltaTerrain.Sample::shore),
        VOLCANO("volcano", 0, 1, DeltaTerrain.Sample::volcano),
        /** Blocks of rise per block walked; cliffs are above about 1.2. */
        SLOPE("slope", 0, 64, null),
        /** The far lands: standing water in the swamp, old lava flows in the badlands, the dry riverbed in the canyons. */
        BED("bed", 0, 1, DeltaTerrain.Sample::bed);

        static final Codec<Channel> CODEC = StringRepresentable.fromEnum(Channel::values);
        private final String name;
        private final Interval range;
        private final @Nullable ToDoubleFunction<DeltaTerrain.Sample> getter;

        Channel(String name, float min, float max, @Nullable ToDoubleFunction<DeltaTerrain.Sample> getter) {
            this.name = name;
            this.range = Interval.of(min, max);
            this.getter = getter;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    @Override
    public DensitySampler compileSampler(DensityFunction.CompileContext context) {
        return new Sampler(DeltaWorld.terrain(context.createRandom(DeltaWorld.SEED_NAME).forkPositional()), channel.getter);
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        return this;
    }

    @Override
    public Interval range() {
        return channel.range;
    }

    @Override
    public @DensityFunction.Axes int domainAxes() {
        return AXIS_X | AXIS_Z;
    }

    @Override
    public MapCodec<DeltaDensityFunction> codec() {
        return CODEC;
    }

    private record Sampler(DeltaTerrain terrain, @Nullable ToDoubleFunction<DeltaTerrain.Sample> getter) implements DensitySampler {
        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer out, DensityVolume volume) {
            for (int z = 0; z < volume.sizeZ(); z++) {
                for (int x = 0; x < volume.sizeX(); x++) {
                    out.setRange(volume.indexUnchecked(x, 0, z), volume.sizeY(),
                            sampleValue(context, volume.blockX(x), 0, volume.blockZ(z)));
                }
            }
        }

        @Override
        public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            if (getter == null) {
                return (float) terrain.slope(blockX, blockZ);
            }
            return (float) getter.applyAsDouble(terrain.sample(blockX, blockZ));
        }
    }
}
