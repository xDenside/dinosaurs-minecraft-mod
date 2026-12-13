package com.xdenside.dinosaurs.client.dev;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.registry.ModEntities;
import com.xdenside.dinosaurs.world.ModWorldgen;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Development only: builds a Prehistoric world, runs a small script and quits, so changes can be checked without playing.
 * Script lines:
 * <pre>
 * seed 1                     (first line)
 * cmd time set noon          any command; $x $y $z and $u:v:dy expand to positions in spawn-view coordinates
 * view u v dy yaw pitch      move the camera; u = blocks towards the volcano, v = sideways, yaw relative to the view
 * wait 40                    ticks
 * subject triceratops         which dinosaur the steps below are about (default tyrannosaurus)
 * shot name                  screenshots/name.png
 * orbit angle dist dy        keep the camera beside the nearest subject; angle 0 = in front, 90 = its left
 * orbit off
 * face on                    the player keeps looking at the nearest subject
 * states                     log what every big dinosaur is doing
 * respawn                    leave the death screen
 * count                      log how many of each animal are loaded
 * hit pig                    the player hits the nearest one of that type
 * nests                      log every herd that lives at a nest
 * items                      log what lies on the ground
 * act ROAR                   make every subject do an action
 * hunt [minecraft:sheep]     send every subject after the nearest other animal (of that type)
 * burst name count every     several screenshots, "every" ticks apart
 * </pre>
 */
public final class ShotRunner {
    private final Deque<String> script = new ArrayDeque<>();
    private long seed = 1;
    private int wait = 40;
    private boolean opened;
    private boolean quitting;
    private int loading;
    private float[] orbit;
    private boolean face;
    private String subject = "tyrannosaurus";
    private String burst;
    private int burstIndex;
    private int burstLeft;
    private int burstEvery;
    private int burstWait;

    /** How often each sound was asked for in the last second. */
    private final Map<String, Integer> asked = new TreeMap<>();

    private ShotRunner() {}

    public static void start(String file) {
        ShotRunner runner = new ShotRunner();
        try {
            for (String line : Files.readAllLines(Path.of(file))) {
                String text = line.strip();
                if (text.startsWith("seed ")) {
                    runner.seed = Long.parseLong(text.substring(5).strip());
                } else if (!text.isEmpty() && !text.startsWith("#")) {
                    runner.script.add(text);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read shot script " + file, e);
        }
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> runner.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(PlaySoundEvent.class, event ->
                runner.asked.merge(event.getOriginalSound().getIdentifier().toString(), 1, Integer::sum));
        NeoForge.EVENT_BUS.addListener(PlaySoundSourceEvent.class, event -> {
            var sound = event.getSound();
            if (sound.getIdentifier().getNamespace().equals(DinosaursMod.MOD_ID)) {
                DinosaursMod.LOGGER.info("SHOTS sound {} file {} volume {} pitch {}", sound.getIdentifier().getPath(),
                        sound.getSound().getLocation().getPath(), sound.getVolume(), sound.getPitch());
            }
        });
    }

    private void tick(Minecraft mc) {
        if (mc.player != null && mc.player.tickCount % 20 == 0 && !asked.isEmpty()) {
            if (asked.values().stream().mapToInt(Integer::intValue).sum() > 20) {
                DinosaursMod.LOGGER.info("SHOTS sounds asked for in a second: {}", asked);
            }
            asked.clear();
        }
        if (orbit != null && mc.getSingleplayerServer() != null && mc.level != null) {
            orbit(mc);
        }
        if (face && mc.level != null && mc.player != null) {
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof HeavyDinosaurEntity dino && isSubject(dino)) {
                    mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, dino.position().add(0, Math.min(3, dino.getBbHeight()), 0));
                    if (mc.player.tickCount % 10 == 0) {
                        DinosaursMod.LOGGER.info("SHOTS dino {} {} t{} distance {} player health {}", dino.mood(), dino.action(),
                                dino.actionTicks(), (int) dino.distanceTo(mc.player), mc.player.getHealth());
                    }
                    break;
                }
            }
        }
        if (burst != null && --burstWait <= 0) {
            shoot(mc, burst + burstIndex++);
            burstWait = burstEvery;
            if (--burstLeft <= 0) {
                burst = null;
            }
        }
        if (wait-- > 0 || quitting || burst != null) {
            return;
        }
        if (!opened) {
            if (mc.gui.screen() instanceof TitleScreen) {
                opened = true;
                wait = 20;
                mc.createWorldOpenFlows().createFreshLevel("shots_" + System.currentTimeMillis(),
                        new LevelSettings("shots", GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(seed, true, false),
                        registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(ModWorldgen.PREHISTORIC).value().createWorldDimensions(),
                        mc.gui.screen());
            }
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null || mc.level == null) {
            if (++loading > 1200) {
                DinosaursMod.LOGGER.error("SHOTS world did not load");
                quitting = true;
                mc.stop();
            }
            return;
        }
        if (mc.gui.screen() != null) {
            mc.gui.setScreen(null);
        }
        String line = script.poll();
        if (line == null) {
            quitting = true;
            DinosaursMod.LOGGER.info("SHOTS done");
            mc.stop();
            return;
        }
        DinosaursMod.LOGGER.info("SHOTS {}", line);
        String[] a = line.split("\\s+");
        switch (a[0]) {
            case "wait" -> wait = Integer.parseInt(a[1]);
            case "cmd" -> run(server, expand(server, line.substring(4)));
            case "view" -> {
                run(server, "gamemode spectator @a");
                run(server, view(server, a));
                wait = 2;
            }
            case "shot" -> {
                shoot(mc, a[1]);
                wait = 5;
            }
            case "orbit" -> {
                orbit = a[1].equals("off") ? null : new float[] {Float.parseFloat(a[1]), Float.parseFloat(a[2]), Float.parseFloat(a[3])};
                run(server, "gamemode spectator @a");
            }
            case "respawn" -> mc.player.respawn();
            case "subject" -> subject = a[1];
            case "face" -> face = a[1].equals("on");
            case "states" -> server.execute(() -> server.overworld().getAllEntities().forEach(e -> {
                if (e instanceof HeavyDinosaurEntity d) {
                    DinosaursMod.LOGGER.info("SHOTS state {} {} x{} {} {} health {} at {}", d.species().id(), d.getId(), d.getScale(),
                            d.mood(), d.action(), (int) d.getHealth(), d.blockPosition().toShortString());
                }
            }));
            case "count" -> server.execute(() -> {
                Map<String, Integer> all = new TreeMap<>();
                server.overworld().getAllEntities().forEach(e -> all.merge(e.typeHolder().getRegisteredName(), 1, Integer::sum));
                DinosaursMod.LOGGER.info("SHOTS count {} chunks {}", all, server.overworld().getChunkSource().getLoadedChunksCount());
            });
            case "hit" -> server.execute(() -> {      // the player hits the nearest animal of that type from where they stand
                var player = server.getPlayerList().getPlayers().getFirst();
                server.overworld().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e.typeHolder().getRegisteredName().endsWith(a[1])).stream()
                        .min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(e -> {
                            e.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player), 1);
                            player.setLastHurtMob(e);
                        });
            });
            case "nests" -> server.execute(() -> {
                Map<String, Integer> all = new TreeMap<>();
                server.overworld().getAllEntities().forEach(e -> {
                    if (e instanceof HeavyDinosaurEntity d && d.hasHome()) {
                        all.merge(server.overworld().getBlockState(d.getHomePosition()).getBlock().getDescriptionId() + " " + d.getHomePosition().toShortString(), 1, Integer::sum);
                    }
                });
                DinosaursMod.LOGGER.info("SHOTS homes {}", all);
            });
            case "items" -> server.execute(() -> server.overworld().getAllEntities().forEach(e -> {
                if (e instanceof net.minecraft.world.entity.item.ItemEntity item) {
                    DinosaursMod.LOGGER.info("SHOTS item {} at {} from player {}", item.getItem(), item.blockPosition().toShortString(), (int) item.distanceTo(server.getPlayerList().getPlayers().getFirst()));
                }
            }));
            case "ride" -> server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                apex(server).stream().filter(d -> d instanceof CompanionEntity g && !g.young()).min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(d -> {
                    CompanionEntity mount = (CompanionEntity) d;
                    player.setGameMode(GameType.SURVIVAL);
                    mount.bond().join(player);
                    mount.setSaddled(true);
                    player.setYRot(mount.getYRot());
                    player.startRiding(mount, true, true);
                });
            });
            case "hatch" -> server.execute(() -> {      // hatch grown(0..1) u:v
                var player = server.getPlayerList().getPlayers().getFirst();
                double[] p = place(server, Double.parseDouble(a[2].split(":")[0]), Double.parseDouble(a[2].split(":")[1]), 0);
                if (ModEntities.DINOSAURS.entrySet().stream().filter(e -> e.getKey().id().equals(subject)).findFirst().orElseThrow().getValue().get()
                        .create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.BREEDING) instanceof CompanionEntity baby) {
                    baby.snapTo(p[0], server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) p[0], (int) p[2]), p[2], 0, 0);
                    baby.bond().hatch(player);
                    baby.bond().grow(Float.parseFloat(a[1]));
                    server.overworld().addFreshEntity(baby);
                }
            });
            case "nest" -> server.execute(() -> apex(server).stream().filter(d -> d.hasHome() && d.distanceTo(server.getPlayerList().getPlayers().getFirst()) < 900).findFirst().ifPresent(d -> {
                var nest = d.getHomePosition();
                DinosaursMod.LOGGER.info("SHOTS nest {} is {}", nest.toShortString(), server.overworld().getBlockState(nest));
                run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %d %d %d", nest.getX() + Double.parseDouble(a[1]), nest.getY() + Double.parseDouble(a[2]),
                        nest.getZ() + Double.parseDouble(a[3]), nest.getX(), nest.getY() + 1, nest.getZ()));
            }));
            case "keys" -> {
                mc.options.keyUp.setDown(line.contains("forward"));
                mc.options.keySprint.setDown(line.contains("sprint"));
                mc.options.keyJump.setDown(line.contains("jump"));
                mc.options.keyShift.setDown(line.contains("sneak"));
                mc.options.keyLeft.setDown(line.contains("left"));
            }
            case "turn" -> {
                mc.player.setYRot(mc.player.getYRot() + Float.parseFloat(a[1]));
                mc.player.setXRot(Float.parseFloat(a[2]));
            }
            case "camera" -> mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(a[1]));
            case "gore" -> net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(com.xdenside.dinosaurs.network.RideAttack.INSTANCE);
            case "where" -> DinosaursMod.LOGGER.info("SHOTS player at {} riding {} blocks/s {}", mc.player.position(), mc.player.getVehicle(),
                    mc.player.getVehicle() == null ? 0 : Math.hypot(mc.player.getVehicle().getX() - mc.player.getVehicle().xo, mc.player.getVehicle().getZ() - mc.player.getVehicle().zo) * 20);
            case "burst" -> {
                burst = a[1];
                burstIndex = 0;
                burstLeft = Integer.parseInt(a[2]);
                burstEvery = Integer.parseInt(a[3]);
                burstWait = 1;
            }
            case "act" -> server.execute(() -> apex(server).forEach(d -> d.startAction(HeavyDinosaurEntity.Action.valueOf(a[1]))));
            case "hunt" -> server.execute(() -> apex(server).forEach(d -> d.setTarget(server.overworld()
                    .getEntitiesOfClass(LivingEntity.class, d.getBoundingBox().inflate(60), e -> !(e instanceof HeavyDinosaurEntity h && isSubject(h)) && !(e instanceof Player)
                            && (a.length == 1 || e.typeHolder().getRegisteredName().equals(a[1])))
                    .stream().min(Comparator.comparingDouble(d::distanceToSqr)).orElse(null))));
            case "hud" -> {
                if (mc.gui.hud.isHidden() != a[1].equals("off")) {
                    mc.gui.hud.toggle();
                }
            }
            default -> throw new IllegalArgumentException("Unknown shot step: " + line);
        }
    }

    private static void shoot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> {});
    }

    private boolean isSubject(HeavyDinosaurEntity dino) {
        return dino.species().id().equals(subject);
    }

    private List<HeavyDinosaurEntity> apex(MinecraftServer server) {
        List<HeavyDinosaurEntity> found = new ArrayList<>();
        server.overworld().getAllEntities().forEach(e -> {
            if (e instanceof HeavyDinosaurEntity dino && isSubject(dino)) {
                found.add(dino);
            }
        });
        return found;
    }

    private void orbit(Minecraft mc) {
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HeavyDinosaurEntity dino && isSubject(dino)) {
                double angle = Math.toRadians(dino.yBodyRot + orbit[0]);
                double x = dino.getX() - Math.sin(angle) * orbit[1];
                double y = dino.getY() + orbit[2];
                double z = dino.getZ() + Math.cos(angle) * orbit[1];
                double up = dino.getY() + Math.min(3.2, dino.getBbHeight() * 0.8) - y - 1.62;
                float yaw = (float) Math.toDegrees(Math.atan2(x - dino.getX(), dino.getZ() - z));
                mc.player.snapTo(x, y, z, yaw, (float) -Math.toDegrees(Math.atan2(up, orbit[1])));
                if (mc.player.tickCount % 10 == 0) {
                    DinosaursMod.LOGGER.info("SHOTS dino {} {} t{} gait {} run {} at {}", dino.mood(), dino.action(), dino.actionTicks(),
                            dino.gait, dino.run, dino.blockPosition().toShortString());
                }
                return;
            }
        }
    }

    private static void run(MinecraftServer server, String command) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static double[] place(MinecraftServer server, double u, double v, double dy) {
        DeltaTerrain t = DeltaWorld.terrain(server.overworld());
        double x = u * t.facingX() - v * t.facingZ();
        double z = u * t.facingZ() + v * t.facingX();
        double ground = Math.max(62, t.sample((int) Math.floor(x), (int) Math.floor(z)).height());
        return new double[] {x, ground + dy, z};
    }

    private static String view(MinecraftServer server, String[] a) {
        double[] p = place(server, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]));
        DeltaTerrain t = DeltaWorld.terrain(server.overworld());
        double yaw = Math.toDegrees(Math.atan2(-t.facingX(), t.facingZ())) + Double.parseDouble(a[4]);
        return String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %s", p[0], p[1], p[2], yaw, a[5]);
    }

    /** {@code $u:v:dy} becomes world coordinates. */
    private static String expand(MinecraftServer server, String command) {
        StringBuilder out = new StringBuilder();
        for (String word : command.split(" ")) {
            if (word.matches("@-?\\d.*:.*")) {      // @u:v:y with a fixed height
                String[] c = word.substring(1).split(":");
                double[] p = place(server, Double.parseDouble(c[0]), Double.parseDouble(c[1]), 0);
                word = String.format(Locale.ROOT, "%d %s %d", (int) Math.floor(p[0]), c[2], (int) Math.floor(p[2]));
            } else if (word.startsWith("$")) {
                String[] c = word.substring(1).split(":");
                double[] p = place(server, Double.parseDouble(c[0]), Double.parseDouble(c[1]), Double.parseDouble(c[2]));
                word = String.format(Locale.ROOT, "%.2f %.2f %.2f", p[0], p[1], p[2]);
            }
            out.append(word).append(' ');
        }
        return out.toString().strip();
    }
}
