package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** You feel a T. rex before you see it. Follows the game's own "Distortion Effects" accessibility slider. */
public final class CameraShake {
    private static float power;
    private static float powerOld;

    private CameraShake() {}

    static void add(HeavyDinosaurEntity.Shake shake) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            float near = 1 - Mth.clamp((float) player.position().distanceTo(shake.at()) / shake.range(), 0, 1);
            power = Math.min(1, Math.max(power, near * near * shake.strength()));
        }
    }

    public static void register() {
        HeavyDinosaurEntity.shaker = CameraShake::add;
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            powerOld = power;
            power *= 0.84F;
        });
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeCameraAngles.class, event -> {
            Minecraft mc = Minecraft.getInstance();
            float now = Mth.lerp((float) event.getPartialTick(), powerOld, power) * mc.options.screenEffectScale().get().floatValue();
            if (now > 0.005F && mc.player != null) {
                float t = mc.player.tickCount + (float) event.getPartialTick();
                event.setPitch(event.getPitch() + Mth.sin(t * 2.1F) * now * 1.3F);
                event.setRoll(event.getRoll() + Mth.sin(t * 1.7F + 1) * now * 1.1F);
            }
        });
    }
}
