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
 * journal 3                  open the journal at a spread; off = close
 * learn triceratops SEEN     write a note; "all" = for every species
 * site dx dy dz CAMP         go to the camp (or LAIR, TAR_PIT, TITAN, VALLEY, DIG) nearest to the start
 * build DIG                  build that site under the camera; built dx dy dz looks at it
 * cross dx dy dz             look at the spot the last fossil map that was read points to
 * land GLACIER 2 14 12       the second-best view over that kind of land, 14 above the ground, looking 12 down
 * coast beach 2 8             the second view of that kind on the first coast (beach, cliff from the water, inland towards the sea), looking 8 down
 * crack 1.1                  stand in the way into the nearest valley, looking in; logs whether one can walk through
 * name [off|Biscuit]         open or close the naming screen, or name every subject
 * tame hungry 0.4            every subject joins the player, stays, is hungry and has that part of its health
 * use 8 151 1                click a block with an empty hand
 * dye 3c44aa                 every subject wears a saddle of that colour
 * page                       find the next loose page
 * rob                        take an egg in front of the parents
 * nests                      log every herd that lives at a nest
 * items                      log what lies on the ground
 * act ROAR                   make every subject do an action
 * hunt [minecraft:sheep]     send every subject after the nearest other animal (of that type)
 * burst name count every     several screenshots, "every" ticks apart
 * erupt [stop]              wake the volcano nearest the camera, or quiet it
 * crater 300 25 90 [210]     the camera 300 blocks from the nearest crater (90 degrees round), 25 over the ground (or at y 210), looking at it
 * go 40 0                    every subject walks that far
 * frame dinosaurs:meganeura 1.1 40 0.5   the camera's eye 1.1 from the nearest of that type (40 degrees round from its front), 0.5 up
 * track 1.2 2.2 1.2          look at the middle of the nearest fresh print from that offset
 * </pre>
 */
public final class ShotRunner {
    private final Deque<String> script = new ArrayDeque<>();
    private net.minecraft.core.BlockPos built = net.minecraft.core.BlockPos.ZERO;
    private long seed = 1;
    private int wait = 40;
    private boolean opened;
    private boolean quitting;
    /** Set by the "inventory" step: the screen the key opened is left open for a shot. */
    private boolean keepScreen;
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
        // Picture runs never make a sound, even if options.txt was reset: Denis works next to them.
        var master = mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER);
        if (master.get() > 0.0) {
            master.set(0.0);
            mc.options.save();
            DinosaursMod.LOGGER.info("SHOTS muted the game (master volume 0)");
        }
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
        if (mc.gui.screen() != null && !keepScreen && !(mc.gui.screen() instanceof com.xdenside.dinosaurs.client.journal.JournalScreen) && !(mc.gui.screen() instanceof com.xdenside.dinosaurs.client.NameScreen)) {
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
            case "herd" -> server.execute(() -> {     // herd SPECIES N: a wild group placed like new land places them, round the player
                var player = server.getPlayerList().getPlayers().getFirst();
                var kind = com.xdenside.dinosaurs.entity.dinosaur.Species.ALL.stream().filter(s -> s.id().equals(a[1])).findFirst().orElseThrow();
                var random = net.minecraft.util.RandomSource.create(7);
                for (int i = 0; i < Integer.parseInt(a[2]); i++) {
                    com.xdenside.dinosaurs.world.Wildlife.place(server.overworld(), kind, player.blockPosition().offset(random.nextInt(30) - 15, 0, random.nextInt(30) - 15), random, false);
                }
            });
            case "near" -> server.execute(() -> {     // near SPECIES BLOCKS SIDE_DEGREES UP: the camera beside the nearest one, looking at it
                var player = server.getPlayerList().getPlayers().getFirst();
                server.overworld().getEntitiesOfClass(HeavyDinosaurEntity.class, player.getBoundingBox().inflate(400), d -> d.species().id().equals(a[1])).stream()
                        .min(Comparator.comparingDouble(player::distanceToSqr)).ifPresentOrElse(d -> {
                            var c = d.getBoundingBox().getCenter();
                            var at = c.add(net.minecraft.world.phys.Vec3.directionFromRotation(0, d.getYRot() + Float.parseFloat(a[3])).scale(Double.parseDouble(a[2]))).add(0, Double.parseDouble(a[4]), 0);
                            run(server, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f facing %.2f %.2f %.2f", at.x, at.y, at.z, c.x, c.y, c.z));
                            DinosaursMod.LOGGER.info("SHOTS near {} at {}", a[1], d.blockPosition().toShortString());
                        }, () -> DinosaursMod.LOGGER.info("SHOTS near {}: none", a[1]));
            });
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
            case "journal" -> {
                if (a[1].equals("off")) {
                    mc.gui.setScreen(null);
                } else {
                    com.xdenside.dinosaurs.client.journal.JournalScreen.open(Integer.parseInt(a[1]));
                }
                wait = 4;
            }
            case "learn" -> server.execute(() -> com.xdenside.dinosaurs.entity.dinosaur.Species.ALL.stream().filter(s -> a[1].equals("all") || s.id().equals(a[1])).forEach(s ->
                    com.xdenside.dinosaurs.journal.FieldJournal.note(server.getPlayerList().getPlayers().getFirst(), s, com.xdenside.dinosaurs.journal.Note.valueOf(a[2]))));
            case "site" -> server.execute(() -> com.xdenside.dinosaurs.world.site.Sites.nearest(com.xdenside.dinosaurs.world.site.Site.valueOf(a[4]), DeltaWorld.terrain(server.overworld()), 0, 0).ifPresent(lair -> {
                DinosaursMod.LOGGER.info("SHOTS state {} at {}", a[4], lair.toShortString());
                run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %d %d %d", lair.getX() + Double.parseDouble(a[1]), lair.getY() + Double.parseDouble(a[2]),
                        lair.getZ() + Double.parseDouble(a[3]), lair.getX(), lair.getY() + 2, lair.getZ()));
            }));
            case "build" -> server.execute(() -> {      // build DIG: put that site down right under the camera, wherever it is
                var level = server.overworld();
                var player = server.getPlayerList().getPlayers().getFirst();
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) - 1;
                built = new net.minecraft.core.BlockPos(player.getBlockX(), y, player.getBlockZ());
                com.xdenside.dinosaurs.world.site.Sites.buildHere(level, com.xdenside.dinosaurs.world.site.Site.valueOf(a[1]), built);
                DinosaursMod.LOGGER.info("SHOTS state built {} at {}", a[1], built.toShortString());
            });
            case "built" -> server.execute(() -> run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %d %d %d",     // built dx dy dz: look at what was built
                    built.getX() + Double.parseDouble(a[1]), built.getY() + Double.parseDouble(a[2]), built.getZ() + Double.parseDouble(a[3]), built.getX(), built.getY(), built.getZ())));
            case "cross" -> server.execute(() -> com.xdenside.dinosaurs.fossil.FossilMaps.of(server.overworld()).latest().ifPresent(at -> {     // cross dx dy dz: look at where the last fossil map points
                int y = server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
                DinosaursMod.LOGGER.info("SHOTS state cross at {} ground {}", at.toShortString(), y);
                run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %d %d %d", at.getX() + Double.parseDouble(a[1]), y + Double.parseDouble(a[2]),
                        at.getZ() + Double.parseDouble(a[3]), at.getX(), y - 1, at.getZ()));
            }));
            case "coast" -> server.execute(() -> coast(server, a[1], Integer.parseInt(a[2]), a[3]));
            case "land" -> server.execute(() -> land(server, DeltaTerrain.Zone.valueOf(a[1]), Integer.parseInt(a[2]), Double.parseDouble(a[3]), a[4]));
            case "middle" -> server.execute(() -> {     // middle LAND dx dz up yaw pitch: the camera over the middle of a far land
                DeltaTerrain t = DeltaWorld.terrain(server.overworld());
                double[] at = t.firstLand(DeltaTerrain.Land.valueOf(a[1]));
                double x = at[0] + Double.parseDouble(a[2]);
                double z = at[1] + Double.parseDouble(a[3]);
                double y = Math.max(63, t.sample((int) x, (int) z).height()) + Double.parseDouble(a[4]);
                DinosaursMod.LOGGER.info("SHOTS state middle {} at {} {} {}", a[1], x, y, z);
                run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %s %s", x, y, z, a[5], a[6]));
            });
            case "dig" -> server.execute(() -> com.xdenside.dinosaurs.journal.FieldJournal.fossil(server.getPlayerList().getPlayers().getFirst(), a[1]));   // dig first|SKULL_KIND: a fossil find in the book
            case "crack" -> server.execute(() -> crack(server, Double.parseDouble(a[1])));
            case "name" -> {        // name = open the screen, name off = close it, name Biscuit = name the subject
                if (a.length == 1) {
                    for (var entity : mc.level.entitiesForRendering()) {
                        if (entity instanceof CompanionEntity dino && isSubject(dino)) {
                            com.xdenside.dinosaurs.client.NameScreen.open(dino);
                            break;
                        }
                    }
                } else if (a[1].equals("off")) {
                    mc.gui.setScreen(null);
                } else {
                    server.execute(() -> apex(server).forEach(d -> d.setCustomName(net.minecraft.network.chat.Component.literal(a[1]))));
                }
                wait = 4;
            }
            case "tame" -> server.execute(() -> apex(server).forEach(d -> {      // tame hungry 0.4: they join, are hungry, and lose some health
                CompanionEntity dino = (CompanionEntity) d;
                dino.bond().join(server.getPlayerList().getPlayers().getFirst());
                dino.bond().nextOrder(server.getPlayerList().getPlayers().getFirst());      // stay
                dino.bond().starve();
                dino.setHealth(dino.getMaxHealth() * Float.parseFloat(a[2]));
            }));
            case "use" -> server.execute(() -> {        // click a block with an empty hand
                var player = server.getPlayerList().getPlayers().getFirst();
                var pos = new net.minecraft.core.BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                server.overworld().getBlockState(pos).useWithoutItem(server.overworld(), player, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
                DinosaursMod.LOGGER.info("SHOTS state used {}, sleeping {}", server.overworld().getBlockState(pos), player.isSleeping());
            });
            case "warmth" -> server.execute(() -> com.xdenside.dinosaurs.survival.Warmth.feel(server.getPlayerList().getPlayers().getFirst(), Float.parseFloat(a[1])));
            case "climate" -> server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                DinosaursMod.LOGGER.info("SHOTS state climate {} feels {} at {}", com.xdenside.dinosaurs.survival.Warmth.target(player), com.xdenside.dinosaurs.survival.Warmth.of(player), player.blockPosition().toShortString());
            });
            case "sling" -> mc.options.keyUse.setDown(a[1].equals("on"));      // hold or let go of the use key
            case "dye" -> server.execute(() -> apex(server).forEach(d -> {
                ((CompanionEntity) d).setSaddled(true);
                ((CompanionEntity) d).setCloth(Integer.parseInt(a[1], 16));
            }));
            case "page" -> server.execute(() -> com.xdenside.dinosaurs.journal.FieldJournal.addPage(server.getPlayerList().getPlayers().getFirst()));
            case "rob" -> server.execute(() -> apex(server).stream().filter(d -> d.hasHome()).findFirst().ifPresent(d -> {
                if (server.overworld().getBlockState(d.getHomePosition()).getBlock() instanceof com.xdenside.dinosaurs.nest.NestBlock nest) {
                    DinosaursMod.LOGGER.info("SHOTS state robbed, {} angry", nest.alarm(server.overworld(), d.getHomePosition(), server.getPlayerList().getPlayers().getFirst()));
                }
            }));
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
            case "erupt" -> server.execute(() -> {      // erupt: wake the volcano nearest the camera (erupt stop: quiet it)
                var level = server.overworld();
                if (a.length > 1 && a[1].equals("stop")) {
                    com.xdenside.dinosaurs.life.Eruption.stop(level);
                } else {
                    com.xdenside.dinosaurs.life.Eruption.nearest(level, server.getPlayerList().getPlayers().getFirst().position(), 3000).ifPresent(c -> {
                        com.xdenside.dinosaurs.life.Eruption.start(level, c);
                        DinosaursMod.LOGGER.info("SHOTS state erupting {} {} {}", (int) c.x(), (int) c.y(), (int) c.z());
                    });
                }
            });
            case "crater" -> server.execute(() -> {     // crater DIST UP ANGLE [Y]: the camera DIST blocks from the nearest crater, UP over the ground there, looking at it
                var level = server.overworld();
                com.xdenside.dinosaurs.life.Eruption.nearest(level, server.getPlayerList().getPlayers().getFirst().position(), 3000).ifPresent(c -> {
                    double angle = Math.toRadians(Double.parseDouble(a[3]));
                    double x = c.x() + Math.cos(angle) * Double.parseDouble(a[1]);
                    double z = c.z() + Math.sin(angle) * Double.parseDouble(a[1]);
                    double y = a.length > 4 ? Double.parseDouble(a[4]) : Math.max(63, DeltaWorld.terrain(level).sample((int) x, (int) z).height()) + Double.parseDouble(a[2]);      // a fifth number: this height instead
                    run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %.1f %.1f %.1f", x, y, z, c.x(), c.y() + 12, c.z()));
                });
            });
            case "frame" -> server.execute(() -> {      // frame ENTITY DIST SIDE UP: the camera's eye DIST from the nearest one (SIDE degrees round from its front), UP above its middle, looking at it
                var player = server.getPlayerList().getPlayers().getFirst();
                server.overworld().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, player.getBoundingBox().inflate(200), e -> e.typeHolder().getRegisteredName().equals(a[1])).stream()
                        .min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(e -> {
                            var c = e.getBoundingBox().getCenter();
                            var eye = c.add(net.minecraft.world.phys.Vec3.directionFromRotation(0, e.getYRot() + Float.parseFloat(a[3])).scale(Double.parseDouble(a[2]))).add(0, Double.parseDouble(a[4]), 0);
                            var to = c.subtract(eye);
                            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                            float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
                            run(server, String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch));
                        });
            });
            case "track" -> server.execute(() -> {      // track DX DY DZ: look at the middle of the nearest fresh print from that offset
                var player = server.getPlayerList().getPlayers().getFirst();
                net.minecraft.core.BlockPos.betweenClosedStream(player.blockPosition().offset(-40, -12, -40), player.blockPosition().offset(40, 12, 40))
                        .filter(pos -> server.overworld().getBlockState(pos).is(com.xdenside.dinosaurs.life.Life.TRACK.get())).map(net.minecraft.core.BlockPos::immutable)
                        .min(Comparator.comparingDouble(pos -> pos.distSqr(player.blockPosition()))).ifPresent(pos -> {
                            var c = net.minecraft.world.phys.Vec3.atBottomCenterOf(pos);
                            var eye = c.add(Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]));
                            var to = c.subtract(eye);
                            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                            float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
                            run(server, String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch));
                            DinosaursMod.LOGGER.info("SHOTS state track at {}", pos.toShortString());
                        });
            });
            case "go" -> server.execute(() -> {         // go DX DZ: every subject walks there, relative to where it stands
                apex(server).forEach(d -> d.getNavigation().moveTo(d.getX() + Double.parseDouble(a[1]), d.getY(), d.getZ() + Double.parseDouble(a[2]), 1.0));
            });
            case "find" -> server.execute(() -> {       // find BLOCK_ID dx dy dz: the loaded ones, one place per chunk, and look at the nearest
                var player = server.getPlayerList().getPlayers().getFirst();
                var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(a[1]));
                List<net.minecraft.core.BlockPos> found = new java.util.ArrayList<>();
                int loaded = 0;
                for (int cx = -24; cx <= 24; cx++) {
                    for (int cz = -24; cz <= 24; cz++) {
                        var chunk = server.overworld().getChunkSource().getChunkNow(player.chunkPosition().x() + cx, player.chunkPosition().z() + cz);
                        if (chunk == null) {
                            continue;
                        }
                        loaded++;
                        net.minecraft.core.BlockPos[] top = {null};
                        chunk.findBlocks(state -> state.is(block), (pos, state) -> {
                            if (top[0] == null || pos.getY() > top[0].getY()) {
                                top[0] = pos.immutable();
                            }
                        });
                        if (top[0] != null) {
                            found.add(top[0]);
                        }
                    }
                }
                DinosaursMod.LOGGER.info("SHOTS state found {} in {} of {} chunks", a[1], found.size(), loaded);
                found.stream().min(Comparator.comparingDouble(pos -> pos.distSqr(player.blockPosition()))).ifPresent(pos ->
                        run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %d %d %d", pos.getX() + Double.parseDouble(a[2]), pos.getY() + Double.parseDouble(a[3]),
                                pos.getZ() + Double.parseDouble(a[4]), pos.getX(), pos.getY(), pos.getZ())));
            });
            case "keys" -> {
                mc.options.keyUp.setDown(line.contains("forward"));
                mc.options.keySprint.setDown(line.contains("sprint"));
                mc.options.keyJump.setDown(line.contains("jump"));
                mc.options.keyShift.setDown(line.contains("sneak"));
                mc.options.keyDown.setDown(line.contains("back"));
                mc.options.keyLeft.setDown(line.contains("left"));
            }
            case "turn" -> {
                mc.player.setYRot(mc.player.getYRot() + Float.parseFloat(a[1]));
                mc.player.setXRot(Float.parseFloat(a[2]));
            }
            case "inventory" -> {       // press the inventory key, as a player would; what it opens stays open until "close"
                DinosaursMod.LOGGER.info("SHOTS inventory key: the vehicle has its own {}", mc.gameMode.isServerControlledInventory());
                net.minecraft.client.KeyMapping.click(mc.options.keyInventory.getKey());
                keepScreen = true;
            }
            case "screen" -> DinosaursMod.LOGGER.info("SHOTS screen {}", mc.gui.screen());
            case "close" -> {
                keepScreen = false;
                mc.gui.setScreen(null);
            }
            case "camera" -> mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(a[1]));
            case "gore" -> net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(com.xdenside.dinosaurs.network.RideAttack.INSTANCE);
            case "flock" -> server.execute(() -> com.xdenside.dinosaurs.life.sky.SkySpawns.flockAt(server.overworld(), server.getPlayerList().getPlayers().getFirst().position().add(Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3])), net.minecraft.util.RandomSource.create(5)));     // flock DX DY DZ: a Rhamphorhynchus flock wheeling round that offset
            case "devil" -> com.xdenside.dinosaurs.client.life.Moods.devilNow();      // a dust devil near the camera, in a hot land
            case "where" -> DinosaursMod.LOGGER.info("SHOTS player at {} climbing {} riding {} blocks/s {}", mc.player.position(), mc.player.getVehicle() == null ? 0 : (mc.player.getVehicle().getY() - mc.player.getVehicle().yo) * 20, mc.player.getVehicle(),
                    mc.player.getVehicle() == null ? 0 : Math.hypot(mc.player.getVehicle().getX() - mc.player.getVehicle().xo, mc.player.getVehicle().getZ() - mc.player.getVehicle().zo) * 20);
            case "burst" -> {
                burst = a[1];
                burstIndex = 0;
                burstLeft = Integer.parseInt(a[2]);
                burstEvery = Integer.parseInt(a[3]);
                burstWait = 1;
            }
            case "act" -> server.execute(() -> apex(server).forEach(d -> d.startAction(HeavyDinosaurEntity.Action.valueOf(a[1]))));
            case "mood" -> server.execute(() -> apex(server).forEach(d -> d.setMood(HeavyDinosaurEntity.Mood.valueOf(a[1]))));     // mood CHARGE: head down as if running at something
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

    /** Views of the first coast: from the dunes over a beach, from the water at a cliff, or from the land out over the coast. */
    private static void coast(MinecraftServer server, String kind, int rank, String pitch) {
        DeltaTerrain t = DeltaWorld.terrain(server.overworld());
        double[] s = t.firstShore();
        var random = new java.util.Random(3);
        java.util.function.BiFunction<Double, Double, Double> h = (x, z) -> t.sample((int) Math.floor(x), (int) Math.floor(z)).height();
        int found = 0;
        for (int i = 0; i < 400000; i++) {
            double x = s[0] + random.nextInt(1600) - 800 + 0.5;
            double z = s[1] + random.nextInt(1600) - 800 + 0.5;
            var here = t.sample((int) x, (int) z);
            double eye = -1;
            double best = 0;
            switch (kind) {
                case "beach" -> {
                    if (here.zone() != DeltaTerrain.Zone.COAST || here.height() < 66.5 || here.height() > 71) continue;
                    for (int k = 0; k < 16 && eye < 0; k++) {
                        double an = k * Math.PI / 8;
                        boolean ok = true;
                        int sand = 0;
                        double top = 0;
                        for (int d = 4; d < 140; d += 3) {
                            double there = h.apply(x + Math.cos(an) * d, z + Math.sin(an) * d);
                            top = Math.max(top, d > 8 ? there : 0);
                            sand += d < 60 && there >= 63 && there < 66 ? 1 : 0;
                            ok &= d <= 60 || d >= 100 || there < 62.9;
                        }
                        if (ok && sand > 5 && top < here.height() + 1) {
                            eye = here.height() + 2.6;
                            best = an;
                        }
                    }
                }
                case "cliff" -> {
                    if (!here.zone().sea() || here.height() > 61) continue;
                    for (int k = 0; k < 16 && eye < 0; k++) {
                        double an = k * Math.PI / 8;
                        int wall = 0;
                        boolean clear = true;
                        for (int d = 4; d < 90; d += 2) {
                            double there = h.apply(x + Math.cos(an) * d, z + Math.sin(an) * d);
                            clear &= d >= 45 || there < 62.9;
                            wall += d >= 45 && there > 88 ? 1 : 0;
                        }
                        if (clear && wall > 12) {
                            eye = 66;
                            best = an;
                        }
                    }
                }
                default -> {
                    double b = t.brine(x, z);
                    if (b > -150 || b < -230 || here.zone().sea() || here.height() > 78 || here.height() < 64) continue;
                    double most = -1e9;
                    for (int k = 0; k < 32; k++) {
                        double an = k * Math.PI / 16;
                        double out = t.brine(x + Math.cos(an) * 50, z + Math.sin(an) * 50);
                        if (out > most) {
                            most = out;
                            best = an;
                        }
                    }
                    eye = here.height() + 45;
                }
            }
            if (eye > 0 && ++found == rank) {
                DinosaursMod.LOGGER.info("SHOTS state coast {} {} at {} {} {}", kind, rank, x, eye, z);
                run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %s", x, eye, z, Math.toDegrees(Math.atan2(-Math.cos(best), Math.sin(best))), pitch));
                return;
            }
        }
        DinosaursMod.LOGGER.info("SHOTS state coast {} {} not found", kind, rank);
    }

    /** Looks for spots with open ground in front and a lot of relief behind it. */
    private static void land(MinecraftServer server, DeltaTerrain.Zone zone, int rank, double up, String pitch) {
        DeltaTerrain t = DeltaWorld.terrain(server.overworld());
        double[] pole = zone.sea() ? t.firstShore() : zone.far() ? t.firstLand(DeltaTerrain.Land.valueOf(zone.name())) : t.firstSnow();
        record Spot(double x, double y, double z, double yaw, double score) {}
        var spots = new java.util.ArrayList<Spot>();
        var random = new java.util.Random(5);
        for (int i = 0; i < 4000; i++) {
            double f = random.nextDouble() * 1.1;
            int x = (int) (pole[0] * f + random.nextInt(1600) - 800);
            int z = (int) (pole[1] * f + random.nextInt(1600) - 800);
            var here = t.sample(x, z);
            if (here.zone() != zone) {
                continue;
            }
            double eye = Math.max(63, here.height()) + up;
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                double low = 999;
                double high = 0;
                int same = 0;
                boolean open = true;
                for (int d = 8; d < 170 && open; d += 9) {
                    var there = t.sample(x + (int) (Math.cos(a) * d), z + (int) (Math.sin(a) * d));
                    open = d > 70 || there.height() < eye - 4;
                    low = Math.min(low, there.height());
                    high = Math.max(high, there.height());
                    same += there.zone() == zone ? 1 : 0;
                }
                if (open) {
                    spots.add(new Spot(x + 0.5, eye, z + 0.5, Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a))), Math.min(90, high - low) + same * 4));
                }
            }
        }
        spots.sort(java.util.Comparator.comparingDouble(Spot::score).reversed());
        var kept = new java.util.ArrayList<Spot>();
        for (Spot spot : spots) {
            if (kept.stream().allMatch(k -> Math.hypot(k.x - spot.x, k.z - spot.z) > 220)) {
                kept.add(spot);
            }
        }
        Spot s = kept.get(Math.min(rank, kept.size()) - 1);
        DinosaursMod.LOGGER.info("SHOTS state land {} {} at {} {} {}", zone, rank, s.x, s.y, s.z);
        run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %s", s.x, s.y, s.z, s.yaw, pitch));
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

    private static void crack(net.minecraft.server.MinecraftServer server, double ring) {
        var level = server.overworld();
        var terrain = DeltaWorld.terrain(level);
        var valley = terrain.nearestValley(0, 0);
        double at = 40;
        while (terrain.ring(valley, valley.x() + Math.cos(com.xdenside.dinosaurs.world.delta.DeltaTerrain.crack(valley, at)) * at, valley.z() + Math.sin(com.xdenside.dinosaurs.world.delta.DeltaTerrain.crack(valley, at)) * at) < ring) {
            at += 0.5;
        }
        double[] p = new double[4];
        for (int i = 0; i < 2; i++) {
            double d = at - i * 7;
            p[i * 2] = valley.x() + Math.cos(com.xdenside.dinosaurs.world.delta.DeltaTerrain.crack(valley, d)) * d;
            p[i * 2 + 1] = valley.z() + Math.sin(com.xdenside.dinosaurs.world.delta.DeltaTerrain.crack(valley, d)) * d;
        }
        double y = terrain.sample((int) Math.floor(p[0]), (int) Math.floor(p[1])).height();
        run(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f facing %.1f %.1f %.1f", p[0], y + 1.5, p[1], p[2], y + 3, p[3]));
        // Walk from the hut over every block a player can step on.
        var start = com.xdenside.dinosaurs.world.site.Sites.nearest(com.xdenside.dinosaurs.world.site.Site.VALLEY, terrain, 0, 0).orElseThrow().above(1);
        var seen = new java.util.HashSet<net.minecraft.core.BlockPos>();
        var next = new java.util.ArrayDeque<net.minecraft.core.BlockPos>();
        for (int up = 0; up < 4; up++) {
            next.add(start.above(up));
        }
        double far = 0;
        while (!next.isEmpty() && far < 1.6 && seen.size() < 400000) {
            var pos = next.poll();
            double here = terrain.ring(valley, pos.getX(), pos.getZ());
            if (here > 0.78) {
                far = Math.max(far, here);
            }
            for (var way : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -2; dy--) {
                    var to = pos.relative(way).above(dy);
                    if (level.hasChunkAt(to) && free(level, to) && free(level, to.above()) && (!free(level, to.below()) || !level.getFluidState(to).isEmpty()) && (dy < 1 || free(level, pos.above(2)))) {
                        if (seen.add(to)) {
                            next.add(to);
                        }
                        break;
                    }
                }
            }
        }
        DinosaursMod.LOGGER.info("SHOTS state crack: walked {} blocks, as far as ring {}", seen.size(), far);
    }

    private static boolean free(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
