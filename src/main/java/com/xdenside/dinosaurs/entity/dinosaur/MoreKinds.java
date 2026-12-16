package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The Iguanodon, the Microraptor, the Deinonychus and the Kentrosaurus, which each have a class of their own. */
public final class MoreKinds {
    private MoreKinds() {}

    /** The entity for one of them, or null for every other kind. */
    public static @Nullable DinosaurEntity create(EntityType<DinosaurEntity> type, Level level, DinosaurSpecies species) {
        if (species == Species.IGUANODON) {
            return new IguanodonEntity(type, level);
        }
        if (species == Species.MICRORAPTOR) {
            return new MicroraptorEntity(type, level);
        }
        if (species == Species.DEINONYCHUS) {
            return new DeinonychusEntity(type, level);
        }
        return species == Species.KENTROSAURUS ? new KentrosaurusEntity(type, level) : null;
    }
}
