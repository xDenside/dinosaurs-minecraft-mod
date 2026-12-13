package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Plays only the footfalls that can be heard. The game gives every sound one of 247 slots even when it is far out of
 * earshot, so a few walking herds would silence everything else.
 */
public final class Footsteps {
    /** Steps that may start at once, and how many come back each tick (8 a second). */
    private static final float MOST = 6;
    private static final float PER_TICK = 0.4F;
    private static float left = MOST;

    private Footsteps() {}

    private static void play(HeavyDinosaurEntity dino, SoundEvent sound, float volume, float pitch) {
        double distance = Minecraft.getInstance().gameRenderer.mainCamera().position().distanceTo(dino.position());
        float near = 1 - (float) distance / sound.getRange(volume);
        // Far steps stop first when a herd uses the steps up, so the closest animals are always heard.
        if (near < 0.04F || left < 1 + (1 - near) * MOST * 0.6F) {
            return;
        }
        left--;
        dino.level().playLocalSound(dino.getX(), dino.getY(), dino.getZ(), sound, dino.getSoundSource(), volume, pitch, false);
    }

    public static void register() {
        HeavyDinosaurEntity.stepper = Footsteps::play;
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> left = Mth.clamp(left + PER_TICK, 0, MOST));
    }
}
