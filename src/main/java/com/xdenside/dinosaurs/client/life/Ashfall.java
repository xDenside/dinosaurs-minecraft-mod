package com.xdenside.dinosaurs.client.life;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.life.Eruption;
import com.xdenside.dinosaurs.life.EruptionSync;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * An eruption as the player feels it: ash drifting down, the air going grey-brown and close, the ground rolling now and
 * then. All of it fades with distance from the crater (full within 120 blocks, nothing past 400) and in and out with the
 * eruption itself. The server says where and how long ({@link EruptionSync}).
 */
final class Ashfall {
    private static final double FULL = 120;
    private static final double NONE = 400;
    private static final float[] ASH = {0.34F, 0.31F, 0.29F};

    private static Vec3 crater;
    private static int left;
    private static float haze;
    private static float hazeOld;

    private Ashfall() {}

    static void receive(EruptionSync sync) {
        left = sync.left();
        crater = sync.left() > 0 ? new Vec3(sync.x(), sync.y(), sync.z()) : null;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeFogColor.class, event -> {
            float h = Mth.lerp((float) event.getPartialTick(), hazeOld, haze) * 0.75F;
            if (h > 0.001F) {
                event.setRed(Mth.lerp(h, event.getRed(), ASH[0]));
                event.setGreen(Mth.lerp(h, event.getGreen(), ASH[1]));
                event.setBlue(Mth.lerp(h, event.getBlue(), ASH[2]));
            }
        });
        NeoForge.EVENT_BUS.addListener(ViewportEvent.RenderFog.class, event -> {
            float h = Mth.lerp((float) event.getPartialTick(), hazeOld, haze);
            if (h > 0.001F && event.getType() == FogType.ATMOSPHERIC) {
                event.setFarPlaneDistance(Mth.lerp(h * 0.7F, event.getFarPlaneDistance(), Math.min(event.getFarPlaneDistance(), 72)));
                event.setNearPlaneDistance(Mth.lerp(h * 0.7F, event.getNearPlaneDistance(), Math.min(event.getNearPlaneDistance(), 6)));
            }
        });
    }

    private static void tick(Minecraft mc) {
        hazeOld = haze;
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            if (mc.level == null) {
                crater = null;
                haze = hazeOld = 0;
            }
            return;
        }
        float wanted = 0;
        if (crater != null && left > 0) {
            left--;
            int elapsed = Eruption.LENGTH - left;
            double far = Math.hypot(mc.player.getX() - crater.x, mc.player.getZ() - crater.z);
            float near = 1 - Mth.clamp((float) ((far - FULL) / (NONE - FULL)), 0, 1);
            float envelope = Math.min(1, elapsed / 300F) * Math.min(1, left / 300F);
            wanted = near * envelope;
            // The ground rolls when it wakes, and again each time it throws out more.
            int phase = elapsed % 450;
            if (phase < 70 && elapsed < Eruption.LENGTH - 300 && elapsed % 4 == 0) {
                float strength = 0.55F * (1 - phase / 70F);
                HeavyDinosaurEntity.shaker.accept(new HeavyDinosaurEntity.Shake(new Vec3(crater.x, mc.player.getY(), crater.z), strength, (float) NONE + 60));
            }
        } else {
            crater = null;
        }
        haze = Mth.approach(haze, wanted, 0.01F);
        if (haze > 0.02F) {
            fall(mc, mc.level.getRandom());
        }
    }

    /** Flakes round the camera: most dark grey, a few pale. */
    private static void fall(Minecraft mc, RandomSource random) {
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        int count = (int) (haze * 22) + (random.nextFloat() < haze * 22 % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double x = eye.x + (random.nextDouble() - 0.5) * 24;
            double y = eye.y + random.nextDouble() * 12 - 2;
            double z = eye.z + (random.nextDouble() - 0.5) * 24;
            mc.level.addParticle(random.nextInt(5) == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH, x, y, z, 0, -0.02, 0);
        }
    }
}
