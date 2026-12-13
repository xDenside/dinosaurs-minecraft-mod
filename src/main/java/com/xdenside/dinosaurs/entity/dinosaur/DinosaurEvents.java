package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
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
        ModEntities.DINOSAURS.forEach((species, type) ->
                event.register(type.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        species.behaviorClass() == BehaviorClass.APEX_PREDATOR || species.behaviorClass() == BehaviorClass.PACK_HUNTER
                                ? DinosaurEvents::hunterMaySpawn : Mob::checkMobSpawnRules,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    /** Hunters are rare, keep away from a T. rex and never start on top of new players. */
    private static boolean hunterMaySpawn(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                        BlockPos pos, RandomSource random) {
        if (!Mob.checkMobSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        if (EntitySpawnReason.isSpawner(reason) || reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
            return true;
        }
        if (pos.distToCenterSqr(0, pos.getY(), 0) < 90 * 90 || random.nextInt(5) != 0) {
            return false;
        }
        return !(level instanceof ServerLevel world)
                || world.getEntitiesOfClass(ApexPredatorEntity.class, new AABB(pos).inflate(110), rex -> !rex.isTame()).isEmpty();
    }
}
