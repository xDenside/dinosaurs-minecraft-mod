package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where every {@link Site} is, and building them. The place follows from the land alone, so trees can keep clear of it
 * before it exists and the journal can point to one nobody has seen.
 */
public final class Sites {
    /** What the palaeontologists left in their chest. */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> DIG_LOOT = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.LOOT_TABLE, com.xdenside.dinosaurs.DinosaursMod.id("chests/dig_site"));
    private static final int MARGIN = 32;
    private static final double APART = 130;

    private static final Map<DeltaTerrain, Map<Site, Map<Long, Optional<BlockPos>>>> FOUND = new ConcurrentHashMap<>();
    private record Job(Site site, BlockPos at) {}
    private static final ArrayDeque<Job> WAITING = new ArrayDeque<>();

    private Sites() {}

    /** The site whose square holds this column; y is the ground. */
    public static Optional<BlockPos> around(Site site, DeltaTerrain terrain, int x, int z) {
        if (site == Site.VALLEY) {
            return Optional.ofNullable(terrain.valleyAt(x, z)).map(valley -> shelter(terrain, valley));
        }
        return inSquare(site, terrain, Math.floorDiv(x, site.square), Math.floorDiv(z, site.square));
    }

    /** Across the lake from the way in. */
    private static BlockPos shelter(DeltaTerrain terrain, DeltaTerrain.Valley valley) {
        double angle = valley.cleft() + 2.6 + Math.PI;
        int x = (int) Math.round(valley.x() + Math.cos(angle) * 24);
        int z = (int) Math.round(valley.z() + Math.sin(angle) * 24);
        return new BlockPos(x, Mth.floor(terrain.sample(x, z).height()), z);
    }

    public static boolean isClearing(DeltaTerrain terrain, int x, int z) {
        for (Site site : Site.values()) {
            if (within(site, terrain, x, z, site.clearing)) {
                return true;
            }
        }
        return false;
    }

    public static boolean within(Site site, DeltaTerrain terrain, int x, int z, double range) {
        return around(site, terrain, x, z).filter(at -> Mth.square((double) at.getX() - x) + Mth.square((double) at.getZ() - z) < range * range).isPresent();
    }

    private static Optional<BlockPos> inSquare(Site site, DeltaTerrain terrain, int cx, int cz) {
        Map<Site, Map<Long, Optional<BlockPos>>> found = FOUND.get(terrain);
        if (found == null) {
            if (FOUND.size() > 8) {
                FOUND.clear();
            }
            found = FOUND.computeIfAbsent(terrain, key -> {
                Map<Site, Map<Long, Optional<BlockPos>>> fresh = new EnumMap<>(Site.class);
                for (Site each : Site.values()) {
                    fresh.put(each, new ConcurrentHashMap<>());
                }
                return fresh;
            });
        }
        // Each kind looks only at the kinds before it, so the searches never wait for each other.
        return found.get(site).computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), key -> search(site, terrain, cx, cz));
    }

    private static Optional<BlockPos> search(Site site, DeltaTerrain terrain, int cx, int cz) {
        RandomSource random = RandomSource.create(Mth.getSeed(cx, 417 + site.ordinal() * 31, cz) ^ Double.doubleToLongBits(terrain.facingX()));
        for (int tries = 0; tries < 260; tries++) {
            int x = cx * site.square + MARGIN + random.nextInt(site.square - 2 * MARGIN);
            int z = cz * site.square + MARGIN + random.nextInt(site.square - 2 * MARGIN);
            if (Math.hypot(x, z) < site.calm) {
                continue;
            }
            DeltaTerrain.Sample middle = terrain.sample(x, z);
            if (site.zones.contains(middle.zone()) && middle.height() > DeltaTerrain.SEA_LEVEL + (site.wet() ? 0.6 : 2) && middle.view() < 0.35
                    && level(site, terrain, x, z, middle.height()) && alone(site, terrain, x, z)) {
                return Optional.of(new BlockPos(x, Mth.floor(middle.height()), z));
            }
        }
        return Optional.empty();
    }

    private static boolean level(Site site, DeltaTerrain terrain, int x, int z, double height) {
        for (int i = 1; i <= 3; i++) {
            int ring = site.level * i / 3;
            for (int k = 0; k < 8; k++) {
                DeltaTerrain.Sample there = terrain.sample(x + (int) Math.round(Math.cos(k * Math.PI / 4) * ring), z + (int) Math.round(Math.sin(k * Math.PI / 4) * ring));
                if (Math.abs(there.height() - height) > 1.5 + Math.min(4, ring * 0.16) || there.height() < DeltaTerrain.SEA_LEVEL + (site.wet() ? -2.5 : 1) || there.lava() > 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean alone(Site site, DeltaTerrain terrain, int x, int z) {
        for (Site other : Site.values()) {
            if (other.ordinal() >= site.ordinal()) {
                return true;
            }
            for (int i = -1; i <= 1; i += 2) {
                for (int j = -1; j <= 1; j += 2) {
                    BlockPos at = around(other, terrain, x + i * (int) APART, z + j * (int) APART).orElse(null);
                    if (at != null && Math.hypot(at.getX() - x, at.getZ() - z) < APART) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** The closest one to this column, if there is one within about two thousand blocks. */
    public static Optional<BlockPos> nearest(Site site, DeltaTerrain terrain, int x, int z) {
        if (site == Site.VALLEY) {
            return Optional.of(shelter(terrain, terrain.nearestValley(x, z)));
        }
        int cx = Math.floorDiv(x, site.square);
        int cz = Math.floorDiv(z, site.square);
        BlockPos best = null;
        for (int ring = 0; ring <= 3; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) {
                        BlockPos at = inSquare(site, terrain, cx + dx, cz + dz).orElse(null);
                        if (at != null && (best == null || Math.hypot(at.getX() - x, at.getZ() - z) < Math.hypot(best.getX() - x, best.getZ() - z))) {
                            best = at;
                        }
                    }
                }
            }
            if (best != null && Math.hypot(best.getX() - x, best.getZ() - z) < ring * site.square) {
                break;      // anything further out is further away
            }
        }
        return Optional.ofNullable(best);
    }

    // --- building ---------------------------------------------------------------------------------------------------

    /** Builds one right here and now, whatever the land; for tests and checks. */
    public static void buildHere(ServerLevel level, Site site, BlockPos at) {
        SiteBuilder.build(level, site, at);
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        ChunkPos chunk = event.getChunk().getPos();
        DeltaTerrain terrain = DeltaWorld.terrain(level);
        for (Site site : Site.values()) {
            around(site, terrain, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()).filter(at -> at.getX() >> 4 == chunk.x() && at.getZ() >> 4 == chunk.z()).ifPresent(at -> {
                SiteLog log = SiteLog.of(level);
                if (event.isNewChunk()) {
                    log.plan(at);       // land from before this mod version stays as the players left it
                }
                if (log.isPlanned(at)) {
                    WAITING.add(new Job(site, at));
                }
            });
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (WAITING.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD || level.getGameTime() % 4 != 0) {
            return;
        }
        for (int i = WAITING.size(); i > 0; i--) {
            Job job = WAITING.poll();
            int cx = job.at.getX() >> 4;
            int cz = job.at.getZ() >> 4;
            if (!level.hasChunk(cx, cz) || !SiteLog.of(level).isPlanned(job.at)) {
                continue;       // it is asked for again when the chunk comes back
            }
            if (surrounded(level, cx, cz, job.site.chunks)) {
                SiteLog.of(level).done(job.at);
                SiteBuilder.build(level, job.site, job.at);
                return;
            }
            WAITING.add(job);
        }
    }

    private static boolean surrounded(ServerLevel level, int cx, int cz, int chunks) {
        for (int x = -chunks; x <= chunks; x++) {
            for (int z = -chunks; z <= chunks; z++) {
                if (!level.hasChunk(cx + x, cz + z)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ServerLevel.OVERWORLD) {
            WAITING.clear();
        }
    }
}
