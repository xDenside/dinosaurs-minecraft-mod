package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain.Zone;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Far-off calls: every two to four minutes or so a player out in the open hears an animal call from somewhere 80 to 160 blocks
 * away, quiet and low, from the kind that lives over there. Players close together hear the same call from the same place.
 * Never in a cave, never outside the prehistoric lands, and not while a big hunter is close: then the land holds its breath.
 */
public final class FarCalls {
    /** Shortest and longest wait between two calls for one player. */
    public static final int LEAST = 2400;
    public static final int MOST = 4800;
    private static final int EVERY = 20;
    /** How far away the caller is. */
    public static final double NEAR = 80;
    public static final double FAR = 160;
    /** Players this close to the one who hears it hear it too. */
    private static final double TOGETHER = 96;
    /** A wild big hunter this close and nobody calls. */
    public static final double HUSH = 48;
    /** The sound is played this far from the listener, in the caller's direction, this loud: about a fifth of full. */
    private static final double EMITTER = 9;
    private static final float VOLUME = 0.5F;

    public record Call(Holder<SoundEvent> sound, float pitch) {}

    private static Call call(Holder<SoundEvent> sound, float pitch) {
        return new Call(sound, pitch);
    }

    private static final List<Call> PLAINS = List.of(call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F), call(ModSounds.BRACHIOSAURUS_AMBIENT, 0.8F),
            call(ModSounds.TRICERATOPS_AMBIENT, 0.8F), call(ModSounds.DIPLODOCUS_AMBIENT, 0.8F), call(ModSounds.PARASAUROLOPHUS_AMBIENT, 0.8F));
    private static final Map<Zone, List<Call>> CALLS = new EnumMap<>(Map.ofEntries(
            Map.entry(Zone.RIVER, List.of(call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F), call(ModSounds.BRACHIOSAURUS_AMBIENT, 0.8F), call(ModSounds.SPINOSAURUS_AMBIENT, 0.75F))),
            Map.entry(Zone.FLATS, List.of(call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F), call(ModSounds.BRACHIOSAURUS_AMBIENT, 0.8F), call(ModSounds.TRICERATOPS_AMBIENT, 0.8F),
                    call(ModSounds.DIPLODOCUS_AMBIENT, 0.8F), call(ModSounds.GALLIMIMUS_AMBIENT, 0.75F), call(ModSounds.TYRANNOSAURUS_ROAR, 0.7F))),
            Map.entry(Zone.GROVE, List.of(call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F), call(ModSounds.PARASAUROLOPHUS_AMBIENT, 0.8F), call(ModSounds.TRICERATOPS_AMBIENT, 0.8F),
                    call(ModSounds.VELOCIRAPTOR_CALL, 0.75F), call(ModSounds.DIPLODOCUS_AMBIENT, 0.8F))),
            Map.entry(Zone.JUNGLE, List.of(call(ModSounds.VELOCIRAPTOR_CALL, 0.75F), call(ModSounds.TYRANNOSAURUS_ROAR, 0.7F), call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F))),
            Map.entry(Zone.VOLCANO, List.of(call(ModSounds.ANKYLOSAURUS_AMBIENT, 0.75F), call(ModSounds.PTERANODON_AMBIENT, 0.75F))),
            Map.entry(Zone.TOWERS, List.of(call(ModSounds.PTERANODON_AMBIENT, 0.75F), call(ModSounds.VELOCIRAPTOR_CALL, 0.75F))),
            Map.entry(Zone.HIGHLANDS, List.of(call(ModSounds.BRACHIOSAURUS_AMBIENT, 0.8F), call(ModSounds.DIPLODOCUS_AMBIENT, 0.8F), call(ModSounds.PTERANODON_AMBIENT, 0.75F),
                    call(ModSounds.QUETZALCOATLUS_AMBIENT, 0.75F))),
            Map.entry(Zone.VALLEY, List.of(call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F), call(ModSounds.TRICERATOPS_AMBIENT, 0.8F), call(ModSounds.BRACHIOSAURUS_AMBIENT, 0.8F))),
            Map.entry(Zone.CONIFER, List.of(call(ModSounds.STEGOSAURUS_AMBIENT, 0.8F), call(ModSounds.ALLOSAURUS_ROAR, 0.7F), call(ModSounds.DIPLODOCUS_AMBIENT, 0.8F),
                    call(ModSounds.BRACHIOSAURUS_AMBIENT, 0.8F))),
            Map.entry(Zone.PEAKS, List.of(call(ModSounds.PTERANODON_AMBIENT, 0.75F), call(ModSounds.ALLOSAURUS_ROAR, 0.7F))),
            Map.entry(Zone.LAKE, List.of(call(ModSounds.PTERANODON_AMBIENT, 0.75F), call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F))),
            Map.entry(Zone.SNOWFIELD, List.of(call(ModSounds.PACHYRHINOSAURUS_AMBIENT, 0.8F), call(ModSounds.NANUQSAURUS_ROAR, 0.7F))),
            Map.entry(Zone.SNOW_WOOD, List.of(call(ModSounds.PACHYRHINOSAURUS_AMBIENT, 0.8F), call(ModSounds.NANUQSAURUS_ROAR, 0.7F))),
            Map.entry(Zone.GLACIER, List.of(call(ModSounds.NANUQSAURUS_ROAR, 0.7F))),
            Map.entry(Zone.COAST, List.of(call(ModSounds.PTERANODON_AMBIENT, 0.75F), call(ModSounds.PLESIOSAURUS_AMBIENT, 0.75F), call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F))),
            Map.entry(Zone.SEA, List.of(call(ModSounds.PLESIOSAURUS_AMBIENT, 0.75F), call(ModSounds.ICHTHYOSAURUS_AMBIENT, 0.75F), call(ModSounds.MOSASAURUS_AMBIENT, 0.7F))),
            Map.entry(Zone.SWAMP, List.of(call(ModSounds.SPINOSAURUS_AMBIENT, 0.75F), call(ModSounds.PARASAUROLOPHUS_WARN, 0.8F), call(ModSounds.BARYONYX_AMBIENT, 0.75F),
                    call(ModSounds.SARCOSUCHUS_AMBIENT, 0.75F))),
            Map.entry(Zone.BADLANDS, List.of(call(ModSounds.PROTOCERATOPS_AMBIENT, 0.8F), call(ModSounds.ANKYLOSAURUS_AMBIENT, 0.75F), call(ModSounds.QUETZALCOATLUS_AMBIENT, 0.75F))),
            Map.entry(Zone.CANYON, List.of(call(ModSounds.PACHYCEPHALOSAURUS_AMBIENT, 0.8F), call(ModSounds.GALLIMIMUS_AMBIENT, 0.75F), call(ModSounds.DILOPHOSAURUS_WARN, 0.75F)))));

    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private FarCalls() {}

    /** What may call from a place in this zone. */
    public static List<Call> callers(Zone zone) {
        return CALLS.getOrDefault(zone, PLAINS);
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % EVERY != 3 || level.dimension() != ServerLevel.OVERWORLD
                || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            Long next = NEXT.get(player.getUUID());
            if (next == null || next > now + MOST) {      // a new player, or the clock was turned back
                NEXT.put(player.getUUID(), now + wait(level.getRandom()));
            } else if (now >= next) {
                if (!call(level, player, false)) {
                    NEXT.put(player.getUUID(), now + 400 + level.getRandom().nextInt(400));      // try a little later
                }
            }
        }
    }

    private static int wait(RandomSource random) {
        return LEAST + random.nextInt(MOST - LEAST);
    }

    /** Whether this player may hear a far call now: out in the open in the prehistoric lands, nothing big hunting close by. */
    public static boolean listens(ServerLevel level, net.minecraft.world.entity.player.Player player) {
        if (player.isSpectator() || !DeltaWorld.isPrehistoric(level) || level.dimension() != ServerLevel.OVERWORLD) {
            return false;
        }
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        DeltaTerrain.Sample ground = DeltaWorld.terrain(level).sample(eye.getX(), eye.getZ());
        if (level.getBrightness(LightLayer.SKY, eye) < 8 || player.getY() < ground.height() - 10) {
            return false;
        }
        return level.getEntitiesOfClass(ApexPredatorEntity.class, player.getBoundingBox().inflate(HUSH, 20, HUSH), apex -> apex.isAlive() && !apex.isTame()).isEmpty();
    }

    /** One call for this player and everyone close to them; with force it comes whatever the place. False if nobody may hear it. */
    public static boolean call(ServerLevel level, ServerPlayer player, boolean force) {
        RandomSource random = level.getRandom();
        long now = level.getGameTime();
        if (!force && !listens(level, player)) {
            return false;
        }
        double angle = random.nextDouble() * Math.PI * 2;
        double far = NEAR + random.nextDouble() * (FAR - NEAR);
        Vec3 from = player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
        Zone zone = DeltaWorld.isPrehistoric(level) ? DeltaWorld.terrain(level).sample((int) from.x, (int) from.z).zone() : Zone.FLATS;
        List<Call> calls = callers(zone);
        Call call = calls.get(random.nextInt(calls.size()));
        float pitch = call.pitch() * (0.94F + random.nextFloat() * 0.1F);
        long seed = random.nextLong();
        int heard = 0;
        for (ServerPlayer other : level.players()) {
            if (other != player && (other.distanceTo(player) > TOGETHER || !listens(level, other))) {
                continue;
            }
            Vec3 to = from.subtract(other.position()).multiply(1, 0, 1).normalize();
            Vec3 at = other.getEyePosition().add(to.scale(EMITTER)).add(0, 2, 0);
            other.connection.send(new ClientboundSoundPacket(call.sound(), SoundSource.AMBIENT, at.x, at.y, at.z, VOLUME, pitch, seed));
            NEXT.put(other.getUUID(), now + wait(random));
            heard++;
        }
        com.xdenside.dinosaurs.DinosaursMod.LOGGER.debug("Far call from {} {} ({}), heard by {}", (int) from.x, (int) from.z, zone, heard);
        return heard > 0;
    }
}
