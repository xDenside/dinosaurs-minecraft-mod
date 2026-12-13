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

    /** Nobody rides a raptor. */
    public boolean fits(DinosaurSpecies species) {
        return this != RIDDEN || species != com.xdenside.dinosaurs.entity.dinosaur.Species.VELOCIRAPTOR;
    }
}
