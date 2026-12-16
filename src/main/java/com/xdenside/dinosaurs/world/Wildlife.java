package com.xdenside.dinosaurs.world;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import com.xdenside.dinosaurs.world.site.Site;
import com.xdenside.dinosaurs.world.site.Sites;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Fills new land with dinosaurs. The world is divided into squares and each square gets one group that fits the land
 * there, so there is always something to find; vanilla spawning alone leaves big animals out of rough country.
 */
public final class Wildlife {
    private static final int SQUARE = 5;      // chunks
    private static final double CALM_START = 120;

    private record Group(DinosaurSpecies species, int weight, int least, int most) {}

    /** Empty country. */
    private static Group nobody(int weight) {
        return new Group(Species.PACHYRHINOSAURUS, weight, 0, 0);
    }

    private static final Map<DeltaTerrain.Zone, List<Group>> GROUPS = new EnumMap<>(Map.ofEntries(
            Map.entry(DeltaTerrain.Zone.RIVER, List.of(
                    new Group(Species.PTERANODON, 2, 2, 3), new Group(Species.PARASAUROLOPHUS, 3, 3, 5), new Group(Species.BRACHIOSAURUS, 1, 1, 2),
                    new Group(Species.SPINOSAURUS, 1, 1, 1))),
            Map.entry(DeltaTerrain.Zone.FLATS, List.of(
                    new Group(Species.TRICERATOPS, 4, 4, 6), new Group(Species.PARASAUROLOPHUS, 4, 5, 8), new Group(Species.BRACHIOSAURUS, 3, 2, 4),
                    new Group(Species.TYRANNOSAURUS, 1, 1, 1), new Group(Species.PTERANODON, 1, 2, 3), new Group(Species.GALLIMIMUS, 4, 8, 12),
                    new Group(Species.DIPLODOCUS, 2, 3, 5), new Group(Species.COMPSOGNATHUS, 3, 4, 7), new Group(Species.QUETZALCOATLUS, 1, 1, 2))),
            Map.entry(DeltaTerrain.Zone.GROVE, List.of(
                    new Group(Species.PARASAUROLOPHUS, 5, 4, 7), new Group(Species.TRICERATOPS, 3, 3, 5), new Group(Species.VELOCIRAPTOR, 1, 3, 3), new Group(Species.GALLIMIMUS, 2, 6, 9),
                    new Group(Species.DIPLODOCUS, 1, 3, 4), new Group(Species.COMPSOGNATHUS, 4, 4, 8),
                    new Group(Species.THERIZINOSAURUS, 1, 1, 2), new Group(Species.TROODON, 1, 3, 4),
                    new Group(Species.IGUANODON, 2, 3, 5), new Group(Species.MICRORAPTOR, 2, 2, 4))),
            Map.entry(DeltaTerrain.Zone.JUNGLE, List.of(
                    new Group(Species.VELOCIRAPTOR, 4, 3, 5), new Group(Species.TYRANNOSAURUS, 1, 1, 1), new Group(Species.PARASAUROLOPHUS, 2, 3, 5),
                    new Group(Species.ANKYLOSAURUS, 2, 1, 2), new Group(Species.COMPSOGNATHUS, 2, 4, 6), new Group(Species.THERIZINOSAURUS, 1, 1, 1),
                    new Group(Species.IGUANODON, 1, 2, 4))),
            Map.entry(DeltaTerrain.Zone.VOLCANO, List.of(
                    new Group(Species.ANKYLOSAURUS, 5, 2, 3), new Group(Species.PTERANODON, 2, 2, 3), new Group(Species.VELOCIRAPTOR, 1, 2, 4))),
            Map.entry(DeltaTerrain.Zone.TOWERS, List.of(
                    new Group(Species.PTERANODON, 4, 3, 5), new Group(Species.VELOCIRAPTOR, 2, 3, 4), new Group(Species.ANKYLOSAURUS, 2, 1, 2))),
            Map.entry(DeltaTerrain.Zone.HIGHLANDS, List.of(
                    new Group(Species.BRACHIOSAURUS, 4, 2, 4), new Group(Species.PTERANODON, 2, 2, 4), new Group(Species.ANKYLOSAURUS, 2, 2, 3),
                    new Group(Species.TRICERATOPS, 1, 3, 4), new Group(Species.DIPLODOCUS, 1, 3, 4), new Group(Species.QUETZALCOATLUS, 1, 1, 2))),
            Map.entry(DeltaTerrain.Zone.VALLEY, List.of(      // nothing with sharp teeth ever found the way in
                    new Group(Species.PARASAUROLOPHUS, 3, 4, 6), new Group(Species.TRICERATOPS, 3, 3, 5), new Group(Species.BRACHIOSAURUS, 2, 2, 3), new Group(Species.GALLIMIMUS, 2, 6, 9))),
            // the Conifer Valleys
            Map.entry(DeltaTerrain.Zone.CONIFER, List.of(
                    new Group(Species.STEGOSAURUS, 5, 2, 4), new Group(Species.ALLOSAURUS, 2, 2, 2), new Group(Species.BRACHIOSAURUS, 1, 2, 3), new Group(Species.PARASAUROLOPHUS, 1, 3, 5),
                    new Group(Species.DIPLODOCUS, 2, 3, 5), new Group(Species.COMPSOGNATHUS, 3, 4, 6),
                    new Group(Species.THERIZINOSAURUS, 3, 1, 3), new Group(Species.TROODON, 2, 3, 5),
                    new Group(Species.IGUANODON, 2, 3, 5), new Group(Species.MICRORAPTOR, 3, 2, 4), new Group(Species.KENTROSAURUS, 3, 2, 4))),
            Map.entry(DeltaTerrain.Zone.PEAKS, List.of(
                    new Group(Species.PTERANODON, 3, 2, 3), new Group(Species.ALLOSAURUS, 1, 1, 2), nobody(3))),
            Map.entry(DeltaTerrain.Zone.LAKE, List.of(
                    new Group(Species.PTERANODON, 2, 2, 3))),
            // the Snowlands
            Map.entry(DeltaTerrain.Zone.SNOWFIELD, List.of(
                    new Group(Species.PACHYRHINOSAURUS, 4, 4, 7), new Group(Species.NANUQSAURUS, 1, 1, 2), nobody(1))),
            Map.entry(DeltaTerrain.Zone.SNOW_WOOD, List.of(
                    new Group(Species.NANUQSAURUS, 2, 2, 2), new Group(Species.PACHYRHINOSAURUS, 2, 3, 5), nobody(1))),
            Map.entry(DeltaTerrain.Zone.GLACIER, List.of(
                    new Group(Species.NANUQSAURUS, 1, 1, 2), nobody(4))),
            // Plesiosaurs in the shallows, Pteranodons fishing, parasaurs grazing the dune grass.
            Map.entry(DeltaTerrain.Zone.COAST, List.of(new Group(Species.PLESIOSAURUS, 3, 2, 3), new Group(Species.PTERANODON, 3, 2, 4),
                    new Group(Species.PARASAUROLOPHUS, 2, 3, 5), new Group(Species.ARCHELON, 1, 1, 1), nobody(2))),
            // Out at sea, and the one reason to think twice before swimming out there.
            Map.entry(DeltaTerrain.Zone.SEA, List.of(new Group(Species.PLESIOSAURUS, 3, 2, 3), new Group(Species.MOSASAURUS, 1, 1, 1),
                    new Group(Species.ICHTHYOSAURUS, 3, 3, 5), new Group(Species.ARCHELON, 2, 1, 2), nobody(4))),
            // The river swamp: fishers and the crocodile in the shallows, wading plant eaters between them.
            Map.entry(DeltaTerrain.Zone.SWAMP, List.of(new Group(Species.SARCOSUCHUS, 2, 1, 1), new Group(Species.BARYONYX, 3, 1, 2), new Group(Species.SPINOSAURUS, 2, 1, 1),
                    new Group(Species.PARASAUROLOPHUS, 3, 3, 5), new Group(Species.PTERANODON, 1, 2, 3), new Group(Species.COMPSOGNATHUS, 1, 3, 5), new Group(Species.TROODON, 2, 3, 4), nobody(2))),
            // The volcanic badlands: Protoceratops herds, the egg thieves that follow them, tough armour and fliers riding the heat.
            Map.entry(DeltaTerrain.Zone.BADLANDS, List.of(new Group(Species.PROTOCERATOPS, 6, 3, 5), new Group(Species.OVIRAPTOR, 3, 1, 2),
                    new Group(Species.ANKYLOSAURUS, 2, 2, 3), new Group(Species.QUETZALCOATLUS, 1, 1, 2), new Group(Species.VELOCIRAPTOR, 1, 2, 3),
                    new Group(Species.CARNOTAURUS, 2, 1, 1), nobody(3))),
            // The red canyons: domeheads and runners on the open floor, spitters among the rocks, the giant flier overhead.
            Map.entry(DeltaTerrain.Zone.CANYON, List.of(new Group(Species.PACHYCEPHALOSAURUS, 5, 2, 4), new Group(Species.DILOPHOSAURUS, 4, 2, 3), new Group(Species.DEINONYCHUS, 2, 3, 4),
                    new Group(Species.GALLIMIMUS, 3, 6, 9), new Group(Species.QUETZALCOATLUS, 2, 1, 2), new Group(Species.PTERANODON, 1, 2, 3), nobody(2)))));

    private static final ArrayDeque<ChunkPos> WAITING = new ArrayDeque<>();
    private static final int TERRITORY = 200;

    private Wildlife() {}

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level) || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        ChunkPos chunk = event.getChunk().getPos();
        RandomSource random = squareRandom(level, Math.floorDiv(chunk.x(), SQUARE), Math.floorDiv(chunk.z(), SQUARE));
        if (Math.floorMod(chunk.x(), SQUARE) == random.nextInt(SQUARE) && Math.floorMod(chunk.z(), SQUARE) == random.nextInt(SQUARE)) {
            WAITING.add(chunk);
        }
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ServerLevel.OVERWORLD) {
            WAITING.clear();
        }
    }

    /** One group at a time, once the land around it is there too. */
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (WAITING.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD || level.getGameTime() % 3 != 0) {
            return;
        }
        for (int i = Math.min(WAITING.size(), 12); i > 0; i--) {
            ChunkPos chunk = WAITING.poll();
            if (!level.hasChunk(chunk.x(), chunk.z())) {
                continue;
            }
            if (surrounded(level, chunk)) {
                settle(level, chunk);
                return;
            }
            WAITING.add(chunk);
        }
    }

    private static boolean surrounded(ServerLevel level, ChunkPos chunk) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!level.hasChunk(chunk.x() + x, chunk.z() + z)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static RandomSource squareRandom(ServerLevel level, int x, int z) {
        return RandomSource.create(level.getSeed() ^ Mth.getSeed(x, 91, z));
    }

    private static void settle(ServerLevel level, ChunkPos chunk) {
        BlockPos centre = new BlockPos(chunk.getMiddleBlockX(), 0, chunk.getMiddleBlockZ());
        double far = Math.sqrt(centre.distSqr(BlockPos.ZERO));
        if (far < 60 || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
            return;      // the opening view has its own animals
        }
        for (Site site : Site.values()) {
            if (!site.gone() && Sites.within(site, DeltaWorld.terrain(level), centre.getX(), centre.getZ(), site.keepOff)) {
                return;      // nobody lives beside a T. rex nest, or on top of a camp
            }
        }
        RandomSource random = squareRandom(level, chunk.x(), chunk.z());
        List<Group> groups = GROUPS.get(DeltaWorld.terrain(level).sample(centre.getX(), centre.getZ()).zone()).stream()
                .filter(group -> far > CALM_START || !hunts(group.species())).toList();
        if (groups.isEmpty()) {
            return;
        }
        int pick = random.nextInt(groups.stream().mapToInt(Group::weight).sum());
        for (Group group : groups) {
            pick -= group.weight();
            if (pick < 0) {
                if (group.species() == Species.TYRANNOSAURUS && kingNear(level, centre)) {
                    return;
                }
                int count = random.nextIntBetweenInclusive(group.least(), group.most());
                List<DinosaurEntity> herd = new ArrayList<>();
                for (int tries = 0; count > 0 && tries < 50; tries++) {
                    BlockPos at = centre.offset(random.nextInt(31) - 15, 0, random.nextInt(31) - 15);
                    DinosaurEntity dino = place(level, group.species(), at, random, count % 3 == 1 && group.most() > 2);
                    if (dino != null) {
                        herd.add(dino);
                        count--;
                    }
                }
                // Plenty of parasaur herds about; not every one is breeding.
                if (ModBlocks.NESTS.containsKey(group.species()) && group.species() != Species.TYRANNOSAURUS && (group.species() != Species.PARASAUROLOPHUS || random.nextInt(5) < 3)) {
                    nest(level, centre, 15, herd, random);
                }
                return;
            }
        }
    }

    /** One king to a territory: neither a lair nor another T. rex within reach. */
    private static boolean kingNear(ServerLevel level, BlockPos centre) {
        return Sites.within(Site.LAIR, DeltaWorld.terrain(level), centre.getX(), centre.getZ(), TERRITORY)
                || !level.getEntitiesOfClass(ApexPredatorEntity.class, new AABB(centre).inflate(TERRITORY, 400, TERRITORY), rex -> !rex.isTame() && rex.species() == Species.TYRANNOSAURUS).isEmpty();
    }

    /** Gives a herd a nest on level ground and a home around it. */
    static boolean nest(ServerLevel level, BlockPos centre, int spread, List<DinosaurEntity> herd, RandomSource random) {
        for (int tries = 0; tries < 60 && !herd.isEmpty(); tries++) {
            BlockPos column = centre.offset(random.nextInt(spread * 2 + 1) - spread, 0, random.nextInt(spread * 2 + 1) - spread);
            level.getChunk(column.getX() >> 4, column.getZ() >> 4);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, column);
            if (Math.abs(pos.getY() - DeltaWorld.terrain(level).sample(column.getX(), column.getZ()).height()) > 3 || !level(level, pos)) {
                continue;
            }
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
                if (!level.getBlockState(near).isAir()) {
                    level.setBlock(near, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            level.setBlock(pos, ModBlocks.NESTS.get(herd.getFirst().species()).get().defaultBlockState().setValue(NestBlock.EGGS, random.nextIntBetweenInclusive(1, 3)), Block.UPDATE_ALL);
            herd.forEach(dino -> dino.setHomeTo(pos, 26));
            return true;
        }
        return false;
    }

    /** Solid, flat ground three blocks wide with nothing but plants on it. */
    private static boolean level(ServerLevel level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (!level.getBlockState(near).getCollisionShape(level, near).isEmpty() || !level.getFluidState(near).isEmpty()
                    || !level.getBlockState(near.below()).isFaceSturdy(level, near.below(), Direction.UP) || !level.getFluidState(near.above()).isEmpty()) {
                return false;
            }
        }
        return level.getEntitiesOfClass(DinosaurEntity.class, new AABB(pos).inflate(1)).isEmpty();
    }

    private static boolean hunts(DinosaurSpecies species) {
        return species.behaviorClass() == BehaviorClass.APEX_PREDATOR || species.behaviorClass() == BehaviorClass.PACK_HUNTER || species == Species.MOSASAURUS;
    }

    /** Puts one animal on dry ground in that column, or returns null when it does not fit there. */
    public static DinosaurEntity place(ServerLevel level, DinosaurSpecies species, BlockPos column, RandomSource random, boolean young) {
        level.getChunk(column.getX() >> 4, column.getZ() >> 4);      // without it the ground reads as the bottom of the world
        if (species.behaviorClass() == BehaviorClass.SWIMMER) {
            return swimmer(level, species, column, random);
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        boolean flies = species.behaviorClass() == BehaviorClass.FLYER;
        if (!flies && !level.getFluidState(pos.below()).isEmpty() || level.getFluidState(pos.below()).is(FluidTags.LAVA)) {
            return null;
        }
        // Branches count as ground for the game; nobody starts up a tree.
        if (!flies && pos.getY() > DeltaWorld.terrain(level).sample(column.getX(), column.getZ()).height() + 5) {
            return null;
        }
        DinosaurEntity dino = ModEntities.DINOSAURS.get(species).get().create(level, EntitySpawnReason.EVENT);
        if (dino == null) {
            return null;
        }
        if (young && dino instanceof HerdGrazerEntity grazer) {
            grazer.makeYoung();
        }
        dino.snapTo(pos.getX() + 0.5, pos.getY() + (flies ? 22 + random.nextInt(14) : 0), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
        dino.yBodyRot = dino.yHeadRot = dino.getYRot();
        // It is wider than a block: on a slope, lift it until no part is inside the hill, or it suffocates.
        for (int up = 0; up < 5 && !level.noCollision(dino); up++) {
            dino.setPos(dino.getX(), dino.getY() + 1, dino.getZ());
        }
        if (!level.noCollision(dino) || !flies && nearLava(level, dino.getBoundingBox().inflate(3, 2, 3))) {
            return null;
        }
        dino.setPersistenceRequired();
        return level.addFreshEntity(dino) ? dino : null;
    }

    /** Somewhere in the water of that column, deep enough for its kind: the Mosasaurus only far out. */
    private static DinosaurEntity swimmer(ServerLevel level, DinosaurSpecies species, BlockPos column, RandomSource random) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ());
        int deep = top - floor;
        if (!level.getFluidState(new BlockPos(column.getX(), top - 1, column.getZ())).is(FluidTags.WATER)
                || deep < (species == Species.MOSASAURUS ? com.xdenside.dinosaurs.entity.dinosaur.SwimmerEntity.DEEP + 3 : 3)) {
            return null;
        }
        DinosaurEntity dino = ModEntities.DINOSAURS.get(species).get().create(level, EntitySpawnReason.EVENT);
        if (dino == null) {
            return null;
        }
        double room = Math.max(0, deep - dino.getBbHeight() - 1);
        dino.snapTo(column.getX() + 0.5, floor + 0.5 + random.nextDouble() * room, column.getZ() + 0.5, random.nextFloat() * 360, 0);
        dino.yBodyRot = dino.yHeadRot = dino.getYRot();
        if (!level.noCollision(dino)) {
            return null;
        }
        dino.setPersistenceRequired();
        return level.addFreshEntity(dino) ? dino : null;
    }

    private static boolean nearLava(ServerLevel level, AABB box) {
        return BlockPos.betweenClosedStream(box).anyMatch(pos -> level.hasChunkAt(pos) && level.getFluidState(pos).is(FluidTags.LAVA));
    }
}
