package com.xdenside.dinosaurs.mixin;

import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water over sinter is a hot spring: it never freezes, neither when the land is made nor later. There is no event for this. */
@Mixin(Biome.class)
abstract class BiomeMixin {
    @Inject(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", at = @At("RETURN"), cancellable = true)
    private void dinosaurs$hotSpringsStayOpen(LevelReader level, BlockPos pos, boolean checkNeighbors, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValue()) {
            for (int down = 1; down <= 3; down++) {
                if (level.getBlockState(pos.below(down)).is(ModBlocks.SINTER.get())) {
                    result.setReturnValue(false);
                    return;
                }
            }
        }
    }
}
