package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.alive.Alive;
import com.xdenside.dinosaurs.alive.CarcassBlock;
import com.xdenside.dinosaurs.alive.Carcasses;
import com.xdenside.dinosaurs.alive.FarCalls;
import com.xdenside.dinosaurs.alive.HerdNights;
import com.xdenside.dinosaurs.alive.Hunts;
import com.xdenside.dinosaurs.alive.MigrationRoute;
import com.xdenside.dinosaurs.alive.Migrations;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The livelier world: carcasses from start to bare bones, who feeds at them, and the migration routes and lines. */
public final class AliveTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("carcass_from_meat_to_bones", () -> AliveTests::carcassLife);
        TESTS.register("migration_route_passes_at_a_distance", () -> AliveTests::route);
        TESTS.register("migration_line_walks_its_route", () -> AliveTests::walk);
        TESTS.register("calls_and_hunts_pick_the_right_animals", () -> AliveTests::choices);
        TESTS.register("feed_hunters_eat_at_a_carcass", () -> AliveTests::feed);
    }

    private AliveTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("alive"));
            // the feeding test in a batch of its own: the carcass test counts every carcass in the world
            var feeding = event.registerEnvironment(DinosaursMod.id("alive_feed"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(test.getId().getPath().startsWith("feed") ? feeding : plain, Identifier.withDefaultNamespace("empty"),
                            test.getId().getPath().startsWith("feed") || test.getId().getPath().startsWith("migration_line") ? 700 : 300, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    /** A floor high above the test, its chunks kept loaded for as long as the test runs; returns the middle of the air just above it. */
    private static BlockPos floor(GameTestHelper test, int along, int up, int reachX, int reachZ, BlockState top) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).offset(along, up, 0);
        Runnable force = () -> {
            for (int cx = (middle.getX() - reachX - 32) >> 4; cx <= (middle.getX() + reachX + 32) >> 4; cx++) {
                for (int cz = (middle.getZ() - reachZ - 32) >> 4; cz <= (middle.getZ() + reachZ + 32) >> 4; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
        };
        force.run();
        test.onEachTick(force);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reachX, -2, -reachZ), middle.offset(reachX, 8, reachZ))) {
            level.setBlock(pos, pos.getY() < middle.getY() - 1 ? Blocks.STONE.defaultBlockState() : pos.getY() == middle.getY() - 1 ? top : Blocks.AIR.defaultBlockState(), 2);
        }
        return middle;
    }

    @SuppressWarnings("unchecked")
    private static <T extends CompanionEntity> T animal(GameTestHelper test, DinosaurSpecies species, Vec3 at, boolean brain) {
        T dino = (T) ModEntities.DINOSAURS.get(species).get().create(test.getLevel(), EntitySpawnReason.COMMAND);
        dino.snapTo(at);
        dino.setNoAi(!brain);
        test.getLevel().addFreshEntity(dino);
        return dino;
    }

    private static int count(List<ItemStack> stacks, net.minecraft.world.item.Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void carcassLife(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 4400, 0, 30, 12, Blocks.GRASS_BLOCK.defaultBlockState());
        Carcasses.clear(level);
        // put down fresh, facing the way the animal fell
        check(test, Carcasses.place(level, middle, Direction.EAST), "a carcass goes down on open grass");
        BlockState fresh = level.getBlockState(middle);
        check(test, fresh.is(Alive.CARCASS.get()) && fresh.getValue(CarcassBlock.STAGE) == CarcassBlock.FRESH && fresh.getValue(CarcassBlock.FACING) == Direction.EAST,
                "fresh, lying east: " + fresh);
        check(test, Carcasses.count() == 1 && Carcasses.age(level, middle) == 0, "it is known, and new");
        check(test, level.getBlockTicks().hasScheduledTick(middle, Alive.CARCASS.get()), "and its ageing is ticking");
        check(test, !Carcasses.place(level, middle.offset(3, 0, 0), Direction.EAST), "never two side by side");
        // it ages on its own: picked, bare bones, gone
        RandomSource random = RandomSource.create(5);
        level.getBlockState(middle).tick(level, middle, random);
        check(test, level.getBlockState(middle).getValue(CarcassBlock.STAGE) == CarcassBlock.PICKED, "picked over after the first stage");
        level.getBlockState(middle).tick(level, middle, random);
        check(test, level.getBlockState(middle).getValue(CarcassBlock.STAGE) == CarcassBlock.BONES, "then bare bones");
        check(test, level.getBlockState(middle).getCollisionShape(level, middle).isEmpty(), "bones are walked through");
        level.getBlockState(middle).tick(level, middle, random);
        check(test, level.getBlockState(middle).isAir() && Carcasses.count() == 0, "and then the bones are gone");
        check(test, CarcassBlock.LASTS[0] + CarcassBlock.LASTS[1] <= 12000 + 1, "bare bones within ten minutes");
        // cut up by a player: meat, less meat, bones
        check(test, Carcasses.place(level, middle, Direction.NORTH), "another one");
        List<ItemStack> first = CarcassBlock.harvest(level, middle, level.getBlockState(middle));
        check(test, count(first, ModItems.DINOSAUR_MEAT.get()) >= 2 && level.getBlockState(middle).getValue(CarcassBlock.STAGE) == CarcassBlock.PICKED, "fresh meat first: " + first);
        List<ItemStack> second = CarcassBlock.harvest(level, middle, level.getBlockState(middle));
        check(test, count(second, ModItems.DINOSAUR_MEAT.get()) == 1 && level.getBlockState(middle).getValue(CarcassBlock.STAGE) == CarcassBlock.BONES, "then the scraps");
        List<ItemStack> third = CarcassBlock.harvest(level, middle, level.getBlockState(middle));
        check(test, count(third, Items.BONE) >= 2 && level.getBlockState(middle).isAir() && Carcasses.count() == 0, "and the bones, and it is gone: " + third);
        // a kill by a wild hunter leaves one (in the prehistoric lands); a tame hunter's kill or a tame animal does not
        Vec3 spot = Vec3.atBottomCenterOf(middle.offset(-10, 0, 0));
        HerdGrazerEntity prey = animal(test, Species.GALLIMIMUS, spot, false);
        CompanionEntity raptor = animal(test, Species.VELOCIRAPTOR, spot.add(0, 0, 4), false);
        CompanionEntity tame = animal(test, Species.VELOCIRAPTOR, spot.add(0, 0, -4), false);
        tame.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        HerdGrazerEntity pet = animal(test, Species.GALLIMIMUS, spot.add(4, 0, 0), false);
        pet.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        HerdGrazerEntity compy = animal(test, Species.COMPSOGNATHUS, spot.add(-4, 0, 0), false);
        check(test, Carcasses.leaves(prey, raptor), "the raptors' kill is left lying");
        check(test, !Carcasses.leaves(prey, tame), "a tame hunter's kill is not");
        check(test, !Carcasses.leaves(pet, raptor), "nor a tame animal");
        check(test, !Carcasses.leaves(prey, null) && !Carcasses.leaves(prey, prey), "nor one that died of something else");
        check(test, !Carcasses.leaves(compy, raptor), "nor something as small as a compy");
        prey.hurtServer(level, level.damageSources().mobAttack(raptor), 1000);
        check(test, !prey.isAlive() && !level.getBlockState(BlockPos.containing(spot)).is(Alive.CARCASS.get()), "and none outside the prehistoric lands");
        List.of(raptor, tame, pet, compy).forEach(net.minecraft.world.entity.Entity::discard);
        // never more than MOST: the oldest go first
        Carcasses.clear(level);
        BlockPos firstPlaced = middle.offset(-28, 0, -8);
        for (int i = 0; i <= Carcasses.MOST; i++) {
            check(test, Carcasses.place(level, firstPlaced.offset(i * 8, 0, 0), Direction.SOUTH), "room for carcass " + i);
        }
        check(test, Carcasses.count() == Carcasses.MOST, "at most " + Carcasses.MOST + ", there are " + Carcasses.count());
        check(test, level.getBlockState(firstPlaced).isAir() && level.getBlockState(firstPlaced.offset(Carcasses.MOST * 8, 0, 0)).is(Alive.CARCASS.get()), "the oldest went");
        Carcasses.clear(level);
        test.succeed();
    }

    private static void route(GameTestHelper test) {
        for (float yaw : new float[] {0, 37, 90, 180, 251, -120}) {
            for (double side : new double[] {Migrations.SIDE_LEAST, -Migrations.SIDE_MOST, 55}) {
                MigrationRoute route = MigrationRoute.past(100, -40, yaw, side, Migrations.BEFORE, Migrations.AFTER);
                check(test, Math.abs(route.offLine(100, -40) - Math.abs(side)) < 1e-6, "it passes the watcher " + side + " off, yaw " + yaw);
                check(test, Math.abs(route.progress(100, -40) - Migrations.BEFORE) < 1e-6, "nearest to the watcher after " + Migrations.BEFORE + " blocks");
                check(test, Math.abs(route.length() - Migrations.BEFORE - Migrations.AFTER) < 1e-6, "and on for " + Migrations.AFTER);
                check(test, Math.abs(net.minecraft.util.Mth.wrapDegrees(route.yaw() - yaw)) < 0.01, "heading the way asked, " + route.yaw() + " for " + yaw);
                Vec3 start = route.at(0);
                double startDistance = Math.hypot(start.x - 100, start.z + 40);
                check(test, startDistance > 70 && startDistance < 100, "the line starts out of the way, " + startDistance + " blocks off");
                Vec3 nearest = route.at(Migrations.BEFORE);
                check(test, Math.abs(Math.hypot(nearest.x - 100, nearest.z + 40) - Math.abs(side)) < 1e-6, "never nearer than " + side);
            }
        }
        RandomSource random = RandomSource.create(9);
        for (int i = 0; i < 200; i++) {
            int size = 4 + random.nextInt(4);
            boolean[] calves = Migrations.calves(size, random);
            int young = 0;
            for (int n = 0; n < size; n++) {
                young += calves[n] ? 1 : 0;
                check(test, !calves[n] || n > 0 && !calves[n - 1], "a calf walks right behind an adult");
            }
            check(test, !calves[0] && young >= 1 && young <= 2, "one or two calves, never in front: " + java.util.Arrays.toString(calves));
            MigrationRoute route = MigrationRoute.past(0, 0, 0, 50, 60, 150);
            for (int n = 1; n < size; n++) {
                Vec3 a = route.slot(n - 1, calves);
                Vec3 b = route.slot(n, calves);
                double gap = route.progress(a.x, a.z) - route.progress(b.x, b.z);
                check(test, gap == (calves[n] || calves[n - 1] ? MigrationRoute.CALF_SPACING : MigrationRoute.SPACING) && route.offLine(b.x, b.z) < 1e-6,
                        "one behind the other on the line, " + gap + " apart");
            }
            Vec3 tail = route.slot(size - 1, calves);
            check(test, Math.hypot(tail.x, tail.z) < 150, "the last one starts inside the ticking land, " + Math.hypot(tail.x, tail.z));
        }
        test.succeed();
    }

    /** Two Brachiosaurus marked as a line walk on along their route, the first ahead, on the line; one past the end with nobody about is gone. */
    private static void walk(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 3600, 50, 46, 9, Blocks.GRASS_BLOCK.defaultBlockState());
        MigrationRoute route = new MigrationRoute(middle.getX() - 40, middle.getZ() + 0.5, middle.getX() + 80, middle.getZ() + 0.5);
        HerdGrazerEntity first = animal(test, Species.BRACHIOSAURUS, new Vec3(middle.getX() - 22, middle.getY(), middle.getZ() + 0.5), true);
        HerdGrazerEntity second = animal(test, Species.BRACHIOSAURUS, new Vec3(middle.getX() - 35, middle.getY(), middle.getZ() + 0.5), true);
        first.setYRot(route.yaw());
        second.setYRot(route.yaw());
        Migrations.mark(first, route, 0, 77, level.getGameTime());
        Migrations.mark(second, route, 1, 77, level.getGameTime());
        // one at the far end, with nobody about: done, and gone
        HerdGrazerEntity done = animal(test, Species.BRACHIOSAURUS, new Vec3(middle.getX() + 30, middle.getY(), middle.getZ() + 0.5), true);
        Migrations.mark(done, new MigrationRoute(middle.getX() - 40, middle.getZ() + 0.5, middle.getX() + 10, middle.getZ() + 0.5), 0, 78, level.getGameTime());
        check(test, Migrations.migrating(first) && Migrations.walks(Species.BRACHIOSAURUS) && Migrations.walks(Species.DIPLODOCUS) && !Migrations.walks(Species.TRICERATOPS),
                "the giants walk in lines");
        double from1 = route.progress(first.getX(), first.getZ());
        double from2 = route.progress(second.getX(), second.getZ());
        test.runAfterDelay(400, () -> {
            double to1 = route.progress(first.getX(), first.getZ());
            double to2 = route.progress(second.getX(), second.getZ());
            check(test, done.isRemoved(), "the one past its end went away");
            check(test, to1 - from1 > 8 && to2 - from2 > 8, "both walked on along the way: " + (to1 - from1) + ", " + (to2 - from2));
            check(test, to1 > to2 + 4, "the first stays in front: " + to1 + " / " + to2);
            check(test, route.offLine(first.getX(), first.getZ()) < 4 && route.offLine(second.getX(), second.getZ()) < 4, "on the line: " + route.offLine(first.getX(), first.getZ()) + ", " + route.offLine(second.getX(), second.getZ()));
            first.discard();
            second.discard();
            test.succeed();
        });
    }

    private static void choices(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        check(test, !FarCalls.listens(level, test.makeMockServerPlayer(GameType.SURVIVAL)), "no far calls outside the prehistoric lands");
        for (DeltaTerrain.Zone zone : DeltaTerrain.Zone.values()) {
            check(test, !FarCalls.callers(zone).isEmpty(), "something calls from " + zone);
            check(test, FarCalls.callers(zone).stream().allMatch(call -> call.pitch() < 1), "far calls are low, " + zone);
        }
        check(test, FarCalls.LEAST >= 2400, "never more than one far call in two minutes");
        check(test, HerdNights.rests(Species.PARASAUROLOPHUS) && HerdNights.rests(Species.TRICERATOPS) && !HerdNights.rests(Species.BRACHIOSAURUS)
                && !HerdNights.rests(Species.COMPSOGNATHUS), "the herds lie down, not the giants or compies");
        check(test, HerdNights.DUSK < HerdNights.DAWN && HerdNights.CALLS_FROM >= HerdNights.DAWN, "they get up before they call");
        BlockPos middle = floor(test, 4800, 0, 10, 10, Blocks.GRASS_BLOCK.defaultBlockState());
        Vec3 at = Vec3.atBottomCenterOf(middle);
        HerdGrazerEntity calf = animal(test, Species.PARASAUROLOPHUS, at, false);
        calf.makeYoung();
        calf.refreshDimensions();
        HerdGrazerEntity grown = animal(test, Species.PARASAUROLOPHUS, at.add(4, 0, 0), false);
        HerdGrazerEntity small = animal(test, Species.GALLIMIMUS, at.add(-4, 0, 0), false);
        HerdGrazerEntity tame = animal(test, Species.GALLIMIMUS, at.add(0, 0, 4), false);
        tame.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        HerdGrazerEntity giant = animal(test, Species.BRACHIOSAURUS, at.add(0, 0, -6), false);
        giant.makeYoung();
        check(test, Hunts.prey(calf), "a calf is fair game, it is " + calf.getBbHeight() + " tall");
        check(test, Hunts.prey(small), "a Gallimimus is fair game");
        check(test, !Hunts.prey(grown) || grown.getBbHeight() < 2.4, "a grown Parasaurolophus is too big");
        check(test, !Hunts.prey(tame), "never anything tame");
        check(test, !Hunts.prey(giant), "never the giants");
        CompanionEntity allo = animal(test, Species.ALLOSAURUS, at.add(6, 0, 6), false);
        CompanionEntity rex = animal(test, Species.TYRANNOSAURUS, at.add(-6, 0, 6), false);
        CompanionEntity tameRaptor = animal(test, Species.VELOCIRAPTOR, at.add(6, 0, -6), false);
        tameRaptor.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        check(test, Hunts.hunter(allo) && !Hunts.hunter(rex) && !Hunts.hunter(tameRaptor), "the Allosaurus starts hunts; not the T. rex, never a tame one");
        List.of(calf, grown, small, tame, giant, allo, rex, tameRaptor).forEach(net.minecraft.world.entity.Entity::discard);
        test.succeed();
    }

    /** A wild raptor near a fresh carcass goes to it and tears at it. */
    private static void feed(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 5200, 46, 12, 12, Blocks.GRASS_BLOCK.defaultBlockState());
        BlockPos carcass = middle.offset(4, 0, 0);
        // tame animals other tests left behind would make this look like somebody's home, where no carcass goes down
        level.getEntitiesOfClass(CompanionEntity.class, new net.minecraft.world.phys.AABB(carcass).inflate(20), CompanionEntity::isTame)
                .forEach(net.minecraft.world.entity.Entity::discard);
        check(test, Carcasses.place(level, carcass, Direction.WEST), "a fresh kill (home near: " + com.xdenside.dinosaurs.world.Storms.nearHome(level, carcass)
                + ", carcasses known: " + Carcasses.count() + ")");
        CompanionEntity raptor = animal(test, Species.VELOCIRAPTOR, Vec3.atBottomCenterOf(middle.offset(-6, 0, 2)), true);
        test.onEachTick(() -> {
            if (raptor.action() == HeavyDinosaurEntity.Action.BITE && raptor.position().distanceTo(Vec3.atBottomCenterOf(carcass)) < 3.5) {
                raptor.discard();
                level.removeBlock(carcass, false);
                test.succeed();
            }
        });
        test.runAfterDelay(640, () -> {
            raptor.discard();
            level.removeBlock(carcass, false);
            test.fail(Component.literal("the raptor never fed, it is " + raptor.position().distanceTo(Vec3.atBottomCenterOf(carcass)) + " away"));
        });
    }
}
