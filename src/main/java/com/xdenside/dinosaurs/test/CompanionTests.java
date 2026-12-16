package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.MountEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HunterStyle;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.entity.dinosaur.TowerEntity;
import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.journal.JournalNotes;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.home.NestBedBlock;
import com.xdenside.dinosaurs.home.TroughBlock;
import com.xdenside.dinosaurs.home.TroughBlockEntity;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.survival.Warmth;
import com.xdenside.dinosaurs.tool.SlingItem;
import com.xdenside.dinosaurs.tool.SlingShot;
import com.xdenside.dinosaurs.tool.ToolKit;
import com.xdenside.dinosaurs.tool.WhistleItem;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.site.Site;
import com.xdenside.dinosaurs.world.site.Sites;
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
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Checked by {@code ./gradlew runGameTestServer}: eggs, trust, the saddle and what is saved. */
public final class CompanionTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, DinosaursMod.MOD_ID);

    static {
        TESTS.register("nest_gives_eggs", () -> CompanionTests::nest);
        TESTS.register("egg_needs_warmth", () -> CompanionTests::egg);
        TESTS.register("feeding_wins_trust", () -> CompanionTests::trust);
        TESTS.register("gallimimus_sprints_and_kicks", () -> CompanionTests::sprinter);
        TESTS.register("whistle_gives_orders", () -> CompanionTests::whistle);
        TESTS.register("claw_knife_gives_more_hide", () -> CompanionTests::knife);
        TESTS.register("far_lands_give_shield_axe_and_fur", () -> CompanionTests::trophies);
        TESTS.register("fur_coat_keeps_out_the_snow", () -> CompanionTests::furCoat);
        TESTS.register("sling_throws_stones_and_food", () -> CompanionTests::sling);
        TESTS.register("clothes_and_fire_against_cold", () -> CompanionTests::warmth);
        TESTS.register("saddle_and_two_riders", () -> CompanionTests::saddle);
        TESTS.register("charge_hits_enemies_not_friends", () -> CompanionTests::charge);
        TESTS.register("every_kind_hatches", () -> CompanionTests::kinds);
        TESTS.register("parasaurolophus_calls_out_hunters", () -> CompanionTests::call);
        TESTS.register("ankylosaurus_armour_and_club", () -> CompanionTests::armour);
        TESTS.register("raptor_hunts_for_its_friend", () -> CompanionTests::raptor);
        TESTS.register("brachiosaurus_looks_out_and_carries", () -> CompanionTests::tower);
        TESTS.register("diplodocus_rears_whips_and_wanders", () -> CompanionTests::diplodocus);
        TESTS.register("pteranodon_flies", () -> CompanionTests::flyer);
        TESTS.register("tyrannosaurus_roars_and_spares_friends", () -> CompanionTests::king);
        TESTS.register("allosaurus_roars_nanuqsaurus_leaps", () -> CompanionTests::hunters);
        TESTS.register("stegosaurus_baskets_on_both_sides", () -> CompanionTests::baskets);
        TESTS.register("cold_land_is_cold_and_there", () -> CompanionTests::coldLand);
        TESTS.register("sea_is_there_and_deep", () -> CompanionTests::sea);
        TESTS.register("sea_animals_carry_and_keep_to_deep_water", () -> CompanionTests::swimmers);
        TESTS.register("hot_springs_do_not_freeze", () -> CompanionTests::openWater);
        TESTS.register("wild_tyrannosaurus_stops_for_meat", () -> CompanionTests::meat);
        TESTS.register("journal_is_shared", () -> CompanionTests::journal);
        TESTS.register("journal_places_and_pages", () -> CompanionTests::places);
        TESTS.register("sites_fit_the_land", () -> CompanionTests::sites);
        TESTS.register("tar_slows_and_lets_go", () -> CompanionTests::tar);
        TESTS.register("name_tag_names", () -> CompanionTests::name);
        TESTS.register("saddle_takes_a_dye", () -> CompanionTests::dye);
        TESTS.register("trough_feeds_tame_ones", () -> CompanionTests::trough);
        TESTS.register("nest_beds_join_and_heal", () -> CompanionTests::bed);
        TESTS.register("bond_is_saved", () -> CompanionTests::saved);
        TESTS.register("compies_steal_food_and_scatter", () -> CompanionTests::compies);
        TESTS.register("cart_hitches_carries_and_stores", () -> CompanionTests::cart);
        TESTS.register("tame_pairs_lay_an_egg", () -> CompanionTests::pairs);
        TESTS.register("armour_takes_hits_and_comes_off", () -> CompanionTests::barding);
        TESTS.register("new_mounts_and_sea_friends", () -> CompanionTests::newcomers);
        // the river swamp, the badlands and the canyon
        TESTS.register("sarcosuchus_grabs_and_rolls", () -> CompanionTests::sarcosuchus);
        TESTS.register("baryonyx_catches_fish", () -> CompanionTests::baryonyx);
        TESTS.register("protoceratops_guards_its_young", () -> CompanionTests::protoceratops);
        TESTS.register("oviraptor_steals_eggs", () -> CompanionTests::oviraptor);
        TESTS.register("dilophosaurus_spits_and_blinds", () -> CompanionTests::dilophosaurus);
        TESTS.register("pachycephalosaurus_butts_riders_off", () -> CompanionTests::pachycephalosaurus);
        TESTS.register("far_lands_are_there_and_apart", () -> CompanionTests::farLands);
        TESTS.register("fossils_brush_out", () -> CompanionTests::fossils);
        TESTS.register("lightning_stampedes_wild_herds", () -> CompanionTests::stampede);
        TESTS.register("advancements_follow_the_journal", () -> CompanionTests::advancements);
        TESTS.register("camp_dishes_give_their_effects", () -> CompanionTests::dishes);
        TESTS.register("alphas_are_rare_big_and_wild", () -> CompanionTests::alphas);
        TESTS.register("saddlebags_carry_and_come_off", () -> CompanionTests::saddlebags);
    }

    private CompanionTests() {}

    public static void register(IEventBus modBus) {
        TESTS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, event -> {
            var plain = event.registerEnvironment(DinosaursMod.id("plain"));
            TESTS.getEntries().forEach(test -> event.registerTest(test.getId(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.getId()),
                    new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 200, 0, true))));
        });
    }

    private static void check(GameTestHelper test, boolean good, String what) {
        test.assertTrue(good, Component.literal(what));
    }

    private static MountEntity triceratops(GameTestHelper test) {
        return (MountEntity) animal(test, Species.TRICERATOPS);
    }

    private static CompanionEntity animal(GameTestHelper test, DinosaurSpecies species) {
        CompanionEntity dino = (CompanionEntity) ModEntities.DINOSAURS.get(species).get().create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        dino.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 2, 0.5)));
        dino.setNoAi(true);
        dino.setNoGravity(true);
        test.getLevel().addFreshEntity(dino);
        return dino;
    }

    /** One seat, the fastest legs, and a kick that only hurts strangers. */
    private static void sprinter(GameTestHelper test) {
        MountEntity dino = (MountEntity) animal(test, Species.GALLIMIMUS);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        Player friend = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(rider);
        dino.setSaddled(true);
        check(test, rider.startRiding(dino), "it carries one");
        check(test, !friend.startRiding(dino), "and no second");
        dino.handleStartJump(100);
        check(test, dino.bursting() && dino.getJumpCooldown() > 60, "a full jump key is a burst with a rest after it");
        int rest = dino.getJumpCooldown();
        dino.handleStartJump(100);
        check(test, dino.getJumpCooldown() == rest, "no second burst before it has rested");
        net.minecraft.world.phys.Vec3 front = dino.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, dino.yBodyRot).scale(1.8));
        var pig = net.minecraft.world.entity.EntityTypes.PIG.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        pig.setNoAi(true);
        pig.snapTo(front.x, dino.getY(), front.z, 0, 0);
        test.getLevel().addFreshEntity(pig);
        dino.rideAttack();
        test.runAfterDelay(12, () -> {
            check(test, pig.getHealth() < pig.getMaxHealth(), "the kick lands in front of it");
// (the test room has a low ceiling, so the rider may have bumped a head)
            check(test, rider.getLastDamageSource() == null || rider.getLastDamageSource().getEntity() != dino, "not on its rider");
            pig.discard();
            test.succeed();
        });
    }

    /** A flock goes for meat left on the ground and carries it off; hurt one and they all run. */
    /**
     * A flock goes for meat left on the ground and carries it off; hurt one and they all run.
     * Up on a ledge of its own: the hunters in the tests next door would scare them or eat the meat.
     * The chunks around are kept loaded, since a game test only ticks its own and the meat may lie over the border.
     */
    private static void compies(GameTestHelper test) {
        final int UP = 40;
        var middle = net.minecraft.world.level.ChunkPos.containing(test.absolutePos(BlockPos.ZERO));
        var chunks = new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                var chunk = new net.minecraft.world.level.ChunkPos(middle.x() + dx, middle.z() + dz);
                if (test.getLevel().setChunkForced(chunk.x(), chunk.z(), true)) {
                    chunks.add(chunk);
                }
            }
        }
        for (int x = -3; x <= 9; x++) {
            for (int z = -3; z <= 9; z++) {
                test.setBlock(new BlockPos(x, UP, z), Blocks.STONE);
            }
        }
        var flock = new java.util.ArrayList<com.xdenside.dinosaurs.entity.dinosaur.CompsognathusEntity>();
        for (int i = 0; i < 4; i++) {
            var compy = (com.xdenside.dinosaurs.entity.dinosaur.CompsognathusEntity) ModEntities.DINOSAURS.get(Species.COMPSOGNATHUS).get().create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            compy.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(1 + i % 2, UP + 1, 1 + i / 2)));
            test.getLevel().addFreshEntity(compy);
            flock.add(compy);
        }
        var meat = new net.minecraft.world.entity.item.ItemEntity(test.getLevel(), 0, 0, 0, new ItemStack(Items.BEEF));
        meat.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(5, UP + 1, 4)));
        meat.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        test.getLevel().addFreshEntity(meat);
        boolean[] carried = {false};
        test.onEachTick(() -> carried[0] |= flock.stream().anyMatch(compy -> compy.carried().is(Items.BEEF)));
        test.runAfterDelay(100, () -> {
            check(test, !meat.isAlive() && carried[0], "one of them ran off with the meat");
            Player player = test.makeMockPlayer(GameType.SURVIVAL);
            var hurt = flock.getFirst();
            player.snapTo(hurt.position().add(1, 0, 0));
            hurt.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(player), 1);
            test.runAfterDelay(30, () -> {
                check(test, flock.stream().allMatch(compy -> compy.alarm() != null), "the whole flock takes fright");
                flock.forEach(net.minecraft.world.entity.Entity::discard);
                    test.succeed();
            });
        });
    }

    private static void whistle(GameTestHelper test) {
        CompanionEntity dino = animal(test, Species.GALLIMIMUS);
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        second.snapTo(dino.position());
        dino.bond().join(first);
        check(test, WhistleItem.order(second, Bond.Order.STAY) >= 1 && dino.order() == Bond.Order.STAY, "falling tune: stay");
        check(test, WhistleItem.order(second, Bond.Order.FOLLOW) >= 1 && dino.order() == Bond.Order.FOLLOW, "rising tune: come");
        MountEntity wild = triceratops(test);
        Bond.Order before = wild.order();
        WhistleItem.order(second, Bond.Order.STAY);
        check(test, wild.order() == before, "wild ones do not listen");
        test.succeed();
    }

    private static void knife(GameTestHelper test) {
        int[] hides = new int[2];
        for (int with = 0; with < 2; with++) {
            CompanionEntity dino = animal(test, Species.GALLIMIMUS);
            Player hunter = test.makeMockPlayer(GameType.SURVIVAL);
            hunter.setItemInHand(InteractionHand.MAIN_HAND, with == 1 ? new ItemStack(ModItems.CLAW_KNIFE.get()) : new ItemStack(ModItems.BONE_SPEAR.get()));
            var drops = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
            var event = new net.neoforged.neoforge.event.entity.living.LivingDropsEvent(dino, test.getLevel().damageSources().playerAttack(hunter), drops, true);
            ToolKit.onDrops(event);
            hides[with] = drops.stream().filter(drop -> drop.getItem().is(ModItems.DINOSAUR_HIDE.get())).mapToInt(drop -> drop.getItem().getCount()).sum();
            dino.discard();
        }
        check(test, hides[0] == 0 && hides[1] >= 1, "only the knife skins it, got " + hides[0] + " and " + hides[1]);
        test.succeed();
    }

    /** Grown ones leave their plate, tooth or fur; the young do not. What they make is better than the first tools. */
    private static void trophies(GameTestHelper test) {
        for (var kind : List.of(Species.STEGOSAURUS, Species.ALLOSAURUS, Species.PACHYRHINOSAURUS)) {
            CompanionEntity dino = animal(test, kind);
            ItemStack trophy = ToolKit.trophy(dino);
            check(test, !trophy.isEmpty(), "a grown " + kind.id() + " leaves something");
            dino.discard();
        }
        com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity calf = (com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity) animal(test, Species.STEGOSAURUS);
        calf.makeYoung();
        check(test, ToolKit.trophy(calf).isEmpty(), "a calf leaves no plate");
        calf.discard();
        check(test, ToolKit.trophy(animal(test, Species.TRICERATOPS)).isEmpty(), "and the others nothing new");

        ItemStack shield = new ItemStack(ModItems.PLATE_SHIELD.get());
        check(test, shield.has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS), "the plate shield blocks");
        check(test, shield.getMaxDamage() > new ItemStack(Items.SHIELD).getMaxDamage(), "and lasts longer than a wooden one");
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int tick = 0; tick < 8; tick++) {
            player.tick();
        }
        check(test, player.isBlocking(), "held up, it is blocking");
        CompanionEntity rex = animal(test, Species.ALLOSAURUS);
        rex.snapTo(player.getX(), player.getY(), player.getZ() + 2, 180, 0);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, rex.getEyePosition());
        float health = player.getHealth();
        player.hurtServer(test.getLevel(), test.getLevel().damageSources().mobAttack(rex), 8);
        check(test, player.getHealth() == health, "a bite from the front is stopped, health " + player.getHealth());
        check(test, player.getOffhandItem().getDamageValue() > 0, "and the shield takes the wear");

        double axe = attack(ModItems.TOOTH_AXE.get());
        check(test, axe > attack(ModItems.CLAW_KNIFE.get()) && axe >= attack(Items.STONE_AXE) && axe <= attack(Items.IRON_AXE), "the tooth axe hits close to iron, " + axe);
        test.succeed();
    }

    private static double attack(net.minecraft.world.item.Item item) {
        var modifiers = new ItemStack(item).getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        return modifiers.modifiers().stream().filter(entry -> entry.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))
                .mapToDouble(entry -> entry.modifier().amount()).sum();
    }

    /** One fur coat beats all the hide together; with hide for the rest, a snow night is comfortable. */
    private static void furCoat(GameTestHelper test) {
        float night = Warmth.climate(DeltaTerrain.Zone.SNOWFIELD, 90, true, true, false);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.FUR_COAT.get()));
        float coat = night + Warmth.clothes(player);
        check(test, coat < -Warmth.NOTICE && coat > -Warmth.HARD, "the coat alone leaves a snow night a little cold, " + coat);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(ModItems.HIDE_HOOD.get()));
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.HIDE_TROUSERS.get()));
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.HIDE_BOOTS.get()));
        float dressed = Math.min(0, night + Warmth.clothes(player));
        check(test, dressed > -0.1F, "with hide for the rest it is fine, " + dressed);
        float glacier = Math.min(0, Warmth.climate(DeltaTerrain.Zone.GLACIER, 140, true, true, true) + Warmth.clothes(player));
        check(test, glacier > -Warmth.HARD, "even on the glacier in the rain it is bearable, " + glacier);
        test.succeed();
    }

    /** Offhand first; a friend catches its dinner, a stone flies past it. */
    private static void sling(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        check(test, SlingItem.load(player, InteractionHand.MAIN_HAND).isEmpty(), "nothing to throw");
        player.getInventory().setItem(5, new ItemStack(Items.FLINT, 3));
        check(test, SlingItem.load(player, InteractionHand.MAIN_HAND).is(Items.FLINT), "a stone from the bag");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.APPLE, 2));
        check(test, SlingItem.load(player, InteractionHand.MAIN_HAND).is(Items.APPLE), "food in the other hand goes first");

        CompanionEntity dino = animal(test, Species.GALLIMIMUS);
        dino.setNoAi(true);
        dino.bond().join(player);
        dino.bond().starve();
        dino.setHealth(10);
        for (ItemStack load : List.of(new ItemStack(Items.FLINT), new ItemStack(Items.APPLE))) {
            SlingShot shot = new SlingShot(test.getLevel(), player, load);
            shot.snapTo(dino.getX() + 3, dino.getY() + 1.5, dino.getZ(), 0, 0);
            shot.shoot(-1, 0, 0, 1, 0);
            // Moved by hand: the chunk next door may not be ticking yet.
            for (int tick = 0; tick < 6 && !shot.isRemoved(); tick++) {
                shot.tick();
            }
            check(test, load.is(Items.APPLE) == shot.isRemoved(), "the stone flies on, the apple is caught");
            if (load.is(Items.FLINT)) {
                check(test, dino.getHealth() == 10, "the stone did not hurt it");
            }
        }
        check(test, dino.getHealth() > 10, "the apple fed it, health " + dino.getHealth());
        test.succeed();
    }

    private static void warmth(GameTestHelper test) {
        float day = Warmth.climate(DeltaTerrain.Zone.FLATS, 70, false, true, false);
        float night = Warmth.climate(DeltaTerrain.Zone.FLATS, 70, true, true, false);
        check(test, Math.abs(day) < Warmth.NOTICE && Math.abs(night) < Warmth.NOTICE, "the first days are comfortable, " + day + " and " + night);
        check(test, Warmth.climate(DeltaTerrain.Zone.VOLCANO, 120, false, true, false) > Warmth.HARD, "the volcano is hot");
        check(test, Warmth.climate(DeltaTerrain.Zone.VOLCANO, 120, false, false, false) < Warmth.HARD, "less so in the shade");
        check(test, Warmth.climate(DeltaTerrain.Zone.HIGHLANDS, 150, false, true, false) < -Warmth.NOTICE, "the highlands are cold");
        check(test, Warmth.climate(DeltaTerrain.Zone.FLATS, 215, false, true, false) < -Warmth.NOTICE, "so is the sky");
        float cold = 0;
        int halfSeconds = 0;
        while (cold > -Warmth.NOTICE && halfSeconds < 1000) {
            cold = Warmth.step(cold, -1.2F);
            halfSeconds++;
        }
        check(test, halfSeconds > 40 && halfSeconds < 200, "getting cold takes a while, " + halfSeconds / 2 + " seconds");
        for (int i = 0; i < 30; i++) {
            cold = Warmth.step(cold, 0.1F);
        }
        check(test, cold > -0.2F, "a fire helps within seconds");
        test.succeed();
    }

    private static void nest(GameTestHelper test) {
        BlockPos pos = new BlockPos(0, 1, 0);
        test.setBlock(pos, ModBlocks.TRICERATOPS_NEST.get().defaultBlockState().setValue(NestBlock.EGGS, 2));
        MountEntity parent = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(parent.position());
        test.useBlock(pos, player);
        check(test, test.getBlockState(pos).getValue(NestBlock.EGGS) == 1, "one egg is taken");
        check(test, player.getInventory().contains(new ItemStack(ModBlocks.TRICERATOPS_EGG.get())), "the player has it");
        check(test, parent.getTarget() == player, "the parent is angry");
        parent.discard();
        test.succeed();
    }

    private static void egg(GameTestHelper test) {
        BlockPos egg = new BlockPos(0, 1, 0);
        test.setBlock(egg.below(), Blocks.STONE);
        test.setBlock(egg, ModBlocks.TRICERATOPS_EGG.get());
        check(test, !EggBlockEntity.warm(test.getLevel(), test.absolutePos(egg)), "cold by itself");
        test.setBlock(egg.below(), Blocks.MAGMA_BLOCK);
        check(test, EggBlockEntity.warm(test.getLevel(), test.absolutePos(egg)), "warm on magma");
        var at = test.absolutePos(egg);
        var entity = test.getBlockEntity(egg, EggBlockEntity.class);
        entity.warmFor(100000);
        test.succeedWhen(() -> {
            var babies = test.getLevel().getEntitiesOfClass(MountEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3));
            check(test, babies.size() == 1 && babies.getFirst().young() && babies.getFirst().getBbHeight() < 1, "a hatchling");
            babies.forEach(MountEntity::discard);
        });
    }

    private static void trust(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        ItemStack food = new ItemStack(ModBlocks.CYCAD.get(), 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, food.getCount() == 63 && dino.trust() > 0 && !dino.isTame(), "one meal is not enough");
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, food.getCount() == 63, "it is full for a while");
        for (int meals = 0; meals < 20 && !dino.isTame(); meals++) {
            dino.bond().starve();
            dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        }
        check(test, dino.isTame() && food.getCount() > 50, "it trusts the player after about nine meals");
        dino.setTarget(player);
        check(test, dino.getTarget() == null, "it never attacks players again");
        dino.discard();
        test.succeed();
    }

    private static void saddle(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        Player third = test.makeMockPlayer(GameType.SURVIVAL);
        dino.interact(first, InteractionHand.MAIN_HAND, dino.position());
        check(test, !dino.isVehicle(), "nobody rides a wild one");
        dino.bond().join(first);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_SADDLE.get()));
        dino.interact(first, InteractionHand.MAIN_HAND, dino.position());
        check(test, dino.isSaddled() && first.getMainHandItem().isEmpty(), "the saddle is on");
        for (Player player : new Player[] {first, second, third}) {
            dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        }
        check(test, dino.getPassengers().size() == 2 && dino.getControllingPassenger() == first, "two riders, the first one steers");
        dino.positionRider(first);
        dino.positionRider(second);
        check(test, first.getY() > dino.getY() + 2 && first.distanceTo(second) > 0.5, "they sit on its back, one behind the other");
        dino.ejectPassengers();
        // The same saddle fits every kind that can be ridden, an old one of its own kind still fits, and a raptor takes none.
        CompanionEntity giant = animal(test, Species.DIPLODOCUS);
        CompanionEntity rex = animal(test, Species.TYRANNOSAURUS);
        CompanionEntity raptor = animal(test, Species.VELOCIRAPTOR);
        for (CompanionEntity other : List.of(giant, rex, raptor)) {
            other.bond().join(third);
            third.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(other == rex ? ModItems.SADDLES.get(Species.TYRANNOSAURUS).get() : ModItems.DINOSAUR_SADDLE.get()));
            other.interact(third, InteractionHand.MAIN_HAND, other.position());
        }
        check(test, giant.isSaddled() && rex.isSaddled() && !raptor.isSaddled(), "one saddle for all that can be ridden");
        List.of(dino, giant, rex, raptor).forEach(net.minecraft.world.entity.Entity::discard);
        test.succeed();
    }

    private static void charge(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(rider);
        dino.setSaddled(true);
        dino.interact(rider, InteractionHand.MAIN_HAND, dino.position());
        var ahead = dino.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, dino.yBodyRot).scale(3));
        var enemy = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        enemy.snapTo(ahead);
        enemy.setNoAi(true);
        test.getLevel().addFreshEntity(enemy);
        MountEntity friend = triceratops(test);
        friend.bond().join(rider);
        friend.snapTo(ahead);
        dino.handleStartJump(100);
        check(test, dino.charging() && dino.getJumpCooldown() > 0, "it charges");
        test.runAfterDelay(10, () -> {
            check(test, enemy.getHealth() < enemy.getMaxHealth(), "the horns hit what is in the way");
            check(test, friend.getHealth() == friend.getMaxHealth(), "friends are safe");
            check(test, rider.getLastDamageSource() == null || rider.getLastDamageSource().getEntity() == null, "the rider is not hit by the charge");
            dino.ejectPassengers();
            dino.discard();
            friend.discard();
            enemy.discard();
            test.succeed();
        });
    }

    private static void kinds(GameTestHelper test) {
        BlockPos egg = new BlockPos(0, 1, 0);
        for (DinosaurSpecies species : ModBlocks.EGGS.keySet()) {
            test.setBlock(egg.below(), Blocks.STONE);
            test.setBlock(egg, ModBlocks.EGGS.get(species).get());
            check(test, test.getBlockEntity(egg, EggBlockEntity.class) != null, species.id() + " egg can hatch");
            check(test, !new ItemStack(ModBlocks.EGGS.get(species).get()).isEmpty() && !new ItemStack(ModBlocks.NESTS.get(species).get()).isEmpty(), "items");
            CompanionEntity baby = animal(test, species);
            Player player = test.makeMockPlayer(GameType.SURVIVAL);
            baby.bond().hatch(player);
            check(test, baby.isTame() && baby.young() && !baby.bond().adult(), species.id() + " starts small and tame");
            baby.bond().grow(1);
            check(test, baby.bond().adult() && baby.getMaxHealth() >= species.maxHealth(), species.id() + " grows up strong");
            baby.discard();
        }
        test.setBlock(egg, Blocks.AIR);
        test.succeed();
    }

    private static void call(GameTestHelper test) {
        MountEntity dino = (MountEntity) animal(test, Species.PARASAUROLOPHUS);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(rider);
        dino.setSaddled(true);
        dino.interact(rider, InteractionHand.MAIN_HAND, dino.position());
        CompanionEntity wild = animal(test, Species.VELOCIRAPTOR);
        CompanionEntity pet = animal(test, Species.VELOCIRAPTOR);
        pet.bond().join(rider);
        dino.tickCount = 200;
        dino.rideAttack();
        check(test, wild.hasEffect(MobEffects.GLOWING), "the wild hunter is shown");
        check(test, !pet.hasEffect(MobEffects.GLOWING), "the tame one is not");
        dino.ejectPassengers();
        List.of(dino, wild, pet).forEach(CompanionEntity::discard);
        test.succeed();
    }

    private static void armour(GameTestHelper test) {
        MountEntity dino = (MountEntity) animal(test, Species.ANKYLOSAURUS);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(rider);
        dino.setSaddled(true);
        dino.interact(rider, InteractionHand.MAIN_HAND, dino.position());
        var enemy = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        enemy.snapTo(dino.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, dino.yBodyRot + 120).scale(3)));
        enemy.setNoAi(true);
        test.getLevel().addFreshEntity(enemy);
        dino.handleStartJump(50);
        check(test, dino.bracing(), "it drops flat");
        float before = dino.getHealth();
        dino.hurtServer(test.getLevel(), test.getLevel().damageSources().mobAttack(enemy), 20);
        check(test, before - dino.getHealth() < 4.1F, "hits hardly get through");
        check(test, enemy.getHealth() < enemy.getMaxHealth(), "and the attacker runs into the spikes");
        enemy.setHealth(enemy.getMaxHealth());
        test.runAfterDelay(25, dino::rideAttack);
        test.runAfterDelay(45, () -> {
            check(test, enemy.getHealth() < enemy.getMaxHealth(), "the club hits what is beside and behind it");
            check(test, rider.getLastDamageSource() == null || rider.getLastDamageSource().getEntity() != dino, "not the rider");
            dino.ejectPassengers();
            dino.discard();
            enemy.discard();
            test.succeed();
        });
    }

    private static void raptor(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_MEAT.get(), 8));
        PackHunterEntity wild = (PackHunterEntity) animal(test, Species.VELOCIRAPTOR);
        wild.interact(player, InteractionHand.MAIN_HAND, wild.position());
        check(test, player.getMainHandItem().getCount() == 8 && wild.trust() == 0, "a wild one cannot be bought");
        PackHunterEntity pet = (PackHunterEntity) animal(test, Species.VELOCIRAPTOR);
        pet.bond().hatch(player);
        pet.bond().grow(1);
        pet.bond().starve();
        pet.interact(player, InteractionHand.MAIN_HAND, pet.position());
        check(test, player.getMainHandItem().getCount() == 7, "a tame one eats meat");
        pet.setTarget(player);
        check(test, pet.getTarget() == null, "it never hunts its family");
        check(test, !pet.pack().contains(wild) && !wild.pack().contains(pet), "it has left the wild pack");
        pet.setTarget(wild);
        check(test, pet.getTarget() == wild, "it fights wild ones");
        pet.killedEntity(test.getLevel(), wild, test.getLevel().damageSources().mobAttack(pet));
        check(test, pet.kill() != null, "it remembers where its prey fell");
        wild.discard();
        pet.discard();
        test.succeed();
    }

    private static void tower(GameTestHelper test) {
        BlockPos pos = new BlockPos(0, 1, 0);
        test.setBlock(pos, ModBlocks.NESTS.get(Species.VELOCIRAPTOR).get().defaultBlockState().setValue(NestBlock.EGGS, 1));
        CompanionEntity parent = animal(test, Species.VELOCIRAPTOR);
        parent.setHomeTo(test.absolutePos(pos), 26);
        TowerEntity dino = (TowerEntity) animal(test, Species.BRACHIOSAURUS);
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(first);
        dino.setSaddled(true);
        dino.interact(first, InteractionHand.MAIN_HAND, dino.position());
        dino.interact(second, InteractionHand.MAIN_HAND, dino.position());
        dino.positionRider(first);
        dino.positionRider(second);
        check(test, first.getY() > dino.getY() + 6 && Math.abs(first.distanceTo(second) - 1.04) < 0.1, "they sit high up, side by side");
        check(test, dino.lookOut(test.getLevel()).contains(test.absolutePos(pos)), "it sees the nest");
        test.setBlock(pos, Blocks.AIR);
        check(test, !dino.lookOut(test.getLevel()).contains(test.absolutePos(pos)), "and not one that is gone");
        dino.cargo().setItem(40, new ItemStack(ModItems.DINOSAUR_MEAT.get(), 5));
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        dino.saveWithoutId(out);
        TowerEntity copy = (TowerEntity) animal(test, Species.BRACHIOSAURUS);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
        check(test, copy.cargo().getItem(40).getCount() == 5, "the cargo is saved, each thing in its place");
        dino.ejectPassengers();
        List.of(parent, dino, copy).forEach(CompanionEntity::discard);
        test.succeed();
    }

    /** Two seats one behind the other, a rider lifted when it rears, a tail that hits what is behind and not what is in front, and a herd that keeps a heading. */
    private static void diplodocus(GameTestHelper test) {
        var dino = (com.xdenside.dinosaurs.entity.dinosaur.DiplodocusEntity) animal(test, Species.DIPLODOCUS);
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(first);
        dino.setSaddled(true);
        dino.interact(first, InteractionHand.MAIN_HAND, dino.position());
        dino.interact(second, InteractionHand.MAIN_HAND, dino.position());
        dino.positionRider(first);
        dino.positionRider(second);
        var ahead = net.minecraft.world.phys.Vec3.directionFromRotation(0, dino.yBodyRot);
        check(test, dino.getPassengers().size() == 2, "it carries two");
        check(test, first.getY() > dino.getY() + 5 && first.position().subtract(second.position()).dot(ahead) > 0.6, "high up, one behind the other");
        double sitting = first.getY();
        var behind = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        behind.snapTo(dino.position().add(ahead.scale(-7.5)));
        var before = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        before.snapTo(dino.position().add(ahead.scale(7.5)));
        for (var golem : List.of(behind, before)) {
            golem.setNoAi(true);
            test.getLevel().addFreshEntity(golem);
        }
        dino.handleStartJump(50);
        test.runAfterDelay(26, () -> {
            dino.positionRider(first);
            check(test, first.getY() > sitting + 0.8, "rearing lifts the rider");
        });
        test.runAfterDelay(58, () -> {
            behind.setHealth(behind.getMaxHealth());
            before.setHealth(before.getMaxHealth());
            dino.rideAttack();
        });
        test.runAfterDelay(80, () -> {
            check(test, behind.getHealth() < behind.getMaxHealth(), "the tail reaches far behind it");
            check(test, before.getHealth() == before.getMaxHealth(), "and not in front");
            dino.setHeading(90);
            check(test, Math.abs(dino.journey().subtract(dino.position()).normalize().dot(net.minecraft.world.phys.Vec3.directionFromRotation(0, 90)) - 1) < 0.01, "it walks where it heads");
            dino.journeyGoes(false);
            dino.journeyGoes(false);
            check(test, Math.abs(net.minecraft.util.Mth.wrapDegrees(dino.heading() - 90)) >= 59, "and turns aside where the way is shut");
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
            dino.saveWithoutId(out);
            var copy = (com.xdenside.dinosaurs.entity.dinosaur.DiplodocusEntity) animal(test, Species.DIPLODOCUS);
            copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
            check(test, copy.heading() == dino.heading(), "the heading is saved");
            dino.ejectPassengers();
            List.of(dino, copy, behind, before).forEach(net.minecraft.world.entity.Entity::discard);
            test.succeed();
        });
    }

    private static void flyer(GameTestHelper test) {
        FlyerEntity wild = (FlyerEntity) animal(test, Species.PTERANODON);
        check(test, wild.flying() && wild.isNoGravity(), "wild ones are in the air");
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        wild.betrayedBy(rider);
        check(test, wild.getTarget() == rider, "it goes after an egg thief");
        FlyerEntity pet = (FlyerEntity) animal(test, Species.PTERANODON);
        pet.bond().hatch(rider);
        pet.tick();
        check(test, pet.grounded(), "a chick cannot fly");
        pet.setSaddled(true);
        pet.bond().grow(1);
        check(test, pet.getScale() > 1.4F, "it grows bigger than a wild one");
        pet.interact(rider, InteractionHand.MAIN_HAND, pet.position());
        pet.interact(second, InteractionHand.MAIN_HAND, pet.position());
        check(test, pet.getControllingPassenger() == rider && pet.hasPassenger(second), "it carries two");
        pet.launch();
        check(test, pet.flying() && pet.getDeltaMovement().y > 0.5, "it takes off");
        rider.stopRiding();
        check(test, rider.hasEffect(MobEffects.SLOW_FALLING), "whoever lets go floats down");
        check(test, pet.getControllingPassenger() == second, "and the other one takes over");
        second.stopRiding();
        wild.discard();
        pet.discard();
        test.succeed();
    }

    private static void king(GameTestHelper test) {
        ApexPredatorEntity dino = (ApexPredatorEntity) animal(test, Species.TYRANNOSAURUS);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        check(test, !dino.canBeWon(), "a wild one cannot be won over");
        dino.bond().hatch(rider);
        dino.bond().grow(1);
        dino.setSaddled(true);
        dino.interact(rider, InteractionHand.MAIN_HAND, dino.position());
        dino.interact(second, InteractionHand.MAIN_HAND, dino.position());
        check(test, dino.getControllingPassenger() == rider && dino.hasPassenger(second), "it carries two");
        dino.positionRider(rider);
        check(test, rider.getY() > dino.getY() + 4, "they sit on its back");
        CompanionEntity wild = animal(test, Species.VELOCIRAPTOR);
        CompanionEntity pet = animal(test, Species.VELOCIRAPTOR);
        pet.bond().join(rider);
        wild.setTarget(second);
        dino.scare(test.getLevel());
        check(test, wild.getTarget() == null && wild.hasEffect(MobEffects.WEAKNESS), "the roar scares what is wild");
        check(test, !pet.hasEffect(MobEffects.WEAKNESS), "and not its friends");
        dino.ejectPassengers();
        List.of(dino, wild, pet).forEach(CompanionEntity::discard);
        test.succeed();
    }

    /** Both carry two. The jump key is a roar on one and a long leap on the other. */
    private static void hunters(GameTestHelper test) {
        for (DinosaurSpecies species : List.of(Species.ALLOSAURUS, Species.NANUQSAURUS)) {
            ApexPredatorEntity dino = (ApexPredatorEntity) animal(test, species);
            Player rider = test.makeMockPlayer(GameType.SURVIVAL);
            Player second = test.makeMockPlayer(GameType.SURVIVAL);
            check(test, !dino.canBeWon(), species.id() + " comes only from the egg");
            dino.bond().hatch(rider);
            dino.bond().grow(1);
            dino.setSaddled(true);
            dino.interact(rider, InteractionHand.MAIN_HAND, dino.position());
            dino.interact(second, InteractionHand.MAIN_HAND, dino.position());
            check(test, dino.getControllingPassenger() == rider && dino.hasPassenger(second), species.id() + " carries two");
            check(test, HunterStyle.of(species).pair() && HunterStyle.of(species).leaps() == (species == Species.NANUQSAURUS), "its own way to hunt");
            dino.ejectPassengers();
            dino.discard();
        }
        test.succeed();
    }

    private static void baskets(GameTestHelper test) {
        MountEntity dino = (MountEntity) animal(test, Species.STEGOSAURUS);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(rider);
        dino.setSaddled(true);
        dino.interact(rider, InteractionHand.MAIN_HAND, dino.position());
        dino.interact(second, InteractionHand.MAIN_HAND, dino.position());
        check(test, dino.getControllingPassenger() == rider && dino.hasPassenger(second), "one in each basket");
        dino.positionRider(rider);
        dino.positionRider(second);
        double apart = rider.position().subtract(second.position()).horizontalDistance();
        double middle = rider.position().add(second.position()).scale(0.5).subtract(dino.position()).horizontalDistance();
        check(test, apart > 2.4 && middle < 1, "left and right of the plates, " + apart + " apart");
        dino.ejectPassengers();
        dino.discard();
        test.succeed();
    }

    private static void openWater(GameTestHelper test) {
        var snow = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS);
        BlockPos pos = new BlockPos(0, 2, 0);
        test.setBlock(pos.below(), Blocks.STONE);
        test.setBlock(pos, Blocks.WATER);
        check(test, snow.shouldFreeze(test.getLevel(), test.absolutePos(pos), false), "a pond freezes");
        test.setBlock(pos.below(), ModBlocks.SINTER.get());
        check(test, !snow.shouldFreeze(test.getLevel(), test.absolutePos(pos), false), "a hot spring does not");
        test.setBlock(pos, Blocks.AIR);
        test.succeed();
    }

    private static void coldLand(GameTestHelper test) {
        float clothes = 4 * 0.24F;
        float day = Warmth.climate(DeltaTerrain.Zone.SNOWFIELD, 90, false, true, false);
        float night = Warmth.climate(DeltaTerrain.Zone.SNOWFIELD, 90, true, true, false);
        check(test, day < -Warmth.HARD, "the snow is too cold without clothes, " + day);
        check(test, day + clothes > -Warmth.NOTICE, "hide clothes are enough by day");
        check(test, night + clothes < -Warmth.NOTICE && night + clothes > -Warmth.HARD, "and not quite at night, " + (night + clothes));
        check(test, (night) * 0.15F > -Warmth.NOTICE, "a friend with a thick coat is, even then");
        check(test, Warmth.climate(DeltaTerrain.Zone.CONIFER, 90, false, true, false) > -Warmth.NOTICE, "the forest is only fresh");
        for (long seed = 1; seed <= 12; seed++) {
            java.util.Set<DeltaTerrain.Zone> missing = java.util.EnumSet.of(DeltaTerrain.Zone.CONIFER, DeltaTerrain.Zone.PEAKS, DeltaTerrain.Zone.SNOWFIELD, DeltaTerrain.Zone.SNOW_WOOD);
            DeltaTerrain land = new DeltaTerrain(seed * 7919);
            for (int x = -3200; x <= 3200 && !missing.isEmpty(); x += 64) {
                for (int z = -3200; z <= 3200; z += 64) {
                    missing.remove(land.sample(x, z).zone());
                }
            }
            check(test, missing.isEmpty(), "world " + seed + " lacks " + missing);
        }
        check(test, JournalNotes.land(Species.ALLOSAURUS).equals(java.util.Optional.of(JournalNotes.FOREST))
                && JournalNotes.land(Species.PACHYRHINOSAURUS).equals(java.util.Optional.of(JournalNotes.SNOW))
                && JournalNotes.land(Species.TRICERATOPS).isEmpty(), "the book knows who lives where");
        test.succeed();
    }

    /** Every world has a coast and an open sea within reach, the open sea is really deep, and it never touches the cold. */
    private static void sea(GameTestHelper test) {
        for (long seed = 1; seed <= 12; seed++) {
            DeltaTerrain land = new DeltaTerrain(seed * 7919);
            double[] shore = land.firstShore();
            double far = Math.hypot(shore[0], shore[1]);
            check(test, far > 650 && far < 1500, "world " + seed + " has its coast " + (int) far + " blocks out");
            int coast = 0;
            int open = 0;
            double deepest = 99;
            for (int x = -3200; x <= 3200; x += 32) {
                for (int z = -3200; z <= 3200; z += 32) {
                    var here = land.sample(x, z);
                    if (here.zone().sea()) {
                        check(test, here.chill() < 0, "world " + seed + " has sea in the cold at " + x + " " + z);
                        coast += here.zone() == DeltaTerrain.Zone.COAST ? 1 : 0;
                        open += here.zone() == DeltaTerrain.Zone.SEA ? 1 : 0;
                        deepest = Math.min(deepest, here.height());
                    }
                }
            }
            check(test, coast > 100 && open > 500, "world " + seed + " lacks coast or sea: " + coast + " " + open);
            check(test, deepest < DeltaTerrain.SEA_LEVEL - 25, "world " + seed + " has no deep water, " + deepest);
            check(test, land.sample(0, 0).zone() != DeltaTerrain.Zone.SEA, "world " + seed + " starts at sea");
        }
        check(test, !DeltaTerrain.Zone.SEA.cold() && !DeltaTerrain.Zone.COAST.cold() && Warmth.climate(DeltaTerrain.Zone.COAST, 64, false, true, false) > 0, "the coast is mild");
        test.succeed();
    }

    /** A tank of water ten deep: the Plesiosaurus carries two and lets them breathe, the Mosasaurus is nobody's friend. */
    private static void swimmers(GameTestHelper test) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                for (int y = 1; y <= 11; y++) {
                    boolean wall = Math.abs(x) == 5 || Math.abs(z) == 5;
                    test.setBlock(new BlockPos(x, y, z), wall ? net.minecraft.world.level.block.Blocks.GLASS : y == 11 ? net.minecraft.world.level.block.Blocks.AIR : net.minecraft.world.level.block.Blocks.WATER);
                }
            }
        }
        var sea = (com.xdenside.dinosaurs.entity.dinosaur.SwimmerEntity) animal(test, Species.PLESIOSAURUS);
        var hunter = (com.xdenside.dinosaurs.entity.dinosaur.SwimmerEntity) animal(test, Species.MOSASAURUS);
        check(test, hunter.depth(hunter.position()) == 10 && hunter.depth(hunter.position().add(0, 12, 0)) == 0, "it measures the water, " + hunter.depth(hunter.position()));
        check(test, !hunter.canBeWon() && !ModItems.rideable(Species.MOSASAURUS) && !com.xdenside.dinosaurs.journal.Note.RIDDEN.fits(Species.MOSASAURUS)
                && !com.xdenside.dinosaurs.journal.Note.NEST.fits(Species.PLESIOSAURUS), "nobody rides a Mosasaurus, and neither has a nest");
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        sea.bond().join(first);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_SADDLE.get()));
        sea.interact(first, InteractionHand.MAIN_HAND, sea.position());
        sea.interact(first, InteractionHand.MAIN_HAND, sea.position());
        sea.interact(second, InteractionHand.MAIN_HAND, sea.position());
        check(test, sea.isSaddled() && sea.getPassengers().size() == 2 && sea.getControllingPassenger() == first, "two ride a Plesiosaurus");
        sea.positionRider(first);
        sea.positionRider(second);
        check(test, first.getY() > sea.getY() + 1 && first.distanceTo(second) > 0.5, "one behind the other on its back");
        hunter.discard();
        test.runAfterDelay(45, () -> {
            check(test, first.hasEffect(net.minecraft.world.effect.MobEffects.CONDUIT_POWER), "a rider under water can breathe");
            sea.ejectPassengers();
            sea.discard();
            test.succeed();
        });
    }

    private static void meat(GameTestHelper test) {
        for (int x = -3; x <= 9; x++) {
            for (int z = -3; z <= 3; z++) {
                test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        ApexPredatorEntity dino = (ApexPredatorEntity) animal(test, Species.TYRANNOSAURUS);
        dino.setNoGravity(false);
        dino.setNoAi(false);
        var lure = test.spawnItem(ModItems.DINOSAUR_MEAT.get(), 4.5F, 2.2F, 0.5F);
        lure.setNeverPickUp();       // or the rider in the test next door takes it
        test.succeedWhen(() -> {
            check(test, !lure.isAlive(), "the meat is eaten");
            check(test, dino.full(), "and it is content for a while");
            dino.discard();
        });
    }

    private static void journal(GameTestHelper test) {
        FieldJournal journal = FieldJournal.of(test.getLevel());
        journal.clear();
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        FieldJournal.note(first, Species.TRICERATOPS, Note.RIDDEN);
        JournalNotes notes = journal.notes();
        check(test, notes.has(Species.TRICERATOPS, Note.RIDDEN) && notes.has(Species.TRICERATOPS, Note.SEEN), "riding one also means it was seen");
        check(test, notes.count(Species.TRICERATOPS) == 2 && notes.count(Species.ANKYLOSAURUS) == 0, "and nothing else");
        FieldJournal.note(second, Species.TRICERATOPS, Note.RIDDEN);
        check(test, journal.notes() == notes, "only the first time counts");
        FieldJournal.note(second, Species.VELOCIRAPTOR, Note.RIDDEN);
        check(test, journal.notes() == notes, "nobody rides a raptor");
        var written = JournalNotes.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, notes).getOrThrow();
        check(test, JournalNotes.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, written).getOrThrow().equals(notes), "it is saved");
        journal.clear();
        test.succeed();
    }

    private static void places(GameTestHelper test) {
        FieldJournal journal = FieldJournal.of(test.getLevel());
        journal.clear();
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        BlockPos camp = new BlockPos(100, 70, -40);
        FieldJournal.found(first, Site.CAMP, camp);
        JournalNotes notes = journal.notes();
        check(test, notes.has(Site.CAMP) && notes.places() == 1 && camp.equals(notes.leads().get(JournalNotes.key(Site.CAMP))), "the book knows the way back");
        FieldJournal.found(second, Site.CAMP, camp.above());
        FieldJournal.found(second, Site.LAIR, camp);
        check(test, journal.notes() == notes, "found once, and the lair has its own page");
        BlockPos pos = new BlockPos(0, 2, 0);
        test.setBlock(pos.below(), Blocks.STONE);
        for (int page = 1; page <= JournalNotes.PAGES + 1; page++) {
            test.setBlock(pos, ModBlocks.LOOSE_PAGE.get());
            test.useBlock(pos, page % 2 == 0 ? first : second);
            check(test, journal.notes().pages() == Math.min(page, JournalNotes.PAGES), "both collect the same pages");
        }
        check(test, test.getBlockState(pos).is(ModBlocks.LOOSE_PAGE.get()), "a page too many stays where it is");
        notes = journal.notes();
        var written = JournalNotes.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, notes).getOrThrow();
        check(test, JournalNotes.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, written).getOrThrow().equals(notes), "it is saved");
        journal.clear();
        test.setBlock(pos, Blocks.AIR);
        test.succeed();
    }

    private static void sites(GameTestHelper test) {
        for (long seed = 1; seed <= 12; seed++) {
            DeltaTerrain land = new DeltaTerrain(seed * 7919);
            DeltaTerrain again = new DeltaTerrain(seed * 7919);
            java.util.List<BlockPos> all = new java.util.ArrayList<>();
            for (Site site : Site.values()) {
                BlockPos at = Sites.nearest(site, land, 0, 0).orElse(null);
                check(test, at != null && Math.hypot(at.getX(), at.getZ()) < 2200, "world " + seed + " has a " + site.id() + " within reach");
                check(test, at.equals(Sites.nearest(site, again, 0, 0).orElse(null)), "always in the same place");
                check(test, Sites.around(site, land, at.getX(), at.getZ()).filter(at::equals).isPresent(), "and found from where it stands");
                check(test, all.stream().allMatch(other -> other.distSqr(at) > 60 * 60), "not on top of another");
                all.add(at);
            }
            DeltaTerrain.Valley valley = land.nearestValley(0, 0);
            check(test, land.sample((int) valley.x(), (int) valley.z()).height() < 80, "the valley is low");
        }
        test.succeed();
    }

    private static void tar(GameTestHelper test) {
        BlockPos pos = new BlockPos(0, 2, 0);
        test.setBlock(pos.below(), Blocks.STONE);
        test.setBlock(pos, ModBlocks.TAR.get());
        var pig = test.spawn(net.minecraft.world.entity.EntityTypes.PIG, pos);
        pig.setNoAi(false);
        pig.setDeltaMovement(0.3, 0, 0);
        test.runAfterDelay(2, () -> {
            check(test, Math.abs(pig.getDeltaMovement().x) < 0.06, "it holds whoever wades in");
            check(test, pig.getHealth() == pig.getMaxHealth(), "and does not hurt");
            pig.discard();
            test.setBlock(pos, Blocks.AIR);
            test.succeed();
        });
    }

    private static void name(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(dino.position());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG, 2));
        dino.christen(player, "Biscuit");
        check(test, !dino.hasCustomName(), "a wild one has no name");
        dino.bond().join(player);
        dino.christen(player, "   ");
        check(test, !dino.hasCustomName() && player.getMainHandItem().getCount() == 2, "an empty name is none");
        dino.christen(player, " Biscuit ");
        check(test, dino.getDisplayName().getString().equals("Biscuit") && player.getMainHandItem().getCount() == 1, "it is called Biscuit and the tag is used up");
        dino.christen(player, "Biscuit");
        check(test, player.getMainHandItem().getCount() == 1, "the same name again costs nothing");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        dino.christen(player, "Pebble");
        check(test, dino.getDisplayName().getString().equals("Biscuit"), "no tag, no name");
        dino.discard();
        test.succeed();
    }

    private static void dye(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(player);
        ItemStack saddle = new ItemStack(ModItems.DINOSAUR_SADDLE.get());
        saddle.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0x123456));
        player.setItemInHand(InteractionHand.MAIN_HAND, saddle);
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, dino.isSaddled() && dino.cloth() == 0x123456, "a dyed saddle keeps its colour");
        ItemStack dye = new ItemStack(Items.DYE.pick(net.minecraft.world.item.DyeColor.PURPLE), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, dye);
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        int purple = net.minecraft.world.item.DyeColor.PURPLE.getTextureDiffuseColor() & 0xFFFFFF;
        check(test, dino.cloth() == purple && dye.getCount() == 1 && !dino.isVehicle(), "dyed once, on its back");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        var dropped = test.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, dino.getBoundingBox().inflate(3),
                item -> item.getItem().is(ModItems.DINOSAUR_SADDLE.get()));        // the next test may have put its own things nearby
        check(test, !dino.isSaddled() && dropped.stream().anyMatch(item -> net.minecraft.world.item.component.DyedItemColor.getOrDefault(item.getItem(), 0) == (0xFF000000 | purple)), "and it comes off in that colour");
        dropped.forEach(net.minecraft.world.entity.Entity::discard);
        dino.discard();
        test.succeed();
    }

    private static void trough(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = new BlockPos(0, 2, 0);
        test.setBlock(pos, ModBlocks.TROUGH.get());
        TroughBlockEntity box = (TroughBlockEntity) test.getLevel().getBlockEntity(test.absolutePos(pos));
        ItemStack stone = new ItemStack(Items.STONE);
        check(test, !TroughBlockEntity.edible(stone) && !box.canPlaceItem(0, stone), "nobody eats stones");
        ItemStack meat = new ItemStack(ModItems.DINOSAUR_MEAT.get(), 10);
        check(test, box.add(meat, false) && meat.isEmpty() && test.getBlockState(pos).getValue(TroughBlock.MEAT) && !box.feeds(dino.bond()), "full of meat, which is nothing for a Triceratops");
        box.add(new ItemStack(ModBlocks.CYCAD.get(), 64), false);
        check(test, box.feeds(dino.bond()) && !test.getBlockState(pos).getValue(TroughBlock.MEAT) && test.getBlockState(pos).getValue(TroughBlock.FILL) == 2, "now mostly plants");
        check(test, !dino.bond().peckish(), "a wild one does not come");
        dino.bond().join(player);
        dino.bond().starve();
        check(test, dino.bond().peckish(), "a hungry friend does");
        float trust = dino.trust();
        dino.bond().eat(box.mouthful(dino.bond()));
        check(test, dino.trust() > trust && !dino.bond().peckish() && !dino.bond().hungry() && box.countItem(ModBlocks.CYCAD.get().asItem()) == 63 && box.countItem(ModItems.DINOSAUR_MEAT.get()) == 10, "one mouthful, then it is full");
        dino.discard();
        box.clearContent();
        test.setBlock(pos, Blocks.AIR);
        test.succeed();
    }

    private static void bed(GameTestHelper test) {
        BlockState foot = ModBlocks.NEST_BED.get().defaultBlockState().setValue(NestBedBlock.FACING, net.minecraft.core.Direction.NORTH);
        for (int x = 0; x < 2; x++) {
            BlockPos pos = new BlockPos(x, 2, 1);
            test.setBlock(pos, foot);
            ModBlocks.NEST_BED.get().setPlacedBy(test.getLevel(), test.absolutePos(pos), test.getBlockState(pos), null, ItemStack.EMPTY);
        }
        for (int z = 0; z < 2; z++) {
            check(test, test.getBlockState(new BlockPos(0, 2, z)).getValue(NestBedBlock.RIGHT) && !test.getBlockState(new BlockPos(0, 2, z)).getValue(NestBedBlock.LEFT)
                    && test.getBlockState(new BlockPos(1, 2, z)).getValue(NestBedBlock.LEFT), "two beds become one nest");
        }
        MountEntity dino = triceratops(test);
        dino.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        dino.setHealth(10);
        NestBedBlock.morning(test.getLevel(), dino.blockPosition());
        check(test, dino.getHealth() > 10, "a night beside the nest heals");
        dino.discard();
        test.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        check(test, test.getBlockState(new BlockPos(1, 2, 0)).isAir() && !test.getBlockState(new BlockPos(0, 2, 0)).getValue(NestBedBlock.RIGHT), "taken apart again");
        test.setBlock(new BlockPos(0, 2, 1), Blocks.AIR);
        test.succeed();
    }

    private static void saved(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().hatch(player);
        dino.bond().grow(0.5F);
        dino.setSaddled(true);
        dino.setCloth(0x3C44AA);
        dino.setCustomName(Component.literal("Biscuit"));
        dino.bond().nextOrder(player);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        dino.saveWithoutId(out);
        MountEntity copy = triceratops(test);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
        check(test, copy.cloth() == 0x3C44AA && copy.getCustomName().getString().equals("Biscuit"), "its name and its colour come back");
        check(test, copy.isTame() && copy.isSaddled() && copy.order() == Bond.Order.STAY && copy.trust() == dino.trust()
                && Math.abs(copy.bond().grown() - 0.5F) < 0.01 && copy.getScale() == dino.getScale(), "everything comes back");
        dino.discard();
        copy.discard();
        test.succeed();
    }

    private static void floor(GameTestHelper test, int reach) {
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static ItemStack food(DinosaurSpecies species, int count) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(Bond.food(species)).iterator().next();
        return new ItemStack(item, count);
    }

    private static void cart(GameTestHelper test) {
        floor(test, 7);
        MountEntity dino = triceratops(test);
        Player first = test.makeMockPlayer(GameType.SURVIVAL);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(first);
        ItemStack held = new ItemStack(ModItems.DINOSAUR_CART.get());
        first.setItemInHand(InteractionHand.MAIN_HAND, held);
        ((com.xdenside.dinosaurs.cart.CartItem) held.getItem()).interactLivingEntity(held, first, dino, InteractionHand.MAIN_HAND);
        var carts = test.getLevel().getEntitiesOfClass(com.xdenside.dinosaurs.cart.CartEntity.class, dino.getBoundingBox().inflate(8));
        check(test, carts.size() == 1 && held.isEmpty(), "the cart is put down behind it");
        var cart = carts.get(0);
        check(test, cart.puller() == dino, "and hitched");
        first.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        cart.interact(first, InteractionHand.MAIN_HAND, cart.position());
        cart.interact(second, InteractionHand.MAIN_HAND, cart.position());
        check(test, cart.getPassengers().size() == 2, "two sit in it");
        cart.setItem(3, new ItemStack(Items.APPLE, 5));
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        cart.saveWithoutId(out);
        var copy = ModEntities.CART.get().create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
        check(test, copy.getItem(3).getCount() == 5, "the chest keeps what is in it");
        dino.snapTo(dino.getX() + 4, dino.getY(), dino.getZ());
        double before = cart.distanceTo(dino);
        test.runAfterDelay(30, () -> {
            check(test, before > 4 && cart.distanceTo(dino) < before - 1, "it follows the puller, " + before + " then " + cart.distanceTo(dino));
            cart.ejectPassengers();
            cart.discard();
            dino.discard();
            test.succeed();
        });
    }

    private static void pairs(GameTestHelper test) {
        floor(test, 7);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        MountEntity one = triceratops(test);
        MountEntity two = triceratops(test);
        two.snapTo(one.getX() + 3, one.getY(), one.getZ());
        for (MountEntity dino : java.util.List.of(one, two)) {
            dino.setNoGravity(false);
            dino.bond().join(player);
            dino.bond().feed(player, food(Species.TRICERATOPS, 4));
        }
        check(test, one.bond().inLove() && two.bond().inLove(), "fed, grown and tame: both are ready");
        var random = net.minecraft.util.RandomSource.create(7);
        int rare = 0;
        int wildRare = 0;
        for (int i = 0; i < 2000; i++) {
            rare += com.xdenside.dinosaurs.entity.dinosaur.Coat.hatch(0, 2, random).rare ? 1 : 0;
            wildRare += com.xdenside.dinosaurs.entity.dinosaur.Coat.hatch(-1, -1, random).rare ? 1 : 0;
        }
        check(test, rare > 40 && rare < 250 && wildRare == 0, "rare coats only from tame parents, now and then: " + rare);
        test.succeedWhen(() -> {
            boolean egg = BlockPos.betweenClosedStream(test.absolutePos(new BlockPos(-7, 1, -7)), test.absolutePos(new BlockPos(7, 5, 7)))
                    .anyMatch(pos -> test.getLevel().getBlockState(pos).getBlock() instanceof com.xdenside.dinosaurs.nest.EggBlock);
            check(test, egg && !one.bond().inLove() && !two.bond().inLove(), "they pair and lay an egg");
            one.discard();
            two.discard();
        });
    }

    private static void barding(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_ARMOUR.get()));
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, dino.isArmoured() && player.getMainHandItem().isEmpty(), "the armour goes on");
        float full = dino.getHealth();
        dino.hurtServer(test.getLevel(), test.getLevel().damageSources().cactus(), 10);
        check(test, Math.abs(full - dino.getHealth() - 5.5F) < 0.01F, "it takes almost half the hit, " + (full - dino.getHealth()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, !dino.isArmoured() && dino.isSaddled() == false, "shears take it off");
        dino.discard();
        test.succeed();
    }

    private static void dishes(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        for (var dish : List.of(ModItems.FERN_STEW, ModItems.EMBER_STEW, ModItems.GINKGO_TEA, ModItems.TRAIL_JERKY)) {
            ItemStack left = dish.get().getDefaultInstance().finishUsingItem(test.getLevel(), player);
            check(test, dish == ModItems.TRAIL_JERKY || !left.isEmpty(), dish.getId() + " leaves its bowl or bottle");
        }
        check(test, player.hasEffect(com.xdenside.dinosaurs.registry.ModEffects.WARM_BELLY) && player.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)
                && player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "stews and tea work");
        check(test, com.xdenside.dinosaurs.registry.ModEffects.pace(player) > 1, "jerky makes a mount faster");
        test.succeed();
    }

    private static void advancements(GameTestHelper test) {
        check(test, test.getLevel().getServer().getAdvancements().get(DinosaursMod.id("whole_menagerie")) != null, "the tab is loaded");
        FieldJournal.note(test.makeMockPlayer(GameType.SURVIVAL), Species.TRICERATOPS, com.xdenside.dinosaurs.journal.Note.FRIEND);
        // server players outside the player list: nobody sends them the journal
        var first = (net.minecraft.server.level.ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var second = (net.minecraft.server.level.ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var notes = FieldJournal.of(test.getLevel()).notes();
        com.xdenside.dinosaurs.journal.Achievements.sync(first, notes);
        com.xdenside.dinosaurs.journal.Achievements.sync(second, notes);
        check(test, com.xdenside.dinosaurs.journal.Achievements.done(first, "field_notes") && com.xdenside.dinosaurs.journal.Achievements.done(first, "new_friend")
                && com.xdenside.dinosaurs.journal.Achievements.done(second, "first_sighting"), "both get what the shared book knows");
        check(test, !com.xdenside.dinosaurs.journal.Achievements.done(second, "whole_menagerie"), "one friend is not all of them");
        MountEntity dino = triceratops(test);
        dino.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DINOSAUR_ARMOUR.get()));
        dino.interact(first, InteractionHand.MAIN_HAND, dino.position());
        check(test, com.xdenside.dinosaurs.journal.Achievements.done(first, "bone_armour") && !com.xdenside.dinosaurs.journal.Achievements.done(second, "bone_armour"),
                "armour counts for whoever put it on");
        dino.discard();
        test.succeed();
    }

    private static void newcomers(GameTestHelper test) {
        check(test, ModItems.rideable(Species.QUETZALCOATLUS) && ModItems.rideable(Species.SPINOSAURUS) && !ModItems.rideable(Species.ICHTHYOSAURUS)
                && !ModItems.rideable(Species.ARCHELON), "who can be ridden");
        CompanionEntity quetz = animal(test, Species.QUETZALCOATLUS);
        CompanionEntity ptera = animal(test, Species.PTERANODON);
        check(test, quetz.adultSize() > ptera.adultSize() * 1.5F && quetz.seats() == 2, "the Quetzalcoatlus is bigger and carries two");
        CompanionEntity spino = animal(test, Species.SPINOSAURUS);
        check(test, spino instanceof com.xdenside.dinosaurs.entity.dinosaur.SpinosaurusEntity && spino.canBreatheUnderwater() && !spino.dismountsUnderwater() && spino.seats() == 2,
                "the Spinosaurus keeps its riders in the water");
        quetz.discard();
        ptera.discard();
        spino.discard();
        test.succeed();
    }

    // --- the river swamp, the badlands and the canyon -------------------------------------------------------------------

    /** Whatever comes into its jaws is held and rolled, and hurt; nobody can win or ride it. */
    private static void sarcosuchus(GameTestHelper test) {
        var croc = (com.xdenside.dinosaurs.entity.dinosaur.SarcosuchusEntity) animal(test, Species.SARCOSUCHUS);
        croc.setYRot(0);
        croc.yBodyRot = 0;
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(croc.position().add(0, 0, 2.4));
        croc.setTarget(player);
        croc.startAction(com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action.BITE);
        test.runAfterDelay(16, () -> {
            check(test, croc.action() == com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action.ROLL && croc.held() == player, "the bite turns into a roll");
            check(test, player.getHealth() < player.getMaxHealth(), "and it hurts");
            check(test, !croc.canBeWon() && !ModItems.rideable(Species.SARCOSUCHUS) && Note.SEEN.fits(Species.SARCOSUCHUS) && !Note.NEST.fits(Species.SARCOSUCHUS),
                    "never won, never ridden, no nest");
            check(test, !croc.prey(test.makeMockPlayer(GameType.CREATIVE)), "it leaves players in creative alone");
            croc.discard();
            test.succeed();
        });
    }

    /** A fish within reach is caught; it is raised from the egg on fish and nobody rides it. */
    private static void baryonyx(GameTestHelper test) {
        var fisher = (com.xdenside.dinosaurs.entity.dinosaur.BaryonyxEntity) animal(test, Species.BARYONYX);
        var cod = net.minecraft.world.entity.EntityTypes.COD.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        cod.setNoAi(true);
        cod.snapTo(fisher.position().add(0, 0, 2));
        test.getLevel().addFreshEntity(cod);
        fisher.catchFish(cod);
        check(test, !cod.isAlive(), "the fish is caught");
        check(test, !fisher.canBeWon() && fisher.bond().likes(new ItemStack(Items.COD)) && !ModItems.rideable(Species.BARYONYX) && !Note.RIDDEN.fits(Species.BARYONYX),
                "raised on fish, not ridden");
        fisher.discard();
        test.succeed();
    }

    /** A grown one minds people only while its young are close. */
    private static void protoceratops(GameTestHelper test) {
        var parent = (com.xdenside.dinosaurs.entity.dinosaur.ProtoceratopsEntity) animal(test, Species.PROTOCERATOPS);
        check(test, !parent.mindsPlayers(), "alone, it does not mind you");
        var young = (com.xdenside.dinosaurs.entity.dinosaur.ProtoceratopsEntity) animal(test, Species.PROTOCERATOPS);
        young.makeYoung();
        check(test, parent.mindsPlayers() && parent.goreReach() < 2.5, "with its young about it does, at close range");
        check(test, parent.canBeWon() && !ModItems.rideable(Species.PROTOCERATOPS), "won with food, not ridden");
        parent.discard();
        young.discard();
        test.succeed();
    }

    /** It takes an egg from another kind's nest and drops it when hit. A tame one only takes from wild nests. */
    private static void oviraptor(GameTestHelper test) {
        BlockPos at = new BlockPos(3, 1, 3);
        test.setBlock(at, ModBlocks.NESTS.get(Species.TRICERATOPS).get().defaultBlockState().setValue(NestBlock.EGGS, 2));
        BlockPos nest = test.absolutePos(at);
        var thief = (com.xdenside.dinosaurs.entity.dinosaur.OviraptorEntity) animal(test, Species.OVIRAPTOR);
        thief.takeEgg(nest);
        check(test, test.getLevel().getBlockState(nest).getValue(NestBlock.EGGS) == 1 && thief.carried().is(ModBlocks.EGGS.get(Species.TRICERATOPS).get().asItem()),
                "one egg is gone, in its beak");
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        thief.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(player), 1);
        check(test, thief.carried().isEmpty(), "hit, it drops the egg");
        var tame = (com.xdenside.dinosaurs.entity.dinosaur.OviraptorEntity) animal(test, Species.OVIRAPTOR);
        tame.bond().join(player);
        check(test, tame.isTame() && !tame.mayRaid(nest), "a tame one leaves a nest with no wild parents alone");
        MountEntity mother = triceratops(test);
        check(test, tame.mayRaid(nest), "but takes from a wild one");
        thief.discard();
        tame.discard();
        mother.discard();
        test.succeed();
    }

    /** The spit stings and blinds; a tame one never hits its friends. */
    private static void dilophosaurus(GameTestHelper test) {
        var spitter = (com.xdenside.dinosaurs.entity.dinosaur.DilophosaurusEntity) animal(test, Species.DILOPHOSAURUS);
        spitter.setYRot(0);
        spitter.yBodyRot = 0;
        spitter.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 1, 0.5)));
        // A mock player is not in the world for projectiles to find, so a pig takes the spit.
        var pig = net.minecraft.world.entity.EntityTypes.PIG.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        pig.setNoAi(true);
        pig.snapTo(spitter.position().add(0, 0, 4));
        test.getLevel().addFreshEntity(pig);
        spitter.setNoAi(true);      // it must not turn away, and the spit must not stall in a chunk that never ticks
        // forced for good: unforcing could let go of a chunk a test next door keeps
        new java.util.HashSet<>(List.of(spitter.chunkPosition(), pig.chunkPosition())).forEach(chunk -> test.getLevel().setChunkForced(chunk.x(), chunk.z(), true));
        spitter.spit(pig);
        test.runAfterDelay(30, () -> {
            check(test, pig.hasEffect(MobEffects.BLINDNESS) && pig.getHealth() < pig.getMaxHealth(), "the spit stings and blinds");
            check(test, !spitter.canBeWon() && !spitter.canSpit(), "raised from the egg only; a rest after each spit");
            Player player = test.makeMockPlayer(GameType.SURVIVAL);
            var gob = new com.xdenside.dinosaurs.entity.dinosaur.DiloSpit(test.getLevel(), spitter);
            check(test, gob.mayHit(player), "a wild one's spit hits anyone");
            spitter.bond().join(player);
            check(test, !gob.mayHit(player), "a tame one's spit passes its friend");
            pig.discard();
            spitter.discard();
            test.succeed();
        });
    }

    /** Its dome throws a rider off the mount; ridden, the attack key is a charge. */
    private static void pachycephalosaurus(GameTestHelper test) {
        var butter = (com.xdenside.dinosaurs.entity.dinosaur.PachycephalosaurusEntity) animal(test, Species.PACHYCEPHALOSAURUS);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        var pig = net.minecraft.world.entity.EntityTypes.PIG.create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        pig.setNoAi(true);
        pig.snapTo(butter.position().add(0, 0, 2));
        test.getLevel().addFreshEntity(pig);
        check(test, rider.startRiding(pig, true, true), "on a pig");
        butter.doHurtTarget(test.getLevel(), rider);
        check(test, !rider.isPassenger(), "the dome knocks it off");
        Player owner = test.makeMockPlayer(GameType.SURVIVAL);
        butter.bond().join(owner);
        butter.setSaddled(true);
        Player second = test.makeMockPlayer(GameType.SURVIVAL);
        check(test, ModItems.rideable(Species.PACHYCEPHALOSAURUS) && owner.startRiding(butter) && !second.startRiding(butter), "it carries one");
        butter.rideAttack();
        check(test, butter.charging(), "the attack key is a charge");
        pig.discard();
        butter.discard();
        test.succeed();
    }

    /**
     * The swamp, the badlands and the canyons: in every world, a day's walk out, each its own size, apart from each other, from
     * the snow and from the sea, and the start never in one. The badlands have lava and the canyons real drops.
     */
    private static void farLands(GameTestHelper test) {
        for (long seed = 1; seed <= 10; seed++) {
            DeltaTerrain land = new DeltaTerrain(seed * 7919);
            check(test, !land.sample(0, 0).zone().far(), "world " + seed + " starts in a far land");
            for (DeltaTerrain.Land far : DeltaTerrain.Land.values()) {
                double[] middle = land.firstLand(far);
                double out = Math.hypot(middle[0], middle[1]);
                check(test, out > 600 && out < 1600, "world " + seed + " has its " + far + " " + (int) out + " blocks out");
                int inside = 0;
                int lava = 0;
                double low = 999;
                double high = -999;
                for (int x = -640; x <= 640; x += 16) {
                    for (int z = -640; z <= 640; z += 16) {
                        var here = land.sample((int) middle[0] + x, (int) middle[1] + z);
                        if (here.zone() == far.zone()) {
                            inside++;
                            lava += here.lava() > 0.5 ? 1 : 0;
                            low = Math.min(low, here.height());
                            high = Math.max(high, here.height());
                            check(test, here.chill() < 0, "world " + seed + " has its " + far + " in the snow");
                        } else if (here.zone().far()) {
                            check(test, Math.hypot(x, z) > 300, "world " + seed + " runs its " + far + " into " + here.zone());
                        }
                    }
                }
                double blocks = inside * 256.0;
                check(test, blocks > 150_000 && blocks < 900_000, "world " + seed + " has a " + far + " of " + (int) blocks + " square blocks");
                if (far == DeltaTerrain.Land.BADLANDS) {
                    check(test, lava > 10, "world " + seed + " has badlands without lava");
                }
                if (far == DeltaTerrain.Land.CANYON) {
                    check(test, high - low > 30, "world " + seed + " has flat canyons, " + (int) (high - low));
                }
                if (far == DeltaTerrain.Land.SWAMP) {
                    check(test, low < DeltaTerrain.SEA_LEVEL - 1, "world " + seed + " has a dry swamp");
                }
            }
        }
        check(test, Warmth.climate(DeltaTerrain.Zone.BADLANDS, 64, false, false, false) > Warmth.climate(DeltaTerrain.Zone.SWAMP, 64, false, false, false), "the badlands are hot");
        test.succeed();
    }

    /** Brushing a fossil takes a dozen strokes, gives bones, leaves plain rock and goes in the book; left alone, the dust settles back. */
    private static void fossils(GameTestHelper test) {
        FieldJournal.of(test.getLevel()).clear();
        BlockPos pos = new BlockPos(1, 2, 1);
        test.setBlock(pos.below(), Blocks.STONE);
        test.setBlock(pos, ModBlocks.FOSSIL_TUFF.get());
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        var fossil = (com.xdenside.dinosaurs.fossil.FossilBlock) ModBlocks.FOSSIL_TUFF.get();
        var at = test.absolutePos(pos);
        int strokes = 0;
        while (strokes < 40 && !fossil.brush(test.getLevel(), at, test.getLevel().getBlockState(at), player, net.minecraft.core.Direction.UP)) {
            strokes++;
        }
        check(test, strokes == com.xdenside.dinosaurs.fossil.FossilBlock.STROKES - 1, "it takes a dozen strokes, took " + (strokes + 1));
        test.assertBlockPresent(Blocks.TUFF, pos);
        check(test, !test.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(2),
                item -> item.getItem().is(Items.BONE)).isEmpty(), "bones come out");
        check(test, FieldJournal.of(test.getLevel()).notes().entries().containsKey(JournalNotes.fossilKey("first")), "the first find goes in the book");
        test.setBlock(pos, ModBlocks.FOSSIL_TUFF.get());
        fossil.brush(test.getLevel(), at, test.getLevel().getBlockState(at), player, net.minecraft.core.Direction.UP);
        fossil.brush(test.getLevel(), at, test.getLevel().getBlockState(at), player, net.minecraft.core.Direction.UP);
        check(test, test.getLevel().getBlockState(at).getValue(com.xdenside.dinosaurs.fossil.FossilBlock.DUSTED) == 2, "a stroke shows");
        test.runAfterDelay(150, () -> {
            check(test, test.getLevel().getBlockState(at).getValue(com.xdenside.dinosaurs.fossil.FossilBlock.DUSTED) == 0, "and the dust settles back");
            FieldJournal.of(test.getLevel()).clear();
            test.succeed();
        });
    }

    /** Lightning close by: the wild herd runs away from it together; a tame one stays calm. */
    private static void stampede(GameTestHelper test) {
        var herd = new java.util.ArrayList<com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity>();
        for (int i = 0; i < 3; i++) {
            var dino = (com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity) ModEntities.DINOSAURS.get(Species.PARASAUROLOPHUS).get().create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            dino.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(1.5 + i * 2, 2, 1.5)));
            test.getLevel().addFreshEntity(dino);
            herd.add(dino);
        }
        var friend = (com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity) ModEntities.DINOSAURS.get(Species.PARASAUROLOPHUS).get().create(test.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        friend.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 4.5)));
        friend.bond().join(test.makeMockPlayer(GameType.SURVIVAL));
        test.getLevel().addFreshEntity(friend);
        var strike = test.absoluteVec(new net.minecraft.world.phys.Vec3(3, 2, -20));
        com.xdenside.dinosaurs.world.Storms.spook(test.getLevel(), strike);
        check(test, herd.stream().allMatch(dino -> dino.spooked() != null), "every one in the herd takes fright");
        check(test, friend.spooked() == null, "not the tame one");
        var far = test.absoluteVec(new net.minecraft.world.phys.Vec3(3, 2, 300));
        com.xdenside.dinosaurs.world.Storms.spook(test.getLevel(), far);
        check(test, herd.getFirst().spooked().equals(strike), "a strike far away is not heard");
        test.succeed();
    }

    private static int dropped(GameTestHelper test, CompanionEntity near, net.minecraft.world.item.Item item) {
        return test.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, near.getBoundingBox().inflate(12),
                drop -> drop.getItem().is(item)).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    private static void clearDrops(GameTestHelper test, CompanionEntity near) {
        test.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, near.getBoundingBox().inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** Only the world makes an alpha, only of a hunter; it is bigger and stronger, never tamed, kept, and leaves a tooth and twice the rest. */
    private static void alphas(GameTestHelper test) {
        var natural = net.minecraft.world.entity.EntitySpawnReason.NATURAL;
        CompanionEntity plain = animal(test, Species.TYRANNOSAURUS);
        CompanionEntity rex = animal(test, Species.TYRANNOSAURUS);
        check(test, !rex.rollAlpha(net.minecraft.world.entity.EntitySpawnReason.COMMAND, 1) && !rex.rollAlpha(net.minecraft.world.entity.EntitySpawnReason.BREEDING, 1)
                && !rex.rollAlpha(net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE, 1) && !rex.isAlpha(), "no alpha from a command, an egg or a spawn egg");
        CompanionEntity grazer = animal(test, Species.TRICERATOPS);
        check(test, !grazer.rollAlpha(natural, 1) && !rex.rollAlpha(natural, 0), "only hunters, and not every time");
        grazer.discard();
        check(test, CompanionEntity.ALPHA_CHANCE > 0.01F && CompanionEntity.ALPHA_CHANCE < 0.06F, "a few in a hundred");
        check(test, rex.rollAlpha(natural, 1) && rex.isAlpha(), "a wild one can grow into an alpha");
        double bite = rex.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        check(test, rex.getScale() > plain.getScale() * 1.2F && rex.getMaxHealth() > plain.getMaxHealth() * 1.95F && rex.getHealth() == rex.getMaxHealth()
                && bite > plain.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 1.45
                && rex.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) >= 0.5,
                "bigger, twice the health, a harder bite, " + rex.getScale() + " " + rex.getMaxHealth() + " " + bite);
        check(test, !rex.canBeWon() && rex.isPersistenceRequired() && rex.getName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents name
                && name.getKey().equals("entity.dinosaurs.alpha"), "never won over, never wanders off, called an alpha");
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        for (int meal = 0; meal < 12; meal++) {
            rex.bond().starve();
            player.setItemInHand(InteractionHand.MAIN_HAND, food(Species.TYRANNOSAURUS, 1));
            rex.interact(player, InteractionHand.MAIN_HAND, rex.position());
        }
        check(test, !rex.isTame(), "meat does not tame it");
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        rex.saveWithoutId(out);
        CompanionEntity copy = animal(test, Species.TYRANNOSAURUS);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
        check(test, copy.isAlpha() && Math.abs(copy.getScale() - rex.getScale()) < 0.01F && copy.getMaxHealth() == rex.getMaxHealth(), "it stays an alpha when saved");
        copy.discard();
        CompanionEntity raptor = animal(test, Species.VELOCIRAPTOR);
        TagValueOutput summon = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        raptor.saveWithoutId(summon);
        var asked = summon.buildResult();
        asked.putBoolean("Alpha", true);
        raptor.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), asked));
        check(test, raptor.isAlpha() && raptor.getHealth() == raptor.getMaxHealth(), "a command can ask for one, at full strength");
        raptor.discard();
        clearDrops(test, rex);
        rex.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(player), 100000);
        check(test, rex.isDeadOrDying(), "it falls");
        int hide = dropped(test, rex, ModItems.DINOSAUR_HIDE.get());
        check(test, dropped(test, rex, ModItems.ALPHA_TOOTH.get()) == 1 && hide >= 8, "a tooth and twice the hide, " + hide);
        clearDrops(test, rex);
        plain.discard();
        test.succeed();
    }

    /** On a big saddled mount only; what is in them is saved; shears take them off before the saddle and empty them. */
    private static void saddlebags(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().join(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SADDLEBAGS.get()));
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, !dino.hasBags() && !player.getMainHandItem().isEmpty(), "not without a saddle");
        dino.setSaddled(true);
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, dino.hasBags() && player.getMainHandItem().isEmpty() && dino.hasCustomInventory() && dino.bags().getContainerSize() == 18, "they go on over the saddle");
        CompanionEntity small = animal(test, Species.GALLIMIMUS);
        small.bond().join(player);
        small.setSaddled(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SADDLEBAGS.get()));
        small.interact(player, InteractionHand.MAIN_HAND, small.position());
        check(test, !small.hasBags() && !small.hasCustomInventory(), "a Gallimimus is too small for them");
        small.discard();
        check(test, CompanionEntity.bagsFit(Species.TYRANNOSAURUS) && CompanionEntity.bagsFit(Species.DIPLODOCUS) && !CompanionEntity.bagsFit(Species.BRACHIOSAURUS),
                "the big ones carry them; the Brachiosaurus has its own chest");
        dino.bags().setItem(7, new ItemStack(Items.APPLE, 9));
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        dino.saveWithoutId(out);
        MountEntity copy = triceratops(test);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
        check(test, copy.hasBags() && copy.isSaddled() && copy.bags().getItem(7).getCount() == 9, "the bags and what is in them are saved");
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        check(test, rider.startRiding(copy) && copy.hasPassenger(rider), "a rider sits on it");
        copy.ejectPassengers();
        clearDrops(test, dino);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, !dino.hasBags() && dino.isSaddled() && dino.bags().isEmpty(), "shears take the bags off first; the saddle stays");
        check(test, dropped(test, dino, ModItems.SADDLEBAGS.get()) == 1 && dropped(test, dino, Items.APPLE) == 9, "the bags and the apples fall out");
        dino.interact(player, InteractionHand.MAIN_HAND, dino.position());
        check(test, !dino.isSaddled(), "then the saddle");
        clearDrops(test, dino);
        copy.hurtServer(test.getLevel(), test.getLevel().damageSources().genericKill(), 100000);
        check(test, dropped(test, copy, ModItems.SADDLEBAGS.get()) == 1 && dropped(test, copy, Items.APPLE) == 9, "and everything falls out when it dies");
        clearDrops(test, dino);
        dino.discard();
        test.succeed();
    }
}
