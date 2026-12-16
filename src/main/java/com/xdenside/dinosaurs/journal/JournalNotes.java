package com.xdenside.dinosaurs.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.world.site.Site;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * Everything in the journal, the same for everyone in the world.
 *
 * @param entries who wrote a note first, and on which day, by {@link Note#key}
 * @param leads where somebody wrote that a place is, or where it was found, by {@link #key(Site)}
 * @param lair    the T. rex nest closest to the start; only known once all the others have been seen
 */
public record JournalNotes(Map<String, Entry> entries, Optional<BlockPos> lair, Map<String, BlockPos> leads) {
    /** The sites that have a page of their own, in the order of the book. */
    public static final List<Site> PLACES = List.of(Site.TAR_PIT, Site.TITAN, Site.VALLEY);
    /** How many loose pages there are to find. */
    public static final int PAGES = 8;

    public record Entry(String who, int day) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("who").forGetter(Entry::who), Codec.INT.fieldOf("day").forGetter(Entry::day)).apply(i, Entry::new));
    }

    public static final JournalNotes EMPTY = new JournalNotes(Map.of(), Optional.empty(), Map.of());
    public static final Codec<JournalNotes> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Entry.CODEC).fieldOf("entries").forGetter(JournalNotes::entries),
            BlockPos.CODEC.optionalFieldOf("lair").forGetter(JournalNotes::lair),
            Codec.unboundedMap(Codec.STRING, BlockPos.CODEC).optionalFieldOf("leads", Map.of()).forGetter(JournalNotes::leads)).apply(i, JournalNotes::new));

    public static String key(Site place) {
        return "place/" + place.id();
    }

    public static String pageKey(int number) {
        return "page/" + number;
    }

    public boolean has(Site place) {
        return entries.containsKey(key(place));
    }

    public int places() {
        return (int) PLACES.stream().filter(this::has).count();
    }

    /** The pages are always found in order, wherever they lay. */
    public int pages() {
        int found = 0;
        while (found < PAGES && entries.containsKey(pageKey(found + 1))) {
            found++;
        }
        return found;
    }

    public boolean has(DinosaurSpecies species, Note note) {
        return entries.containsKey(note.key(species));
    }

    public int count(DinosaurSpecies species) {
        int found = 0;
        for (Note note : Note.values()) {
            found += has(species, note) ? 1 : 0;
        }
        return found;
    }

    public static int most(DinosaurSpecies species) {
        int most = 0;
        for (Note note : Note.values()) {
            most += note.fits(species) ? 1 : 0;
        }
        return most;
    }

    /** Whoever has seen this many of the others can work out where the king nests. */
    public static final int KING_NEEDS = 8;
    /** Leads to kinds of land rather than places. */
    public static final String FOREST = "land.forest";
    public static final String SNOW = "land.snow";
    public static final String SEA = "land.sea";
    public static final String SWAMP = "land.swamp";
    public static final String BADLANDS = "land.badlands";
    public static final String CANYON = "land.canyon";
    /** Every far land the old map shows, in the order of the book. */
    public static final List<String> LANDS = List.of(FOREST, SNOW, SEA, SWAMP, BADLANDS, CANYON);
    /** The fossil skulls there are to find. */
    public static final List<String> SKULLS = List.of("tyrannosaurus", "triceratops", "spinosaurus", "velociraptor", "mosasaurus");

    public static String fossilKey(String what) {
        return "fossil/" + what;
    }

    /** The first fossil, and how many kinds of skull have been found. */
    public int fossils() {
        return (entries.containsKey(fossilKey("first")) ? 1 : 0) + (int) SKULLS.stream().filter(skull -> entries.containsKey(fossilKey(skull))).count();
    }

    /** The animals that live along the coast and out at sea. */
    public static final java.util.Set<DinosaurSpecies> SEA_ANIMALS = java.util.Set.of(Species.PLESIOSAURUS, Species.MOSASAURUS, Species.ICHTHYOSAURUS, Species.ARCHELON);

    /** Which far land an animal lives in, if it lives in one. */
    public static Optional<String> land(DinosaurSpecies species) {
        return Optional.ofNullable(species == Species.STEGOSAURUS || species == Species.ALLOSAURUS || species == Species.THERIZINOSAURUS || species == Species.TROODON
                || species == Species.IGUANODON || species == Species.MICRORAPTOR || species == Species.KENTROSAURUS ? FOREST : Species.shaggy(species) ? SNOW
                : SEA_ANIMALS.contains(species) ? SEA
                : species == Species.SARCOSUCHUS || species == Species.BARYONYX ? SWAMP
                : species == Species.PROTOCERATOPS || species == Species.OVIRAPTOR || species == Species.CARNOTAURUS ? BADLANDS
                : species == Species.DILOPHOSAURUS || species == Species.PACHYCEPHALOSAURUS || species == Species.DEINONYCHUS ? CANYON : null);
    }

    /** How many of the species other than the T. rex have been seen. */
    public int othersSeen() {
        return (int) Species.ALL.stream().filter(species -> species != Species.TYRANNOSAURUS && has(species, Note.SEEN)).count();
    }

    public boolean any(Note note) {
        return Species.ALL.stream().anyMatch(species -> has(species, note));
    }
}
