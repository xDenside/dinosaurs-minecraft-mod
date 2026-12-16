package com.xdenside.dinosaurs.entity.dinosaur;

/**
 * How one kind of animal carries its riders.
 *
 * @param gift   what it does on the jump and attack keys
 * @param seats  blocks in front of its middle, the rider's first
 * @param aside  a seat on each side, this far from the middle: the rider on the left, the friend on the right
 * @param high   height of a rider's seat
 * @param sway   how far the seats go up and down with each step, walking and running
 * @param rise   degrees its back tips up at the front when it runs
 * @param gather speed it gains per tick
 * @param swing  degrees per tick it turns, walking
 * @param sweep  the same at full speed
 */
public record MountStyle(Gift gift, double[] seats, double aside, double high, double sway, double rise, float walk, float gallop, float gather, float swing, float sweep) {
    public enum Gift {
        /** Jump: a charge. Attack: horns. */
        HORNS,
        /** Jump: a long leap. Attack: a call that shows every hunter around. */
        VOICE,
        /** Jump: down on its belly, armour up. Attack: the club, all the way round. */
        ARMOUR,
        /** Jump: rears up and stamps. Attack: looks for nests. */
        TOWER,
        /** Jump: a burst that leaves everything behind. Attack: a kick. */
        SPRINT,
        /** Jump: rears up on its hind legs and stamps. Attack: the whip of its tail, all round behind it. */
        WHIP
    }

    private static final MountStyle TRICERATOPS = new MountStyle(Gift.HORNS, new double[] {0.38, -0.38}, 0, 3.36, 0.06, 0, 0.095F, 0.175F, 0.0055F, 6, 3.6F);
    private static final MountStyle PARASAUROLOPHUS = new MountStyle(Gift.VOICE, new double[] {0.44, -0.32}, 0, 3.84, 0.08, 9, 0.11F, 0.27F, 0.009F, 8, 5);
    private static final MountStyle ANKYLOSAURUS = new MountStyle(Gift.ARMOUR, new double[] {0.38, -0.38}, 0, 2.95, 0.03, 0, 0.085F, 0.13F, 0.005F, 5, 4);

    private static final MountStyle BRACHIOSAURUS = new MountStyle(Gift.TOWER, new double[] {0.28, 0.28}, 0, 7.36, 0.09, 0, 0.1F, 0.155F, 0.003F, 2.6F, 2);

    private static final MountStyle GALLIMIMUS = new MountStyle(Gift.SPRINT, new double[] {0.66}, 0, 3.24, 0.07, 0, 0.12F, 0.35F, 0.012F, 9, 5.5F);

    /** Plates all along its back, so people sit in baskets on its sides. */
    private static final MountStyle STEGOSAURUS = new MountStyle(Gift.ARMOUR, new double[] {-0.1, -0.1}, 1.42, 1.9, 0.03, 0, 0.09F, 0.14F, 0.005F, 5, 4);
    private static final MountStyle PACHYRHINOSAURUS = new MountStyle(Gift.HORNS, new double[] {0.36, -0.34}, 0, 2.92, 0.06, 0, 0.1F, 0.185F, 0.006F, 6.5F, 3.8F);

    /** Two sit one behind the other far up its back; slow, steady and very hard to stop. */
    private static final MountStyle DIPLODOCUS = new MountStyle(Gift.WHIP, new double[] {0.72, -0.2}, 0, 5.85, 0.07, 0, 0.11F, 0.17F, 0.003F, 3.2F, 2.4F);

    /** One rider, low on its back; the attack key and the jump key both put its head down and charge. */
    private static final MountStyle PACHYCEPHALOSAURUS = new MountStyle(Gift.HORNS, new double[] {0.12}, 0, 2.32, 0.07, 0, 0.115F, 0.25F, 0.009F, 8, 5);

    /** One rider, high up behind the shoulders; slow, steady, and the jump key rears it up to stamp. */
    private static final MountStyle THERIZINOSAURUS = new MountStyle(Gift.TOWER, new double[] {0.35}, 0, 3.55, 0.08, 0, 0.1F, 0.17F, 0.004F, 3.6F, 2.6F);

    /** Two riders on a long saddle; the jump key rears it up to stamp, the attack key stabs with the thumb spike. */
    private static final MountStyle IGUANODON = new MountStyle(Gift.TOWER, new double[] {1.05, 0.5}, 0, 3.1, 0.07, 0, 0.1F, 0.2F, 0.006F, 6, 3.8F);

    public static MountStyle of(DinosaurSpecies species) {
        return species == Species.IGUANODON ? IGUANODON : species == Species.THERIZINOSAURUS ? THERIZINOSAURUS : species == Species.PACHYCEPHALOSAURUS ? PACHYCEPHALOSAURUS : species == Species.DIPLODOCUS ? DIPLODOCUS : species == Species.STEGOSAURUS ? STEGOSAURUS : species == Species.PACHYRHINOSAURUS ? PACHYRHINOSAURUS : species == Species.PARASAUROLOPHUS ? PARASAUROLOPHUS : species == Species.ANKYLOSAURUS ? ANKYLOSAURUS
                : species == Species.BRACHIOSAURUS ? BRACHIOSAURUS : species == Species.GALLIMIMUS ? GALLIMIMUS : TRICERATOPS;
    }

    /** The plant eaters people can ride. */
    public static boolean carries(DinosaurSpecies species) {
        return species == Species.TRICERATOPS || species == Species.PARASAUROLOPHUS || species == Species.ANKYLOSAURUS || species == Species.BRACHIOSAURUS
                || species == Species.GALLIMIMUS || species == Species.STEGOSAURUS || species == Species.PACHYRHINOSAURUS || species == Species.DIPLODOCUS
                || species == Species.PACHYCEPHALOSAURUS || species == Species.THERIZINOSAURUS || species == Species.IGUANODON;
    }
}
