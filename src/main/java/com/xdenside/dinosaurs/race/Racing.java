package com.xdenside.dinosaurs.race;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Who is racing which course, and how far they have got. Races are short, so this is not saved. */
public final class Racing {
    /** Three seconds of counting in. */
    static final int COUNT = 60;
    /** How close to a flag counts as passing it. */
    static final double PASS = 5.5;
    /** Nobody rides one course for ten minutes. */
    static final int GIVE_UP = 20 * 60 * 10;
    /** Players this close to the post when it is clicked race too. */
    static final double LINE_UP = 16;

    static final class Run {
        final ServerPlayer player;
        final BlockPos post;
        final List<BlockPos> flags;
        int next;
        int count = COUNT;
        long started;

        Run(ServerPlayer player, BlockPos post, List<BlockPos> flags) {
            this.player = player;
            this.post = post;
            this.flags = flags;
        }

        BlockPos target() {
            return next < flags.size() ? flags.get(next) : post;
        }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    private Racing() {}

    public static boolean racing(ServerPlayer player) {
        return RUNS.containsKey(player.getUUID());
    }

    /** For tests: how many flags this player has passed, or -1. */
    public static int passed(ServerPlayer player) {
        Run run = RUNS.get(player.getUUID());
        return run == null ? -1 : run.next;
    }

    /** For tests: skips the counting in. */
    public static void go(ServerPlayer player) {
        Run run = RUNS.get(player.getUUID());
        if (run != null) {
            run.count = 0;
            run.started = player.level().getGameTime();
        }
    }

    public static void startOrStop(ServerLevel level, BlockPos post, ServerPlayer player) {
        Run mine = RUNS.get(player.getUUID());
        if (mine != null && mine.post.equals(post)) {
            RUNS.remove(player.getUUID());
            say(player, Component.translatable("race.dinosaurs.off").withStyle(ChatFormatting.GRAY));
            return;
        }
        List<BlockPos> course = RaceFlags.of(level).course(level, post);
        if (course.isEmpty()) {
            say(player, Component.translatable("race.dinosaurs.no_flags", RaceFlags.REACH).withStyle(ChatFormatting.GRAY));
            return;
        }
        List<ServerPlayer> riders = new java.util.ArrayList<>(List.of(player));
        level.players().stream().filter(each -> each != player && !each.isSpectator() && !racing(each) && each.distanceToSqr(Vec3.atCenterOf(post)) < LINE_UP * LINE_UP)
                .forEach(riders::add);
        for (ServerPlayer each : riders) {
            {
                RUNS.put(each.getUUID(), new Run(each, post, course));
                if (each.connection != null) {
                    each.connection.send(new ClientboundSetTitlesAnimationPacket(0, 18, 4));
                }
            }
        }
    }

    /** Every tick: count in, pass flags, finish. */
    static void tick(MinecraftServer server) {
        if (RUNS.isEmpty()) {
            lookAtFlags(server);
            return;
        }
        RUNS.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getValue().player;
            return player.isRemoved() || !player.isAlive() || !(player.level().dimension() == ServerLevel.OVERWORLD) || step(player, entry.getValue());
        });
        lookAtFlags(server);
    }

    /** One tick of one run; true when it is over. */
    private static boolean step(ServerPlayer player, Run run) {
        ServerLevel level = player.level();
        if (run.count > 0) {
            if (run.count % 20 == 0) {
                title(player, Component.literal(String.valueOf(run.count / 20)).withStyle(ChatFormatting.GOLD));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.5F, 1.0F);
            }
            if (--run.count == 0) {
                run.started = level.getGameTime();
                title(player, Component.translatable("race.dinosaurs.go").withStyle(ChatFormatting.GREEN));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.6F, 2.0F);
            }
            return false;
        }
        int time = (int) (level.getGameTime() - run.started);
        if (time > GIVE_UP) {
            say(player, Component.translatable("race.dinosaurs.gave_up").withStyle(ChatFormatting.GRAY));
            return true;
        }
        Entity body = player.getRootVehicle();
        BlockPos target = run.target();
        boolean home = run.next >= run.flags.size();
        if (passes(body, target, home)) {
            if (home) {
                finish(level, player, run, time);
                return true;
            }
            run.next++;
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.5F,
                    1.0F + 0.06F * Math.min(run.next, 15));
            target = run.target();
        }
        if (time % 10 == 0) {
            boolean last = run.next >= run.flags.size();
            say(player, Component.translatable(last ? "race.dinosaurs.home" : "race.dinosaurs.next", run.next + 1, run.flags.size(), clock(time))
                    .withStyle(ChatFormatting.GOLD));
            // a thin column of light over the next flag, for this rider only
            for (int k = 0; k < 6 && player.connection != null; k++) {
                level.sendParticles(player, ParticleTypes.END_ROD, true, true, target.getX() + 0.5, target.getY() + 2.2 + k * 1.3, target.getZ() + 0.5, 1, 0.05, 0.2, 0.05, 0.0);
            }
        }
        return false;
    }

    static boolean passes(Entity body, BlockPos target, boolean home) {
        double dx = body.getX() - (target.getX() + 0.5);
        double dz = body.getZ() - (target.getZ() + 0.5);
        double reach = (home ? 4 : PASS) + body.getBbWidth() / 2;
        return dx * dx + dz * dz < reach * reach && Math.abs(body.getY() - target.getY()) < 12;
    }

    private static void finish(ServerLevel level, ServerPlayer player, Run run, int time) {
        String who = player.getGameProfile().name();
        boolean best = level.getBlockEntity(run.post) instanceof StartPostBlock.Post post && post.finish(who, time);
        title(player, Component.literal(clock(time)).withStyle(best ? ChatFormatting.GOLD : ChatFormatting.WHITE));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.2F);
        Component said = Component.translatable(best ? "race.dinosaurs.finish.best" : "race.dinosaurs.finish", who, clock(time), run.flags.size());
        for (ServerPlayer each : level.players()) {
            each.sendSystemMessage(said);
        }
    }

    /** Twice a second, someone looking at a flag up close reads its number. */
    private static void lookAtFlags(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!racing(player) && player.getMainHandItem().is(Races.RACE_FLAG_ITEM.get()) | player.getOffhandItem().is(Races.RACE_FLAG_ITEM.get())
                    && player.pick(6, 1, false) instanceof BlockHitResult hit && player.level().getBlockState(hit.getBlockPos()).is(Races.RACE_FLAG.get())) {
                say(player, Component.translatable("race.dinosaurs.flag", player.level().getBlockState(hit.getBlockPos()).getValue(RaceFlagBlock.NUMBER))
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private static void title(ServerPlayer player, Component text) {
        if (player.connection != null) {
            player.connection.send(new ClientboundSetTitleTextPacket(text));
        }
    }

    /** Players made up for tests have no connection. */
    private static void say(ServerPlayer player, Component text) {
        if (player.connection != null) {
            player.sendOverlayMessage(text);
        }
    }

    /** m:ss.s */
    public static String clock(int ticks) {
        int tenths = ticks / 2;
        return String.format(java.util.Locale.ROOT, "%d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10);
    }
}
