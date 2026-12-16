package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The animals of the river swamp, the badlands and the canyon, which each have a class of their own. */
public final class Beasts {
    private Beasts() {}

    /** The entity for one of them, or null for every other kind. */
    public static @Nullable DinosaurEntity create(EntityType<DinosaurEntity> type, Level level, DinosaurSpecies species) {
        DinosaurEntity more = MoreKinds.create(type, level, species);
        if (more != null) {
            return more;
        }
        if (species == Species.SARCOSUCHUS) {
            return new SarcosuchusEntity(type, level);
        }
        if (species == Species.BARYONYX) {
            return new BaryonyxEntity(type, level);
        }
        if (species == Species.PROTOCERATOPS) {
            return new ProtoceratopsEntity(type, level);
        }
        if (species == Species.OVIRAPTOR) {
            return new OviraptorEntity(type, level);
        }
        if (species == Species.DILOPHOSAURUS) {
            return new DilophosaurusEntity(type, level);
        }
        if (species == Species.THERIZINOSAURUS) {
            return new TherizinosaurusEntity(type, level);
        }
        if (species == Species.TROODON) {
            return new TroodonEntity(type, level);
        }
        if (species == Species.CARNOTAURUS) {
            return new CarnotaurusEntity(type, level);
        }
        return species == Species.PACHYCEPHALOSAURUS ? new PachycephalosaurusEntity(type, level) : null;
    }
}
