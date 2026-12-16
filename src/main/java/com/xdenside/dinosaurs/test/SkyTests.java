package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.life.sky.AmmoniteEntity;
import com.xdenside.dinosaurs.life.sky.FishSchoolEntity;
import com.xdenside.dinosaurs.life.sky.HorseshoeCrabEntity;
import com.xdenside.dinosaurs.life.sky.RhamphorhynchusEntity;
import com.xdenside.dinosaurs.life.sky.SkyLife;
import com.xdenside.dinosaurs.life.sky.SkySpawns;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The coast's small life: Rhamphorhynchus flocks, fish schools, ammonites and horseshoe crabs. */
public final class SkyTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("sky_life_only_in_prehistoric_worlds", () -> SkyTests::spawnRules);
        TESTS.register("ammonite_goes_in_a_bucket_and_out", () -> SkyTests::bucket);
        TESTS.register("ammonite_jets_away_backwards", () -> SkyTests::jet);
        TESTS.register("horseshoe_crab_rights_itself", () -> SkyTests::crab);
        TESTS.register("fish_school_swerves_from_a_boat", () -> SkyTests::school);
        TESTS.register("rhamphorhynchus_flock_stays_together", () -> SkyTests::flock);
    }

    private SkyTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("sky"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 320, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    /** A stone floor high above the test with its chunks kept loaded (each test at its own height: the tests stand only a few blocks apart), and a pool of water {@code deep} deep in the middle; returns the middle of the air over the floor. */
    private static BlockPos floor(GameTestHelper test, int up, int reach, int pool, int deep) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).above(up);
        Runnable keep = () -> {
            for (int cx = (middle.getX() - reach) >> 4; cx <= (middle.getX() + reach) >> 4; cx++) {
                for (int cz = (middle.getZ() - reach) >> 4; cz <= (middle.getZ() + reach) >> 4; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
        };
        keep.run();
        // Tests next to each other share chunks, and the end of one lets them go: keep them loaded for as long as this one runs.
        test.onEachTick(keep);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -deep - 2, -reach), middle.offset(reach, 6, reach))) {
            boolean inPool = Math.abs(pos.getX() - middle.getX()) <= pool && Math.abs(pos.getZ() - middle.getZ()) <= pool && pos.getY() < middle.getY() && pos.getY() >= middle.getY() - deep;
            level.setBlock(pos, inPool ? Blocks.WATER.defaultBlockState() : pos.getY() < middle.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        return middle;
    }

    private static void spawnRules(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos at = test.absolutePos(BlockPos.ZERO);
        AABB near = new AABB(at).inflate(80);
        int before = level.getEntitiesOfClass(HorseshoeCrabEntity.class, near).size() + level.getEntitiesOfClass(FishSchoolEntity.class, near).size();
        int made = 0;
        for (int i = 0; i < 40; i++) {
            made += SkySpawns.populate(level, at, RandomSource.create(i));
        }
        check(test, made == 0, "nothing comes in an ordinary world, made " + made);
        check(test, before == level.getEntitiesOfClass(HorseshoeCrabEntity.class, near).size() + level.getEntitiesOfClass(FishSchoolEntity.class, near).size(), "no crabs or fish came");
        check(test, SkyLife.RHAMPHORHYNCHUS.get().getCategory() == MobCategory.AMBIENT && SkyLife.HORSESHOE_CRAB.get().getCategory() == MobCategory.AMBIENT
                && SkyLife.FISH_SCHOOL.get().getCategory() == MobCategory.WATER_AMBIENT && SkyLife.AMMONITE.get().getCategory() == MobCategory.WATER_AMBIENT, "all of them are ambient life");
        check(test, SkySpawns.FLOCK_ZONES.contains(DeltaTerrain.Zone.COAST) && SkySpawns.FLOCK_ZONES.contains(DeltaTerrain.Zone.LAKE) && !SkySpawns.FLOCK_ZONES.contains(DeltaTerrain.Zone.SNOWFIELD),
                "flocks over the coast and the lakes, not the snow");
        check(test, SkySpawns.SCHOOL_ZONES.containsAll(List.of(DeltaTerrain.Zone.COAST, DeltaTerrain.Zone.SEA, DeltaTerrain.Zone.LAKE)) && !SkySpawns.SCHOOL_ZONES.contains(DeltaTerrain.Zone.SWAMP),
                "fish schools in the sea and the lakes");
        check(test, SkySpawns.AMMONITE_ZONES.contains(DeltaTerrain.Zone.SEA) && !SkySpawns.AMMONITE_ZONES.contains(DeltaTerrain.Zone.LAKE), "ammonites only in the sea");
        check(test, SkySpawns.CRAB_ZONES.contains(DeltaTerrain.Zone.COAST) && SkySpawns.CRAB_ZONES.contains(DeltaTerrain.Zone.SWAMP) && !SkySpawns.CRAB_ZONES.contains(DeltaTerrain.Zone.CANYON),
                "crabs on the beaches and swamp banks");
        for (var type : List.of(SkyLife.RHAMPHORHYNCHUS.get(), SkyLife.HORSESHOE_CRAB.get(), SkyLife.FISH_SCHOOL.get(), SkyLife.AMMONITE.get())) {
            var critter = type.create(level, EntitySpawnReason.NATURAL);
            check(test, critter != null && !critter.isPersistenceRequired() && critter.removeWhenFarAway(200 * 200), type + ": nobody keeps it, it goes when everyone is far");
        }
        var school = SkyLife.FISH_SCHOOL.get().create(level, EntitySpawnReason.NATURAL);
        check(test, school != null && !school.isPickable() && !school.isAttackable(), "a fish school cannot be hit");
        test.succeed();
    }

    private static void bucket(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 210, 6, 3, 3);
        AmmoniteEntity ammonite = SkyLife.AMMONITE.get().create(level, EntitySpawnReason.COMMAND);
        ammonite.snapTo(Vec3.atBottomCenterOf(middle.below(2)));
        level.addFreshEntity(ammonite);
        Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        ammonite.interact(player, InteractionHand.MAIN_HAND, ammonite.position());
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        check(test, held.is(SkyLife.AMMONITE_BUCKET.get()), "a water bucket scoops it up: " + held);
        check(test, ammonite.isRemoved(), "and it is gone from the water");
        int before = level.getEntitiesOfClass(AmmoniteEntity.class, new AABB(middle).inflate(8)).size();
        ((MobBucketItem) held.getItem()).checkExtraContent(player, level, held, middle.below(1));
        var out = level.getEntitiesOfClass(AmmoniteEntity.class, new AABB(middle).inflate(8));
        check(test, out.size() == before + 1 && out.stream().allMatch(AmmoniteEntity::fromBucket), "emptied, it swims again, and stays (from a bucket)");
        out.forEach(AmmoniteEntity::discard);
        test.succeed();
    }

    private static void jet(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 224, 8, 5, 3);
        AmmoniteEntity ammonite = SkyLife.AMMONITE.get().create(level, EntitySpawnReason.COMMAND);
        ammonite.snapTo(Vec3.atBottomCenterOf(middle.below(2)));
        level.addFreshEntity(ammonite);
        Vec3 danger = ammonite.position().add(1.5, 0, 0);
        test.runAfterDelay(5, () -> {
            ammonite.jetFrom(level, danger);
            check(test, ammonite.jetting(), "it jets");
            Vec3 look = Vec3.directionFromRotation(0, ammonite.getYRot());
            check(test, look.x > 0.9, "facing the danger as it goes, arms first: " + look);
        });
        test.runAfterDelay(20, () -> {
            check(test, ammonite.position().x < danger.x - 2.5, "backwards, away from it: " + ammonite.position().subtract(danger));
            ammonite.discard();
            test.succeed();
        });
    }

    private static void crab(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 238, 6, 0, 0);
        HorseshoeCrabEntity crab = SkyLife.HORSESHOE_CRAB.get().create(level, EntitySpawnReason.COMMAND);
        crab.snapTo(Vec3.atBottomCenterOf(middle));
        level.addFreshEntity(crab);
        Vec3[] at = new Vec3[1];
        test.runAfterDelay(10, () -> {
            crab.flip();
            check(test, crab.onBack(), "over it goes");
            at[0] = crab.position();
        });
        test.runAfterDelay(60, () -> {
            check(test, crab.onBack(), "still on its back a while later");
            check(test, crab.position().distanceTo(at[0]) < 0.2, "and it goes nowhere on its back");
        });
        test.runAfterDelay(200, () -> {
            check(test, !crab.onBack(), "it has turned itself over again");
            check(test, crab.isAlive(), "unhurt");
            crab.discard();
            test.succeed();
        });
    }

    private static void school(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 252, 14, 12, 4);
        FishSchoolEntity school = SkyLife.FISH_SCHOOL.get().create(level, EntitySpawnReason.COMMAND);
        school.snapTo(Vec3.atBottomCenterOf(middle.below(3)));
        level.addFreshEntity(school);
        check(test, FishSchoolEntity.scares(EntityTypes.OAK_BOAT.create(level, EntitySpawnReason.COMMAND)), "boats scare fish");
        var boat = EntityTypes.OAK_BOAT.create(level, EntitySpawnReason.COMMAND);
        double[] start = new double[1];
        Vec3[] boatAt = new Vec3[1];
        test.runAfterDelay(10, () -> {
            boat.snapTo(school.getX() + 2.5, middle.getY() - 0.4, school.getZ());
            level.addFreshEntity(boat);
            boatAt[0] = boat.position();
            start[0] = school.position().distanceTo(boatAt[0]);
        });
        test.runAfterDelay(40, () -> {
            double now = school.position().distanceTo(boatAt[0]);
            check(test, school.fleeing() || now > start[0] + 2, "the school darts");
            check(test, now > start[0] + 1.2, "away from where the boat came: " + start[0] + " -> " + now);
            check(test, school.isInWater(), "and stays in the water");
            boat.discard();
            school.discard();
            test.succeed();
        });
    }

    private static void flock(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = floor(test, 280, 40, 0, 0);
        Vec3 home = Vec3.atCenterOf(middle).add(0, 14, 0);
        int made = SkySpawns.flockAt(level, home, RandomSource.create(3));
        check(test, made >= 5 && made <= 9, "five to nine in a flock: " + made);
        test.runAfterDelay(160, () -> {
            var birds = level.getEntitiesOfClass(RhamphorhynchusEntity.class, new AABB(middle).inflate(70));
            check(test, !birds.isEmpty(), "some are still there");
            int flock = birds.getFirst().flock();
            Vec3 mid = birds.getFirst().middle(level.getGameTime());
            for (RhamphorhynchusEntity bird : birds) {
                check(test, bird.flock() == flock, "all of one flock");
                check(test, bird.position().subtract(mid).horizontalDistance() < 26, "wheeling round the flock's middle: " + bird.position().subtract(mid));
                check(test, bird.getY() > middle.getY() + 3, "and up in the air");
            }
            birds.forEach(RhamphorhynchusEntity::discard);
            test.succeed();
        });
    }
}
