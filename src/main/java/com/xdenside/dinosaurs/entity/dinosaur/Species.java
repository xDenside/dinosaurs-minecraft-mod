package com.xdenside.dinosaurs.entity.dinosaur;

import java.util.List;

/** The species list: everything generated per species (entity type, attributes, spawn egg) starts here. */
public final class Species {
    public static final DinosaurSpecies TYRANNOSAURUS = new DinosaurSpecies(
            "tyrannosaurus", Era.CRETACEOUS, BehaviorClass.APEX_PREDATOR,
            3.2F, 4.8F, 160.0, 0.25, 14.0, 48.0);

    public static final DinosaurSpecies TRICERATOPS = new DinosaurSpecies(
            "triceratops", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            2.7F, 3.0F, 120.0, 0.22, 11.0, 32.0);

    public static final DinosaurSpecies BRACHIOSAURUS = new DinosaurSpecies(
            "brachiosaurus", Era.JURASSIC, BehaviorClass.GIANT,
            4.2F, 7.6F, 400.0, 0.17, 16.0, 24.0);

    public static final DinosaurSpecies PARASAUROLOPHUS = new DinosaurSpecies(
            "parasaurolophus", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            1.9F, 3.1F, 50.0, 0.23, 4.0, 32.0);

    public static final DinosaurSpecies ANKYLOSAURUS = new DinosaurSpecies(
            "ankylosaurus", Era.CRETACEOUS, BehaviorClass.ARMORED_TANK,
            2.6F, 2.4F, 130.0, 0.16, 13.0, 24.0);

    public static final DinosaurSpecies VELOCIRAPTOR = new DinosaurSpecies(
            "velociraptor", Era.CRETACEOUS, BehaviorClass.PACK_HUNTER,
            1.0F, 1.9F, 26.0, 0.30, 4.0, 32.0);

    public static final DinosaurSpecies PTERANODON = new DinosaurSpecies(
            "pteranodon", Era.CRETACEOUS, BehaviorClass.FLYER,
            1.6F, 0.9F, 18.0, 0.24, 4.0, 24.0);

    public static final List<DinosaurSpecies> ALL = List.of(TYRANNOSAURUS, TRICERATOPS, BRACHIOSAURUS, PARASAUROLOPHUS, ANKYLOSAURUS,
            VELOCIRAPTOR, PTERANODON);

    private Species() {}
}
