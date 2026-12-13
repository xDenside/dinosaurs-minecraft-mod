package com.xdenside.dinosaurs.entity.dinosaur;

/**
 * How one kind of animal carries its riders.
 *
 * @param gift   what it does on the jump and attack keys
 * @param seats  blocks in front of its middle, the rider's first
 * @param high   height of a rider's seat
 * @param sway   how far the seats go up and down with each step, walking and running
 * @param rise   degrees its back tips up at the front when it runs
 * @param gather speed it gains per tick
 * @param swing  degrees per tick it turns, walking
 * @param sweep  the same at full speed
 */
public record MountStyle(Gift gift, double[] seats, double high, double sway, double rise, float walk, float gallop, float gather, float swing, float sweep) {
    public enum Gift {
        /** Jump: a charge. Attack: horns. */
        HORNS,
        /** Jump: a long leap. Attack: a call that shows every hunter around. */
        VOICE,
        /** Jump: down on its belly, armour up. Attack: the club, all the way round. */
        ARMOUR,
        /** Jump: rears up and stamps. Attack: looks for nests. */
        TOWER
    }

    private static final MountStyle TRICERATOPS = new MountStyle(Gift.HORNS, new double[] {0.38, -0.38}, 3.36, 0.06, 0, 0.095F, 0.175F, 0.0055F, 6, 3.6F);
    private static final MountStyle PARASAUROLOPHUS = new MountStyle(Gift.VOICE, new double[] {0.44, -0.32}, 3.84, 0.08, 9, 0.11F, 0.27F, 0.009F, 8, 5);
    private static final MountStyle ANKYLOSAURUS = new MountStyle(Gift.ARMOUR, new double[] {0.38, -0.38}, 2.95, 0.03, 0, 0.085F, 0.13F, 0.005F, 5, 4);

    private static final MountStyle BRACHIOSAURUS = new MountStyle(Gift.TOWER, new double[] {0.28, 0.28}, 7.36, 0.09, 0, 0.1F, 0.155F, 0.003F, 2.6F, 2);

    public static MountStyle of(DinosaurSpecies species) {
        return species == Species.PARASAUROLOPHUS ? PARASAUROLOPHUS : species == Species.ANKYLOSAURUS ? ANKYLOSAURUS
                : species == Species.BRACHIOSAURUS ? BRACHIOSAURUS : TRICERATOPS;
    }

    /** The plant eaters people can ride. */
    public static boolean carries(DinosaurSpecies species) {
        return species == Species.TRICERATOPS || species == Species.PARASAUROLOPHUS || species == Species.ANKYLOSAURUS || species == Species.BRACHIOSAURUS;
    }
}
