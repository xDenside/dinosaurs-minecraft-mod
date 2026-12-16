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

    public static final DinosaurSpecies GALLIMIMUS = new DinosaurSpecies(
            "gallimimus", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            1.3F, 2.9F, 30.0, 0.25, 5.0, 32.0);

    // the Conifer Valleys
    public static final DinosaurSpecies STEGOSAURUS = new DinosaurSpecies(
            "stegosaurus", Era.JURASSIC, BehaviorClass.ARMORED_TANK,
            2.5F, 3.5F, 120.0, 0.17, 12.0, 24.0);

    public static final DinosaurSpecies ALLOSAURUS = new DinosaurSpecies(
            "allosaurus", Era.JURASSIC, BehaviorClass.APEX_PREDATOR,
            2.3F, 3.8F, 85.0, 0.27, 9.0, 40.0);

    // the Snowlands; both were dug up in Alaska
    public static final DinosaurSpecies PACHYRHINOSAURUS = new DinosaurSpecies(
            "pachyrhinosaurus", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            2.5F, 2.9F, 110.0, 0.21, 10.0, 32.0);

    public static final DinosaurSpecies NANUQSAURUS = new DinosaurSpecies(
            "nanuqsaurus", Era.CRETACEOUS, BehaviorClass.APEX_PREDATOR,
            2.1F, 3.4F, 70.0, 0.28, 8.0, 40.0);

    // the long-necked wanderer that crosses every land
    public static final DinosaurSpecies DIPLODOCUS = new DinosaurSpecies(
            "diplodocus", Era.JURASSIC, BehaviorClass.GIANT,
            3.4F, 4.6F, 300.0, 0.18, 14.0, 24.0);

    // the little thief that turns up everywhere
    public static final DinosaurSpecies COMPSOGNATHUS = new DinosaurSpecies(
            "compsognathus", Era.JURASSIC, BehaviorClass.SMALL_CRITTER,
            0.5F, 0.7F, 8.0, 0.3, 1.0, 20.0);

    // the Sea; both are marine reptiles, not dinosaurs, but nobody in the valley minds
    public static final DinosaurSpecies PLESIOSAURUS = new DinosaurSpecies(
            "plesiosaurus", Era.JURASSIC, BehaviorClass.SWIMMER,
            2.2F, 1.5F, 70.0, 0.3, 6.0, 24.0);

    public static final DinosaurSpecies MOSASAURUS = new DinosaurSpecies(
            "mosasaurus", Era.CRETACEOUS, BehaviorClass.SWIMMER,
            3.0F, 2.2F, 180.0, 0.3, 12.0, 40.0);

    // the river hunter: as much at home in the water as on land
    public static final DinosaurSpecies SPINOSAURUS = new DinosaurSpecies(
            "spinosaurus", Era.CRETACEOUS, BehaviorClass.APEX_PREDATOR,
            2.8F, 4.4F, 150.0, 0.22, 12.0, 40.0);

    // the giraffe-tall flyer that walks on its folded wings
    public static final DinosaurSpecies QUETZALCOATLUS = new DinosaurSpecies(
            "quetzalcoatlus", Era.CRETACEOUS, BehaviorClass.FLYER,
            1.6F, 1.1F, 60.0, 0.26, 7.0, 32.0);

    public static final DinosaurSpecies ICHTHYOSAURUS = new DinosaurSpecies(
            "ichthyosaurus", Era.JURASSIC, BehaviorClass.SWIMMER,
            1.4F, 1.0F, 30.0, 0.35, 3.0, 24.0);

    public static final DinosaurSpecies ARCHELON = new DinosaurSpecies(
            "archelon", Era.CRETACEOUS, BehaviorClass.SWIMMER,
            3.0F, 1.1F, 120.0, 0.15, 4.0, 20.0);

    // the river swamp, the badlands and the canyon
    /** A crocodile as long as a house; it waits at the water's edge. Not a dinosaur either. */
    public static final DinosaurSpecies SARCOSUCHUS = new DinosaurSpecies(
            "sarcosuchus", Era.CRETACEOUS, BehaviorClass.APEX_PREDATOR,
            2.4F, 1.2F, 120.0, 0.14, 12.0, 24.0);

    public static final DinosaurSpecies BARYONYX = new DinosaurSpecies(
            "baryonyx", Era.CRETACEOUS, BehaviorClass.SKIRMISHER,
            1.5F, 2.8F, 60.0, 0.26, 7.0, 24.0);

    public static final DinosaurSpecies PROTOCERATOPS = new DinosaurSpecies(
            "protoceratops", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            0.9F, 0.95F, 22.0, 0.24, 3.0, 20.0);

    public static final DinosaurSpecies OVIRAPTOR = new DinosaurSpecies(
            "oviraptor", Era.CRETACEOUS, BehaviorClass.SMALL_CRITTER,
            0.6F, 1.0F, 14.0, 0.3, 2.0, 24.0);

    public static final DinosaurSpecies DILOPHOSAURUS = new DinosaurSpecies(
            "dilophosaurus", Era.JURASSIC, BehaviorClass.SKIRMISHER,
            1.1F, 2.3F, 36.0, 0.3, 5.0, 28.0);

    public static final DinosaurSpecies PACHYCEPHALOSAURUS = new DinosaurSpecies(
            "pachycephalosaurus", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            1.2F, 2.1F, 45.0, 0.26, 3.0, 24.0);

    // the forests by night and by day, and the badlands
    /** Taller than a T. rex and eats leaves; hooks branches down with claws as long as swords. */
    public static final DinosaurSpecies THERIZINOSAURUS = new DinosaurSpecies(
            "therizinosaurus", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            2.4F, 5.4F, 160.0, 0.17, 14.0, 24.0);

    /** A small feathered night hunter with big eyes: nips, steals, and keeps out of the light. */
    public static final DinosaurSpecies TROODON = new DinosaurSpecies(
            "troodon", Era.CRETACEOUS, BehaviorClass.SMALL_CRITTER,
            0.6F, 1.0F, 12.0, 0.3, 2.0, 24.0);

    /** The horned bull of the badlands: very fast in a straight line, very bad at turning. Never won. */
    public static final DinosaurSpecies CARNOTAURUS = new DinosaurSpecies(
            "carnotaurus", Era.CRETACEOUS, BehaviorClass.SKIRMISHER,
            1.5F, 3.0F, 70.0, 0.3, 10.0, 36.0);

    // more forest kinds and the canyon pack
    /** A big plant eater with a spike for a thumb; walks on two legs or four. Rideable, two seats. */
    public static final DinosaurSpecies IGUANODON = new DinosaurSpecies(
            "iguanodon", Era.CRETACEOUS, BehaviorClass.HERD_GRAZER,
            1.8F, 3.0F, 90.0, 0.2, 8.0, 28.0);

    /** A crow-sized glider with four feathered wings: climbs trees and glides from one to the next. */
    public static final DinosaurSpecies MICRORAPTOR = new DinosaurSpecies(
            "microraptor", Era.CRETACEOUS, BehaviorClass.SMALL_CRITTER,
            0.5F, 0.5F, 6.0, 0.3, 1.0, 16.0);

    /** Bigger than a Velociraptor; packs of three or four that come at you from the sides. */
    public static final DinosaurSpecies DEINONYCHUS = new DinosaurSpecies(
            "deinonychus", Era.CRETACEOUS, BehaviorClass.PACK_HUNTER,
            1.2F, 2.3F, 40.0, 0.31, 6.0, 32.0);

    /** The Stegosaurus' small cousin: spikes down its back and a long one out of each shoulder. */
    public static final DinosaurSpecies KENTROSAURUS = new DinosaurSpecies(
            "kentrosaurus", Era.JURASSIC, BehaviorClass.ARMORED_TANK,
            1.6F, 1.8F, 60.0, 0.19, 7.0, 20.0);

    public static final List<DinosaurSpecies> ALL = List.of(TYRANNOSAURUS, TRICERATOPS, BRACHIOSAURUS, PARASAUROLOPHUS, ANKYLOSAURUS,
            VELOCIRAPTOR, PTERANODON, GALLIMIMUS, STEGOSAURUS, ALLOSAURUS, PACHYRHINOSAURUS, NANUQSAURUS, DIPLODOCUS, COMPSOGNATHUS, PLESIOSAURUS, MOSASAURUS,
            SPINOSAURUS, QUETZALCOATLUS, ICHTHYOSAURUS, ARCHELON, SARCOSUCHUS, BARYONYX, PROTOCERATOPS, OVIRAPTOR, DILOPHOSAURUS, PACHYCEPHALOSAURUS,
            THERIZINOSAURUS, TROODON, CARNOTAURUS, IGUANODON, MICRORAPTOR, DEINONYCHUS, KENTROSAURUS);

    /** Thick fur or feathers: nothing keeps a friend warmer. */
    public static boolean shaggy(DinosaurSpecies species) {
        return species == PACHYRHINOSAURUS || species == NANUQSAURUS;
    }

    private Species() {}
}
