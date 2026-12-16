package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.life.CritterHunt;
import com.xdenside.dinosaurs.life.Critters;
import com.xdenside.dinosaurs.life.Eruption;
import com.xdenside.dinosaurs.life.LavaBomb;
import com.xdenside.dinosaurs.life.Life;
import com.xdenside.dinosaurs.life.TrackBlock;
import com.xdenside.dinosaurs.life.Tracks;
import com.xdenside.dinosaurs.life.ZalambdalestesEntity;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Small life, fresh tracks and eruptions. */
public final class LifeTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("small_life_only_in_prehistoric_worlds", () -> LifeTests::spawnRules);
        TESTS.register("compy_hunts_small_mammals", () -> LifeTests::compyHunts);
        TESTS.register("tracks_on_wild_ground_only", () -> LifeTests::tracksWhere);
        TESTS.register("tracks_fade_and_are_capped", () -> LifeTests::tracksFade);
        TESTS.register("lava_bombs_spare_built_things", () -> LifeTests::bombs);
        TESTS.register("eruption_spooks_herds", () -> LifeTests::spook);
    }

    private LifeTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("life"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), test.getId().getPath().startsWith("compy") ? 620 : 300, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    /** A floor of this block well away from the other tests (whose chests and nests would count as somebody's home). */
    private static BlockPos ground(GameTestHelper test, int along, int reach, BlockState floor) {
        ServerLevel level = test.getLevel();
        BlockPos middle = test.absolutePos(BlockPos.ZERO).offset(along, 0, 0).atY(0);
        // the land all round is there too, or every place counts as next to the unknown
        for (int cx = (middle.getX() - reach - 32) >> 4; cx <= (middle.getX() + reach + 32) >> 4; cx++) {
            for (int cz = (middle.getZ() - reach - 32) >> 4; cz <= (middle.getZ() + reach + 32) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -3, -reach), middle.offset(reach, 6, reach))) {
            level.setBlock(pos, pos.getY() < -1 ? Blocks.STONE.defaultBlockState() : pos.getY() == -1 ? floor : Blocks.AIR.defaultBlockState(), 2);
        }
        return middle;
    }

    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    private static void spawnRules(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        check(test, !Critters.livesHere(level), "the test world is an ordinary one");
        int before = level.getEntitiesOfClass(ZalambdalestesEntity.class, new net.minecraft.world.phys.AABB(test.absolutePos(BlockPos.ZERO)).inflate(64)).size();
        int made = 0;
        for (int i = 0; i < 40; i++) {
            made += Critters.populate(level, test.absolutePos(BlockPos.ZERO), RandomSource.create(i));
        }
        check(test, made == 0, "nothing small comes in an ordinary world, made " + made);
        check(test, before == level.getEntitiesOfClass(ZalambdalestesEntity.class, new net.minecraft.world.phys.AABB(test.absolutePos(BlockPos.ZERO)).inflate(64)).size(), "no mammals came");
        check(test, Life.MEGANEURA.get().getCategory() == MobCategory.AMBIENT && Life.ZALAMBDALESTES.get().getCategory() == MobCategory.AMBIENT, "both are ambient");
        var critter = Life.ZALAMBDALESTES.get().create(level, EntitySpawnReason.NATURAL);
        check(test, critter != null && !critter.isPersistenceRequired() && critter.removeWhenFarAway(200 * 200), "nobody keeps them: they go when everyone is far");
        check(test, Life.ZALAMBDALESTES.get().builtInRegistryHolder().is(CritterHunt.SMALL_PREY) && !Life.MEGANEURA.get().builtInRegistryHolder().is(CritterHunt.SMALL_PREY), "the mammal is small prey");
        check(test, Critters.WATERS.contains(DeltaTerrain.Zone.SWAMP) && Critters.WATERS.contains(DeltaTerrain.Zone.RIVER) && !Critters.WATERS.contains(DeltaTerrain.Zone.SEA),
                "dragonflies over the swamp and the delta, not the sea");
        check(test, Critters.WOODS.contains(DeltaTerrain.Zone.GROVE) && Critters.WOODS.contains(DeltaTerrain.Zone.CONIFER) && !Critters.WOODS.contains(DeltaTerrain.Zone.SNOWFIELD),
                "mammals in the woods, not on the snow");
        test.succeed();
    }

    /** A compy and a Zalambdalestes in a pen high up: the little hunter catches it. */
    private static void compyHunts(GameTestHelper test) {
        final int UP = 44;
        ServerLevel level = test.getLevel();
        var middle = ChunkPos.containing(test.absolutePos(BlockPos.ZERO));
        List<ChunkPos> chunks = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.setChunkForced(middle.x() + dx, middle.z() + dz, true)) {
                    chunks.add(new ChunkPos(middle.x() + dx, middle.z() + dz));
                }
            }
        }
        for (int x = -1; x <= 6; x++) {
            for (int z = -1; z <= 6; z++) {
                test.setBlock(new BlockPos(x, UP, z), Blocks.STONE);
                boolean edge = x == -1 || z == -1 || x == 6 || z == 6;
                for (int y = 1; y <= 3; y++) {
                    test.setBlock(new BlockPos(x, UP + y, z), edge ? Blocks.GLASS : Blocks.AIR);
                }
            }
        }
        var compy = (CompanionEntity) ModEntities.DINOSAURS.get(Species.COMPSOGNATHUS).get().create(level, EntitySpawnReason.COMMAND);
        compy.snapTo(test.absoluteVec(new Vec3(1, UP + 1, 1)));
        level.addFreshEntity(compy);
        var prey = Life.ZALAMBDALESTES.get().create(level, EntitySpawnReason.COMMAND);
        prey.snapTo(test.absoluteVec(new Vec3(4, UP + 1, 4)));
        level.addFreshEntity(prey);
        test.onEachTick(() -> {
            if (!prey.isAlive()) {
                compy.discard();
                chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
                test.succeed();
            }
        });
        test.runAfterDelay(600, () -> {
            chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
            compy.discard();
            prey.discard();
            test.fail(Component.literal("the compy never caught the mammal"));
        });
    }

    private static void tracksWhere(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = ground(test, 3400, 14, Blocks.GRASS_BLOCK.defaultBlockState());
        check(test, Tracks.place(level, middle, Direction.EAST, true, Species.TYRANNOSAURUS, true), "a print on plain grass: " + level.getBlockState(middle) + " over " + level.getBlockState(middle.below()) + " soft " + Tracks.soft(level.getBlockState(middle.below()))
                + " home " + com.xdenside.dinosaurs.world.Storms.nearHome(level, middle));
        BlockState print = level.getBlockState(middle);
        check(test, print.is(Life.TRACK.get()) && print.getValue(TrackBlock.FACING) == Direction.EAST && print.getValue(TrackBlock.BIG), "big, pointing the way it went");
        check(test, print.getCollisionShape(level, middle).isEmpty() && print.canBeReplaced(), "nothing to trip over, and a block placed there replaces it");
        String hint = key(Tracks.hintAt(level, middle));
        check(test, hint.equals("track.dinosaurs.alpha") || hint.equals("track.dinosaurs.unknown_huge"), "looking at it tells of something huge: " + hint);
        // built things: planks under it, a chest nearby, a plant in the way
        BlockPos planks = middle.offset(4, 0, 0);
        level.setBlock(planks.below(), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        check(test, !Tracks.place(level, planks, Direction.EAST, true, Species.TYRANNOSAURUS, true), "never on planks");
        BlockPos stone = middle.offset(0, 0, 4);
        level.setBlock(stone.below(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
        check(test, !Tracks.place(level, stone, Direction.EAST, true, Species.TYRANNOSAURUS, true), "never on stone bricks");
        BlockPos plant = middle.offset(-4, 0, 0);
        level.setBlock(plant, Blocks.SHORT_GRASS.defaultBlockState(), 2);
        check(test, !Tracks.place(level, plant, Direction.EAST, true, Species.TYRANNOSAURUS, true) && level.getBlockState(plant).is(Blocks.SHORT_GRASS), "only into air");
        BlockPos home = middle.offset(0, 0, -8);
        level.setBlock(home.offset(3, 0, 0), Blocks.CHEST.defaultBlockState(), 2);
        check(test, !Tracks.place(level, home, Direction.EAST, true, Species.TYRANNOSAURUS, true), "never by somebody's chest");
        level.setBlock(home.offset(3, 0, 0), Blocks.AIR.defaultBlockState(), 2);
        // an alpha walking over the grass leaves a trail; an ordinary one does not
        var alpha = (CompanionEntity) ModEntities.DINOSAURS.get(Species.VELOCIRAPTOR).get().create(level, EntitySpawnReason.COMMAND);
        alpha.setAlpha(true);
        alpha.setNoAi(true);
        var plain = (CompanionEntity) ModEntities.DINOSAURS.get(Species.VELOCIRAPTOR).get().create(level, EntitySpawnReason.COMMAND);
        check(test, Tracks.leavesTracks(alpha) && !Tracks.leavesTracks(plain), "an alpha leaves tracks, an ordinary raptor not");
        BlockPos start = middle.offset(-12, 0, 8);
        alpha.snapTo(Vec3.atBottomCenterOf(start), -90, 0);
        level.addFreshEntity(alpha);
        int before = Tracks.count();
        for (int step = 0; step < 20; step++) {
            alpha.setPos(Vec3.atBottomCenterOf(start).add(step, 0, 0));
            alpha.setOnGround(true);
            Tracks.step(level, alpha);
        }
        int laid = Tracks.count() - before;
        alpha.discard();
        check(test, laid >= 6 && laid <= 14, "a trail of prints along its way, laid " + laid);
        test.succeed();
    }

    private static void tracksFade(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = ground(test, 3600, 9, Blocks.SAND.defaultBlockState());
        Tracks.clear(level);
        check(test, Tracks.place(level, middle, Direction.NORTH, false, Species.VELOCIRAPTOR, false), "a print in the sand");
        RandomSource random = RandomSource.create(3);
        for (int age = 1; age <= 2; age++) {
            level.getBlockState(middle).tick(level, middle, random);
            check(test, level.getBlockState(middle).is(Life.TRACK.get()) && level.getBlockState(middle).getValue(TrackBlock.AGE) == age, "it fades, step " + age);
        }
        level.getBlockState(middle).tick(level, middle, random);
        check(test, level.getBlockState(middle).isAir() && Tracks.count() == 0, "and then it is gone");
        // more prints than the world may hold: the oldest go
        List<BlockPos> laid = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-8, 0, -8), middle.offset(8, 0, 8))) {
            if (Tracks.place(level, pos.immutable(), Direction.SOUTH, false, Species.VELOCIRAPTOR, false)) {
                laid.add(pos.immutable());
            }
        }
        check(test, laid.size() > Tracks.MOST, "enough room to go over the limit, laid " + laid.size());
        check(test, Tracks.count() == Tracks.MOST, "never more than " + Tracks.MOST + ", there are " + Tracks.count());
        check(test, level.getBlockState(laid.getFirst()).isAir() && level.getBlockState(laid.getLast()).is(Life.TRACK.get()), "the oldest went first");
        BlockState fresh = level.getBlockState(laid.getLast());
        check(test, level.getBlockTicks().hasScheduledTick(laid.getLast(), fresh.getBlock()), "each one has its fading ticking");
        Tracks.clear(level);
        test.succeed();
    }

    private static void bombs(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        // the aim: a plain arc lands where it was aimed
        Vec3 from = new Vec3(0, 120, 0);
        Vec3 to = new Vec3(41, 82, -23);
        int ticks = 80;
        Vec3 speed = LavaBomb.aim(from, to, ticks);
        Vec3 at = from;
        for (int i = 0; i < ticks; i++) {
            speed = speed.add(0, -0.04, 0);
            at = at.add(speed);
        }
        check(test, at.distanceTo(to) < 0.5, "a bomb lands where it was aimed, off by " + at.distanceTo(to));
        BlockPos middle = ground(test, 3800, 14, Blocks.STONE.defaultBlockState());
        BlockPos wild = middle.below();
        check(test, Eruption.splash(level, wild) && level.getBlockState(wild).is(Blocks.MAGMA_BLOCK), "on bare rock it leaves magma");
        BlockPos planks = middle.offset(6, -1, 0);
        level.setBlock(planks, Blocks.OAK_PLANKS.defaultBlockState(), 2);
        check(test, !Eruption.splash(level, planks) && level.getBlockState(planks).is(Blocks.OAK_PLANKS), "it never melts into planks");
        BlockPos home = middle.offset(-6, -1, 6);
        level.setBlock(home.offset(2, 1, 0), Blocks.CHEST.defaultBlockState(), 2);
        check(test, !Eruption.splash(level, home) && level.getBlockState(home).is(Blocks.STONE), "nor next to somebody's chest");
        BlockPos covered = middle.offset(-6, -1, -6);
        level.setBlock(covered.above(), Blocks.COBBLESTONE_SLAB.defaultBlockState(), 2);
        check(test, !Eruption.splash(level, covered) && level.getBlockState(covered).is(Blocks.STONE), "nor under something");
        test.succeed();
    }

    private static void spook(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos middle = ground(test, 4000, 10, Blocks.GRASS_BLOCK.defaultBlockState());
        List<HerdGrazerEntity> herd = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            var dino = (HerdGrazerEntity) ModEntities.DINOSAURS.get(Species.TRICERATOPS).get().create(level, EntitySpawnReason.COMMAND);
            dino.snapTo(Vec3.atBottomCenterOf(middle).add(i * 3 - 3, 0, 0));
            dino.setNoAi(true);
            level.addFreshEntity(dino);
            herd.add(dino);
        }
        var tame = (HerdGrazerEntity) ModEntities.DINOSAURS.get(Species.TRICERATOPS).get().create(level, EntitySpawnReason.COMMAND);
        tame.snapTo(Vec3.atBottomCenterOf(middle).add(0, 0, 5));
        tame.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        level.addFreshEntity(tame);
        Vec3 crater = Vec3.atCenterOf(middle).add(90, 40, 0);
        check(test, Eruption.spookHerds(level, crater, Eruption.SPOOKS) >= 3, "the herd hears it");
        check(test, herd.stream().allMatch(dino -> crater.equals(dino.spooked())), "and every one runs from the mountain");
        check(test, tame.spooked() == null, "a tame one stays calm");
        herd.forEach(net.minecraft.world.entity.Entity::discard);
        tame.discard();
        test.succeed();
    }
}
