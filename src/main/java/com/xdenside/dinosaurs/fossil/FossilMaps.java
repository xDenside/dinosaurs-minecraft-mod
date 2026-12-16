package com.xdenside.dinosaurs.fossil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.journal.JournalNotes;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import com.xdenside.dinosaurs.world.site.Sites;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where the fossil maps point. Each map that is read marks a new spot in the badlands or the canyons, as near as there is
 * one; the skull is laid there, in a little pit of fossil rock under a red flag, as soon as that land is loaded. Saved, so a
 * map read today still leads somewhere after a restart.
 */
public final class FossilMaps extends SavedData {
    private static final Codec<FossilMaps> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.listOf().fieldOf("pending").forGetter(maps -> List.copyOf(maps.pending)),
            BlockPos.CODEC.listOf().fieldOf("laid").forGetter(maps -> List.copyOf(maps.laid))).apply(i, FossilMaps::new));
    private static final SavedDataType<FossilMaps> TYPE = new SavedDataType<>(DinosaursMod.id("fossil_maps"), () -> new FossilMaps(List.of(), List.of()), CODEC);
    /** How far the map looks. The first badlands and canyons always lie well inside this. */
    public static final int REACH = 2400;
    /** Two maps never point to the same place. */
    private static final int APART = 64;
    private static final List<String> BADLANDS = List.of("tyrannosaurus", "triceratops", "spinosaurus", "velociraptor");
    private static final List<String> CANYON = List.of("triceratops", "velociraptor", "tyrannosaurus");

    private final Set<BlockPos> pending;
    private final Set<BlockPos> laid;

    private FossilMaps(List<BlockPos> pending, List<BlockPos> laid) {
        this.pending = new LinkedHashSet<>(pending);
        this.laid = new LinkedHashSet<>(laid);
    }

    public static FossilMaps of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Set<BlockPos> pending() {
        return java.util.Collections.unmodifiableSet(pending);
    }

    /** The spot the latest map points to, if any map has been read. */
    public Optional<BlockPos> latest() {
        List<BlockPos> from = new ArrayList<>(pending.isEmpty() ? laid : pending);
        return from.isEmpty() ? Optional.empty() : Optional.of(from.getLast());
    }

    public boolean isLaid(BlockPos at) {
        return laid.contains(at);
    }

    void claim(BlockPos at) {
        if (!laid.contains(at) && pending.add(at)) {
            setDirty();
        }
    }

    /** For tests: forget every spot. */
    public void clear() {
        pending.clear();
        laid.clear();
        setDirty();
    }

    // --- finding a spot ---------------------------------------------------------------------------------------------

    /** The nearest free spot for a skull, seen from this column; empty when there is none in reach. */
    public static Optional<BlockPos> find(ServerLevel level, BlockPos from) {
        FossilMaps maps = of(level);
        List<BlockPos> taken = new ArrayList<>(maps.pending);
        taken.addAll(maps.laid);
        ServerLevel world = level.getServer().overworld();
        if (!DeltaWorld.isPrehistoric(world)) {
            // An ordinary world has no badlands of ours: somewhere a fair walk away will do.
            RandomSource random = RandomSource.create(from.asLong() ^ world.getSeed() ^ taken.size() * 7919L);
            for (int tries = 0; tries < 16; tries++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double far = 220 + random.nextInt(200);
                BlockPos at = BlockPos.containing(from.getX() + Math.cos(angle) * far, from.getY(), from.getZ() + Math.sin(angle) * far);
                if (free(at, taken)) {
                    return Optional.of(at);
                }
            }
            return Optional.empty();
        }
        return spot(DeltaWorld.terrain(world), from.getX(), from.getZ(), taken);
    }

    /** Rings outwards from the column; the first good ground in the badlands or the canyons wins. */
    public static Optional<BlockPos> spot(DeltaTerrain terrain, int x0, int z0, Collection<BlockPos> taken) {
        for (int ring = 80; ring <= REACH; ring += 24) {
            int ways = Mth.clamp(ring / 18, 12, 64);
            double turn = (ring * 0.618) % 1.0;      // each ring starts somewhere else, so no straight lines of misses
            for (int k = 0; k < ways; k++) {
                double angle = (k + turn) / ways * Math.PI * 2;
                int x = x0 + (int) Math.round(Math.cos(angle) * ring);
                int z = z0 + (int) Math.round(Math.sin(angle) * ring);
                DeltaTerrain.Sample here = terrain.sample(x, z);
                if ((here.zone() == DeltaTerrain.Zone.BADLANDS || here.zone() == DeltaTerrain.Zone.CANYON) && good(terrain, here, x, z)) {
                    BlockPos at = new BlockPos(x, Mth.floor(here.height()), z);
                    if (free(at, taken)) {
                        return Optional.of(at);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Dry, fairly flat, no lava near, and clear of the sites. */
    private static boolean good(DeltaTerrain terrain, DeltaTerrain.Sample here, int x, int z) {
        if (here.height() < DeltaTerrain.SEA_LEVEL + 2 || here.lava() > 0 || Sites.isClearing(terrain, x, z)) {
            return false;
        }
        for (int k = 0; k < 4; k++) {
            DeltaTerrain.Sample there = terrain.sample(x + (k == 0 ? 4 : k == 1 ? -4 : 0), z + (k == 2 ? 4 : k == 3 ? -4 : 0));
            if (there.lava() > 0 || Math.abs(there.height() - here.height()) > 1.5) {
                return false;
            }
        }
        return true;
    }

    private static boolean free(BlockPos at, Collection<BlockPos> taken) {
        return taken.stream().allMatch(other -> Mth.square((double) other.getX() - at.getX()) + Mth.square((double) other.getZ() - at.getZ()) > APART * APART);
    }

    // --- the map ----------------------------------------------------------------------------------------------------

    /** A filled map round the spot, with a red cross on it, the way the game's own explorer maps are made. */
    public static ItemStack draw(ServerLevel level, BlockPos at) {
        ItemStack map = MapItem.create(level, at.getX(), at.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, at, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.dinosaurs.fossil_map.filled"));
        return map;
    }

    /** Reads a fossil map: claims the next spot and returns the filled map for it, or empty when nothing is in reach. */
    public static Optional<ItemStack> read(ServerLevel level, BlockPos from) {
        return find(level, from).map(at -> {
            of(level).claim(at);
            return draw(level, at);
        });
    }

    // --- laying the skull -------------------------------------------------------------------------------------------

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD || level.getGameTime() % 40 != 7) {
            return;
        }
        FossilMaps maps = of(level);
        if (maps.pending.isEmpty()) {
            return;
        }
        for (BlockPos at : List.copyOf(maps.pending)) {
            if (loaded(level, at)) {
                lay(level, at);
                maps.pending.remove(at);
                maps.laid.add(at);
                maps.setDirty();
            }
        }
    }

    /** The chunk and its neighbours are all there, so nothing is generated in the middle of a tick. */
    private static boolean loaded(ServerLevel level, BlockPos at) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.hasChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * A small square pit with the skull at the bottom, fossil rock in its sides, and a flagged stake beside it.
     * Returns where the skull is.
     */
    public static BlockPos lay(ServerLevel level, BlockPos spot) {
        int x0 = spot.getX();
        int z0 = spot.getZ();
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x0, z0) - 1;
        RandomSource random = RandomSource.create(spot.asLong() ^ level.getSeed());
        boolean canyon = DeltaWorld.isPrehistoric(level) && DeltaWorld.terrain(level).sample(x0, z0).zone() == DeltaTerrain.Zone.CANYON;
        BlockState rock = (canyon ? Blocks.TERRACOTTA : Blocks.TUFF).defaultBlockState();
        BlockState fossil = (canyon ? ModBlocks.FOSSIL_TERRACOTTA : ModBlocks.FOSSIL_TUFF).get().defaultBlockState();
        int flags = Block.UPDATE_CLIENTS;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean inside = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                for (int y = top - 3; y <= top + 3; y++) {
                    BlockPos pos = new BlockPos(x0 + dx, y, z0 + dz);
                    BlockState state;
                    if (y > top) {
                        state = level.getBlockState(pos).isAir() ? null : Blocks.AIR.defaultBlockState();       // plants and rubble off the top
                    } else if (inside && y >= top - 1) {
                        state = Blocks.AIR.defaultBlockState();
                    } else if (!inside && (y == top || level.getBlockState(pos).isAir() || !level.getFluidState(pos).isEmpty())) {
                        state = null;       // the ground round the pit stays as it is, and no wall stands out where the land falls away
                    } else {
                        state = random.nextInt(inside ? 5 : 3) == 0 ? fossil : rock;
                    }
                    if (state != null) {
                        level.setBlock(pos, state, flags);
                    }
                }
            }
        }
        BlockPos skull = new BlockPos(x0, top - 1, z0);
        level.setBlock(skull.below(), rock, flags);
        level.setBlock(skull, ModBlocks.SKULLS.get(kind(level, canyon, random)).get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), flags);
        // the stake: two posts and a red rag, at a corner of the pit
        BlockPos stake = new BlockPos(x0 + 2, top, z0 - 2);
        level.setBlock(stake, rock, flags);
        level.setBlock(stake.above(), Blocks.SPRUCE_FENCE.defaultBlockState(), flags);
        level.setBlock(stake.above(2), Blocks.SPRUCE_FENCE.defaultBlockState(), flags);
        level.setBlock(stake.above(3), Blocks.WOOL.pick(DyeColor.RED).defaultBlockState(), flags);
        return skull;
    }

    /** One that nobody has found yet, if any are left in this land. */
    private static String kind(ServerLevel level, boolean canyon, RandomSource random) {
        List<String> kinds = canyon ? CANYON : BADLANDS;
        JournalNotes notes = FieldJournal.of(level).notes();
        List<String> missing = kinds.stream().filter(kind -> !notes.entries().containsKey(JournalNotes.fossilKey(kind))).toList();
        List<String> from = missing.isEmpty() ? kinds : missing;
        return from.get(random.nextInt(from.size()));
    }
}
