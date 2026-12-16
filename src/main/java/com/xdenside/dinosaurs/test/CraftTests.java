package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Coat;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.ranch.CanoeEntity;
import com.xdenside.dinosaurs.ranch.FossilLabBlock;
import com.xdenside.dinosaurs.ranch.FossilLabBlockEntity;
import com.xdenside.dinosaurs.ranch.HitchingPostBlock;
import com.xdenside.dinosaurs.ranch.IncubatorBlock;
import com.xdenside.dinosaurs.ranch.IncubatorBlockEntity;
import com.xdenside.dinosaurs.ranch.PaddockGateBlock;
import com.xdenside.dinosaurs.ranch.Ranch;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.registry.ModItems;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Things to build: the incubator and heat lamp, the fossil lab, the paddock gate, the hitching post and the canoe. */
public final class CraftTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("incubator_hatches_without_fire_and_keeps_coats", () -> CraftTests::incubator);
        TESTS.register("heat_lamp_warms_eggs", () -> CraftTests::heatLamp);
        TESTS.register("fossil_lab_brings_back_the_right_egg", () -> CraftTests::lab);
        TESTS.register("paddock_gate_lets_a_big_mount_through", () -> CraftTests::gate);
        TESTS.register("hitching_post_keeps_a_tame_in_place", () -> CraftTests::post);
        TESTS.register("canoe_floats_seats_two_and_is_towed", () -> CraftTests::canoe);
    }

    private CraftTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("craft"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 400, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    /**
     * A cleared place of its own high above the test plot: the plots lie a few blocks apart, so floors and walls of
     * neighbours would overlap down there. Each test of this class has its own height, so they never meet either.
     * A game test only ticks its own chunk, so the chunks the place reaches into are kept loaded (and left so: another
     * test may have asked for the same ones).
     */
    private record Plot(GameTestHelper test, BlockPos middle, int reach) {
        static Plot of(GameTestHelper test, int k, int reach) {
            ServerLevel level = test.getLevel();
            BlockPos middle = test.absolutePos(BlockPos.ZERO).above(56 + 12 * k);
            Plot plot = new Plot(test, middle, reach);
            for (int cx = (middle.getX() - reach - 4) >> 4; cx <= (middle.getX() + reach + 4) >> 4; cx++) {
                for (int cz = (middle.getZ() - reach - 4) >> 4; cz <= (middle.getZ() + reach + 4) >> 4; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -1, -reach), middle.offset(reach, 10, reach))) {
                level.setBlock(pos, pos.getY() < middle.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
            return plot;
        }

        BlockPos pos(BlockPos at) {
            return middle.offset(at);
        }

        Vec3 vec(Vec3 at) {
            return Vec3.atLowerCornerOf(middle).add(at);
        }

        Vec3 rel(Vec3 absolute) {
            return absolute.subtract(Vec3.atLowerCornerOf(middle));
        }

        void set(BlockPos at, Block block) {
            set(at, block.defaultBlockState());
        }

        void set(BlockPos at, BlockState state) {
            test.getLevel().setBlock(pos(at), state, 3);
        }

        BlockState state(BlockPos at) {
            return test.getLevel().getBlockState(pos(at));
        }

        <T> T entity(BlockPos at, Class<T> type) {
            return type.cast(test.getLevel().getBlockEntity(pos(at)));
        }

        /** Clears up. */
        void done() {
            ServerLevel level = test.getLevel();
            // only its own slice: the other tests of this class lie twelve blocks above and below
            level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, AABB.encapsulatingFullBlocks(middle.offset(-reach - 2, -1, -reach - 2), middle.offset(reach + 2, 10, reach + 2)),
                    e -> !(e instanceof Player)).forEach(e -> e.discard());
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -1, -reach), middle.offset(reach, 10, reach))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
    }

    private static CompanionEntity animal(Plot plot, DinosaurSpecies species, Vec3 at) {
        CompanionEntity dino = (CompanionEntity) ModEntities.DINOSAURS.get(species).get().create(plot.test().getLevel(), EntitySpawnReason.COMMAND);
        dino.snapTo(plot.vec(at));
        dino.setNoAi(true);
        dino.setNoGravity(true);
        plot.test().getLevel().addFreshEntity(dino);
        return dino;
    }

    private static BlockHitResult hit(BlockPos absolute) {
        return new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
    }

    /** Clicks the block at a place in the plot with whatever the player holds. */
    private static void click(Plot plot, Player player, BlockPos at) {
        ServerLevel level = plot.test().getLevel();
        BlockPos pos = plot.pos(at);
        BlockState state = level.getBlockState(pos);
        ItemStack held = player.getMainHandItem();
        var result = held.isEmpty() ? net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND
                : state.useItemOn(held, level, player, InteractionHand.MAIN_HAND, hit(pos));
        if (result instanceof net.minecraft.world.InteractionResult.TryEmptyHandInteraction) {
            state.useWithoutItem(level, player, hit(pos));
        }
    }

    private static void incubator(GameTestHelper test) {
        Plot plot = Plot.of(test, 0, 4);
        BlockPos at = BlockPos.ZERO;
        plot.set(at, Ranch.INCUBATOR.get());
        check(test, !EggBlockEntity.warm(test.getLevel(), plot.pos(at)), "no fire anywhere near");
        // an egg from two tame parents is picked up: it keeps their coats
        BlockPos laidAt = new BlockPos(2, 0, 0);
        plot.set(laidAt, ModBlocks.TRICERATOPS_EGG.get());
        EggBlockEntity laid = plot.entity(laidAt, EggBlockEntity.class);
        ItemStack carried = new ItemStack(ModBlocks.TRICERATOPS_EGG.get());
        EggBlockEntity.toItem(carried, Coat.GOLDEN.ordinal(), Coat.MOSSY.ordinal(), false);
        laid.fromItem(carried);
        List<ItemStack> drops = Block.getDrops(plot.state(laidAt), test.getLevel(), plot.pos(laidAt), laid);
        check(test, drops.size() == 1 && drops.getFirst().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("Mother", -1) == Coat.GOLDEN.ordinal(),
                "a picked-up egg remembers its parents");
        plot.set(laidAt, Blocks.AIR);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst());
        click(plot, player, at);
        IncubatorBlockEntity incubator = plot.entity(at, IncubatorBlockEntity.class);
        check(test, player.getMainHandItem().isEmpty() && IncubatorBlock.kind(plot.state(at)) == Species.TRICERATOPS, "the egg goes in");
        check(test, incubator.mother() == Coat.GOLDEN.ordinal() && incubator.father() == Coat.MOSSY.ordinal(), "with its parents' coats");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.EGGS.get(Species.VELOCIRAPTOR).get()));
        click(plot, player, at);
        check(test, player.getMainHandItem().getCount() == 1, "it holds one egg");
        incubator.warmFor(100000);
        BlockPos top = plot.pos(at.above());
        test.succeedWhen(() -> {
            var babies = test.getLevel().getEntitiesOfClass(CompanionEntity.class, new AABB(top).inflate(1.5), dino -> dino.species() == Species.TRICERATOPS);
            check(test, babies.size() == 1 && babies.getFirst().young(), "a hatchling climbs out on top, without a fire");
            check(test, IncubatorBlock.kind(plot.state(at)) == null, "and the incubator is empty again");
            plot.done();
        });
    }

    private static void heatLamp(GameTestHelper test) {
        Plot plot = Plot.of(test, 1, 7);
        ServerLevel level = test.getLevel();
        BlockPos egg = plot.pos(BlockPos.ZERO);
        plot.set(BlockPos.ZERO, ModBlocks.TRICERATOPS_EGG.get());
        check(test, !EggBlockEntity.warm(level, egg), "cold by itself");
        plot.set(new BlockPos(5, 0, 0), Ranch.HEAT_LAMP.get());
        check(test, !EggBlockEntity.warm(level, egg), "a lamp five blocks off is too far");
        plot.set(new BlockPos(5, 0, 0), Blocks.AIR);
        plot.set(new BlockPos(3, 0, 0), Ranch.HEAT_LAMP.get());
        check(test, EggBlockEntity.warm(level, egg), "three blocks off it is as good as a fire");
        plot.set(new BlockPos(3, 0, 0), Blocks.AIR);
        plot.set(new BlockPos(1, 3, 0), Blocks.STONE);
        plot.set(new BlockPos(1, 2, 0), Ranch.HEAT_LAMP.get().defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        check(test, EggBlockEntity.warm(level, egg), "hung up above the nest too");
        plot.done();
        test.succeed();
    }

    private static void lab(GameTestHelper test) {
        Plot plot = Plot.of(test, 2, 4);
        BlockPos at = BlockPos.ZERO;
        plot.set(at, Ranch.FOSSIL_LAB.get());
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 3));
        click(plot, player, at);
        check(test, player.getMainHandItem().getCount() == 3, "it takes nothing else");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.SKULLS.get("mosasaurus").get()));
        click(plot, player, at);
        check(test, player.getMainHandItem().getCount() == 1 && !plot.state(at).getValue(FossilLabBlock.SKULL), "a Mosasaurus skull gives no egg: it is handed back");
        for (ItemStack part : List.of(new ItemStack(ModBlocks.SKULLS.get("spinosaurus").get()), new ItemStack(ModItems.INSECT_AMBER.get()), new ItemStack(Items.BONE_BLOCK))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, part);
            click(plot, player, at);
            check(test, part.isEmpty(), "it takes " + part.getItem());
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INSECT_AMBER.get()));
        click(plot, player, at);
        check(test, player.getMainHandItem().getCount() == 1, "one of each is enough");
        BlockState state = plot.state(at);
        check(test, state.getValue(FossilLabBlock.SKULL) && state.getValue(FossilLabBlock.AMBER) && state.getValue(FossilLabBlock.BONE) && state.getValue(FossilLabBlock.WORKING),
                "all three lie on the bench and the work begins");
        plot.entity(at, FossilLabBlockEntity.class).hurry();
        var random = net.minecraft.util.RandomSource.create(11);
        int rare = 0;
        for (int i = 0; i < 2000; i++) {
            rare += Coat.hatch(-1, -1, true, random).rare ? 1 : 0;
        }
        check(test, rare > 300 && rare < 520, "one lab egg in five hatches in a rare coat, " + rare);
        BlockPos pos = plot.pos(at);
        test.succeedWhen(() -> {
            var eggs = test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2), item -> item.getItem().is(ModBlocks.EGGS.get(Species.SPINOSAURUS).get().asItem()));
            check(test, eggs.size() == 1, "a Spinosaurus egg rolls out");
            check(test, eggs.getFirst().getItem().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("Lab", false), "marked as from the lab");
            check(test, !plot.state(at).getValue(FossilLabBlock.WORKING) && !plot.state(at).getValue(FossilLabBlock.SKULL), "and the bench is clear");
            plot.done();
        });
    }

    private static void gate(GameTestHelper test) {
        Plot plot = Plot.of(test, 3, 7);
        for (int x = -6; x <= 6; x++) {
            if (Math.abs(x) > 1) {
                for (int y = 0; y <= 3; y++) {
                    plot.set(new BlockPos(x, y, 0), Blocks.STONE);
                }
            }
        }
        BlockState middle = Ranch.PADDOCK_GATE.get().defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH);
        plot.set(new BlockPos(0, 0, 0), middle);
        plot.set(new BlockPos(-1, 0, 0), middle.setValue(PaddockGateBlock.PART, PaddockGateBlock.Part.LEFT));
        plot.set(new BlockPos(1, 0, 0), middle.setValue(PaddockGateBlock.PART, PaddockGateBlock.Part.RIGHT));
        CompanionEntity dino = animal(plot, Species.TRICERATOPS, new Vec3(0.5, 0, 3.5));
        double width = dino.getBbWidth();
        AABB inGate = dino.getDimensions(dino.getPose()).makeBoundingBox(plot.vec(new Vec3(0.5, 0.01, 0.5)));
        check(test, !test.getLevel().noCollision(dino, inGate), "the closed gate is in its way");
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        click(plot, player, new BlockPos(-1, 0, 0));
        check(test, List.of(-1, 0, 1).stream().allMatch(x -> plot.state(new BlockPos(x, 0, 0)).getValue(FenceGateBlock.OPEN)), "all three pieces open together");
        check(test, width > 2.4 && test.getLevel().noCollision(dino, inGate), "open, a grown Triceratops (" + width + " wide) fits through");
        check(test, !test.getLevel().noCollision(dino, inGate.move(1.2, 0, 0)), "but only just: the wall either side still stops it");
        click(plot, player, new BlockPos(1, 0, 0));
        check(test, List.of(-1, 0, 1).stream().noneMatch(x -> plot.state(new BlockPos(x, 0, 0)).getValue(FenceGateBlock.OPEN)), "and close together");
        test.getLevel().destroyBlock(plot.pos(new BlockPos(1, 0, 0)), false);
        check(test, List.of(-1, 0, 1).stream().allMatch(x -> plot.state(new BlockPos(x, 0, 0)).isAir()), "break one piece and the whole gate comes down");
        plot.done();
        test.succeed();
    }

    private static void post(GameTestHelper test) {
        Plot plot = Plot.of(test, 4, 7);
        BlockPos at = BlockPos.ZERO;
        plot.set(at, Ranch.HITCHING_POST.get());
        test.runAfterDelay(5, () -> tie(test, plot, at));      // till the chunks around tick
    }

    private static void tie(GameTestHelper test, Plot plot, BlockPos at) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        CompanionEntity tied = animal(plot, Species.TRICERATOPS, new Vec3(3.5, 0, 0.5));
        CompanionEntity loose = animal(plot, Species.TRICERATOPS, new Vec3(-3.5, 0, 4.5));
        for (CompanionEntity dino : List.of(tied, loose)) {
            dino.bond().join(player);
            dino.bond().eat(new ItemStack(ModBlocks.CYCAD.get()));
            dino.setHealth(dino.getMaxHealth() * 0.5F);
        }
        tied.setLeashedTo(player, true);
        click(plot, player, at);
        check(test, tied.getLeashHolder() instanceof LeashFenceKnotEntity knot && knot.getPos().equals(plot.pos(at)), "the lead is tied to the post");
        check(test, tied.order() == com.xdenside.dinosaurs.entity.dinosaur.Bond.Order.STAY && HitchingPostBlock.tied(test.getLevel(), plot.pos(at)).contains(tied),
                "and the animal is told to stay");
        float hurt = tied.getHealth();
        test.runAfterDelay(160, () -> {
            check(test, tied.getHealth() > hurt + 1, "it heals while tied, " + hurt + " to " + tied.getHealth() + ", tied to " + tied.getLeashHolder());
            check(test, tied.bond().sinceFed() < 40 && loose.bond().sinceFed() > 140, "and gets no hungrier: " + tied.bond().sinceFed() + " against " + loose.bond().sinceFed());
            check(test, tied.distanceToSqr(plot.vec(new Vec3(0.5, 0, 0.5))) < 25, "it is still by the post");
            tied.dropLeash();
            plot.done();
            test.succeed();
        });
    }

    private static void canoe(GameTestHelper test) {
        Plot plot = Plot.of(test, 5, 8);
        ServerLevel level = test.getLevel();
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                for (int y = 0; y <= 5; y++) {
                    boolean wall = Math.abs(x) == 8 || Math.abs(z) == 8;
                    plot.set(new BlockPos(x, y, z), wall ? Blocks.GLASS : y == 5 ? Blocks.AIR : Blocks.WATER);
                }
            }
        }
        test.runAfterDelay(5, () -> paddle(test, plot));      // till the chunks around tick
    }

    private static void paddle(GameTestHelper test, Plot plot) {
        ServerLevel level = test.getLevel();
        CanoeEntity canoe = Ranch.CANOE.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        canoe.snapTo(plot.vec(new Vec3(-3.5, 5.2, 0.5)));
        level.addFreshEntity(canoe);
        double surface = plot.vec(new Vec3(0, 5, 0)).y;
        test.runAfterDelay(50, () -> {
            check(test, canoe.isAlive() && canoe.getY() > surface - 0.8 && canoe.getY() < surface + 0.1, "it floats, at " + (canoe.getY() - surface) + " from the surface");
            Player first = test.makeMockPlayer(GameType.SURVIVAL);
            Player second = test.makeMockPlayer(GameType.SURVIVAL);
            Player third = test.makeMockPlayer(GameType.SURVIVAL);
            check(test, first.startRiding(canoe) && second.startRiding(canoe) && !third.startRiding(canoe), "two sit in it, and no third");
            CompanionEntity spino = animal(plot, Species.SPINOSAURUS, new Vec3(3.5, 3, 0.5));
            spino.bond().join(first);
            third.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
            canoe.interact(third, InteractionHand.MAIN_HAND, canoe.position());
            check(test, canoe.puller() == spino && canoe.getControllingPassenger() == null, "a lead hitches it to the Spinosaurus, and nobody paddles");
            spino.snapTo(spino.getX(), spino.getY(), spino.getZ() + 6);
            double before = canoe.distanceTo(spino);
            test.runAfterDelay(40, () -> {
                double after = canoe.distanceTo(spino);
                check(test, after < before - 1.5, "it is towed after it, " + before + " then " + after + ", canoe at " + plot.rel(canoe.position()) + ", Spinosaurus at " + plot.rel(spino.position()));
                canoe.ejectPassengers();
                plot.done();
                test.succeed();
            });
        });
    }
}
