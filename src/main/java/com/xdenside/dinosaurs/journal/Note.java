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

    /** Nobody rides a raptor or a compy; the sea animals have no nests, and nobody befriends a Mosasaurus. */
    public boolean fits(DinosaurSpecies species) {
        var swims = species.behaviorClass() == com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass.SWIMMER;
        return switch (this) {
            case SEEN -> true;
            case NEST -> !swims;
            case RIDDEN -> species != com.xdenside.dinosaurs.entity.dinosaur.Species.VELOCIRAPTOR && species != com.xdenside.dinosaurs.entity.dinosaur.Species.COMPSOGNATHUS && species != com.xdenside.dinosaurs.entity.dinosaur.Species.MOSASAURUS;
            default -> species != com.xdenside.dinosaurs.entity.dinosaur.Species.MOSASAURUS;
        };
    }
}
