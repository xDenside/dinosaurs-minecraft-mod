package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A crack in the badlands that breathes smoke, like a campfire nobody lit. Hot to stand on. */
public class VentBlock extends BaseEntityBlock {
    public VentBlock(Properties properties) {
        super(properties);
    }


    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully() && entity instanceof LivingEntity) {
            entity.hurt(level.damageSources().hotFloor(), 1.0F);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(90) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.15F, 0.6F + random.nextFloat() * 0.3F, false);
        }
    }

    /** Called on the client every tick: a steady thin column of smoke, thicker now and then. */
    static void breathe(Level level, BlockPos pos, BlockState state, Vent vent) {
        RandomSource random = level.getRandom();
        if (!level.getBlockState(pos.above()).isAir() || random.nextFloat() > 0.2F) {
            return;
        }
        boolean puff = (level.getGameTime() + pos.asLong()) % 160 < 30;
        level.addAlwaysVisibleParticle(puff ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.1, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0, 0.06, 0);
        if (random.nextInt(25) == 0) {
            level.addParticle(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0, 0);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Vent(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlocks.VENT_ENTITY.get(), VentBlock::breathe) : null;
    }

    /** Only there so the client can tick it. */
    public static class Vent extends BlockEntity {
        public Vent(BlockPos pos, BlockState state) {
            super(ModBlocks.VENT_ENTITY.get(), pos, state);
        }
    }
}
