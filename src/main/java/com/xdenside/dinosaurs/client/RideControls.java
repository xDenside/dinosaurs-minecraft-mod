package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.network.RideAttack;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

/** In the saddle the attack key belongs to the animal, unless the rider holds something to fight or dig with. */
public final class RideControls {
    private RideControls() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, event -> {
            var player = Minecraft.getInstance().player;
            if (event.isAttack() && player != null && player.getControlledVehicle() instanceof CompanionEntity
                    && !player.getMainHandItem().has(net.minecraft.core.component.DataComponents.TOOL)
                    && !player.getMainHandItem().has(net.minecraft.core.component.DataComponents.WEAPON)) {
                ClientPacketDistributor.sendToServer(RideAttack.INSTANCE);
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        });
    }
}
