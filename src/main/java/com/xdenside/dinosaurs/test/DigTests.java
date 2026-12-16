package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.fossil.FossilBlock;
import com.xdenside.dinosaurs.fossil.FossilMaps;
import com.xdenside.dinosaurs.fossil.FossilSkullBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.site.Site;
import com.xdenside.dinosaurs.world.site.Sites;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The old digs in the warm lands and the fossil maps found there. */
public final class DigTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("dig_site_has_bones_and_a_chest", () -> DigTests::digSite);
        TESTS.register("fossil_map_points_to_a_skull", () -> DigTests::fossilMap);
    }

    private DigTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("dig"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 300, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    /** A stone floor well away from the other tests, so that a whole site fits on it; returns the middle of its top. */
    private static BlockPos ground(GameTestHelper test, int along, int reach) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).offset(along, 0, 0).atY(0);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -8, -reach), middle.offset(reach, 12, reach))) {
            level.setBlock(pos, pos.getY() < 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        return middle.below();
    }

    private static void digSite(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = ground(test, 3000, 16);
        Sites.buildHere(level, Site.DIG, middle);
        ChestBlockEntity chest = null;
        int bones = 0;
        int fossils = 0;
        boolean ladder = false;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-14, -8, -14), middle.offset(14, 10, 14))) {
            var state = level.getBlockState(pos);
            bones += state.is(ModBlocks.ANCIENT_BONE.get()) ? 1 : 0;
            fossils += state.getBlock() instanceof FossilBlock ? 1 : 0;
            ladder |= state.is(Blocks.LADDER);
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity found) {
                chest = found;
            }
        }
        check(test, bones >= 12, "a skeleton lies in the trench, bones: " + bones);
        check(test, fossils >= 4, "with fossils still in the rock, found " + fossils);
        check(test, ladder, "a ladder goes down into it");
        check(test, chest != null && Sites.DIG_LOOT.equals(chest.getLootTable()), "there is a chest with the dig loot");
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        chest.unpackLootTable(player);
        boolean map = false;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            map |= chest.getItem(i).is(ModItems.FOSSIL_MAP.get());
        }
        check(test, map, "and a fossil map in it");
        test.succeed();
    }

    private static void fossilMap(GameTestHelper test) {
        // in the prehistoric land the cross is always in the badlands or the canyons, and two maps never show the same spot
        for (long seed = 1; seed <= 6; seed++) {
            DeltaTerrain land = new DeltaTerrain(seed * 7919);
            BlockPos first = FossilMaps.spot(land, 0, 0, List.of()).orElse(null);
            check(test, first != null && Math.hypot(first.getX(), first.getZ()) <= FossilMaps.REACH + 1, "world " + seed + " has a skull to find from the start");
            DeltaTerrain.Zone zone = land.sample(first.getX(), first.getZ()).zone();
            check(test, zone == DeltaTerrain.Zone.BADLANDS || zone == DeltaTerrain.Zone.CANYON, "in the badlands or the canyons, not " + zone);
            BlockPos second = FossilMaps.spot(land, 0, 0, List.of(first)).orElse(null);
            check(test, second != null && first.distSqr(second) > 60 * 60, "the next map shows another one");
        }
        // reading one: it turns into a filled map with a red cross, and the skull is laid there once the land is loaded
        ServerLevel level = test.getLevel();
        FossilMaps maps = FossilMaps.of(level);
        maps.clear();
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FOSSIL_MAP.get()));
        InteractionResult result = ModItems.FOSSIL_MAP.get().use(level, player, InteractionHand.MAIN_HAND);
        ItemStack map = result instanceof InteractionResult.Success success ? success.heldItemTransformedTo() : null;
        check(test, map != null && map.is(Items.FILLED_MAP), "reading it gives a filled map");
        MapDecorations.Entry cross = map.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY).decorations().get("+");
        check(test, cross != null && maps.pending().size() == 1, "with a cross on it");
        BlockPos target = maps.pending().iterator().next();
        check(test, (int) cross.x() == target.getX() && (int) cross.z() == target.getZ(), "where the skull will be");
        List<long[]> forced = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setChunkForced((target.getX() >> 4) + dx, (target.getZ() >> 4) + dz, true);
                forced.add(new long[] {(target.getX() >> 4) + dx, (target.getZ() >> 4) + dz});
            }
        }
        test.runAfterDelay(120, () -> {
            forced.forEach(chunk -> level.setChunkForced((int) chunk[0], (int) chunk[1], false));
            check(test, maps.isLaid(target) && maps.pending().isEmpty(), "the skull is laid once the land there is loaded");
            boolean skull = false;
            for (BlockPos pos : BlockPos.betweenClosed(target.atY(level.getMinY()).offset(-1, 0, -1), target.atY(level.getMinY() + 200).offset(1, 0, 1))) {
                skull |= level.getBlockState(pos).getBlock() instanceof FossilSkullBlock;
            }
            check(test, skull, "a skull lies under the cross");
            maps.clear();
            test.succeed();
        });
    }
}
