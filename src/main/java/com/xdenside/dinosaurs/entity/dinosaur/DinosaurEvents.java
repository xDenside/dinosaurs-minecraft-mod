package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Mod-bus listeners that apply to every registered species. */
public final class DinosaurEvents {
    private DinosaurEvents() {}

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        ModEntities.DINOSAURS.forEach((species, type) ->
                event.put(type.get(), DinosaurEntity.createAttributes(species).build()));
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        ModEntities.DINOSAURS.values().forEach(type ->
                event.register(type.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
