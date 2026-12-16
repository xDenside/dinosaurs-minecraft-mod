package com.xdenside.dinosaurs.client.camera;

import com.xdenside.dinosaurs.camera.Camera;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Raising the field camera closes the view in, a little more the longer it is held, up to about three times. */
public final class CameraZoom {
    private CameraZoom() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ComputeFovModifierEvent.class, event -> {
            var player = event.getPlayer();
            if (player.isUsingItem() && player.getUseItem().is(Camera.FIELD_CAMERA.get())) {
                float held = Mth.clamp(player.getTicksUsingItem() / 12.0F, 0, 1);
                event.setNewFovModifier(event.getNewFovModifier() * Mth.lerp(held * held * (3 - 2 * held), 1.0F, 0.33F));
            }
        });
    }
}
