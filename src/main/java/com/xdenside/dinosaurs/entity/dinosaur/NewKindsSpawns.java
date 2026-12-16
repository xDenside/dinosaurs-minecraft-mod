package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Extra spawn rules on top of the common ones: Troodons come out only at night, the Carnotaurus is as rare as any hunter. */
public final class NewKindsSpawns {
    private NewKindsSpawns() {}

    public static void register(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.DINOSAURS.get(Species.TROODON).get(), NewKindsSpawns::night, RegisterSpawnPlacementsEvent.Operation.AND);
        event.register(ModEntities.DINOSAURS.get(Species.CARNOTAURUS).get(), NewKindsSpawns::rare, RegisterSpawnPlacementsEvent.Operation.AND);
    }

    private static boolean natural(EntitySpawnReason reason) {
        return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
    }

    private static boolean night(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return !natural(reason) || !level.getLevel().isBrightOutside();
    }

    private static boolean rare(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return !natural(reason) || pos.distToCenterSqr(0, pos.getY(), 0) > 90 * 90 && random.nextInt(3) == 0;
    }
}
