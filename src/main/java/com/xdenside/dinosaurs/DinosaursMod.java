package com.xdenside.dinosaurs;

import com.xdenside.dinosaurs.config.DinoConfig;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEvents;
import com.xdenside.dinosaurs.entity.dinosaur.MountEntity;
import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.network.JournalSync;
import com.xdenside.dinosaurs.network.NameDinosaur;
import com.xdenside.dinosaurs.network.RideAttack;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModCreativeTabs;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.registry.ModParticles;
import com.xdenside.dinosaurs.registry.ModSounds;
import com.xdenside.dinosaurs.survival.Warmth;
import com.xdenside.dinosaurs.test.CompanionTests;
import com.xdenside.dinosaurs.tool.ToolKit;
import com.xdenside.dinosaurs.world.ModWorldgen;
import com.xdenside.dinosaurs.world.SpawnVista;
import com.xdenside.dinosaurs.world.VolcanoPlume;
import com.xdenside.dinosaurs.world.Wildlife;
import com.xdenside.dinosaurs.world.site.Sites;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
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
        ModParticles.register(modBus);
        ModEntities.register(modBus);
        com.xdenside.dinosaurs.registry.ModEffects.register(modBus);
        ModItems.register(modBus);
        ModSounds.register(modBus);
        ModCreativeTabs.register(modBus);
        ModWorldgen.register(modBus);
        Warmth.register(modBus);

        modBus.addListener(DinosaurEvents::registerAttributes);
        modBus.addListener(DinosaurEvents::registerSpawnPlacements);
        modBus.addListener(com.xdenside.dinosaurs.entity.dinosaur.NewKindsSpawns::register);

        CompanionTests.register(modBus);
        com.xdenside.dinosaurs.test.DigTests.register(modBus);
        com.xdenside.dinosaurs.test.RaceTests.register(modBus);
        com.xdenside.dinosaurs.test.NewKindsTests.register(modBus);
        com.xdenside.dinosaurs.test.MoreKindsTests.register(modBus);
        com.xdenside.dinosaurs.ranch.Ranch.register(modBus);
        com.xdenside.dinosaurs.race.Races.register(modBus);
        com.xdenside.dinosaurs.camera.Camera.register(modBus);
        com.xdenside.dinosaurs.test.CraftTests.register(modBus);
        com.xdenside.dinosaurs.test.LifeTests.register(modBus);
        com.xdenside.dinosaurs.life.Life.register(modBus);
        com.xdenside.dinosaurs.alive.Alive.register(modBus);
        com.xdenside.dinosaurs.test.AliveTests.register(modBus);
        com.xdenside.dinosaurs.life.sky.SkyLife.register(modBus);
        com.xdenside.dinosaurs.test.SkyTests.register(modBus);
        modBus.addListener(RideAttack::register);
        modBus.addListener(JournalSync::register);
        modBus.addListener(NameDinosaur::register);

        NeoForge.EVENT_BUS.addListener(SpawnVista::onCreateSpawn);
        NeoForge.EVENT_BUS.addListener(SpawnVista::onServerStarted);
        NeoForge.EVENT_BUS.addListener(Wildlife::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(Wildlife::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Wildlife::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Sites::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(Sites::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Sites::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(com.xdenside.dinosaurs.fossil.FossilMaps::onLevelTick);
        NeoForge.EVENT_BUS.addListener(VolcanoPlume::onLevelTick);
        NeoForge.EVENT_BUS.addListener(MountEntity::shelterRiders);
        NeoForge.EVENT_BUS.addListener(ToolKit::onDrops);
        NeoForge.EVENT_BUS.addListener(Warmth::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(FieldJournal::onLogin);
        NeoForge.EVENT_BUS.addListener(FieldJournal::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.xdenside.dinosaurs.world.Storms::onJoin);
        NeoForge.EVENT_BUS.addListener(com.xdenside.dinosaurs.world.Flood::onLevelTick);
        NeoForge.EVENT_BUS.addListener(com.xdenside.dinosaurs.world.Flood::onStopping);

        // Synced: the world host's toggles apply to both players.
        container.registerConfig(ModConfig.Type.SYNCED, DinoConfig.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
