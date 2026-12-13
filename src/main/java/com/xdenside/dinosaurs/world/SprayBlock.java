package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Wet rock at the foot of a waterfall: mist drifts off the water above it. */
public class SprayBlock extends Block {
    public SprayBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 7;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 7;
            level.addAlwaysVisibleParticle(ModParticles.MIST.get(), true, x, pos.getY() + 2.5 + random.nextDouble() * 3, z,
                    (random.nextDouble() - 0.5) * 0.05, 0.01 + random.nextDouble() * 0.03, (random.nextDouble() - 0.5) * 0.05);
        }
    }
}
