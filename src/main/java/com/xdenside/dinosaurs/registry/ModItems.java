package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DinosaursMod.MOD_ID);

    private static final Map<DinosaurSpecies, DeferredItem<SpawnEggItem>> EGGS = new LinkedHashMap<>();
    /** A spawn egg per species, generated from the species list. */
    public static final Map<DinosaurSpecies, DeferredItem<SpawnEggItem>> SPAWN_EGGS = Collections.unmodifiableMap(EGGS);

    static {
        ModEntities.DINOSAURS.forEach((species, type) -> EGGS.put(species,
                ITEMS.registerItem(species.id() + "_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(type.get())))));
    }

    private ModItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
