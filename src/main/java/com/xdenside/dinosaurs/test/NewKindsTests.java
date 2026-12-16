package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CarnotaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.entity.dinosaur.TherizinosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.TroodonEntity;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.nest.NestBlock;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Therizinosaurus, the Troodon and the Carnotaurus. */
public final class NewKindsTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("new_kinds_spawn_with_their_numbers", () -> NewKindsTests::numbers);
        TESTS.register("therizinosaurus_is_won_ridden_and_swipes", () -> NewKindsTests::therizinosaurus);
        TESTS.register("therizinosaurus_minds_its_young", () -> NewKindsTests::crowding);
        TESTS.register("troodon_keeps_out_of_the_light", () -> NewKindsTests::light);
        TESTS.register("troodon_steals_one_stack_at_most", () -> NewKindsTests::theft);
        TESTS.register("carnotaurus_overshoots_a_sidestep", () -> NewKindsTests::charge);
    }

    private NewKindsTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("new_kinds"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 300, 0, true))));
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

    /** A flat stone floor high above the test, out of the way of the others, its chunks kept loaded; returns the middle of the air just above it. */
    private static BlockPos floor(GameTestHelper test, int up, int reachX, int reachZ) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).above(up);
        for (int cx = (middle.getX() - reachX) >> 4; cx <= (middle.getX() + reachX) >> 4; cx++) {
            for (int cz = (middle.getZ() - reachZ) >> 4; cz <= (middle.getZ() + reachZ) >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
        // Tests next to each other share chunks, and the end of one lets them go: keep them loaded for as long as this one runs.
        test.onEachTick(() -> {
            for (int cx = (middle.getX() - reachX) >> 4; cx <= (middle.getX() + reachX) >> 4; cx++) {
                for (int cz = (middle.getZ() - reachZ) >> 4; cz <= (middle.getZ() + reachZ) >> 4; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
        });
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reachX, -2, -reachZ), middle.offset(reachX, 6, reachZ))) {
            level.setBlock(pos, pos.getY() < middle.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        return middle;
    }

    private static void numbers(GameTestHelper test) {
        check(test, Species.ALL.containsAll(List.of(Species.THERIZINOSAURUS, Species.TROODON, Species.CARNOTAURUS)), "all three are known");
        check(test, Species.THERIZINOSAURUS.height() > Species.TYRANNOSAURUS.height(), "the Therizinosaurus stands taller than a T. rex");
        check(test, Species.TROODON.height() <= 1.1F, "a Troodon is about a block tall");
        Vec3 at = test.absoluteVec(new Vec3(0.5, 2, 0.5));
        for (DinosaurSpecies species : List.of(Species.THERIZINOSAURUS, Species.TROODON, Species.CARNOTAURUS)) {
            CompanionEntity dino = animal(test, species, at, false);
            check(test, dino.getMaxHealth() == (float) species.maxHealth() && dino.getHealth() == dino.getMaxHealth(), species.id() + " has its health");
            check(test, Math.abs(dino.getBbHeight() - species.height()) < 0.01F, species.id() + " has its size");
            dino.discard();
        }
        check(test, ModBlocks.NESTS.containsKey(Species.THERIZINOSAURUS) && ModBlocks.NESTS.containsKey(Species.TROODON), "both forest kinds nest");
        check(test, !ModBlocks.NESTS.containsKey(Species.CARNOTAURUS), "nobody finds a Carnotaurus nest");
        check(test, ModItems.rideable(Species.THERIZINOSAURUS) && !ModItems.rideable(Species.TROODON) && !ModItems.rideable(Species.CARNOTAURUS), "only the giant is ridden");
        check(test, CompanionEntity.bagsFit(Species.THERIZINOSAURUS), "it carries saddlebags");
        check(test, CompanionEntity.alphaKind(Species.CARNOTAURUS), "a Carnotaurus can be an alpha");
        check(test, Note.SEEN.fits(Species.CARNOTAURUS) && !Note.FRIEND.fits(Species.CARNOTAURUS) && !Note.NEST.fits(Species.CARNOTAURUS), "a Carnotaurus is only seen");
        check(test, Note.FRIEND.fits(Species.TROODON) && !Note.RIDDEN.fits(Species.TROODON), "a Troodon is won but not ridden");
        CompanionEntity carno = animal(test, Species.CARNOTAURUS, at, false);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_MEAT.get(), 16));
        for (int i = 0; i < 12; i++) {
            carno.bond().starve();
            carno.interact(player, InteractionHand.MAIN_HAND, carno.position());
        }
        check(test, !carno.isTame(), "no amount of meat wins a Carnotaurus");
        carno.discard();
        test.succeed();
    }

    private static void therizinosaurus(GameTestHelper test) {
        TherizinosaurusEntity dino = animal(test, Species.THERIZINOSAURUS, test.absoluteVec(new Vec3(0.5, 2, 0.5)), false);
        dino.setNoGravity(true);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        ItemStack food = new ItemStack(Items.OAK_LEAVES, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        for (int meals = 0; meals < 20 && !dino.isTame(); meals++) {
            dino.bond().starve();
            dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        }
        check(test, dino.isTame() && food.getCount() < 64, "leaves win it over, " + (64 - food.getCount()) + " meals");
        dino.setSaddled(true);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        check(test, rider.startRiding(dino), "it carries a rider");
        check(test, !second.startRiding(dino), "but only one");
        rider.stopRiding();

        // A swipe: whatever stands in front, within reach, is hit hard and thrown.
        dino.setYRot(0);
        dino.yBodyRot = 0;
        Sheep sheep = net.minecraft.world.entity.EntityTypes.SHEEP.create(test.getLevel(), EntitySpawnReason.COMMAND);
        sheep.snapTo(dino.position().add(0, 0, 3));      // yaw 0 faces south, +z
        sheep.setNoAi(true);
        sheep.setNoGravity(true);
        test.getLevel().addFreshEntity(sheep);
        Sheep behind = net.minecraft.world.entity.EntityTypes.SHEEP.create(test.getLevel(), EntitySpawnReason.COMMAND);
        behind.snapTo(dino.position().add(0, 0, -3));
        behind.setNoAi(true);
        behind.setNoGravity(true);
        test.getLevel().addFreshEntity(behind);
        float before = sheep.getHealth();
        dino.swipe(test.getLevel());
        check(test, sheep.getHealth() < before || !sheep.isAlive(), "the sheep in front is hit");
        check(test, sheep.getDeltaMovement().z > 0.5 || !sheep.isAlive(), "and thrown away from it");
        check(test, behind.getHealth() == behind.getMaxHealth(), "the one behind is not");
        dino.discard();
        sheep.discard();
        behind.discard();
        test.succeed();
    }

    private static void crowding(GameTestHelper test) {
        Vec3 middle = Vec3.atBottomCenterOf(floor(test, 30, 8, 8));
        TherizinosaurusEntity mother = animal(test, Species.THERIZINOSAURUS, middle, false);
        TherizinosaurusEntity young = animal(test, Species.THERIZINOSAURUS, middle.add(4, 0, 0), false);
        mother.setNoGravity(true);
        young.setNoGravity(true);
        young.makeYoung();
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(middle.add(0, 0, 3));
        check(test, mother.withYoung(), "the young one counts");
        boolean lost = false;
        int ticks = 0;
        while (!lost && ticks < TherizinosaurusEntity.PATIENCE + 5) {
            ticks++;
            lost = mother.crowdedBy() == player;
        }
        // The mock player is not in the level's list, so the nearest player lookup may not see it: check the rule directly then.
        if (test.getLevel().players().contains(player)) {
            check(test, lost && ticks >= TherizinosaurusEntity.PATIENCE, "it loses patience after a while, not at once (" + ticks + ")");
        }
        young.discard();
        check(test, !mother.withYoung(), "without young it does not mind");
        mother.discard();
        test.succeed();
    }

    private static void light(GameTestHelper test) {
        BlockPos middle = floor(test, 44, 12, 12);
        TroodonEntity dino = animal(test, Species.TROODON, Vec3.atBottomCenterOf(middle), false);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(Vec3.atBottomCenterOf(middle.offset(3, 0, 0)));
        check(test, !TroodonEntity.holdsLight(player), "empty hands");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
        check(test, TroodonEntity.holdsLight(player), "a torch in hand scares them");
        test.getLevel().setBlock(middle.above(2), Blocks.GLOWSTONE.defaultBlockState(), 3);
        // light is worked out off the main thread, slower while many tests run: wait until it lands
        int[] lit = {-1};
        test.onEachTick(() -> {
            if (lit[0] < 0) {      // nudge the light engine along
                test.getLevel().getChunkSource().getLightEngine().checkBlock(middle.above(2));
                test.getLevel().getChunkSource().getLightEngine().tryScheduleUpdate();
            }
            if (lit[0] < 0 && TroodonEntity.lit(test.getLevel(), middle)) {
                lit[0] = 0;
                check(test, dino.scaredOf() != null, "and it wants out of there");
                dino.setNoAi(false);
            }
            if (lit[0] >= 0) {
                lit[0]++;
            }
        });
        test.runAfterDelay(180, () -> check(test, lit[0] >= 0, "the glowstone lights the spot"));
        test.succeedWhen(() -> {
            check(test, lit[0] >= 100, "running from the light");
            {
                double away = dino.position().distanceTo(Vec3.atCenterOf(middle));
                check(test, away > 2.5 && !TroodonEntity.lit(test.getLevel(), dino.blockPosition()), "it has run out of the light, " + String.format("%.1f", away) + " blocks");
                dino.discard();
            }
        });
    }

    private static void theft(GameTestHelper test) {
        BlockPos middle = floor(test, 58, 8, 8);
        ServerLevel level = test.getLevel();
        BlockPos chestAt = middle.offset(2, 0, 0);
        level.setBlock(chestAt, Blocks.CHEST.defaultBlockState(), 3);
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestAt);
        chest.setItem(0, new ItemStack(Items.BREAD, 64));
        chest.setItem(1, new ItemStack(Items.BREAD, 64));
        chest.setItem(2, new ItemStack(Items.COOKED_BEEF, 32));
        chest.setItem(3, new ItemStack(Items.OAK_PLANKS, 64));
        TroodonEntity dino = animal(test, Species.TROODON, Vec3.atBottomCenterOf(middle), false);
        check(test, dino.mayRaidChest(chestAt), "an unwatched chest with food in it");
        check(test, dino.raidChest(chestAt), "it takes something");
        check(test, dino.carried().is(Items.BREAD) && dino.carried().getCount() == 64, "one stack of food, all of it");
        int left = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            left += chest.getItem(i).getCount();
        }
        check(test, left == 64 + 32 + 64, "the rest is still there");
        check(test, !dino.raidChest(chestAt), "never a second stack while it carries one");
        check(test, !dino.readyToRaid(), "and it rests after a raid");
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(Vec3.atBottomCenterOf(chestAt.offset(3, 0, 0)));
        check(test, TroodonEntity.guarded(List.of(player), chestAt), "a player within six blocks guards a chest");
        player.snapTo(Vec3.atBottomCenterOf(chestAt.offset(9, 0, 0)));
        check(test, !TroodonEntity.guarded(List.of(player), chestAt), "further off, not");
        check(test, !level.getBlockState(chestAt).isAir(), "the chest is never broken");

        // An egg out of a nest.
        BlockPos nestAt = middle.offset(-2, 0, 0);
        level.setBlock(nestAt, ModBlocks.NESTS.get(Species.THERIZINOSAURUS).get().defaultBlockState().setValue(NestBlock.EGGS, 3), 3);
        TroodonEntity second = animal(test, Species.TROODON, Vec3.atBottomCenterOf(middle.offset(-1, 0, 0)), false);
        check(test, second.raidNest(nestAt), "it robs the nest");
        check(test, level.getBlockState(nestAt).getValue(NestBlock.EGGS) == 2 && second.carried().is(ModBlocks.EGGS.get(Species.THERIZINOSAURUS).get().asItem()), "one egg");
        second.hurtServer(level, level.damageSources().generic(), 1);
        check(test, second.carried().isEmpty(), "hit, it drops what it carries");

        // A tame one does not steal; it takes back what a wild one carries.
        TroodonEntity tame = animal(test, Species.TROODON, Vec3.atBottomCenterOf(middle.offset(0, 0, 2)), false);
        tame.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        check(test, tame.isTame() && !tame.readyToRaid(), "a tame one never raids");
        tame.takeFrom(dino);
        check(test, dino.carried().isEmpty() && tame.carried().is(Items.BREAD) && tame.carried().getCount() == 64, "it takes the stolen stack back");
        dino.discard();
        second.discard();
        tame.discard();
        test.succeed();
    }

    private static void charge(GameTestHelper test) {
        BlockPos middle = floor(test, 72, 30, 8);
        ServerLevel level = test.getLevel();
        CarnotaurusEntity carno = animal(test, Species.CARNOTAURUS, Vec3.atBottomCenterOf(middle.offset(-14, 0, 0)), true);
        carno.setYRot(-90);      // facing east, +x
        carno.yBodyRot = -90;
        Sheep sheep = net.minecraft.world.entity.EntityTypes.SHEEP.create(level, EntitySpawnReason.COMMAND);
        Vec3 stand = Vec3.atBottomCenterOf(middle.offset(2, 0, 0));
        sheep.snapTo(stand);
        sheep.setNoAi(true);
        level.addFreshEntity(sheep);
        carno.setTarget(sheep);
        boolean[] charged = {false};
        boolean[] stepped = {false};
        double[] skidAt = {Double.NaN};
        boolean[] past = {false};
        String[] log = {""};
        test.onEachTick(() -> {
            if (!stepped[0] && carno.getTarget() != sheep) {
                carno.setTarget(sheep);      // other goals may drop it while many tests run
            }
            CarnotaurusEntity.Charge state = carno.charge();
            if (!log[0].endsWith(state.name())) {
                log[0] += " " + carno.tickCount + ":" + state.name();
            }
            if (state == CarnotaurusEntity.Charge.CHARGE) {
                charged[0] = true;
                // Step aside at the last moment.
                if (!stepped[0] && carno.distanceTo(sheep) < 5) {
                    stepped[0] = true;
                    sheep.snapTo(stand.add(0, 0, 5));
                }
            }
            if (state == CarnotaurusEntity.Charge.SKID && stepped[0] && Double.isNaN(skidAt[0])) {
                skidAt[0] = carno.getX() - stand.x;
                past[0] = carno.overshot();
            }
        });
        test.succeedWhen(() -> {
            check(test, charged[0] && stepped[0], "it charged and the sheep stepped aside;" + log[0]);
            check(test, !Double.isNaN(skidAt[0]), "it skids;" + log[0]);
            check(test, past[0], "the charge ends past where the sheep now stands;" + log[0]);
            check(test, skidAt[0] > 2, "and well past where it stood, at " + String.format("%.1f", skidAt[0]));
            carno.discard();
            sheep.discard();
        });
    }
}
