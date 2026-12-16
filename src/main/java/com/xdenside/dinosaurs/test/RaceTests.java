package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.race.RaceFlagBlock;
import com.xdenside.dinosaurs.race.RaceFlags;
import com.xdenside.dinosaurs.race.Races;
import com.xdenside.dinosaurs.race.Racing;
import com.xdenside.dinosaurs.race.StartPostBlock;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Races (flags number themselves, a course is ridden in order, the post keeps the best time) and the field camera. */
public final class RaceTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("race_flags_number_themselves", () -> RaceTests::numbers);
        TESTS.register("race_is_ridden_in_order_and_timed", () -> RaceTests::race);
        TESTS.register("camera_photographs_what_is_in_the_frame", () -> RaceTests::camera);
    }

    private RaceTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("race"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 300, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    /** A stone floor high above the test with its chunks kept loaded; returns the first block above its middle. */
    private static BlockPos floor(GameTestHelper test, int up, int reach) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).above(up);
        for (int cx = (middle.getX() - reach) >> 4; cx <= (middle.getX() + reach) >> 4; cx++) {
            for (int cz = (middle.getZ() - reach) >> 4; cz <= (middle.getZ() + reach) >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -1, -reach), middle.offset(reach, -1, reach))) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
        }
        return middle;
    }

    private static void place(ServerLevel level, BlockPos at, ServerPlayer by) {
        level.setBlock(at, Races.RACE_FLAG.get().defaultBlockState(), 3);
        Races.RACE_FLAG.get().setPlacedBy(level, at, level.getBlockState(at), null, ItemStack.EMPTY);      // test players have no connection to tell
    }

    private static void camera(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 114, 20);
        ServerPlayer player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5);
        player.setYRot(-90);        // looking east
        player.setYHeadRot(-90);
        player.setXRot(0);
        check(test, com.xdenside.dinosaurs.camera.FieldCameraItem.subject(player) == null, "an empty view makes no picture");
        var dino = (com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity) com.xdenside.dinosaurs.registry.ModEntities.DINOSAURS.get(com.xdenside.dinosaurs.entity.dinosaur.Species.TRICERATOPS).get()
                .create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        dino.snapTo(middle.getX() + 12.5, middle.getY(), middle.getZ() + 0.5);
        dino.setNoAi(true);
        dino.makeYoung();
        level.addFreshEntity(dino);
        check(test, com.xdenside.dinosaurs.camera.FieldCameraItem.subject(player) == dino, "the animal in front is in the picture");
        ItemStack photo = com.xdenside.dinosaurs.camera.FieldCameraItem.photograph(level, player, dino);
        var lore = photo.get(net.minecraft.core.component.DataComponents.LORE);
        check(test, photo.is(com.xdenside.dinosaurs.camera.Camera.PHOTOGRAPH.get()) && lore != null && lore.lines().size() >= 2, "a photograph with the day and the moment");
        var journal = com.xdenside.dinosaurs.journal.FieldJournal.of(level);
        com.xdenside.dinosaurs.journal.FieldJournal.photo(player, dino.species());
        check(test, journal.notes().entries().containsKey(com.xdenside.dinosaurs.journal.FieldJournal.photoKey(dino.species())), "the first one goes into the journal");
        dino.discard();
        test.succeed();
    }

    private static void numbers(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 86, 12);
        ServerPlayer player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        List<BlockPos> spots = List.of(middle.offset(8, 0, 0), middle.offset(-8, 0, 3), middle.offset(0, 0, 9));
        spots.forEach(at -> place(level, at, player));
        // the race test next door may have flags out too, so only the steps between these three are checked
        int one = level.getBlockState(spots.get(0)).getValue(RaceFlagBlock.NUMBER);
        for (int i = 1; i < spots.size(); i++) {
            check(test, level.getBlockState(spots.get(i)).getValue(RaceFlagBlock.NUMBER) == one + i, "flag " + (i + 1) + " took the next number");
        }
        check(test, RaceFlags.of(level).course(level, middle).stream().filter(spots::contains).toList().equals(spots), "the course is in order");
        level.removeBlock(spots.get(1), false);
        check(test, RaceFlags.of(level).course(level, middle).stream().filter(spots::contains).toList().equals(List.of(spots.get(0), spots.get(2))),
                "a flag taken away leaves the course");
        level.removeBlock(spots.get(0), false);
        level.removeBlock(spots.get(2), false);
        test.succeed();
    }

    private static void race(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 100, 30);
        ServerPlayer player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);

        BlockPos post = middle;
        level.setBlock(post, Races.START_POST.get().defaultBlockState(), 3);
        BlockPos first = middle.offset(20, 0, 0);
        BlockPos second = middle.offset(0, 0, 20);
        place(level, first, player);
        place(level, second, player);
        player.setPos(post.getX() + 2.5, post.getY(), post.getZ() + 0.5);
        Racing.startOrStop(level, post, player);
        check(test, Racing.racing(player) && Racing.passed(player) == 0, "clicking the post starts a race");
        Racing.go(player);
        // riding past the second flag first does not count: they go in order
        player.setPos(second.getX() + 0.5, second.getY(), second.getZ() + 0.5);
        test.runAfterDelay(3, () -> {
            check(test, Racing.passed(player) == 0, "the second flag does not count before the first");
            player.setPos(first.getX() + 0.5, first.getY(), first.getZ() + 0.5);
        });
        test.runAfterDelay(6, () -> {
            check(test, Racing.passed(player) == 1, "the first flag is passed");
            player.setPos(second.getX() + 1.5, second.getY(), second.getZ() + 0.5);
        });
        test.runAfterDelay(9, () -> {
            check(test, Racing.passed(player) == 2, "then the second");
            player.setPos(post.getX() + 2.5, post.getY(), post.getZ() + 0.5);
        });
        test.runAfterDelay(12, () -> {
            check(test, !Racing.racing(player), "back at the post the race is over");
            check(test, level.getBlockEntity(post) instanceof StartPostBlock.Post board && board.best().containsKey(player.getGameProfile().name()),
                    "and the post keeps the time");
            level.removeBlock(first, false);
            level.removeBlock(second, false);
            level.removeBlock(post, false);
            test.succeed();
        });
    }
}
