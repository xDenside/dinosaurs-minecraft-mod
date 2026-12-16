package com.xdenside.dinosaurs.world.delta;

/**
 * The shape of the Cretaceous Delta: a pure function of (seed, x, z), with no Minecraft classes, so it can be
 * previewed offline. Everything else (density, biomes, surface blocks, plants, spawn point) reads from here.
 *
 * <p>Every world opens on the same composition, turned to a random direction: a bluff at the origin, a braided
 * river below it, a table mountain on one side, rock towers on the other and a volcano on the far side.
 *
 * <p>Past that the land is free-form and built from big contrasts: wide flat lowlands, then walls. Table mountains rise
 * 70 to 150 blocks in two cliffs, rivers cut gorges through them, and rock towers stand in groups in front.
 *
 * <p>Two colder regions lie round cold poles, always in the same order: the Conifer Valleys first, with ridges, lakes and tall
 * forests, and inside them the Snowlands, with ice fields and frozen lakes. {@link #chill} says how deep in a place is.
 *
 * <p>Seas lie round sea poles the same way, on the far side from the cold: dunes and beaches, headlands that end in white
 * cliffs, sea stacks in the shallows, and past them open water 25 to 40 deep. {@link #brine} says how far out a place is.
 *
 * <p>Three warm far lands lie round middles of their own, 700 to 1500 blocks out: a river swamp towards the sea, volcanic badlands
 * past the first volcano and red canyons behind the start ({@link Land}). {@link #into} says how deep in a place is.
 */
public final class DeltaTerrain {
    public static final int SEA_LEVEL = 63;
    /** Distance from the spawn bluff to the first volcano: close enough to see at 16 chunks. */
    private static final double FIRST_VOLCANO_DISTANCE = 236;
    private static final double VOLCANO_CELL = 1150;

    public enum Zone { RIVER, FLATS, GROVE, JUNGLE, VOLCANO, TOWERS, HIGHLANDS, VALLEY, CONIFER, PEAKS, LAKE, SNOWFIELD, SNOW_WOOD, GLACIER, COAST, SEA, SWAMP, BADLANDS, CANYON;

        public boolean snowy() {
            return this == SNOWFIELD || this == SNOW_WOOD || this == GLACIER;
        }

        public boolean cold() {
            return ordinal() >= CONIFER.ordinal() && ordinal() <= GLACIER.ordinal();
        }

        /** Beaches, dunes, headlands, shallows and the open sea. */
        public boolean sea() {
            return this == COAST || this == SEA;
        }

        /** The river swamp, the volcanic badlands and the red canyons. */
        public boolean far() {
            return this == SWAMP || this == BADLANDS || this == CANYON;
        }
    }

    /** The warm far lands, each round a middle of its own. */
    public enum Land {
        SWAMP, BADLANDS, CANYON;

        public Zone zone() {
            return switch (this) {
                case SWAMP -> Zone.SWAMP;
                case BADLANDS -> Zone.BADLANDS;
                case CANYON -> Zone.CANYON;
            };
        }
    }

    /** One far land: its middle and how far it reaches. */
    private record Patch(Land land, double x, double z, double radius, int salt) {}

    /** @param lava    above 0 where lava lies on the surface
     *  @param shore   0 in the water, 1 well away from it
     *  @param volcano 0 outside, rising to 1 at the crater
     *  @param cliff   blocks from the nearest table mountain's edge: negative below it, positive on top
     *  @param chill   blocks past the border of the Conifer Valleys; the snow starts at {@link #SNOW_LINE}
     *  @param view    1 inside the spawn view, where tall trees would block it
     *  @param bed     in the far lands: standing water in the swamp, old lava flows in the badlands, the dry riverbed in the canyons */
    public record Sample(double height, Zone zone, double lava, double shore, double volcano, double view, double cliff, double chill, double bed) {}

    private record Volcano(double x, double z, double radius, double peak, double flowAngle, int salt) {}

    /**
     * A green bowl shut in by a ring of cliffs.
     *
     * @param radius from the middle to the crest of the ring
     * @param cleft  direction of the one narrow way through it
     */
    public record Valley(double x, double z, double radius, double rise, double cleft, int salt) {}

    /** The middle of a cold region, and how far the Conifer Valleys reach from it. */
    private record Pole(double x, double z, double radius) {}

    private static final double VALLEY_CELL = 1700;
    private static final double POLE_CELL = 6500;
    /** How wide the Conifer Valleys are before the snow. */
    public static final double SNOW_LINE = 700;

    private final long seed;
    private final double facingX;
    private final double facingZ;
    private final Volcano first;
    private final Valley firstValley;
    private final Pole firstPole;
    private final Pole firstSea;
    private static final double SEA_CELL = 9000;
    /** The first swamp, badlands and canyons, in the order of {@link Land}. */
    private final Patch[] firstLands;
    private static final double LAND_CELL = 4800;
    private final java.util.Map<Long, java.util.Optional<Patch>> farLands = new java.util.concurrent.ConcurrentHashMap<>();
    private final ThreadLocal<Memo> memo = ThreadLocal.withInitial(Memo::new);

    private static final class Memo {
        final long[] keys = new long[1024];
        final Sample[] values = new Sample[1024];
    }

    public DeltaTerrain(long seed) {
        this.seed = seed;
        double angle = unit(hash(1, 2, 99)) * Math.PI * 2;
        this.facingX = Math.cos(angle);
        this.facingZ = Math.sin(angle);
        this.first = new Volcano(facingX * FIRST_VOLCANO_DISTANCE, facingZ * FIRST_VOLCANO_DISTANCE, 146, 142, angle + Math.PI, 7);
        // To one side of the first view. The valley search below needs to know where the cold is, and keeps to the other side.
        double side = unit(hash(3, 4, 99)) < 0.5 ? 1 : -1;
        double north = angle + side * (1.35 + 0.35 * unit(hash(5, 6, 99)));
        this.firstPole = new Pole(Math.cos(north) * 2600, Math.sin(north) * 2600, 1700);
        // The sea lies on the other side of the view from the cold.
        double west = angle - side * (1.5 + 0.35 * unit(hash(7, 8, 99)));
        this.firstSea = new Pole(Math.cos(west) * 4700, Math.sin(west) * 4700, 3850);
        // The swamp between the start and the sea, the badlands past the first volcano, the canyons behind the start.
        double[][] lands = {{angle - side * 0.6, 1000, 360}, {angle + side * 0.35, 1150, 400}, {angle + Math.PI - side * 0.25, 1250, 400}};
        this.firstLands = new Patch[3];
        for (int i = 0; i < 3; i++) {
            double a = lands[i][0] + (unit(hash(i, 11, 99)) - 0.5) * 0.2;
            double far = lands[i][1] + (unit(hash(i, 12, 99)) - 0.5) * 120;
            firstLands[i] = new Patch(Land.values()[i], Math.cos(a) * far, Math.sin(a) * far, lands[i][2], 1210 + i * 20);
        }
        this.firstValley = firstValley(angle + Math.PI + side * 0.5);
    }

    /** Behind the first camp, away from the volcano; far enough that nobody sees it from the start. */
    private Valley firstValley(double behind) {
        Valley valley = null;
        for (int i = 0; i < 12; i++) {
            long h = hash(i, 5, 601);
            double angle = behind + (unit(h) - 0.5) * 2.4;
            double far = 560 + 110 * unit(mix(h + 1));
            valley = new Valley(Math.cos(angle) * far, Math.sin(angle) * far, 100, 70, wayIn(Math.cos(angle) * far, Math.sin(angle) * far, 100), 611);
            if (clearOfVolcanoes(valley)) {
                break;
            }
        }
        return valley;
    }

    /** The direction in which the land outside the ring is lowest and most level. */
    private double wayIn(double x, double z, double radius) {
        double best = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 40; i++) {
            double angle = i * Math.PI / 20;
            double rough = 0;
            double before = 69;
            for (double d = radius * 1.2; d < radius * 2.2; d += 5) {
                double h = compute(x + Math.cos(angle) * d, z + Math.sin(angle) * d, false).height();
                rough += Math.max(0, h - 71) * (d > radius * 1.45 ? 1 : 0.15) + Math.max(0, 63 - h) * 0.6 + Math.max(0, Math.abs(h - before) - 3) * 4;
                before = h;
            }
            if (rough < least) {
                least = rough;
                best = angle;
            }
        }
        return best;
    }

    private boolean clearOfVolcanoes(Valley valley) {
        return chill(valley.x, valley.z) < -valley.radius * 2.6 - 120 && brine(valley.x, valley.z) < -valley.radius * 2.6 - 300 && cratersNear(valley.x, valley.z, valley.radius * 1.9 + 320).isEmpty()
                && reach(valley.x, valley.z, true) < -valley.radius * 2.6 - 150;
    }

    /** The valley whose ring covers this column, or null. */
    public Valley valleyAt(double x, double z) {
        if (Math.hypot(x - firstValley.x, z - firstValley.z) < firstValley.radius * 2.6) {
            return firstValley;
        }
        Valley valley = valleyIn((int) Math.floor(x / VALLEY_CELL), (int) Math.floor(z / VALLEY_CELL));
        return valley != null && Math.hypot(x - valley.x, z - valley.z) < valley.radius * 2.6 ? valley : null;
    }

    /** The closest valley; there is always the first one. */
    public Valley nearestValley(double x, double z) {
        Valley best = firstValley;
        int cx = (int) Math.floor(x / VALLEY_CELL);
        int cz = (int) Math.floor(z / VALLEY_CELL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                Valley valley = valleyIn(cx + i, cz + j);
                if (valley != null && Math.hypot(x - valley.x, z - valley.z) < Math.hypot(x - best.x, z - best.z)) {
                    best = valley;
                }
            }
        }
        return best;
    }

    /** The whole ring lies inside its cell, so a column only has to ask about its own. */
    private final java.util.Map<Long, java.util.Optional<Valley>> valleys = new java.util.concurrent.ConcurrentHashMap<>();

    private Valley valleyIn(int cellX, int cellZ) {
        return valleys.computeIfAbsent(((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL), key -> {
            long h = hash(cellX, cellZ, 602);
            double x = (cellX + 0.2 + 0.6 * unit(mix(h + 1))) * VALLEY_CELL;
            double z = (cellZ + 0.2 + 0.6 * unit(mix(h + 2))) * VALLEY_CELL;
            if (unit(h) >= 0.6 || Math.hypot(x, z) <= 1100) {
                return java.util.Optional.empty();
            }
            double radius = 92 + 26 * unit(mix(h + 3));
            Valley valley = new Valley(x, z, radius, 62 + 18 * unit(mix(h + 4)), wayIn(x, z, radius), 620 + (int) (h & 63));
            return clearOfVolcanoes(valley) ? java.util.Optional.of(valley) : java.util.Optional.empty();
        }).orElse(null);
    }

    /** The direction of the crack at this distance from the middle. */
    public static double crack(Valley valley, double d) {
        return valley.cleft + (7 * Math.sin(d / 11.0) + 3 * Math.sin(d / 4.7 + 1)) / d;
    }

    /** 0 in the middle of a valley, 1 on the crest of its ring; the ring is not quite round. */
    public double ring(Valley valley, double x, double z) {
        double dx = x - valley.x + 34 * noise(x / 74, z / 74, valley.salt) + 11 * noise(x / 27, z / 27, valley.salt + 5);
        double dz = z - valley.z + 34 * noise(x / 74, z / 74, valley.salt + 6) + 11 * noise(x / 27, z / 27, valley.salt + 7);
        // longer than it is wide, at a slant to the way in
        double c = Math.cos(valley.cleft + 0.9);
        double s = Math.sin(valley.cleft + 0.9);
        return Math.hypot((dx * c + dz * s) * 0.84, (dz * c - dx * s) * 1.2) / valley.radius + noise(x / 12, z / 12, valley.salt + 1) * 0.02;
    }

    /** Blocks past the border of the cold, wandering; far below 0 in the warm land. */
    public double chill(double x, double z) {
        double best = firstPole.radius - Math.hypot(x - firstPole.x, z - firstPole.z);
        int cx = (int) Math.floor(x / POLE_CELL);
        int cz = (int) Math.floor(z / POLE_CELL);
        long h = hash(cx, cz, 901);
        double px = (cx + 0.36 + 0.28 * unit(mix(h + 1))) * POLE_CELL;
        double pz = (cz + 0.36 + 0.28 * unit(mix(h + 2))) * POLE_CELL;
        double radius = 1350 + 600 * unit(mix(h + 3));
        if (unit(h) < 0.75 && Math.hypot(px, pz) > radius + 1400) {
            best = Math.max(best, radius - Math.hypot(x - px, z - pz));
        }
        return best < -1000 ? best : best + 230 * noise(x / 800, z / 800, 901) + 100 * noise(x / 330, z / 330, 902) + 34 * noise(x / 96, z / 96, 903);
    }

    /** Blocks past the coastline towards the open sea, wandering; far below 0 inland. */
    public double brine(double x, double z) {
        double best = firstSea.radius - Math.hypot(x - firstSea.x, z - firstSea.z);
        int cx = (int) Math.floor(x / SEA_CELL);
        int cz = (int) Math.floor(z / SEA_CELL);
        long h = hash(cx, cz, 961);
        double px = (cx + 0.36 + 0.28 * unit(mix(h + 1))) * SEA_CELL;
        double pz = (cz + 0.36 + 0.28 * unit(mix(h + 2))) * SEA_CELL;
        double radius = 2000 + 1000 * unit(mix(h + 3));
        if (unit(h) < 0.5 && Math.hypot(px, pz) > radius + 1500) {
            best = Math.max(best, radius - Math.hypot(x - px, z - pz));
        }
        // Bays and headlands at every scale, so the coast never runs straight for long.
        if (best < -1500) {
            return best;
        }
        best += 430 * noise(x / 1400, z / 1400, 960) + 240 * noise(x / 620, z / 620, 962) + 110 * noise(x / 240, z / 240, 963)
                + 40 * noise(x / 90, z / 90, 964) + 12 * noise(x / 31, z / 31, 965);
        // the sea gives way to the cold: there is always land between them
        double chill = chill(x, z);
        return chill < -1400 ? best : Math.min(best, -chill - 450);
    }

    /** The middle of the closest sea, {x, z}. */
    public double[] firstSea() {
        return new double[]{firstSea.x, firstSea.z};
    }

    /** Where the first coast lies, seen from the start: {x, z} on the beach, roughly. */
    public double[] firstShore() {
        double share = (Math.hypot(firstSea.x, firstSea.z) - firstSea.radius) / Math.hypot(firstSea.x, firstSea.z);
        return new double[]{firstSea.x * share, firstSea.z * share};
    }

    /** Deep water, out past the shallows. */
    public boolean openSea(int x, int z) {
        return sample(x, z).zone() == Zone.SEA;
    }

    /** Beach, dune, headland or shallows. */
    public boolean coast(int x, int z) {
        return sample(x, z).zone() == Zone.COAST;
    }

    /** The middle of the closest cold region, {x, z}. */
    public double[] firstSnow() {
        return new double[]{firstPole.x, firstPole.z};
    }

    /** Where the first cold border lies, seen from the start: {x, z} a little way into the forest. */
    public double[] firstForest() {
        double share = (Math.hypot(firstPole.x, firstPole.z) - firstPole.radius + 130) / Math.hypot(firstPole.x, firstPole.z);
        return new double[]{firstPole.x * share, firstPole.z * share};
    }

    /** The middle of the first land of that kind, {x, z}. */
    public double[] firstLand(Land land) {
        Patch p = firstLands[land.ordinal()];
        return new double[]{p.x, p.z};
    }

    /** Where the first land of that kind begins, seen from the start: {x, z} a little way past its border. */
    public double[] firstLandEdge(Land land) {
        Patch p = firstLands[land.ordinal()];
        double share = (Math.hypot(p.x, p.z) - p.radius + 90) / Math.hypot(p.x, p.z);
        return new double[]{p.x * share, p.z * share};
    }

    /** The far land closest to this column (the first three, or one further out in its own cell), or null. */
    private Patch patchNear(double x, double z) {
        Patch best = null;
        double most = -1e9;
        for (Patch p : firstLands) {
            double d = p.radius - Math.hypot(x - p.x, z - p.z);
            if (d > most) {
                most = d;
                best = p;
            }
        }
        Patch far = farLand((int) Math.floor(x / LAND_CELL), (int) Math.floor(z / LAND_CELL));
        return far != null && far.radius - Math.hypot(x - far.x, z - far.z) > most ? far : best;
    }

    /** Blocks past the border of the next closest of the first lands, so that two of them never meet. */
    private double other(Patch near, double x, double z) {
        double most = -1e9;
        for (Patch p : firstLands) {
            if (p != near) {
                most = Math.max(most, p.radius - Math.hypot(x - p.x, z - p.z));
            }
        }
        return most;
    }

    /** Blocks past the border of the nearest far land, without its wander; with badlands false the badlands do not count. */
    private double reach(double x, double z, boolean badlands) {
        double most = -1e9;
        for (Patch p : firstLands) {
            if (badlands || p.land != Land.BADLANDS) {
                most = Math.max(most, p.radius - Math.hypot(x - p.x, z - p.z));
            }
        }
        return most;
    }

    /** Further far lands, one at most in each big cell, well away from the start, the cold, the sea and the first three. */
    private Patch farLand(int cellX, int cellZ) {
        return farLands.computeIfAbsent(((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL), key -> {
            long h = hash(cellX, cellZ, 1270);
            double x = (cellX + 0.3 + 0.4 * unit(mix(h + 1))) * LAND_CELL;
            double z = (cellZ + 0.3 + 0.4 * unit(mix(h + 2))) * LAND_CELL;
            double radius = 360 + 160 * unit(mix(h + 3));
            if (unit(h) > 0.5 || Math.hypot(x, z) < 2800 || reach(x, z, true) > -radius - 700 || chill(x, z) > -radius - 700 || brine(x, z) > -radius - 600) {
                return java.util.Optional.empty();
            }
            return java.util.Optional.of(new Patch(Land.values()[(int) (unit(mix(h + 4)) * 3)], x, z, radius, 1300 + (int) (h & 63) * 7));
        }).orElse(null);
    }

    /** Blocks past the border of that land, wandering. The cold and the sea come first: the swamp runs almost to the dunes, the others keep further off. */
    private double into(Patch p, double x, double z, double chill, double brine) {
        double d = p.radius - Math.hypot(x - p.x, z - p.z);
        if (d < -600) {
            return d;
        }
        d += 130 * noise(x / 430, z / 430, p.salt) + 60 * noise(x / 170, z / 170, p.salt + 1) + 24 * noise(x / 60, z / 60, p.salt + 2) + 8 * noise(x / 21, z / 21, p.salt + 3);
        return Math.min(Math.min(d, -other(p, x, z) - 260), Math.min(-chill - 350, p.land == Land.SWAMP ? -brine - 150 : -brine - 400));
    }

    /** Direction from the spawn bluff towards the volcano. */
    public double facingX() { return facingX; }
    public double facingZ() { return facingZ; }

    public Sample sample(int x, int z) {
        Memo m = memo.get();
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        int slot = (x & 31) << 5 | (z & 31);
        Sample cached = m.values[slot];
        if (cached != null && m.keys[slot] == key) {
            return cached;
        }
        Sample s = compute(x, z, true);
        m.keys[slot] = key;
        m.values[slot] = s;
        return s;
    }

    public double slope(int x, int z) {
        double dx = sample(x + 1, z).height() - sample(x - 1, z).height();
        double dz = sample(x, z + 1).height() - sample(x, z - 1).height();
        return Math.sqrt(dx * dx + dz * dz) / 2;
    }

    /** @param valleys false for the land as it would be without any hidden valley */
    private Sample compute(double x, double z, boolean valleys) {
        // Spawn-view coordinates: u runs from the bluff to the volcano, v across it.
        double u = x * facingX + z * facingZ;
        double v = -x * facingZ + z * facingX;
        double fromOrigin = Math.sqrt(x * x + z * z);
        double valley = (1 - smooth(120, 230, Math.abs(v))) * smooth(-10, 30, u) * (1 - smooth(260, 380, u));

        // Gentle floodplain with low terraces.
        double h = 67.5 + 3.2 * fbm(x, z, 150, 3, 11) + 1.1 * noise(x / 23, z / 23, 12) + 1.0 * noise(x / 8, z / 8, 13) + 0.65 * noise(x / 3.7, z / 3.7, 14);

        // Table mountains. 'cliff' is the distance to their edge, so the walls stay steep however the noise bends.
        double staged = 1 - smooth(210, 360, fromOrigin);
        double cliff = tableEdge(x, z);
        if (staged > 0) {
            // Left of the first view: a wall that runs towards the volcano. Right of it: open ground for the towers.
            double wall = v > 0 ? Math.min(v - 88 - 0.10 * Math.max(0, u), (u + 20) * 0.75) + 26 * noise(x / 64, z / 64, 76) : -150;
            cliff = lerp(staged, cliff, wall);
        }
        double flute = 11 * noise(x / 41, z / 41, 24) + 5 * noise(x / 15, z / 15, 25);
        double in = cliff + flute * smooth(-60, 0, cliff);
        double rough = fbm(x, z, 95, 4, 22);
        double table = 0;
        if (in > -34) {
            double first = 36 + 20 * noise(x / 270, z / 270, 26);
            double ledge = 30 + 26 * noise(x / 120, z / 120, 27);
            double second = 40 + 34 * noise(x / 310, z / 310, 28);
            table = 8 * smooth(-34, 0, in) + first * smooth(0, 11, in)
                    + Math.max(12, second) * smooth(ledge, ledge + 13, in) + 11 * rough * smooth(8, 50, in);
            // Deep inside, a few tables carry one more step.
            table += 34 * smooth(150, 168, in + 24 * noise(x / 90, z / 90, 29)) * smooth(0.05, 0.15, noise(x / 500, z / 500, 30));
            h += table;
        }
        double highland = smooth(4, 20, in);
        double lagoon = smooth(0.12, 0.34, fbm(x, z, 420, 3, 21)) * (1 - valley) * (1 - smooth(-60, -20, cliff));
        h -= lagoon * (9.5 + 4 * rough);

        // Rock towers: groups of tall, sheer pillars standing in the lowland.
        double towers = smooth(0.10, 0.24, noise(x / 330, z / 330, 81)) * (1 - smooth(-40, -15, cliff));
        if (staged > 0) {
            towers = lerp(staged, towers, v < 0 ? smooth(78, 96, -v - 0.10 * u) * smooth(-70, -20, u) : 0);
        }
        double tower = towers > 0.02 ? towerHeight(x, z, towers) : 0;
        h += tower;

        // The cold regions replace all of that, over a wide border.
        double chill = chill(x, z);
        double cold = smooth(-110, 60, chill);
        double ice = 0;
        double alpine = 0;
        double mere = 0;
        if (cold > 0) {
            double winter = smooth(SNOW_LINE - 90, SNOW_LINE + 90, chill);
            double still = fbm(x, z, 340, 2, 911);
            double ridge = ridge(x, z, 560, 912);
            alpine = Math.pow(ridge, 2.1) * smooth(-0.35, 0.25, noise(x / 640, z / 640, 914) + 0.12);
            mere = smooth(0.13, 0.24, still) * (1 - smooth(0.10, 0.30, alpine));
            double floor = 69 + 4.5 * fbm(x, z, 170, 3, 915) + 0.9 * noise(x / 9, z / 9, 13);
            double there = 99;
            if (winter < 1) {
                // Long ridges with level valley floors between them.
                there = floor + 126 * alpine + 20 * fbm(x, z, 74, 3, 916) * smooth(0.08, 0.5, alpine);
                there = terrace(there, 19, 0.42 * smooth(84, 100, there));
            }
            if (winter > 0) {
                // White swells, a few bare horns, and ice fields that end in a wall.
                double drift = floor + 3 + 6.5 * noise(x / 88, z / 88, 921) + 1.6 * Math.abs(noise(x / 24, z / 11, 922));
                double horns = Math.pow(alpine, 1.5) * 128;
                drift += horns + 16 * fbm(x, z, 46, 3, 923) * smooth(6, 50, horns);
                double edge = edge(x, z, 520, 931, 0.06) + 13 * noise(x / 34, z / 34, 932) + 4 * noise(x / 11, z / 11, 933);
                ice = smooth(-2, 5, edge) * (1 - smooth(16, 34, horns)) * winter;
                if (ice > 0) {
                    double sheet = 33 + 11 * noise(x / 150, z / 150, 934) + 16 * smooth(30, 160, edge) + 2.2 * noise(x / 19, z / 19, 935);
                    double split = Math.abs(noise(x / 62, z / 62, 936)) + 0.25 * Math.abs(noise(x / 21, z / 21, 937));
                    sheet *= 1 - 0.8 * (1 - smooth(0.035, 0.065, split)) * smooth(2, 12, edge) * (1 - smooth(90, 150, edge));
                    drift += sheet * ice;
                    mere *= 1 - ice;
                }
                there = lerp(winter, there, drift);
            }
            there = lerp(mere, there, 53 + 3 * noise(x / 31, z / 31, 55));
            h = lerp(cold, h, there);
            towers *= 1 - cold;
            tower *= 1 - cold;
            highland *= 1 - cold;
            cliff = lerp(cold, cliff, -200);
        }

        // The sea: land runs down to dunes and a beach, or ends in a cliff, and the floor drops away past the shallows.
        double brine = brine(x, z);
        double shelf = 120 + 70 * noise(x / 260, z / 260, 966);
        double coast = smooth(-280, -120, brine);
        if (coast > 0) {
            double b = brine;
            double head = smooth(0.12, 0.42, noise(x / 430, z / 430, 967) + 0.15 * noise(x / 95, z / 95, 968));
            // under water: tidal flats and sand bars, kelp shallows, then the slope to the deep floor with its rock reefs
            double flats = 62.3 + 1.2 * noise(x / 44, z / 44, 969) + 0.5 * noise(x / 14, z / 14, 970);
            double shallow = 56.5 + 2.2 * noise(x / 60, z / 60, 971) + 0.8 * noise(x / 17, z / 17, 972);
            double reefs = 11 * Math.pow(ridge(x, z, 240, 973), 2.4) * smooth(-0.2, 0.3, noise(x / 500, z / 500, 974));
            double deep = 28 + 5 * fbm(x, z, 150, 3, 975) + reefs + 1.2 * noise(x / 9, z / 9, 976);
            double water = lerp(smooth(10, shelf * 0.7, b), flats, shallow);
            water = lerp(smooth(shelf, shelf + 160, b), water, deep);
            // above it: a beach, dunes behind it, then the land
            double wide = 26 + 16 * noise(x / 120, z / 120, 977);
            double dunes = 7.5 * smooth(-0.15, 0.55, noise(x / 31, z / 47, 978)) * smooth(-wide - 95, -wide - 55, b) * (1 - smooth(-wide - 12, -wide + 4, b))
                    + 1.4 * noise(x / 11, z / 11, 979);
            double plain = 66.5 + 2 * fbm(x, z, 70, 2, 980);
            double sand = lerp(smooth(8, -wide, b), flats + 0.3, 65.2) + Math.max(0, dunes);
            double low = b > 8 ? water : b > -wide - 100 ? sand : lerp(smooth(-wide - 100, -wide - 170, b), sand, plain);
            low = lerp(smooth(-wide - 120, -280, b), low, h);
            // headlands: the land stays high and ends in a white cliff with the sea at its foot
            double edge = -10 + 9 * noise(x / 46, z / 46, 981) + 3 * noise(x / 13, z / 13, 982);
            double top = Math.max(h, 82 + 24 * fbm(x, z, 210, 2, 983) + 5 * noise(x / 23, z / 23, 984));
            top = lerp(smooth(-280, -110, b), h, top);
            double drop = Math.min(water, 58 + 2 * noise(x / 15, z / 15, 985));
            double high = lerp(smooth(edge - 2, edge + 3, b), top, b > edge + 3 ? water : drop);
            h = lerp(coast, h, lerp(head, low, high));
            // sea stacks: pillars left standing in the shallows, most of them off the headlands
            double field = smooth(-4, 24, b) * (1 - smooth(shelf + 30, shelf + 110, b)) * (0.08 + 0.92 * smooth(0.0, 0.35, head + 0.25 * noise(x / 160, z / 160, 986)));
            if (field > 0.02) {
                h = Math.max(h, 60 + stackHeight(x, z, field));
            }
            towers *= 1 - coast;
            tower *= 1 - coast;
            highland *= 1 - coast;
            cliff = lerp(coast, cliff, -200);
        }

        // The warm far lands replace the delta over a wide border, like the cold.
        Patch patch = patchNear(x, z);
        Land farLand = null;
        double into = -9999;
        double far = 0;
        double flat = 0;
        double landLava = 0;
        if (patch != null) {
            into = into(patch, x, z, chill, brine);
            far = smooth(-110, 60, into);
            if (far > 0) {
                farLand = patch.land;
                double[] out = new double[2];
                double there = switch (farLand) {
                    case SWAMP -> swamp(x, z, out);
                    case BADLANDS -> badlands(x, z, into, out);
                    case CANYON -> canyon(x, z, into, out);
                };
                h = lerp(far, h, there);
                flat = out[0] * smooth(-40, 20, into);
                landLava = out[1] * smooth(0.6, 0.95, far);
                towers *= 1 - far;
                tower *= 1 - far;
                highland *= 1 - far;
                cliff = lerp(far, cliff, -200);
            } else if (into > -110) {
                farLand = patch.land;
            }
        }

        // Volcano: the strongest one wins.
        Volcano volcano = nearestVolcano(x, z);
        double t = 9;
        double lava = 0;
        double volcanoness = 0;
        double coneHeight = 0;
        if (volcano != null) {
            double dx = x - volcano.x;
            double dz = z - volcano.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            double a = Math.atan2(dz, dx);
            double wobble = noise(Math.cos(a) * 1.4 + 40, Math.sin(a) * 1.4, volcano.salt) * 0.16
                    + noise(Math.cos(a) * 4 + 80, Math.sin(a) * 4, volcano.salt) * 0.06;
            t = d / (volcano.radius * (1 + wobble));
            if (t < 1.35) {
                double crater = 0.135;
                double slope = Math.max(0, 1 - (t - crater) / (1 - crater));
                coneHeight = volcano.peak * Math.pow(Math.min(1, slope), 1.75);
                // Erosion gullies that fan out down the cone.
                double ribs = 1 - Math.abs(noise(Math.cos(a) * 6.5 + 9, Math.sin(a) * 6.5 + d / 90, volcano.salt + 3)) * 2.2;
                double ribStrength = smooth(0.14, 0.35, t) * (1 - smooth(0.75, 1.05, t));
                coneHeight += ribs * 8 * ribStrength;
                coneHeight += fbm(x, z, 26, 3, 31) * 6.5 * (1 - smooth(0.95, 1.33, t)) * smooth(0.12, 0.2, t);

                double angleToFlow = wrap(a - volcano.flowAngle);
                if (t < crater) {
                    // Crater bowl with a lava lake; the rim is broken on the side the lava leaves from.
                    double bowl = smooth(crater * 0.55, crater, t);
                    double floor = volcano.peak - 17;
                    coneHeight = floor + (volcano.peak - floor) * bowl + fbm(x, z, 9, 2, 32) * 2.5 * bowl;
                    double notch = 1 - smooth(0.28, 0.55, Math.abs(angleToFlow));
                    coneHeight = Math.min(coneHeight, lerp(notch, 999, floor + 0.5));
                    if (coneHeight <= floor + 1.2) {
                        coneHeight = floor;
                        lava = 1;
                    }
                }
                double best = 99;
                for (int i = 0; i < 3; i++) {
                    double base = volcano.flowAngle + (i == 0 ? 0 : (i == 1 ? 0.95 : -1.15));
                    double start = i == 0 ? crater * 0.7 : 0.26 + 0.08 * i;
                    double end = i == 0 ? 0.80 : 0.62 - 0.07 * i;
                    if (t < start || t > end) {
                        continue;
                    }
                    double bend = (0.10 * Math.sin(d / 17.0 + i * 2.1) + 0.05 * Math.sin(d / 8.5 + i)) * smooth(0.12, 0.4, t);
                    double width = (i == 0 ? 3.3 : 2.2) * (1 + 0.25 * smooth(end - 0.12, end - 0.02, t));
                    best = Math.min(best, Math.abs(wrap(a - base - bend)) * d / width);
                }
                if (best < 2.2 && t > crater * 0.6) {
                    if (t >= crater) {
                        coneHeight -= 3.2 * (1 - smooth(0.9, 2.2, best));
                    } else {
                        coneHeight = Math.min(coneHeight, volcano.peak - 17 + 2 * smooth(0.8, 2.2, best));
                    }
                }
                if (t > crater * 0.6) {
                    lava = Math.max(lava, best < 1 ? 1 : 0.8 * (1 - smooth(1, 4.5, best)));
                }
                volcanoness = 1 - smooth(0.55, 1.12, t);
                h = lerp(volcanoness, h, 67) + coneHeight;
            }
        }

        // The hidden valley: its ring of cliffs hides a level green floor with a lake.
        double ring = 9;
        Valley valleyHere = valleys ? valleyAt(x, z) : null;
        double gap = 99;
        if (valleyHere != null) {
            ring = ring(valleyHere, x, z);
            double dx = x - valleyHere.x;
            double dz = z - valleyHere.z;
            double d = Math.hypot(dx, dz);
            double a = Math.atan2(dz, dx);
            double land = h;
            double floor = 68.5 + 2.6 * fbm(x, z, 60, 3, valleyHere.salt + 2) + 0.7 * noise(x / 7, z / 7, 13) + 5 * smooth(0.45, 0.72, ring);
            double lx = dx - 24 * Math.cos(valleyHere.cleft + 2.6);
            double lz = dz - 24 * Math.sin(valleyHere.cleft + 2.6);
            double lake = Math.hypot(lx, lz) + 17 * noise(x / 29, z / 29, valleyHere.salt + 3);
            floor = lerp(1 - smooth(15, 27, lake), floor, 57.5 + 1.5 * noise(x / 13, z / 13, 55));
            double crest = 67 + valleyHere.rise * (0.92 + 0.26 * noise(Math.cos(a) * 2.2 + 90, Math.sin(a) * 2.2, valleyHere.salt)) + 8 * fbm(x, z, 40, 3, valleyHere.salt + 4);
            double wall = 0.58 * smooth(0.70, 0.81, ring) + 0.42 * smooth(0.86, 0.96, ring);
            double thick = 0.16 * noise(x / 66, z / 66, valleyHere.salt + 8);
            double outside = 0.5 * smooth(1.08 + thick * 0.5, 1.15 + thick * 0.5, ring) + 0.5 * smooth(1.30 + thick, 1.39 + thick, ring);
            h = ring < 0.97 ? lerp(wall, floor, crest) : lerp(outside, crest, land);
            // One crack in the ring, winding, so that nobody sees through it.
            if (ring > 0.55 && ring < 2.2) {
                double bend = crack(valleyHere, d);
                gap = Math.abs(wrap(a - bend)) < 1.2 ? Math.abs(wrap(a - bend)) * d : 99;
                double low = Math.max(64.5, Math.min(land, 69.5));
                double path = lerp(smooth(0.60, 0.95, ring), Math.min(h, 73), lerp(smooth(0.95, 1.6, ring), 69.5, low)) + Math.max(0, ring - 1.5) * 30;
                h = lerp(1 - smooth(2.3, 4.2, gap), h, Math.min(h, path));
            }
        }

        // Rivers are the zero line of smooth noise fields, so channels never end and islands appear between them.
        double wx = x + 34 * noise(x / 85, z / 85, 41);
        double wz = z + 34 * noise(x / 85, z / 85, 42);
        double scenic = 1 - smooth(150, 330, fromOrigin);
        double main = channelDistance(wx, wz, u, v, 260, 51, scenic);
        double side = channelDistance(wx, wz, u + 34, v, 118, 52, scenic * 0.75);
        double mainWidth = 12 + 5 * noise(x / 190, z / 190, 53);
        double sideWidth = 5.5 + 2.5 * noise(x / 120, z / 120, 54);
        // Fewer rivers in the cold: they begin and end in springs.
        double spring = lerp(cold, 1, smooth(0, 0.22, noise(x / 360, z / 360, 951) + 0.04));
        mainWidth *= 0.3 + 0.7 * spring;
        double braid = 1 - smooth(60, 120, main);           // side channels live near the main river
        double upHere = Math.max(0, h - 70);
        double bankMain = 13 + upHere * 0.30;               // gorges, not ramps
        double bankSide = 8 + upHere * 0.9;
        double cutMain = 1 - smooth(mainWidth, mainWidth + bankMain, main);
        double cutSide = (1 - smooth(sideWidth, sideWidth + bankSide, side)) * braid * (1 - cold) * (1 - smooth(8, 20, upHere));
        double bed = 57.5 + 1.5 * noise(x / 19, z / 19, 55);
        double channel = lerp(smooth(mainWidth * 0.35, mainWidth + 2, main), bed, 62.2);
        double sideBed = lerp(smooth(sideWidth * 0.3, sideWidth + 1.5, side), 60, 62.4);
        double riverFade = spring * smooth(1.0, 1.15, t) * (1 - 0.9 * smooth(6, 30, tower)) * smooth(1.45, 1.75, ring) * (farLand == Land.SWAMP ? 1 : 1 - far);
        lava = Math.max(lava, landLava);
        h = lerp(cutMain * riverFade, h, Math.min(h, channel));
        h = lerp(cutSide * riverFade, h, Math.min(h, sideBed));

        // The spawn bluff: a cliff towards the volcano, an easy slope behind.
        double cliffEdge = cliffEdge(v);
        double along = u > 0 ? Math.max(0, (u - cliffEdge) / 11) : Math.max(0, (-u - 14) / 105);
        double across = Math.max(0, (Math.abs(v) + 9 * noise(u / 19, v / 19, 63) - 15) / 56);
        double bluff = 1 - smooth(0, 1, Math.hypot(along, across));
        double bluffTop = 97 + 1.2 * noise(x / 13, z / 13, 64);
        double bluffHeight = terrace(lerp(bluff, 64, bluffTop), 6, u > 4 ? 0.55 : 0.15);
        if (bluff > 0) {
            h = Math.max(h, lerp(smooth(0, 0.25, bluff), h, bluffHeight));
        }

        double shore = smooth(62.6, 67, h);
        Zone zone;
        boolean offBluff = bluff < 0.3;
        double out = brine + 14 * noise(x / 29, z / 29, 987);
        if (volcanoness > 0.28) {
            zone = Zone.VOLCANO;
        } else if (out > shelf + 60) {
            zone = Zone.SEA;
        } else if (out > -75 && chill < 0) {
            zone = Zone.COAST;
        } else if (farLand != null && into + 14 * noise(x / 29, z / 29, 988) > 0) {
            zone = farLand.zone();
        } else if (h < 62.9) {
            zone = chill > SNOW_LINE ? Zone.SNOWFIELD : chill > 0 ? Zone.LAKE : Zone.RIVER;
        } else if (chill + 40 * noise(x / 37, z / 37, 904) + 22 * noise(x / 9, z / 9, 905) > 0) {
            double depth = chill + 40 * noise(x / 37, z / 37, 904) + 22 * noise(x / 9, z / 9, 905);
            if (depth > SNOW_LINE) {
                zone = ice > 0.3 ? Zone.GLACIER : alpine < 0.5 && noise(x / 190, z / 190, 941) + 0.4 * noise(x / 46, z / 46, 942) > 0.12 ? Zone.SNOW_WOOD : Zone.SNOWFIELD;
            } else {
                zone = h > 121 + 12 * noise(x / 40, z / 40, 943) ? Zone.PEAKS : Zone.CONIFER;
            }
        } else if (ring < 0.80) {
            zone = Zone.VALLEY;
        } else if (ring < 1.38 && gap > 4.5) {
            zone = Zone.HIGHLANDS;
        } else if (highland > 0.5 && offBluff) {
            zone = Zone.HIGHLANDS;
        } else if (towers > 0.35 && offBluff) {
            zone = Zone.TOWERS;
        } else if (offBluff && (cliff > -95 + 45 * noise(x / 60, z / 60, 72) || noise(x / 380, z / 380, 73) > 0.22)) {
            zone = Zone.JUNGLE;
        } else if (fbm(x, z, 210, 2, 71) > 0.13 && shore > 0.2 && offBluff) {
            zone = Zone.GROVE;
        } else {
            zone = Zone.FLATS;
        }

        double sight = smooth(-14, 2, u) * (1 - smooth(22 + 0.30 * Math.max(0, u), 40 + 0.42 * Math.max(0, u), Math.abs(v)))
                * (1 - smooth(120, 170, u));
        return new Sample(h, zone, lava, shore, volcanoness, Math.max(sight, bluff > 0.6 ? 1 : 0), cliff, chill, flat);
    }

    // ---- the warm far lands ------------------------------------------------------------------------------------

    /** Low wet ground just above the water, sloughs and pools between the hummocks, and wide slow rivers winding through. out[0] = standing water. */
    private double swamp(double x, double z, double[] out) {
        double hummock = 63.75 + 0.8 * fbm(x, z, 80, 3, 1211) + 0.35 * noise(x / 9, z / 9, 1212);
        double wet = fbm(x, z, 64, 3, 1213) + 0.35 * noise(x / 23, z / 23, 1214);
        double pool = smooth(0.02, 0.16, wet);
        double h = lerp(pool, hummock, 61.4 + 0.6 * noise(x / 13, z / 13, 1215));
        double wx = x + 60 * noise(x / 170, z / 170, 1216);
        double wz = z + 60 * noise(x / 170, z / 170, 1217);
        double river = Math.abs(edge(wx, wz, 420, 1218, 0));
        double wide = 11 + 6 * noise(x / 210, z / 210, 1219);
        h = Math.min(h, lerp(smooth(wide * 0.3, wide + 5, river), 58.6 + noise(x / 17, z / 17, 1220), 63.5));
        double creek = Math.abs(edge(wx, wz, 150, 1221, 0));
        double narrow = 3.5 + 1.5 * noise(x / 90, z / 90, 1222);
        h = Math.min(h, lerp(smooth(narrow * 0.4, narrow + 3, creek), 60.3, 63.6));
        out[0] = pool;
        return h;
    }

    /**
     * Ash plains crossed by old lava flows with steep fronts, cinder cones, and deeper in, rivers and pools of lava.
     * out[0] = old flow rock, out[1] = lava.
     */
    private double badlands(double x, double z, double into, double[] out) {
        double base = 69.5 + 3.5 * fbm(x, z, 180, 3, 1231);
        double h = base + 1.1 * noise(x / 24, z / 24, 1232) + 0.4 * noise(x / 7, z / 7, 1233);
        double wx = x + 30 * noise(x / 90, z / 90, 1234);
        double wz = z + 30 * noise(x / 90, z / 90, 1235);
        double flow = fbm(wx, wz, 140, 3, 1236);
        double sheet = smooth(0.06, 0.11, flow);
        double upper = smooth(0.27, 0.31, flow + 0.12 * noise(x / 60, z / 60, 1237));
        h += sheet * (3.5 + 2 * noise(x / 70, z / 70, 1238)) + upper * (2.5 + 1.5 * noise(x / 50, z / 50, 1239)) + sheet * 0.7 * noise(x / 5, z / 5, 1240);
        h += coneHeight(x, z);
        double inner = smooth(60, 170, into);
        double lava = 0;
        if (inner > 0) {
            // lava rivers wind between the flows, sunk a little, with a rim of cooled rock
            double rx = x + 45 * noise(x / 130, z / 130, 1241);
            double rz = z + 45 * noise(x / 130, z / 130, 1242);
            double run = Math.abs(edge(rx, rz, 360, 1243, 0));
            double wide = (2.2 + 1.4 * noise(x / 120, z / 120, 1244)) * inner;
            if (run < wide + 5) {
                double floor = base - 1.2;
                h = run < wide ? floor : Math.max(Math.min(h, base + 1.6), floor + 1.6);
                lava = run < wide ? 1 : 0.7 * (1 - smooth(0, 5, run - wide));
            }
            // pools in the low ash, flat, away from the flows
            double pool = smooth(0.34, 0.38, fbm(x, z, 52, 2, 1245)) * inner * (1 - sheet) * (1 - upper);
            if (pool > 0.02 && lava < 1) {
                double level = Math.floor(base - 0.6) + 0.5;
                h = pool > 0.5 ? Math.min(h, level) : Math.max(h, level + 1.2);
                lava = pool > 0.5 ? 1 : Math.max(lava, 0.6 * pool);
            }
        }
        out[0] = Math.max(sheet, upper);
        out[1] = lava;
        return h;
    }

    private static final double CONE_CELL = 190;

    /** Cinder cones: steep heaps of ash with a little crater, a few to a badland. */
    private double coneHeight(double x, double z) {
        int cx = (int) Math.floor(x / CONE_CELL);
        int cz = (int) Math.floor(z / CONE_CELL);
        double best = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long k = hash(cx + i, cz + j, 1250);
                if (unit(k) > 0.32) {
                    continue;
                }
                double tx = (cx + i + 0.25 + 0.5 * unit(mix(k + 1))) * CONE_CELL;
                double tz = (cz + j + 0.25 + 0.5 * unit(mix(k + 2))) * CONE_CELL;
                double size = 16 + 14 * unit(mix(k + 3));
                // lumpy outline and gullies down the sides, so it does not stand like a stepped pyramid
                double radius = size * (1 + 0.24 * noise(x / 13, z / 13, 1252) + 0.1 * noise(x / 5, z / 5, 1253));
                double d = Math.hypot(x - tx, z - tz) / radius;
                if (d < 1) {
                    double tall = size * (0.7 + 0.25 * unit(mix(k + 4)));
                    double gully = Math.abs(Math.sin(Math.atan2(z - tz, x - tx) * (5 + (k & 3)) + 2 * noise(x / 9, z / 9, 1254)));
                    double cone = tall * Math.pow(1 - d, 1.2) - 2.2 * (1 - gully) * Math.min(1, d * 3) + 2.0 * noise(x / 6, z / 6, 1251) * (1 - d);
                    best = Math.max(best, d < 0.22 ? cone - (0.22 - d) * tall * 1.5 : cone);
                }
            }
        }
        return best;
    }

    /**
     * A red desert floor with mesas that rise in two steep steps, lone buttes in front of them, and winding canyons cut
     * through it all with a dry riverbed down the middle. out[0] = the riverbed.
     */
    private double canyon(double x, double z, double into, double[] out) {
        double floor = 70.5 + 2.2 * fbm(x, z, 150, 2, 1261) + 0.5 * noise(x / 13, z / 13, 1262);
        double inner = smooth(0, 220, into);
        double wx = x + 40 * noise(x / 120, z / 120, 1263);
        double wz = z + 40 * noise(x / 120, z / 120, 1264);
        double e = edge(wx, wz, 300, 1265, 0.3 - 0.32 * inner);
        double top = 100 + 10 * inner + 10 * fbm(x, z, 260, 2, 1266);
        double ledge = 9 + 5 * noise(x / 80, z / 80, 1267);
        double step = 0.42 * smooth(0, 2.5, e) + 0.58 * smooth(ledge, ledge + 3, e);
        double h = floor + (top - floor) * step + 2.5 * fbm(x, z, 40, 2, 1268) * smooth(ledge + 3, ledge + 30, e);
        if (e < 0) {
            h = Math.max(h, floor + butteHeight(x, z, top - floor) * smooth(-30, -8, -e) * inner);
        }
        // canyons: steep walls that step back every eight blocks or so, wider at the floor where the river ran
        double cx = x + 55 * noise(x / 150, z / 150, 1269);
        double cz = z + 55 * noise(x / 150, z / 150, 1270);
        double cut = Math.abs(edge(cx, cz, 520, 1271, 0));
        double wide = 13 + 7 * noise(x / 160, z / 160, 1272);
        if (cut < wide + 40) {
            h = Math.min(h, floor + terrace(Math.max(0, cut - wide) * 3.2, 8, 0.55));
        }
        // side canyons, narrower, that branch off and end in the mesas
        double side = Math.abs(edge(cx, cz, 190, 1274, 0)) + 30 * smooth(0.1, 0.35, noise(x / 200, z / 200, 1275));
        double narrow = 5 + 3 * noise(x / 90, z / 90, 1276);
        if (side < narrow + 40) {
            h = Math.min(h, floor + 2 + terrace(Math.max(0, side - narrow) * 3.6, 8, 0.55));
        }
        double bedWide = 2.5 + 1.2 * noise(x / 70, z / 70, 1273);
        double dry = 1 - smooth(bedWide, bedWide + 2.5, cut);
        h -= 1.1 * dry;
        out[0] = dry;
        return h;
    }

    private static final double BUTTE_CELL = 80;

    /** Lone towers of the mesa rock with flat tops and a skirt of fallen stone. */
    private double butteHeight(double x, double z, double tallest) {
        int cx = (int) Math.floor(x / BUTTE_CELL);
        int cz = (int) Math.floor(z / BUTTE_CELL);
        double best = 0;
        double wx = x + 4 * noise(x / 15, z / 15, 1281);
        double wz = z + 4 * noise(x / 15, z / 15, 1282);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long k = hash(cx + i, cz + j, 1280);
                if (unit(k) > 0.3) {
                    continue;
                }
                double tx = (cx + i + 0.25 + 0.5 * unit(mix(k + 1))) * BUTTE_CELL;
                double tz = (cz + j + 0.25 + 0.5 * unit(mix(k + 2))) * BUTTE_CELL;
                double radius = 6 + 9 * unit(mix(k + 3));
                double d = Math.hypot(wx - tx, wz - tz) / radius;
                if (d < 1.7) {
                    double tall = tallest * (0.55 + 0.4 * unit(mix(k + 4)));
                    best = Math.max(best, smooth(1, 0.82, d) * tall + 4 * smooth(1.7, 0.9, d));
                }
            }
        }
        return best;
    }

    /** 1 along winding crest lines, falling to 0 in the land between them. */
    private double ridge(double x, double z, double scale, int salt) {
        double wx = x + 70 * noise(x / 210, z / 210, salt + 40);
        double wz = z + 70 * noise(x / 210, z / 210, salt + 41);
        return Math.max(0, 1 - Math.abs(fbm(wx, wz, scale, 2, salt)) * 3.1);
    }

    /** Signed distance in blocks to the line where a noise field passes a level, positive where it is higher. */
    private double edge(double x, double z, double scale, int salt, double level) {
        double e = 6;
        double f = fbm(x, z, scale, 2, salt) - level;
        double fx = (fbm(x + e, z, scale, 2, salt) - level - f) / e;
        double fz = (fbm(x, z + e, scale, 2, salt) - level - f) / e;
        return f / Math.max(Math.sqrt(fx * fx + fz * fz), 0.0007);
    }

    /** Signed distance in blocks to the edge of the nearest table mountain, positive on top of it. */
    private double tableEdge(double x, double z) {
        double wx = x + 46 * noise(x / 130, z / 130, 74);
        double wz = z + 46 * noise(x / 130, z / 130, 75);
        double e = 6;
        double f = fbm(wx, wz, 560, 2, 23) - 0.10;
        double fx = (fbm(wx + e, wz, 560, 2, 23) - 0.10 - f) / e;
        double fz = (fbm(wx, wz + e, 560, 2, 23) - 0.10 - f) / e;
        return f / Math.max(Math.sqrt(fx * fx + fz * fz), 0.0007);
    }

    private static final double TOWER_CELL = 46;

    private double towerHeight(double x, double z, double field) {
        double best = 0;
        double wx = x + 5 * noise(x / 17, z / 17, 83) + 2 * noise(x / 6, z / 6, 84);
        double wz = z + 5 * noise(x / 17, z / 17, 85) + 2 * noise(x / 6, z / 6, 86);
        int cx = (int) Math.floor(x / TOWER_CELL);
        int cz = (int) Math.floor(z / TOWER_CELL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long k = hash(cx + i, cz + j, 82);
                if (unit(k) > 0.72) {
                    continue;
                }
                double tx = (cx + i + 0.15 + 0.7 * unit(mix(k + 1))) * TOWER_CELL;
                double tz = (cz + j + 0.15 + 0.7 * unit(mix(k + 2))) * TOWER_CELL;
                double size = unit(mix(k + 3));
                double radius = 8 + 13 * size;
                double tall = (26 + 78 * size * (0.55 + 0.45 * unit(mix(k + 4)))) * smooth(0, 0.8, field);
                double d = Math.hypot(wx - tx, wz - tz) / radius;
                if (d < 1.9) {
                    // sheer sides, a domed top, and a skirt of fallen rock
                    double body = smooth(1, 0.74, d) * tall * (1 - 0.16 * d * d);
                    best = Math.max(best, body + 7 * smooth(1.9, 0.8, d) * smooth(0, 0.8, field));
                }
            }
        }
        return best;
    }

    private static final double STACK_CELL = 40;

    /** Height above the water of the sea stacks here: sheer, a ragged top, a skirt of rock just above the waves. */
    private double stackHeight(double x, double z, double field) {
        double best = 0;
        double wx = x + 4 * noise(x / 13, z / 13, 991) + 1.5 * noise(x / 5, z / 5, 992);
        double wz = z + 4 * noise(x / 13, z / 13, 993) + 1.5 * noise(x / 5, z / 5, 994);
        int cx = (int) Math.floor(x / STACK_CELL);
        int cz = (int) Math.floor(z / STACK_CELL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long k = hash(cx + i, cz + j, 995);
                if (unit(k) > 0.7 * field) {
                    continue;
                }
                double tx = (cx + i + 0.2 + 0.6 * unit(mix(k + 1))) * STACK_CELL;
                double tz = (cz + j + 0.2 + 0.6 * unit(mix(k + 2))) * STACK_CELL;
                double size = unit(mix(k + 3));
                double radius = 4 + 8 * size;
                double tall = 12 + 46 * size * (0.5 + 0.5 * unit(mix(k + 4)));
                double d = Math.hypot(wx - tx, wz - tz) / radius;
                if (d < 1.8) {
                    double body = smooth(1, 0.78, d) * tall * (1 - 0.12 * d * d) + 3 * noise(x / 4, z / 4, 996) * smooth(0.9, 0.5, d);
                    best = Math.max(best, body + 4.5 * smooth(1.8, 0.9, d));
                }
            }
        }
        return best;
    }

    private double cliffEdge(double v) {
        double wander = smooth(3, 12, Math.abs(v));      // keep the lookout itself predictable
        return 17 + wander * (5 * noise(v / 17, 3.3, 61) + 2.5 * noise(v / 6.0, 8.1, 62));
    }

    /** How far from the origin, towards the volcano, the spawn lookout is. */
    public double lookout() {
        return 17;      // one step from the edge, so the meadow below is in view
    }

    /** Approximate distance in blocks to the nearest channel centre line of one noise field. */
    private double channelDistance(double x, double z, double u, double v, double scale, int salt, double scenic) {
        double e = 2;
        double f = channelField(x, z, u, v, scale, salt, scenic);
        double fx = channelField(x + e, z, u + e * facingX, v - e * facingZ, scale, salt, scenic);
        double fz = channelField(x, z + e, u + e * facingZ, v + e * facingX, scale, salt, scenic);
        double gradient = Math.sqrt((fx - f) * (fx - f) + (fz - f) * (fz - f)) / e;
        return Math.abs(f) / Math.max(gradient, 0.22 / scale);
    }

    private double channelField(double x, double z, double u, double v, double scale, int salt, double scenic) {
        double free = noise(x / scale, z / scale, salt) + 0.25 * noise(x / scale * 2.3, z / scale * 2.3, salt + 100);
        // In the spawn valley the line is steered to cross the view about 75 blocks out.
        double staged = (u - 76 - 17 * Math.sin(v / 47 + salt) - 8 * Math.sin(v / 19.0)) / (scale * 0.55);
        return lerp(scenic, free, staged);
    }

    /** A crater's middle, at the height of its lava lake. */
    public record Crater(double x, double y, double z) {}

    public java.util.List<Crater> cratersNear(double x, double z, double range) {
        java.util.List<Crater> found = new java.util.ArrayList<>();
        if (Math.hypot(x - first.x, z - first.z) < range) {
            found.add(crater(first));
        }
        int cx = (int) Math.floor(x / VOLCANO_CELL);
        int cz = (int) Math.floor(z / VOLCANO_CELL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                Volcano v = volcanoIn(cx + i, cz + j);
                if (v != null && Math.hypot(x - v.x, z - v.z) < range) {
                    found.add(crater(v));
                }
            }
        }
        return found;
    }

    private static Crater crater(Volcano v) {
        return new Crater(v.x, 67 + v.peak - 17, v.z);
    }

    private Volcano nearestVolcano(double x, double z) {
        Volcano best = null;
        double bestRatio = 1.5;
        double fd = Math.hypot(x - first.x, z - first.z) / first.radius;
        if (fd < bestRatio) {
            best = first;
            bestRatio = fd;
        }
        int cx = (int) Math.floor(x / VOLCANO_CELL);
        int cz = (int) Math.floor(z / VOLCANO_CELL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                Volcano v = volcanoIn(cx + i, cz + j);
                if (v != null && Math.hypot(x - v.x, z - v.z) / v.radius < bestRatio) {
                    bestRatio = Math.hypot(x - v.x, z - v.z) / v.radius;
                    best = v;
                }
            }
        }
        return best;
    }

    private Volcano volcanoIn(int cellX, int cellZ) {
        long h = hash(cellX, cellZ, 301);
        double x = (cellX + 0.2 + 0.6 * unit(mix(h + 1))) * VOLCANO_CELL;
        double z = (cellZ + 0.2 + 0.6 * unit(mix(h + 2))) * VOLCANO_CELL;
        if (unit(h) > 0.42 || Math.hypot(x, z) < 700 || chill(x, z) > -420 || brine(x, z) > -520 || reach(x, z, false) > -570) {
            return null;
        }
        double radius = 140 + 80 * unit(mix(h + 3));
        return new Volcano(x, z, radius, Math.min(168, radius * (0.86 + 0.16 * unit(mix(h + 4)))),
                unit(mix(h + 5)) * Math.PI * 2, 400 + (int) (h & 63));
    }

    // ---- maths -------------------------------------------------------------------------------------------------

    private double fbm(double x, double z, double scale, int octaves, int salt) {
        double sum = 0;
        double amplitude = 1;
        double total = 0;
        for (int i = 0; i < octaves; i++) {
            sum += noise(x / scale, z / scale, salt * 31 + i) * amplitude;
            total += amplitude;
            amplitude *= 0.5;
            scale *= 0.5;
        }
        return sum / total;
    }

    /** Gradient noise, roughly -1..1. */
    private double noise(double x, double z, int salt) {
        long x0 = (long) Math.floor(x);
        long z0 = (long) Math.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        double sx = fx * fx * fx * (fx * (fx * 6 - 15) + 10);
        double sz = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
        double a = lerp(sx, grad(x0, z0, salt, fx, fz), grad(x0 + 1, z0, salt, fx - 1, fz));
        double b = lerp(sx, grad(x0, z0 + 1, salt, fx, fz - 1), grad(x0 + 1, z0 + 1, salt, fx - 1, fz - 1));
        return lerp(sz, a, b) * 1.5;
    }

    private static final double[] COS = new double[64];
    private static final double[] SIN = new double[64];
    static {
        for (int i = 0; i < 64; i++) {
            COS[i] = Math.cos(i * Math.PI / 32);
            SIN[i] = Math.sin(i * Math.PI / 32);
        }
    }

    private double grad(long x, long z, int salt, double dx, double dz) {
        int i = (int) (hash(x, z, salt) >>> 58);
        return COS[i] * dx + SIN[i] * dz;
    }

    private long hash(long x, long z, int salt) {
        return mix(seed ^ mix(x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L));
    }

    private static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    private static double terrace(double value, double step, double strength) {
        double base = Math.floor(value / step);
        double f = value / step - base;
        return lerp(strength, value, (base + smooth(0.55, 0.95, f)) * step);
    }

    private static double wrap(double angle) {
        return Math.atan2(Math.sin(angle), Math.cos(angle));
    }
}
