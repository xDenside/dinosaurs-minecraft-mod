package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DinosaursMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DINOSAURS = TABS.register("dinosaurs",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + DinosaursMod.MOD_ID))
                    .icon(() -> ModItems.SPAWN_EGGS.get(Species.TYRANNOSAURUS).get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        ModItems.all().forEach(item -> output.accept(item.get()));
                        com.xdenside.dinosaurs.ranch.Ranch.items().forEach(item -> output.accept(item.get()));
                        com.xdenside.dinosaurs.race.Races.items().forEach(item -> output.accept(item.get()));
                        com.xdenside.dinosaurs.camera.Camera.items().forEach(item -> output.accept(item.get()));
                        com.xdenside.dinosaurs.life.sky.SkyLife.items().forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
