package com.xdenside.dinosaurs.world.site;

import com.xdenside.dinosaurs.world.delta.DeltaTerrain.Zone;
import java.util.Locale;
import java.util.Set;

/**
 * The places worth finding. All but the valley are built onto land that suits them, at most one in every big square;
 * the valley is part of the land itself, and its site is the shelter beside the lake.
 */
public enum Site {
    LAIR(640, 330, Set.of(Zone.JUNGLE), 16, 19, 55, 1),
    CAMP(620, 190, Set.of(Zone.FLATS, Zone.GROVE, Zone.CONIFER, Zone.SNOWFIELD), 14, 17, 34, 1),
    TAR_PIT(720, 280, Set.of(Zone.FLATS, Zone.GROVE), 15, 18, 34, 1),
    TITAN(1050, 360, Set.of(Zone.FLATS, Zone.GROVE, Zone.HIGHLANDS, Zone.BADLANDS, Zone.CANYON), 42, 40, 52, 3),
    VALLEY(0, 0, Set.of(Zone.VALLEY), 0, 14, 0, 1),
    /** Last, so that the places of the others stay where they were in older worlds. */
    DIG(560, 300, Set.of(Zone.BADLANDS, Zone.CANYON, Zone.SWAMP), 12, 15, 30, 1);

    final int square;
    /** Never this close to the start. */
    final double calm;
    final Set<Zone> zones;
    /** How far from the middle the ground has to be level. */
    final int level;
    /** Nothing tall grows this close. */
    final int clearing;
    /** No herd settles this close. */
    public final int keepOff;
    /** How many chunks around the middle must be there before it is built. */
    final int chunks;

    Site(int square, double calm, Set<Zone> zones, int level, int clearing, int keepOff, int chunks) {
        this.square = square;
        this.calm = calm;
        this.zones = zones;
        this.level = level;
        this.clearing = clearing;
        this.keepOff = keepOff;
        this.chunks = chunks;
    }

    /** The swamp lies only just above the water; a dig there stands on boards. */
    boolean wet() {
        return this == DIG;
    }

    /**
     * Places only people would leave: camps and digs. Nobody else was ever here, so they are no longer built, kept clear or
     * written down. They stay in the list so that every other place stays where it was.
     */
    public boolean gone() {
        return this == CAMP || this == DIG;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
