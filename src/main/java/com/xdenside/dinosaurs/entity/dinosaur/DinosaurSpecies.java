package com.xdenside.dinosaurs.entity.dinosaur;

/**
 * Everything that makes one species different from another, in one place.
 * Adding a species = one new constant in {@link Species} + a model, texture and renderer line.
 *
 * @param id             registry path, e.g. "triceratops"
 * @param era            which era's palette it belongs to
 * @param behaviorClass  shared core behavior
 * @param width          hitbox width in blocks (adult)
 * @param height         hitbox height in blocks (adult)
 * @param maxHealth      half-hearts
 * @param movementSpeed  vanilla movement speed attribute (players walk at about 0.1, pigs 0.25)
 * @param attackDamage   half-hearts per bite or hit
 * @param followRange    how far it notices things, in blocks
 */
public record DinosaurSpecies(
        String id,
        Era era,
        BehaviorClass behaviorClass,
        float width,
        float height,
        double maxHealth,
        double movementSpeed,
        double attackDamage,
        double followRange) {
}
