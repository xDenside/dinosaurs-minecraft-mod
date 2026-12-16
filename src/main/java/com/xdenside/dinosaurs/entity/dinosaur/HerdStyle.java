package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/**
 * How one kind of plant eater differs from the others: what it does about danger, how it walks and what it sounds like.
 *
 * @param reachWalk  pixels a planted foot sweeps ahead of and behind its joint, walking
 * @param reachRun   the same, running
 * @param stepWalk   strength of a footfall, 0 to 1
 * @param mouth      blocks from its middle to its lowered mouth
 * @param volume     above 1 it carries further: 16 blocks for each 1
 * @param interval   ticks between the calls of a whole herd, roughly
 */
public record HerdStyle(Temper temper, float reachWalk, float reachRun, float stepWalk, float stepRun, double mouth,
                        Supplier<SoundEvent> ambient, @Nullable Supplier<SoundEvent> warn, Supplier<SoundEvent> hurt, Supplier<SoundEvent> death,
                        float volume, int interval) {
    public enum Temper {
        /** Warns, charges and gores, shoulder to shoulder. */
        FIGHTS,
        /** One look-out honks and the whole herd runs. */
        FLEES,
        /** Stands its ground, turns its tail and swings the club. */
        SWINGS,
        /** Too big to care, until something hurts it. */
        IGNORES,
        /** Too big to care as well, but what hurts it gets the tail: a whip as long as a house. */
        WHIPS
    }

    /** Turns its back on trouble and hits it with the tail. */
    public boolean swings() {
        return temper == Temper.SWINGS || temper == Temper.WHIPS;
    }

    /** So big that it walks through leaves and over small things, and eats from treetops. */
    public boolean giant() {
        return temper == Temper.IGNORES || temper == Temper.WHIPS;
    }

    /** How far the tail reaches from its middle, in blocks. */
    public double tailReach() {
        return temper == Temper.WHIPS ? 9.5 : this == KENTROSAURUS ? 3.6 : 5.2;
    }

    /** A herd that never settles: it walks on across the land, a few blocks a minute. */
    public boolean wanders() {
        return this == DIPLODOCUS;
    }

    private static final HerdStyle TRICERATOPS = new HerdStyle(Temper.FIGHTS, 11, 16, 0.07F, 0.4F, 3.1,
            ModSounds.TRICERATOPS_AMBIENT, ModSounds.TRICERATOPS_WARN, ModSounds.TRICERATOPS_HURT, ModSounds.TRICERATOPS_DEATH, 1.4F, 360);
    private static final HerdStyle PARASAUROLOPHUS = new HerdStyle(Temper.FLEES, 12, 21, 0.03F, 0.16F, 3.0,
            ModSounds.PARASAUROLOPHUS_AMBIENT, ModSounds.PARASAUROLOPHUS_WARN, ModSounds.PARASAUROLOPHUS_HURT, ModSounds.PARASAUROLOPHUS_DEATH, 2.4F, 440);
    private static final HerdStyle ANKYLOSAURUS = new HerdStyle(Temper.SWINGS, 7, 10, 0.05F, 0.2F, 2.6,
            ModSounds.ANKYLOSAURUS_AMBIENT, ModSounds.ANKYLOSAURUS_WARN, ModSounds.ANKYLOSAURUS_HURT, ModSounds.ANKYLOSAURUS_DEATH, 1.2F, 420);
    private static final HerdStyle BRACHIOSAURUS = new HerdStyle(Temper.IGNORES, 21, 26, 0.34F, 0.6F, 10,
            ModSounds.BRACHIOSAURUS_AMBIENT, null, ModSounds.BRACHIOSAURUS_HURT, ModSounds.BRACHIOSAURUS_DEATH, 5.5F, 700);

    private static final HerdStyle DIPLODOCUS = new HerdStyle(Temper.WHIPS, 16, 21, 0.26F, 0.5F, 8.6,
            ModSounds.DIPLODOCUS_AMBIENT, null, ModSounds.DIPLODOCUS_HURT, ModSounds.DIPLODOCUS_DEATH, 4.0F, 760);

    private static final HerdStyle GALLIMIMUS = new HerdStyle(Temper.FLEES, 15, 15, 0.005F, 0.06F, 2.4,
            ModSounds.GALLIMIMUS_AMBIENT, ModSounds.GALLIMIMUS_WARN, ModSounds.GALLIMIMUS_HURT, ModSounds.GALLIMIMUS_DEATH, 1.2F, 520);

    private static final HerdStyle STEGOSAURUS = new HerdStyle(Temper.SWINGS, 8, 10, 0.05F, 0.2F, 2.8,
            ModSounds.STEGOSAURUS_AMBIENT, ModSounds.STEGOSAURUS_WARN, ModSounds.STEGOSAURUS_HURT, ModSounds.STEGOSAURUS_DEATH, 1.2F, 440);
    private static final HerdStyle PACHYRHINOSAURUS = new HerdStyle(Temper.FIGHTS, 10, 14, 0.06F, 0.34F, 3.0,
            ModSounds.PACHYRHINOSAURUS_AMBIENT, ModSounds.PACHYRHINOSAURUS_WARN, ModSounds.PACHYRHINOSAURUS_HURT, ModSounds.PACHYRHINOSAURUS_DEATH, 1.4F, 400);

    private static final HerdStyle COMPSOGNATHUS = new HerdStyle(Temper.FLEES, 7, 7, 0, 0, 0.6,
            ModSounds.COMPSOGNATHUS_AMBIENT, ModSounds.COMPSOGNATHUS_WARN, ModSounds.COMPSOGNATHUS_HURT, ModSounds.COMPSOGNATHUS_DEATH, 0.5F, 700);

    // the badlands and the canyon. Built at twice their size, so the reach is half what the model script says.
    private static final HerdStyle PROTOCERATOPS = new HerdStyle(Temper.FIGHTS, 2.5F, 3.5F, 0, 0, 0.7,
            ModSounds.PROTOCERATOPS_AMBIENT, ModSounds.PROTOCERATOPS_WARN, ModSounds.PROTOCERATOPS_HURT, ModSounds.PROTOCERATOPS_DEATH, 0.6F, 520);
    private static final HerdStyle OVIRAPTOR = new HerdStyle(Temper.FLEES, 4, 4, 0, 0, 0.8,
            ModSounds.OVIRAPTOR_AMBIENT, ModSounds.OVIRAPTOR_WARN, ModSounds.OVIRAPTOR_HURT, ModSounds.OVIRAPTOR_DEATH, 0.6F, 640);
    private static final HerdStyle PACHYCEPHALOSAURUS = new HerdStyle(Temper.FIGHTS, 10, 10, 0.02F, 0.1F, 1.9,
            ModSounds.PACHYCEPHALOSAURUS_AMBIENT, ModSounds.PACHYCEPHALOSAURUS_WARN, ModSounds.PACHYCEPHALOSAURUS_HURT, ModSounds.PACHYCEPHALOSAURUS_DEATH, 0.8F, 560);

    // the forests: a feathered giant that browses treetops, and a little night thief (built at twice its size)
    private static final HerdStyle THERIZINOSAURUS = new HerdStyle(Temper.FIGHTS, 14, 14, 0.12F, 0.35F, 4.4,
            ModSounds.STEGOSAURUS_AMBIENT, ModSounds.STEGOSAURUS_WARN, ModSounds.STEGOSAURUS_HURT, ModSounds.STEGOSAURUS_DEATH, 1.0F, 620);
    private static final HerdStyle TROODON = new HerdStyle(Temper.FLEES, 4, 4, 0, 0, 0.8,
            ModSounds.OVIRAPTOR_AMBIENT, ModSounds.OVIRAPTOR_WARN, ModSounds.OVIRAPTOR_HURT, ModSounds.OVIRAPTOR_DEATH, 0.4F, 900);

    // more forest kinds: a big plant eater with thumb spikes, a little glider (built at twice its size), a spiky small stegosaur
    private static final HerdStyle IGUANODON = new HerdStyle(Temper.FIGHTS, 12, 15, 0.06F, 0.3F, 3.4,
            ModSounds.PARASAUROLOPHUS_AMBIENT, ModSounds.PARASAUROLOPHUS_WARN, ModSounds.PARASAUROLOPHUS_HURT, ModSounds.PARASAUROLOPHUS_DEATH, 1.0F, 640);
    private static final HerdStyle MICRORAPTOR = new HerdStyle(Temper.FLEES, 3, 3, 0, 0, 0.5,
            ModSounds.COMPSOGNATHUS_AMBIENT, ModSounds.COMPSOGNATHUS_WARN, ModSounds.COMPSOGNATHUS_HURT, ModSounds.COMPSOGNATHUS_DEATH, 0.3F, 900);
    private static final HerdStyle KENTROSAURUS = new HerdStyle(Temper.SWINGS, 5, 7, 0.02F, 0.1F, 1.7,
            ModSounds.STEGOSAURUS_AMBIENT, ModSounds.STEGOSAURUS_WARN, ModSounds.STEGOSAURUS_HURT, ModSounds.STEGOSAURUS_DEATH, 0.8F, 560);

    /** Runs on two legs, and the whole flock turns as one. */
    public boolean runner() {
        return this == GALLIMIMUS;
    }

    /** Walks on two legs. */
    public boolean biped() {
        return this == GALLIMIMUS || this == COMPSOGNATHUS || this == OVIRAPTOR || this == PACHYCEPHALOSAURUS || this == THERIZINOSAURUS || this == TROODON || this == IGUANODON || this == MICRORAPTOR;
    }

    public static HerdStyle of(DinosaurSpecies species) {
        if (species == Species.IGUANODON) {
            return IGUANODON;
        }
        if (species == Species.MICRORAPTOR) {
            return MICRORAPTOR;
        }
        if (species == Species.KENTROSAURUS) {
            return KENTROSAURUS;
        }
        if (species == Species.THERIZINOSAURUS) {
            return THERIZINOSAURUS;
        }
        if (species == Species.TROODON) {
            return TROODON;
        }
        if (species == Species.PROTOCERATOPS) {
            return PROTOCERATOPS;
        }
        if (species == Species.OVIRAPTOR) {
            return OVIRAPTOR;
        }
        if (species == Species.PACHYCEPHALOSAURUS) {
            return PACHYCEPHALOSAURUS;
        }
        if (species == Species.COMPSOGNATHUS) {
            return COMPSOGNATHUS;
        }
        if (species == Species.DIPLODOCUS) {
            return DIPLODOCUS;
        }
        if (species == Species.STEGOSAURUS) {
            return STEGOSAURUS;
        }
        if (species == Species.PACHYRHINOSAURUS) {
            return PACHYRHINOSAURUS;
        }
        if (species == Species.GALLIMIMUS) {
            return GALLIMIMUS;
        }
        if (species == Species.BRACHIOSAURUS) {
            return BRACHIOSAURUS;
        }
        if (species == Species.PARASAUROLOPHUS) {
            return PARASAUROLOPHUS;
        }
        return species == Species.ANKYLOSAURUS ? ANKYLOSAURUS : TRICERATOPS;
    }
}
