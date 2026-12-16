package com.xdenside.dinosaurs.client.life;

import com.xdenside.dinosaurs.DinosaursMod;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Fireflies on warm nights: only particles, only round the player, over plants and water in the forests, the groves and
 * the swamp. The biomes are the mod's own, so they never show in an ordinary world.
 */
final class Fireflies {
    /** How many to try for each tick, per biome. */
    private static final Map<String, Float> LANDS = Map.of("river_swamp", 1.2F, "magnolia_grove", 1F, "hidden_valley", 1F, "jungle_edge", 0.8F,
            "delta_river", 0.7F, "conifer_valleys", 0.5F, "cretaceous_delta", 0.35F);
    private static float wanted;

    private Fireflies() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            wanted = level.getBiome(mc.player.blockPosition()).unwrapKey().filter(key -> key.identifier().getNamespace().equals(DinosaursMod.MOD_ID))
                    .map(key -> LANDS.getOrDefault(key.identifier().getPath(), 0F)).orElse(0F);
        }
        if (wanted <= 0 || level.isRaining()) {
            return;
        }
        float night = Mth.clamp(mc.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, 1) * 2.5F - 0.2F, 0, 1);
        RandomSource random = level.getRandom();
        float tries = wanted * night * 7;
        for (int i = 0; i < (int) tries + (random.nextFloat() < tries % 1 ? 1 : 0); i++) {
            spark(level, mc.player.blockPosition(), random);
        }
    }

    /** One firefly somewhere near, low over a plant or the water, if there is one there. */
    private static void spark(ClientLevel level, BlockPos around, RandomSource random) {
        int x = around.getX() + random.nextInt(25) - 12;
        int z = around.getZ() + random.nextInt(25) - 12;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(top - around.getY()) > 12) {
            return;
        }
        BlockPos at = new BlockPos(x, top, z);
        BlockState here = level.getBlockState(at);
        BlockState under = level.getBlockState(at.below());
        boolean lush = here.getBlock() instanceof VegetationBlock || under.is(BlockTags.LEAVES) || level.getFluidState(at.below()).is(FluidTags.WATER)
                || level.getBlockState(at.above()).getBlock() instanceof VegetationBlock;
        if (!lush) {
            return;
        }
        level.addParticle(ParticleTypes.FIREFLY, x + random.nextDouble(), top + 0.4 + random.nextDouble() * 2.2, z + random.nextDouble(), 0, 0, 0);
    }
}
