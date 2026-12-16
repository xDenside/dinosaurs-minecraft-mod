package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;

/**
 * How one kind of huge hunter differs from the others. Lengths are blocks of a grown one; the model in
 * {@code TyrannosaurusModel} uses the same hips and the same step.
 *
 * @param pair   hunts with its mate, and they come to each other's help
 * @param leaps  in the saddle the jump key makes it leap; otherwise it roars and everything wild runs
 * @param seats  in front of its middle, the rider's first
 * @param hips   height of the hip joint
 * @param high   seats above the hip joint
 * @param behind how far the hip joint lies behind its middle
 * @param sweep  how far a planted foot travels under the body
 * @param reach  how far away it can bite
 * @param growth how much longer than other animals it takes to grow up
 * @param pitch  1 is a T. rex
 */
public record HunterStyle(boolean pair, boolean leaps, double[] seats, double hips, double high, double behind, float walk, float gallop,
                          float sweep, double mouth, double reach, float step, double scares, float growth, float pitch, float volume,
                          Supplier<SoundEvent> ambient, Supplier<SoundEvent> roar, Supplier<SoundEvent> hurt, Supplier<SoundEvent> death) {
    private static final HunterStyle TYRANNOSAURUS = new HunterStyle(false, false, new double[] {1.03, 0.28}, 63 / 16.0, 1.1, 6 / 16.0, 0.115F, 0.215F,
            2.5F, 5, 6.2, 2.1F, 30, 1.6F, 0.95F, 2,
            ModSounds.TYRANNOSAURUS_AMBIENT, ModSounds.TYRANNOSAURUS_ROAR, ModSounds.TYRANNOSAURUS_HURT, ModSounds.TYRANNOSAURUS_DEATH);
    private static final HunterStyle ALLOSAURUS = new HunterStyle(true, false, new double[] {0.72, 0.16}, 48 / 16.0, 0.8, 4 / 16.0, 0.12F, 0.245F,
            2, 3.8, 4.8, 1.6F, 20, 1.3F, 1.05F, 1.7F,
            ModSounds.ALLOSAURUS_AMBIENT, ModSounds.ALLOSAURUS_ROAR, ModSounds.ALLOSAURUS_HURT, ModSounds.ALLOSAURUS_DEATH);
    private static final HunterStyle NANUQSAURUS = new HunterStyle(true, true, new double[] {0.72, 0.16}, 43 / 16.0, 0.72, 4 / 16.0, 0.125F, 0.25F,
            1.8F, 3.3, 4.3, 1.6F, 18, 1.3F, 1.1F, 1.6F,
            ModSounds.NANUQSAURUS_AMBIENT, ModSounds.NANUQSAURUS_ROAR, ModSounds.NANUQSAURUS_HURT, ModSounds.NANUQSAURUS_DEATH);

    private static final HunterStyle SPINOSAURUS = new HunterStyle(false, false, new double[] {1.45, 0.95}, 54 / 16.0, 1.0, 4 / 16.0, 0.105F, 0.19F,
            2.1F, 4.6, 5.4, 1.8F, 24, 1.4F, 1.0F, 1.8F,
            ModSounds.SPINOSAURUS_AMBIENT, ModSounds.SPINOSAURUS_ROAR, ModSounds.SPINOSAURUS_HURT, ModSounds.SPINOSAURUS_DEATH);

    public static HunterStyle of(DinosaurSpecies species) {
        return species == Species.ALLOSAURUS ? ALLOSAURUS : species == Species.NANUQSAURUS ? NANUQSAURUS : species == Species.SPINOSAURUS ? SPINOSAURUS : TYRANNOSAURUS;
    }
}
