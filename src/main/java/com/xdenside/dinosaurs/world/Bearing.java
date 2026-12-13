package com.xdenside.dinosaurs.world;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Tells players which way something lies. */
public final class Bearing {
    private static final String[] WAYS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    private Bearing() {}

    public static Component way(double x, double z, BlockPos to) {
        double yaw = Math.toDegrees(Math.atan2(-(to.getX() + 0.5 - x), to.getZ() + 0.5 - z));
        return Component.translatable("bond.dinosaurs.way." + WAYS[Math.floorMod(Math.round((float) yaw / 45), 8)]);
    }

    public static int distance(double x, double z, BlockPos to) {
        return (int) Math.round(Math.hypot(to.getX() + 0.5 - x, to.getZ() + 0.5 - z));
    }
}
