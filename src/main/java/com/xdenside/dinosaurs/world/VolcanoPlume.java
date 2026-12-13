package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.registry.ModParticles;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Smoke over every volcano in sight. Sent from the server because only it knows where the craters are. */
public final class VolcanoPlume {
    private static final int EVERY = 6;
    private static final double SIGHT = 420;

    private VolcanoPlume() {}

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 0 || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        DeltaTerrain terrain = DeltaWorld.terrain(level);
        for (ServerPlayer player : level.players()) {
            for (DeltaTerrain.Crater c : terrain.cratersNear(player.getX(), player.getZ(), SIGHT)) {
                // Count 0 makes the three "spread" numbers the speed of one single puff.
                level.sendParticles(player, ModParticles.VOLCANO_SMOKE.get(), true, true,
                        c.x() + (level.getRandom().nextDouble() - 0.5) * 13, c.y() + 3, c.z() + (level.getRandom().nextDouble() - 0.5) * 13,
                        0, 0.085, 0.15, 0.04, 1);
            }
        }
    }
}
