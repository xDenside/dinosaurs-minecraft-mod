package com.xdenside.dinosaurs.ranch;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A bone-framed cage of glowing coals, standing or hung like a lantern. Eggs within three blocks of it, above and below too,
 * count as warm, as by a fire; so does anybody standing close.
 */
public class HeatLampBlock extends LanternBlock {
    public static final int REACH = 3;

    public HeatLampBlock(Properties properties) {
        super(properties);
    }

    /** Whether a heat lamp stands within reach of pos. */
    public static boolean near(Level level, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-REACH, -REACH, -REACH), pos.offset(REACH, REACH, REACH))) {
            if (level.getBlockState(at).getBlock() instanceof HeatLampBlock) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            double y = pos.getY() + (state.getValue(HANGING) ? 0.42 : 0.32);
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.4 + random.nextDouble() * 0.2, y, pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0, 0.005, 0);
        }
        if (random.nextInt(9) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + (state.getValue(HANGING) ? 0.85 : 0.75), pos.getZ() + 0.5, 0, 0.02, 0);
        }
    }
}
