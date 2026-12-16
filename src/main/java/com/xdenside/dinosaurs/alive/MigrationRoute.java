package com.xdenside.dinosaurs.alive;

import net.minecraft.world.phys.Vec3;

/**
 * A migration's straight way across the land, worked out on the flat (y is ignored): it passes a watcher {@code side} blocks off
 * to one side at its nearest, and runs {@code before} blocks up to that point and {@code after} beyond it. Plain maths, so a test
 * can check it without a world. (sx, sz) is where the first animal starts, (ex, ez) where the line is going.
 */
public record MigrationRoute(double sx, double sz, double ex, double ez) {
    /** Between two animals in the line, nose to tail and a little room; calves walk closer behind. */
    public static final double SPACING = 13;
    public static final double CALF_SPACING = 8;

    /** The route that passes the watcher at (x, z) heading the way {@code yaw} (degrees, as entities turn) at {@code side} blocks. */
    public static MigrationRoute past(double x, double z, float yaw, double side, double before, double after) {
        Vec3 along = along(yaw);
        Vec3 across = new Vec3(-along.z, 0, along.x);
        double cx = x + across.x * side;
        double cz = z + across.z * side;
        return new MigrationRoute(cx - along.x * before, cz - along.z * before, cx + along.x * after, cz + along.z * after);
    }

    /** Exact, unlike the game's table-based sine. */
    private static Vec3 along(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    public double length() {
        return Math.hypot(ex - sx, ez - sz);
    }

    /** Unit vector along the way. */
    public Vec3 direction() {
        double length = Math.max(1e-6, length());
        return new Vec3((ex - sx) / length, 0, (ez - sz) / length);
    }

    /** Heading in degrees, as entities turn. */
    public float yaw() {
        Vec3 d = direction();
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    /** The point this far along the way (may be before the start or past the end). */
    public Vec3 at(double along) {
        Vec3 d = direction();
        return new Vec3(sx + d.x * along, 0, sz + d.z * along);
    }

    /** How far along the way a place is. */
    public double progress(double x, double z) {
        Vec3 d = direction();
        return (x - sx) * d.x + (z - sz) * d.z;
    }

    /** How far off the line a place is, either side. */
    public double offLine(double x, double z) {
        Vec3 d = direction();
        return Math.abs((x - sx) * d.z - (z - sz) * d.x);
    }

    /** Where the n-th animal of the line starts: one behind the other, back from the start. */
    public Vec3 slot(int n, boolean[] calves) {
        double back = 0;
        for (int i = 1; i <= n; i++) {
            back += calves[i] || calves[i - 1] ? CALF_SPACING : SPACING;
        }
        return at(-back);
    }
}
