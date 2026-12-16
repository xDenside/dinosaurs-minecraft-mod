package com.xdenside.dinosaurs.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.network.JournalSync;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import com.xdenside.dinosaurs.world.site.Site;
import com.xdenside.dinosaurs.world.site.SiteLog;
import com.xdenside.dinosaurs.world.site.Sites;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The players' shared field journal: the server writes it, every change goes to everyone. */
public final class FieldJournal extends SavedData {
    private static final double SEES = 48;

    private static final Codec<FieldJournal> CODEC = RecordCodecBuilder.create(i -> i.group(
            JournalNotes.CODEC.fieldOf("notes").forGetter(FieldJournal::notes),
            Codec.STRING.listOf().fieldOf("owners").forGetter(journal -> List.copyOf(journal.owners))).apply(i, FieldJournal::new));
    private static final SavedDataType<FieldJournal> TYPE = new SavedDataType<>(DinosaursMod.id("field_journal"), () -> new FieldJournal(JournalNotes.EMPTY, List.of()), CODEC);

    private JournalNotes notes;
    /** Who has been given a copy. */
    private final Set<String> owners;

    private FieldJournal(JournalNotes notes, List<String> owners) {
        this.notes = notes;
        this.owners = new LinkedHashSet<>(owners);
    }

    public static FieldJournal of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public JournalNotes notes() {
        return notes;
    }

    /** Writes something down, unless it is there already. */
    public static void note(Player player, DinosaurSpecies species, Note note) {
        if (player.level() instanceof ServerLevel level && note.fits(species)) {
            FieldJournal journal = of(level);
            if (!journal.notes.has(species, note)) {
                journal.write(level, player, species, note);
            }
        }
    }

    private void write(ServerLevel level, Player player, DinosaurSpecies species, Note note) {
        Map<String, JournalNotes.Entry> entries = new LinkedHashMap<>(notes.entries());
        // Whoever rides one has seen one, too.
        entries.putIfAbsent(Note.SEEN.key(species), entry(level, player));
        entries.put(note.key(species), entry(level, player));
        notes = new JournalNotes(Map.copyOf(entries), notes.lair(), notes.leads());
        ServerLevel world = level.getServer().overworld();
        boolean lead = notes.lair().isEmpty() && notes.othersSeen() >= JournalNotes.KING_NEEDS && DeltaWorld.isPrehistoric(world);
        if (lead) {
            notes = new JournalNotes(notes.entries(), Sites.nearest(Site.LAIR, DeltaWorld.terrain(world), 0, 0), notes.leads());
        }
        changed(note.key(species), lead && notes.lair().isPresent());
    }

    private static JournalNotes.Entry entry(ServerLevel level, Player player) {
        return new JournalNotes.Entry(player.getGameProfile().name(), (int) (level.getOverworldClockTime() / 24000) + 1);
    }

    private void changed(String fresh, boolean lead) {
        setDirty();
        PacketDistributor.sendToAllPlayers(new JournalSync(notes, fresh, lead));
    }

    /** A place was found: from now on the book knows the way back. */
    public static void found(Player player, Site place, BlockPos at) {
        if (player.level() instanceof ServerLevel level && JournalNotes.PLACES.contains(place)) {
            FieldJournal journal = of(level);
            if (!journal.notes.has(place)) {
                journal.write(level, player, JournalNotes.key(place), place, at);
            }
        }
    }

    private void write(ServerLevel level, Player player, String key, Site place, BlockPos at) {
        Map<String, JournalNotes.Entry> entries = new LinkedHashMap<>(notes.entries());
        entries.put(key, entry(level, player));
        Map<String, BlockPos> leads = new LinkedHashMap<>(notes.leads());
        if (place != null && at != null) {
            leads.put(JournalNotes.key(place), at);
        }
        notes = new JournalNotes(Map.copyOf(entries), notes.lair(), Map.copyOf(leads));
        changed(key, false);
    }

    public static String photoKey(DinosaurSpecies species) {
        return "photo/" + species.id();
    }

    /** The first photograph of each kind goes into the book. */
    public static void photo(Player player, DinosaurSpecies species) {
        if (player.level() instanceof ServerLevel level) {
            FieldJournal journal = of(level);
            String key = photoKey(species);
            if (!journal.notes.entries().containsKey(key)) {
                journal.write(level, player, key, null, null);
            }
        }
    }

    /** The first fossil anyone brushes out, and the first skull of each kind. */
    public static void fossil(Player player, String what) {
        if (player.level() instanceof ServerLevel level) {
            FieldJournal journal = of(level);
            String key = JournalNotes.fossilKey(what);
            if (!journal.notes.entries().containsKey(key)) {
                journal.write(level, player, key, null, null);
            }
        }
    }

    /** Puts the next loose page into the book. Some of them say where another place is. Returns false when none are left. */
    public static boolean addPage(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        FieldJournal journal = of(level);
        int number = journal.notes.pages() + 1;
        if (number > JournalNotes.PAGES) {
            return false;
        }
        Site place = number == 2 ? Site.TAR_PIT : number == 3 ? Site.TITAN : number == 5 ? Site.VALLEY : null;
        if (place != null && (journal.notes.has(place) || !DeltaWorld.isPrehistoric(level))) {
            place = null;
        }
        BlockPos at = place == null ? null : Sites.nearest(place, DeltaWorld.terrain(level), player.getBlockX(), player.getBlockZ()).orElse(null);
        journal.write(level, player, JournalNotes.pageKey(number), place, at);
        return true;
    }

    /** The sketch map in the cover: which way the far lands lie, as seen from the first hill. Lands added later are drawn in too. */
    private void unfoldMap(ServerLevel level) {
        if (!notes.leads().keySet().containsAll(JournalNotes.LANDS) && DeltaWorld.isPrehistoric(level)) {
            DeltaTerrain terrain = DeltaWorld.terrain(level);
            Map<String, BlockPos> leads = new LinkedHashMap<>(notes.leads());
            leads.putIfAbsent(JournalNotes.FOREST, BlockPos.containing(terrain.firstForest()[0], 70, terrain.firstForest()[1]));
            leads.putIfAbsent(JournalNotes.SNOW, BlockPos.containing(terrain.firstSnow()[0], 70, terrain.firstSnow()[1]));
            leads.putIfAbsent(JournalNotes.SEA, BlockPos.containing(terrain.firstShore()[0], 63, terrain.firstShore()[1]));
            for (DeltaTerrain.Land land : DeltaTerrain.Land.values()) {
                double[] at = terrain.firstLandEdge(land);
                leads.putIfAbsent("land." + land.name().toLowerCase(java.util.Locale.ROOT), BlockPos.containing(at[0], 70, at[1]));
            }
            notes = new JournalNotes(notes.entries(), notes.lair(), Map.copyOf(leads));
            setDirty();
        }
    }

    private static void lookAround(ServerPlayer player, JournalNotes known) {
        ServerLevel level = player.level();
        if (level.dimension() != ServerLevel.OVERWORLD || known.places() == JournalNotes.PLACES.size() || !DeltaWorld.isPrehistoric(level)) {
            return;
        }
        DeltaTerrain terrain = DeltaWorld.terrain(level);
        int x = player.getBlockX();
        int z = player.getBlockZ();
        if (player.tickCount % 40 == 0) {
            spot(player, known, terrain);
        }
        for (Site place : JournalNotes.PLACES) {
            BlockPos at = known.has(place) ? null : Sites.around(place, terrain, x, z).orElse(null);
            if (at == null || !SiteLog.of(level).isBuilt(at)) {
                continue;
            }
            boolean here;
            if (place == Site.VALLEY) {
                DeltaTerrain.Valley valley = terrain.valleyAt(x, z);
                here = terrain.ring(valley, x, z) < 0.76 && player.getY() < 67 + valley.rise() * 0.8;
            } else {
                here = Math.hypot(at.getX() - x, at.getZ() - z) < (place == Site.TITAN ? 38 : 17) && Math.abs(player.getY() - at.getY()) < 34;
            }
            if (here) {
                found(player, place, at);
            }
        }
    }

    /** How far a place can be made out from high up. */
    public static final int SPOTS = 360;
    /** How far above the land under them someone has to be to see that far. */
    public static final int HIGH = 28;

    /**
     * From high ground, or from the back of something flying, far places can be made out: the book notes which way the
     * nearest one of each lies. Nobody else was ever here to write it down.
     */
    private static void spot(ServerPlayer player, JournalNotes known, DeltaTerrain terrain) {
        double ground = terrain.sample(player.getBlockX(), player.getBlockZ()).height();
        boolean high = player.getY() - Math.max(ground, DeltaTerrain.SEA_LEVEL) >= HIGH || player.getY() >= 150;
        if (!high || !player.level().canSeeSky(player.blockPosition().above())) {
            return;
        }
        for (Site place : JournalNotes.PLACES) {
            if (known.has(place) || known.leads().containsKey(JournalNotes.key(place))) {
                continue;
            }
            Sites.nearest(place, terrain, player.getBlockX(), player.getBlockZ())
                    .filter(at -> Math.hypot(at.getX() - player.getX(), at.getZ() - player.getZ()) < SPOTS)
                    .ifPresent(at -> {
                        of(player.level()).lead(player.level(), place, at);
                        Achievements.award(player, "eagle_eye");
                    });
        }
    }

    /** Which way a place lies, without having been there. */
    void lead(ServerLevel level, Site place, BlockPos at) {
        Map<String, BlockPos> leads = new LinkedHashMap<>(notes.leads());
        if (leads.putIfAbsent(JournalNotes.key(place), at) == null) {
            notes = new JournalNotes(notes.entries(), notes.lair(), Map.copyOf(leads));
            changed("spotted/" + place.id(), false);
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FieldJournal journal = of(player.level());
            journal.unfoldMap(player.level().getServer().overworld());
            if (journal.owners.add(player.getStringUUID())) {
                journal.setDirty();
                player.getInventory().add(new ItemStack(ModItems.FIELD_JOURNAL.get()));
            }
            PacketDistributor.sendToPlayer(player, new JournalSync(journal.notes, "", false));
        }
    }

    /** Twice a second: what is this player looking at, and what are they sitting on? */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0 || player.isSpectator()) {
            return;
        }
        if (player.getVehicle() instanceof CompanionEntity mount) {
            note(player, mount.species(), Note.RIDDEN);
        }
        JournalNotes known = of(player.level()).notes;
        if (player.tickCount % 40 == 0) {
            Achievements.sync(player, known);
        }
        lookAround(player, known);
        if (player.pick(14, 1, false) instanceof BlockHitResult hit && player.level().getBlockState(hit.getBlockPos()).getBlock() instanceof NestBlock nest) {
            note(player, nest.species(), Note.NEST);
        }
        if (Species.ALL.stream().allMatch(species -> known.has(species, Note.SEEN))) {
            return;
        }
        Vec3 eyes = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        for (DinosaurEntity dino : player.level().getEntitiesOfClass(DinosaurEntity.class, player.getBoundingBox().inflate(SEES), dino -> dino.isAlive() && !known.has(dino.species(), Note.SEEN))) {
            Vec3 to = dino.getBoundingBox().getCenter().subtract(eyes);
            if (to.normalize().dot(look) > 0.93 && (player.hasLineOfSight(dino))) {
                note(player, dino.species(), Note.SEEN);
            }
        }
    }

    /** For tests: an empty journal. */
    public void clear() {
        notes = new JournalNotes(Map.of(), Optional.empty(), Map.of());
        setDirty();
    }
}
