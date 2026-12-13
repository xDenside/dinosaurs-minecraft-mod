package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Prehistoric blocks (woods, leaves, volcanic rock, mud, amber, fossil ores) are registered here from Phase 1.
 * Group them by region in nested classes or separate files once the list grows.
 */
public final class ModBlocks {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DinosaursMod.MOD_ID);

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
