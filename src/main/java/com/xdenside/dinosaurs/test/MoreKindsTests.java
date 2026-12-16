package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DeinonychusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.IguanodonEntity;
import com.xdenside.dinosaurs.entity.dinosaur.KentrosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.MicroraptorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.registry.ModItems;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Iguanodon, the Microraptor, the Deinonychus and the Kentrosaurus. */
public final class MoreKindsTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);
    private static final List<DinosaurSpecies> FOUR = List.of(Species.IGUANODON, Species.MICRORAPTOR, Species.DEINONYCHUS, Species.KENTROSAURUS);

    static {
        TESTS.register("more_kinds_spawn_with_their_numbers", () -> MoreKindsTests::numbers);
        TESTS.register("iguanodon_is_won_and_stabs_back", () -> MoreKindsTests::iguanodon);
        TESTS.register("microraptor_climbs_and_glides", () -> MoreKindsTests::microraptor);
        TESTS.register("deinonychus_pack_comes_from_the_sides", () -> MoreKindsTests::flank);
        TESTS.register("kentrosaurus_swings_at_what_crowds_its_back", () -> MoreKindsTests::kentrosaurus);
    }

    private MoreKindsTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("more_kinds"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 400, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    @SuppressWarnings("unchecked")
    private static <T extends CompanionEntity> T animal(GameTestHelper test, DinosaurSpecies species, Vec3 at, boolean brain) {
        T dino = (T) ModEntities.DINOSAURS.get(species).get().create(test.getLevel(), EntitySpawnReason.COMMAND);
        dino.snapTo(at);
        dino.setNoAi(!brain);
        test.getLevel().addFreshEntity(dino);
        return dino;
    }

    private static Sheep sheep(GameTestHelper test, Vec3 at) {
        Sheep sheep = net.minecraft.world.entity.EntityTypes.SHEEP.create(test.getLevel(), EntitySpawnReason.COMMAND);
        sheep.snapTo(at);
        sheep.setNoAi(true);
        test.getLevel().addFreshEntity(sheep);
        return sheep;
    }

    /** A flat stone floor high above the test, its chunks kept loaded; returns the middle of the air just above it. */
    private static BlockPos floor(GameTestHelper test, int up, int reach) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).above(up);
        Runnable force = () -> {
            for (int cx = (middle.getX() - reach) >> 4; cx <= (middle.getX() + reach) >> 4; cx++) {
                for (int cz = (middle.getZ() - reach) >> 4; cz <= (middle.getZ() + reach) >> 4; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
        };
        force.run();
        test.onEachTick(force);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -2, -reach), middle.offset(reach, 8, reach))) {
            level.setBlock(pos, pos.getY() < middle.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        return middle;
    }

    private static void numbers(GameTestHelper test) {
        check(test, Species.ALL.containsAll(FOUR), "all four are known");
        check(test, Species.DEINONYCHUS.height() > Species.VELOCIRAPTOR.height(), "a Deinonychus stands taller than a Velociraptor");
        check(test, Species.MICRORAPTOR.height() < 1, "a Microraptor is small");
        Vec3 at = test.absoluteVec(new Vec3(0.5, 2, 0.5));
        for (DinosaurSpecies species : FOUR) {
            CompanionEntity dino = animal(test, species, at, false);
            check(test, dino.getMaxHealth() == (float) species.maxHealth() && dino.getHealth() == dino.getMaxHealth(), species.id() + " has its health");
            check(test, Math.abs(dino.getBbHeight() - species.height()) < 0.01F, species.id() + " has its size");
            check(test, ModBlocks.NESTS.containsKey(species), species.id() + " nests");
            dino.discard();
        }
        check(test, animal(test, Species.IGUANODON, at, false) instanceof IguanodonEntity iggy && iggy.seats() == 2 && discard(iggy), "an Iguanodon carries two");
        check(test, animal(test, Species.DEINONYCHUS, at, false) instanceof DeinonychusEntity claw && claw.seats() == 1 && discard(claw), "a Deinonychus carries one");
        check(test, ModItems.rideable(Species.IGUANODON) && ModItems.rideable(Species.DEINONYCHUS), "the Iguanodon and the Deinonychus take a saddle");
        check(test, !ModItems.rideable(Species.MICRORAPTOR) && !ModItems.rideable(Species.KENTROSAURUS), "the other two do not");
        check(test, !ModItems.SADDLES.containsKey(Species.IGUANODON) && !ModItems.SADDLES.containsKey(Species.DEINONYCHUS), "no old saddles of their own");
        check(test, CompanionEntity.bagsFit(Species.IGUANODON), "the Iguanodon carries saddlebags");
        check(test, CompanionEntity.alphaKind(Species.DEINONYCHUS), "a Deinonychus can be an alpha");
        check(test, Note.RIDDEN.fits(Species.IGUANODON) && Note.RIDDEN.fits(Species.DEINONYCHUS), "both ridden in the journal");
        check(test, !Note.RIDDEN.fits(Species.MICRORAPTOR) && !Note.RIDDEN.fits(Species.KENTROSAURUS) && Note.FRIEND.fits(Species.KENTROSAURUS), "the others only won");

        CompanionEntity pack = animal(test, Species.DEINONYCHUS, at, false);
        CompanionEntity glider = animal(test, Species.MICRORAPTOR, at, false);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_MEAT.get(), 64));
        for (int i = 0; i < 12; i++) {
            pack.bond().starve();
            pack.interact(player, InteractionHand.MAIN_HAND, pack.position());
        }
        check(test, !pack.isTame(), "no amount of meat wins a Deinonychus");
        for (int i = 0; i < 20 && !glider.isTame(); i++) {
            glider.bond().starve();
            glider.interact(player, InteractionHand.MAIN_HAND, glider.position());
        }
        check(test, glider.isTame(), "meat wins a Microraptor");
        pack.discard();
        glider.discard();
        test.succeed();
    }

    private static boolean discard(CompanionEntity dino) {
        dino.discard();
        return true;
    }

    /** Leaves win it over; hit it and it turns on whoever did it and stabs. */
    private static void iguanodon(GameTestHelper test) {
        Vec3 middle = Vec3.atBottomCenterOf(floor(test, 128, 10));
        IguanodonEntity tame = animal(test, Species.IGUANODON, middle.add(-6, 0, -6), false);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        ItemStack food = new ItemStack(Items.OAK_LEAVES, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        for (int meals = 0; meals < 20 && !tame.isTame(); meals++) {
            tame.bond().starve();
            tame.interact(player, InteractionHand.MAIN_HAND, tame.position());
        }
        check(test, tame.isTame(), "leaves win it over, " + (64 - food.getCount()) + " meals");
        tame.discard();

        IguanodonEntity dino = animal(test, Species.IGUANODON, middle, true);
        dino.setYRot(0);
        dino.yBodyRot = 0;
        Sheep sheep = sheep(test, middle.add(0, 0, 4));
        float before = sheep.getHealth();
        // Not on its first tick: a blow then looks like no blow at all to its memory of who hurt it.
        test.runAfterDelay(10, () -> dino.hurtServer(test.getLevel(), test.getLevel().damageSources().mobAttack(sheep), 1));
        test.succeedWhen(() -> {
            check(test, sheep.getHealth() < before || !sheep.isAlive(), "the sheep that hit it gets stabbed");
            dino.discard();
            sheep.discard();
        });
    }

    /** Up a trunk to the top of a tree, and from up there it sinks slowly and travels far. */
    private static void microraptor(GameTestHelper test) {
        BlockPos middle = floor(test, 170, 12);
        ServerLevel level = test.getLevel();
        BlockPos trunk = middle.offset(2, 0, 0);
        for (int y = 0; y < 6; y++) {
            level.setBlock(trunk.above(y), Blocks.OAK_LOG.defaultBlockState(), 2);
        }
        for (BlockPos pos : BlockPos.betweenClosed(trunk.offset(-1, 6, -1), trunk.offset(1, 6, 1))) {
            level.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
        }
        MicroraptorEntity climber = animal(test, Species.MICRORAPTOR, Vec3.atBottomCenterOf(middle), true);
        climber.climb(trunk.above(7));
        // A second one dropped from high up, heading east.
        Vec3 drop = Vec3.atBottomCenterOf(middle.offset(-10, 0, -8)).add(0, 30, 0);
        MicroraptorEntity glider = animal(test, Species.MICRORAPTOR, drop, true);
        glider.launch(-90);
        int[] ticks = {0};
        boolean[] glided = {false};
        boolean[] measured = {false};
        double[] fell = {0};
        double[] went = {0};
        test.onEachTick(() -> {
            ticks[0]++;
            glided[0] |= glider.gliding();
            if (ticks[0] == 40) {
                measured[0] = true;
                fell[0] = drop.y - glider.getY();
                went[0] = glider.getX() - drop.x;
            }
        });
        test.succeedWhen(() -> {
            check(test, measured[0], "waiting for the glide");
            check(test, glided[0], "it spreads its wings");
            check(test, fell[0] < 12, "it sinks slowly: " + String.format("%.1f", fell[0]) + " blocks in two seconds");
            check(test, went[0] > 5, "and glides on: " + String.format("%.1f", went[0]) + " blocks east");
            check(test, !climber.climbing() && climber.getY() >= trunk.getY() + 6.9 && climber.perched(), "the other sits on top of the tree, at " + String.format("%.1f", climber.getY() - trunk.getY()));
            climber.discard();
            glider.discard();
        });
    }

    /** The pack spreads round the prey: some of them come at it from its left and some from its right. */
    private static void flank(GameTestHelper test) {
        Vec3 middle = Vec3.atBottomCenterOf(floor(test, 156, 22));
        Sheep sheep = sheep(test, middle);
        sheep.setYRot(0);       // facing south, +z
        sheep.yBodyRot = 0;
        sheep.setYHeadRot(0);
        sheep.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        sheep.setHealth(1000);
        List<DeinonychusEntity> pack = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            DeinonychusEntity dino = animal(test, Species.DEINONYCHUS, middle.add(-2 + i * 2, 0, 9), true);
            dino.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40);
            pack.add(dino);
        }
        boolean[] left = {false};
        boolean[] right = {false};
        test.onEachTick(() -> {
            for (DeinonychusEntity dino : pack) {
                if (dino.getTarget() != sheep) {
                    dino.setTarget(sheep);
                }
                Vec3 to = dino.position().subtract(sheep.position());
                if (to.horizontalDistance() < 12 && to.horizontalDistance() > 2) {
                    float bearing = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - sheep.yBodyRot);
                    left[0] |= bearing > 55 && bearing < 135;
                    right[0] |= bearing < -55 && bearing > -135;
                }
            }
        });
        test.succeedWhen(() -> {
            check(test, left[0] && right[0], "one came round each side (left " + left[0] + ", right " + right[0] + ")");
            pack.forEach(DeinonychusEntity::discard);
            sheep.discard();
        });
    }

    /** Something standing close behind it gets the tail after a moment; something in front does not. */
    private static void kentrosaurus(GameTestHelper test) {
        Vec3 middle = Vec3.atBottomCenterOf(floor(test, 142, 10));
        KentrosaurusEntity dino = animal(test, Species.KENTROSAURUS, middle, true);
        dino.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        dino.setYRot(0);
        dino.yBodyRot = 0;
        Sheep behind = sheep(test, middle.add(0, 0, -2.6));
        Sheep ahead = sheep(test, middle.add(0, 0, 3.2));
        float full = behind.getMaxHealth();
        test.succeedWhen(() -> {
            check(test, behind.getHealth() < full || !behind.isAlive(), "the sheep at its back gets the spikes");
            check(test, ahead.getHealth() == ahead.getMaxHealth(), "the one in front does not");
            dino.discard();
            behind.discard();
            ahead.discard();
        });
    }
}
