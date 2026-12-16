package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/**
 * A livelier prehistoric world: far-off calls ({@link FarCalls}), herds that call at dawn and lie down together at night
 * ({@link HerdNights}), hunts that leave a carcass for the scavengers ({@link Hunts}, {@link Carcasses}, {@link CarcassBlock}) and
 * giants that migrate past in a line ({@link Migrations}). Registers its own block and listeners; the goals it needs are added
 * to the animals as they join the world, so the shared brains in {@code entity/ai} stay as they are.
 */
public final class Alive {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DinosaursMod.MOD_ID);

    public static final DeferredBlock<CarcassBlock> CARCASS = BLOCKS.registerBlock("carcass", CarcassBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(0.6F).noOcclusion().sound(SoundType.BONE_BLOCK)
                    .pushReaction(PushReaction.POPPED));

    private Alive() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        NeoForge.EVENT_BUS.addListener(Alive::onJoin);
        NeoForge.EVENT_BUS.addListener(Carcasses::onDeath);
        NeoForge.EVENT_BUS.addListener(Carcasses::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Carcasses::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Hunts::onLevelTick);
        NeoForge.EVENT_BUS.addListener(FarCalls::onLevelTick);
        NeoForge.EVENT_BUS.addListener(HerdNights::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Migrations::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Migrations::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Alive::commands);
    }

    /** The extra goals: feeding at a carcass, resting at night, walking a migration. Wild life only cares about them. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof CompanionEntity dino)
                || dino.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof FeedGoal || goal.getGoal() instanceof HerdNights.Rest
                || goal.getGoal() instanceof Migrations.Walk)) {
            return;
        }
        if (dino instanceof ApexPredatorEntity apex) {
            apex.goalSelector.addGoal(1, new FeedGoal(apex, FeedGoal.Kind.HUNTER));
        } else if (dino instanceof PackHunterEntity raptor) {
            raptor.goalSelector.addGoal(2, new FeedGoal(raptor, FeedGoal.Kind.HUNTER));
        } else if (dino instanceof FlyerEntity flyer && !flyer.giant()) {
            flyer.goalSelector.addGoal(3, new FeedGoal(flyer, FeedGoal.Kind.FLYER));
        } else if (dino instanceof HerdGrazerEntity grazer) {
            if (grazer.species() == Species.COMPSOGNATHUS) {
                grazer.goalSelector.addGoal(3, new FeedGoal(grazer, FeedGoal.Kind.COMPY));
            }
            if (HerdNights.rests(grazer.species())) {
                grazer.goalSelector.addGoal(3, new HerdNights.Rest(grazer));
            }
            if (Migrations.walks(grazer.species())) {
                grazer.goalSelector.addGoal(0, new Migrations.Walk(grazer));
            }
        }
    }

    /** The player the command is about: whoever ran it, or the one nearest to where it ran. */
    private static @Nullable ServerPlayer who(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return player;
        }
        ServerLevel level = source.getServer().overworld();
        return level.getNearestPlayer(source.getPosition().x, source.getPosition().y, source.getPosition().z, -1, false) instanceof ServerPlayer player ? player : null;
    }

    /** {@code /dinosaurs hunt}, {@code /dinosaurs migrate}, {@code /dinosaurs call}: each happens now, near the player who asks. */
    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dinosaurs").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("hunt").executes(context -> {
                    ServerPlayer player = who(context.getSource());
                    if (player == null || !Hunts.start(player.level(), player, true)) {
                        context.getSource().sendFailure(Component.translatable("commands.dinosaurs.hunt.none"));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.translatable("commands.dinosaurs.hunt.started"), true);
                    return 1;
                }))
                .then(Commands.literal("migrate").executes(context -> {
                    ServerPlayer player = who(context.getSource());
                    int walking = player == null ? 0 : Migrations.start(player.level(), player, true);
                    if (walking == 0) {
                        context.getSource().sendFailure(Component.translatable("commands.dinosaurs.migrate.none"));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.translatable("commands.dinosaurs.migrate.started", walking), true);
                    return 1;
                }))
                .then(Commands.literal("call").executes(context -> {
                    ServerPlayer player = who(context.getSource());
                    if (player == null || !FarCalls.call(player.level(), player, true)) {
                        context.getSource().sendFailure(Component.translatable("commands.dinosaurs.call.none"));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.translatable("commands.dinosaurs.call.played"), true);
                    return 1;
                })));
    }
}
