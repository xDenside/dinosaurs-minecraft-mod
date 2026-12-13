package com.xdenside.dinosaurs.entity.dinosaur;

import java.util.List;

/**
 * The species list. Phase 0 has one placeholder theropod to prove the pipeline end to end
 * (entity, AI, model, animation, spawning in a custom world). Real species start in Phase 1.
 */
public final class Species {
    public static final DinosaurSpecies TEST_THEROPOD = new DinosaurSpecies(
            "test_theropod", Era.CRETACEOUS, BehaviorClass.RUNNER,
            1.0F, 1.7F, 20.0, 0.28, 3.0, 24.0);

    public static final List<DinosaurSpecies> ALL = List.of(TEST_THEROPOD);

    private Species() {}
}
