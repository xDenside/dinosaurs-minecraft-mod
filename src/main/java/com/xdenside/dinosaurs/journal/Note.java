package com.xdenside.dinosaurs.journal;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import java.util.Locale;

/** The five things worth writing down about every species. */
public enum Note {
    SEEN, NEST, FRIEND, GROWN, RIDDEN;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String key(DinosaurSpecies species) {
        return species.id() + "/" + id();
    }

    private static final java.util.Set<DinosaurSpecies> BEASTS_ON_FOOT = java.util.Set.of(com.xdenside.dinosaurs.entity.dinosaur.Species.BARYONYX,
            com.xdenside.dinosaurs.entity.dinosaur.Species.PROTOCERATOPS, com.xdenside.dinosaurs.entity.dinosaur.Species.OVIRAPTOR, com.xdenside.dinosaurs.entity.dinosaur.Species.DILOPHOSAURUS,
            com.xdenside.dinosaurs.entity.dinosaur.Species.TROODON, com.xdenside.dinosaurs.entity.dinosaur.Species.MICRORAPTOR,
            com.xdenside.dinosaurs.entity.dinosaur.Species.KENTROSAURUS);

    /** Nobody rides a raptor, a compy, an Ichthyosaurus or an Archelon; the sea animals have no nests, and nobody befriends a Mosasaurus. */
    public boolean fits(DinosaurSpecies species) {
        var swims = species.behaviorClass() == com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass.SWIMMER;
        if (BEASTS_ON_FOOT.contains(species)) {      // of the swamp, badlands and canyon only the Pachycephalosaurus is ridden
            return this != RIDDEN;
        }
        if (species == com.xdenside.dinosaurs.entity.dinosaur.Species.SARCOSUCHUS || species == com.xdenside.dinosaurs.entity.dinosaur.Species.CARNOTAURUS) {     // never won, never a nest anyone finds
            return this == SEEN;
        }
        return switch (this) {
            case SEEN -> true;
            case NEST -> !swims;
            case RIDDEN -> species != com.xdenside.dinosaurs.entity.dinosaur.Species.VELOCIRAPTOR && species != com.xdenside.dinosaurs.entity.dinosaur.Species.COMPSOGNATHUS && species != com.xdenside.dinosaurs.entity.dinosaur.Species.MOSASAURUS
                    && species != com.xdenside.dinosaurs.entity.dinosaur.Species.ICHTHYOSAURUS && species != com.xdenside.dinosaurs.entity.dinosaur.Species.ARCHELON;
            default -> species != com.xdenside.dinosaurs.entity.dinosaur.Species.MOSASAURUS;
        };
    }
}
