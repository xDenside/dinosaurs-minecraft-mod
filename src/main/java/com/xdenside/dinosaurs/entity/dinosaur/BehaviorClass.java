package com.xdenside.dinosaurs.entity.dinosaur;

/**
 * Every dinosaur belongs to exactly one behavior class (see the design doc, "Behavior classes").
 * Each species is a noticeable variation on its class: same core goals, its own numbers and quirks.
 */
public enum BehaviorClass {
    /** Patrols a territory, stalks, roars, charges. T. rex, Allosaurus, Spinosaurus. */
    APEX_PREDATOR(true),
    /** Coordinated packs that circle and flank. Velociraptor, Coelophysis, Herrerasaurus. */
    PACK_HUNTER(true),
    /** Herds, protects young, flees or stampedes. Triceratops, Parasaurolophus, Plateosaurus. */
    HERD_GRAZER(false),
    /** Slow, ignores most threats, retaliates hard. Ankylosaurus, Stegosaurus. */
    ARMORED_TANK(false),
    /** Huge and mostly peaceful, shakes the ground. Brachiosaurus, Diplodocus. */
    GIANT(false),
    /** Mid-size, opportunistic, hit and run. Dilophosaurus, Ceratosaurus, Pachycephalosaurus. */
    SKIRMISHER(true),
    /** Fast flocks that flee first. Gallimimus, Eoraptor. */
    RUNNER(false),
    /** Tiny, curious, sometimes a pest. Compsognathus. */
    SMALL_CRITTER(false),
    /** Soars, perches, dives. Pteranodon, Pterodactylus, Quetzalcoatlus. */
    FLYER(true),
    /** Patrols water, surfaces, dives. Mosasaurus, Plesiosaurus, Ichthyosaurus. */
    SWIMMER(true);

    private final boolean hunts;

    BehaviorClass(boolean hunts) {
        this.hunts = hunts;
    }

    /** Whether this class actively hunts other creatures (and players). */
    public boolean hunts() {
        return hunts;
    }
}
