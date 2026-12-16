package com.xdenside.dinosaurs.client.life;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.config.MoodConfig;
import com.xdenside.dinosaurs.life.sky.SkyLife;
import com.xdenside.dinosaurs.registry.ModBlocks;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Weather moods, client side only and all of them quiet: a thin ground fog lying in the hollows of the conifer valleys and the river
 * swamp for the first hour after sunrise; a faint shimmer over the volcanic badlands and red canyons at midday; now and then a dust
 * devil crossing their floors; yellow ginkgo leaves drifting down; and drops falling from the jungle and grove leaves for a minute
 * or two once rain stops. Only in the mod's own lands, a handful of particles a tick at most, and off with the {@code weatherMoods}
 * client setting.
 */
public final class Moods {
    private static final Set<String> FOGGY = Set.of("conifer_valleys", "river_swamp");
    private static final Set<String> HOT = Set.of("volcanic_badlands", "red_canyons");
    private static final Set<String> DRIPPY = Set.of("jungle_edge", "magnolia_grove", "hidden_valley");
    private static final float[] CANYON_DUST = {0.9F, 0.74F, 0.58F};
    private static final float[] BADLANDS_DUST = {0.66F, 0.62F, 0.58F};

    /** The colour of the dust being raised now. */
    static float[] dust = CANYON_DUST;
    private static String biome = "";
    private static boolean wasRaining;
    private static int drips;
    private static int dripsFrom;
    private static Devil devil;

    /** A dust devil: where it is, where it goes, how long it has left. */
    private record Devil(Vec3 at, Vec3 heading, int life, int left) {}

    private Moods() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick(Minecraft.getInstance()));
    }

    /** Starts a dust devil 18 blocks in front of the camera, crossing the view (shot scripts). */
    public static void devilNow() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            Vec3 look = mc.player.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 at = mc.player.position().add(look.scale(18));
            devil = new Devil(at, new Vec3(-look.z, 0, look.x).scale(0.08), 700, 700);
            DinosaursMod.LOGGER.info("SHOTS devil at {} in {}", at, biome);
        }
    }

    /** The time of day in ticks, 0 at sunrise-and-a-bit (vanilla's morning) to 24000. */
    private static long time(ClientLevel level) {
        return Math.floorMod(level.getOverworldClockTime(), 24000L);
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            devil = null;
            drips = 0;
            return;
        }
        if (mc.isPaused() || level.dimension() != Level.OVERWORLD || !MoodConfig.moods()) {
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            biome = level.getBiome(mc.player.blockPosition()).unwrapKey().filter(key -> key.identifier().getNamespace().equals(DinosaursMod.MOD_ID))
                    .map(key -> key.identifier().getPath()).orElse("");
        }
        // After rain: the leaves drip for a minute or two.
        float rain = level.getRainLevel(1);
        if (rain > 0.3F) {
            wasRaining = true;
            drips = 0;
        } else if (wasRaining && rain < 0.05F) {
            wasRaining = false;
            drips = dripsFrom = 1200 + level.getRandom().nextInt(1200);
        }
        if (biome.isEmpty()) {
            devil = null;
            return;
        }
        RandomSource random = level.getRandom();
        BlockPos around = mc.player.blockPosition();
        long t = time(level);
        if (FOGGY.contains(biome)) {
            // first hour after sunrise (sunrise is about 23000), thickest just after the sun is up
            float morning = t >= 23000 ? (t - 23000) / 500F : t < 1200 ? 1 - Math.max(0, t - 400) / 800F : 0;
            float fog = Mth.clamp(morning, 0, 1) * (1 - rain);
            for (int i = 0; i < chance(random, fog * 1.4F); i++) {
                fog(level, around, random);
            }
        }
        if (HOT.contains(biome)) {
            dust = biome.equals("red_canyons") ? CANYON_DUST : BADLANDS_DUST;
            float noon = Mth.clamp(1 - Math.abs(t - 6000) / 1800F, 0, 1) * (1 - rain);
            for (int i = 0; i < chance(random, noon * 1.6F); i++) {
                shimmer(level, around, random);
            }
            if (devil == null && t > 1000 && t < 11000 && rain < 0.05F && random.nextInt(2400) == 0) {
                devil = newDevil(level, mc.player.position(), random, 20, 45);
            }
        }
        if (devil != null) {
            devil = whirl(level, devil, mc.player.position(), random);
        }
        // Ginkgo leaves let go of the odd yellow leaf.
        for (int i = 0; i < 6; i++) {
            BlockPos pos = around.offset(random.nextInt(25) - 12, random.nextInt(17) - 4, random.nextInt(25) - 12);
            if (level.getBlockState(pos).is(ModBlocks.GINKGO_LEAVES.get()) && level.getBlockState(pos.below()).isAir() && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.YELLOW_POPLAR_LEAVES, pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0, 0, 0);
            }
        }
        if (drips > 0) {
            drips--;
            if (DRIPPY.contains(biome)) {
                for (int i = 0; i < chance(random, 3F * drips / dripsFrom); i++) {
                    drip(level, around, random);
                }
            }
        }
    }

    /** How many to make this tick for a wanted rate: the whole part, and the rest as a chance. */
    private static int chance(RandomSource random, float rate) {
        return rate <= 0 ? 0 : (int) rate + (random.nextFloat() < rate % 1 ? 1 : 0);
    }

    /** Fog lies only in low places, 10 to 30 blocks off: by water, below the player, or lower than the land round about. */
    private static void fog(ClientLevel level, BlockPos around, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        double far = 10 + random.nextDouble() * 20;
        int x = (int) Math.floor(around.getX() + Math.cos(angle) * far);
        int z = (int) Math.floor(around.getZ() + Math.sin(angle) * far);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(top - around.getY()) > 24) {
            return;
        }
        boolean low = level.getFluidState(new BlockPos(x, top - 1, z)).is(FluidTags.WATER) || top <= around.getY() - 3;
        if (!low) {
            int sum = 0;
            for (int k = 0; k < 4; k++) {
                sum += level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + (k < 2 ? (k == 0 ? 20 : -20) : 0), z + (k >= 2 ? (k == 2 ? 20 : -20) : 0));
            }
            low = top <= sum / 4F - 2;
        }
        if (low) {
            level.addParticle(SkyLife.GROUND_FOG.get(), x + random.nextDouble(), top + 0.3 + random.nextDouble() * 1.4, z + random.nextDouble(), 0, 0, 0);
        }
    }

    /** Over bare hot ground some way off, where the waver shows against what lies behind it. */
    private static void shimmer(ClientLevel level, BlockPos around, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        double far = 8 + random.nextDouble() * 26;
        int x = (int) Math.floor(around.getX() + Math.cos(angle) * far);
        int z = (int) Math.floor(around.getZ() + Math.sin(angle) * far);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (Math.abs(top - around.getY()) > 16 || !level.getFluidState(new BlockPos(x, top - 1, z)).isEmpty() || !level.canSeeSky(new BlockPos(x, top, z))) {
            return;
        }
        level.addParticle(SkyLife.SHIMMER.get(), x + random.nextDouble(), top + 0.3 + random.nextDouble() * 0.9, z + random.nextDouble(), 0, 0, 0);
    }

    private static Devil newDevil(ClientLevel level, Vec3 player, RandomSource random, double near, double far) {
        double angle = random.nextDouble() * Math.PI * 2;
        double out = near + random.nextDouble() * (far - near);
        Vec3 at = player.add(Math.cos(angle) * out, 0, Math.sin(angle) * out);
        // it crosses in front of the player rather than coming straight at them
        Vec3 across = new Vec3(-Math.sin(angle), 0, Math.cos(angle)).scale(random.nextBoolean() ? 1 : -1);
        int life = 500 + random.nextInt(300);
        return new Devil(at, across.scale(0.07 + random.nextDouble() * 0.05), life, life);
    }

    /** One tick of a dust devil: it wanders on, lifts dust in a turning column, and dies down at the end. */
    private static Devil whirl(ClientLevel level, Devil d, Vec3 player, RandomSource random) {
        if (d.left <= 0 || d.at.distanceToSqr(player) > 80 * 80) {
            return null;
        }
        Vec3 heading = d.heading.yRot((random.nextFloat() - 0.5F) * 0.06F);
        Vec3 at = d.at.add(heading);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
        if (!level.getFluidState(new BlockPos(Mth.floor(at.x), ground - 1, Mth.floor(at.z))).isEmpty()) {
            return null;     // it dies on water
        }
        at = new Vec3(at.x, ground, at.z);
        float age = d.life - d.left;
        float strength = Math.min(1, age / 60F) * Math.min(1, d.left / 80F);
        float spin = level.getGameTime() * 0.55F;
        double tall = 4 + 6 * strength;
        for (int k = 0; k < chance(random, 6 * strength); k++) {
            double h = random.nextDouble() * tall;
            double r = 0.25 + h * 0.16;
            double a = spin + random.nextDouble() * Math.PI * 2;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            level.addParticle(SkyLife.DUST.get(), at.x + cos * r, at.y + h, at.z + sin * r,
                    -sin * 0.22 * r + heading.x, 0.05 + random.nextDouble() * 0.04, cos * 0.22 * r + heading.z);
        }
        if (random.nextInt(3) == 0) {
            // a skirt of dust round its foot
            double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(SkyLife.DUST.get(), at.x + Math.cos(a) * 0.8, at.y + 0.1, at.z + Math.sin(a) * 0.8, Math.cos(a) * 0.05, 0.01, Math.sin(a) * 0.05);
        }
        return new Devil(at, heading, d.life, d.left - 1);
    }

    /** A drop from the underside of a leaf block with air below it. */
    private static void drip(ClientLevel level, BlockPos around, RandomSource random) {
        int x = around.getX() + random.nextInt(21) - 10;
        int z = around.getZ() + random.nextInt(21) - 10;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (top - around.getY() > 20) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top - 1, z);
        for (int k = 0; k < 8; k++, pos.move(0, -1, 0)) {
            if (level.getBlockState(pos).getBlock() instanceof LeavesBlock && level.getBlockState(pos.below()).isAir()) {
                level.addParticle(ParticleTypes.DRIPPING_WATER, x + 0.15 + random.nextDouble() * 0.7, pos.getY() - 0.05, z + 0.15 + random.nextDouble() * 0.7, 0, 0, 0);
                return;
            }
        }
    }
}
