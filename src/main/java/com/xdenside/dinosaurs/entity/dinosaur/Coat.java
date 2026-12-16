package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.util.RandomSource;

/**
 * The colour a dinosaur is born with: a tint laid over its species' texture. Most are the usual colour; a few in the
 * wild come out sandy, dusky or russet; only eggs laid by two tame parents ever give the rare golden, ghost and coal ones.
 */
public enum Coat {
    USUAL(0xFFFFFFFF, false),
    SANDY(0xFFF6E2B8, false),
    DUSKY(0xFFC4BCD0, false),
    RUSSET(0xFFF4C8A8, false),
    MOSSY(0xFFD4E8C0, false),
    GOLDEN(0xFFFFD86A, true),
    GHOST(0xFFD8E8FF, true),
    COAL(0xFF6C6A72, true);

    public final int tint;
    public final boolean rare;

    Coat(int tint, boolean rare) {
        this.tint = tint;
        this.rare = rare;
    }

    public static Coat of(int index) {
        return index >= 0 && index < values().length ? values()[index] : USUAL;
    }

    public String key() {
        return "coat.dinosaurs." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** A wild one: mostly the usual colour. */
    public static Coat wild(RandomSource random) {
        return random.nextInt(5) == 0 ? values()[1 + random.nextInt(4)] : USUAL;
    }

    /** A hatchling from an egg brought back in the fossil lab: one in five comes out in a rare coat. */
    public static Coat hatch(int mother, int father, boolean lab, RandomSource random) {
        return lab && random.nextInt(5) == 0 ? values()[5 + random.nextInt(3)] : hatch(mother, father, random);
    }

    /** A hatchling from two tame parents: often like one of them, sometimes something new, now and then something rare. */
    public static Coat hatch(int mother, int father, RandomSource random) {
        if (mother < 0 || father < 0) {
            return wild(random);
        }
        int roll = random.nextInt(100);
        if (roll < 6) {
            return values()[5 + random.nextInt(3)];
        }
        if (roll < 60) {
            Coat parent = of(random.nextBoolean() ? mother : father);
            return parent.rare && random.nextInt(3) > 0 ? parent : parent.rare ? USUAL : parent;
        }
        return values()[random.nextInt(5)];
    }
}
