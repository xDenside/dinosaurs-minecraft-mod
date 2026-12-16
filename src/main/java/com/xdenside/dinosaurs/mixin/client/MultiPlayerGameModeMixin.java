package com.xdenside.dinosaurs.mixin.client;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every rideable animal can carry something of its own (saddlebags, the Brachiosaurus' deck chest), so they all say they
 * have an inventory. A rider on one that has nothing to open gets their own inventory from the key, as on foot.
 */
@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
    @Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
    private void dinosaurs$onlyWithSomethingToOpen(CallbackInfoReturnable<Boolean> result) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof CompanionEntity dino && !dino.hasCustomInventory()) {
            result.setReturnValue(false);
        }
    }
}
