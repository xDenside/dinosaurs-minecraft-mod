package com.xdenside.dinosaurs.test;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.MountEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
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
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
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
        TESTS.register("saddle_and_two_riders", () -> CompanionTests::saddle);
        TESTS.register("charge_hits_enemies_not_friends", () -> CompanionTests::charge);
        TESTS.register("every_kind_hatches", () -> CompanionTests::kinds);
        TESTS.register("parasaurolophus_calls_out_hunters", () -> CompanionTests::call);
        TESTS.register("ankylosaurus_armour_and_club", () -> CompanionTests::armour);
        TESTS.register("raptor_hunts_for_its_friend", () -> CompanionTests::raptor);
        TESTS.register("bond_is_saved", () -> CompanionTests::saved);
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
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TRICERATOPS_SADDLE.get()));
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
        dino.discard();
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

    private static void saved(GameTestHelper test) {
        MountEntity dino = triceratops(test);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        dino.bond().hatch(player);
        dino.bond().grow(0.5F);
        dino.setSaddled(true);
        dino.bond().nextOrder(player);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
        dino.saveWithoutId(out);
        MountEntity copy = triceratops(test);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), out.buildResult()));
        check(test, copy.isTame() && copy.isSaddled() && copy.order() == Bond.Order.STAY && copy.trust() == dino.trust()
                && Math.abs(copy.bond().grown() - 0.5F) < 0.01 && copy.getScale() == dino.getScale(), "everything comes back");
        dino.discard();
        copy.discard();
        test.succeed();
    }
}
