package com.xdenside.dinosaurs;

import com.mojang.logging.LogUtils;
import com.xdenside.dinosaurs.config.DinoConfig;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEvents;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModCreativeTabs;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.registry.ModItems;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Entry point. Keep this class thin: it only wires the registries and event listeners together.
 * Content lives in {@code registry}, behavior in {@code entity}, world generation mostly in data files.
 */
@Mod(DinosaursMod.MOD_ID)
public final class DinosaursMod {
    public static final String MOD_ID = "dinosaurs";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DinosaursMod(IEventBus modBus, ModContainer container) {
        ModBlocks.register(modBus);
        ModEntities.register(modBus);
        ModItems.register(modBus);
        ModCreativeTabs.register(modBus);

        modBus.addListener(DinosaurEvents::registerAttributes);
        modBus.addListener(DinosaurEvents::registerSpawnPlacements);

        // Synced: the world host's toggles apply to both players.
        container.registerConfig(ModConfig.Type.SYNCED, DinoConfig.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
