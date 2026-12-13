package com.xdenside.dinosaurs.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Gameplay toggles. Every survival extra from the design doc gets a switch here so difficulty can be tuned
 * without code changes. Temperature works; the systems behind the other survival switches are still to come.
 */
public final class DinoConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static { BUILDER.push("survival"); }

    public static final ModConfigSpec.BooleanValue TEMPERATURE = BUILDER
            .comment("Regions and time of day have a temperature that clothing, shade and fire manage.")
            .define("temperature", true);
    public static final ModConfigSpec.BooleanValue THIRST = BUILDER
            .comment("Players need to drink.")
            .define("thirst", true);
    public static final ModConfigSpec.BooleanValue STAMINA = BUILDER
            .comment("Sprinting drains stamina.")
            .define("stamina", true);
    public static final ModConfigSpec.BooleanValue INJURIES = BUILDER
            .comment("Big bites can cause bleeding or a slowed leg.")
            .define("injuries", true);

    static { BUILDER.pop(); BUILDER.push("companions"); }

    public static final ModConfigSpec.DoubleValue HATCH_MINUTES = BUILDER
            .comment("How long an egg has to stay warm before it hatches.")
            .defineInRange("hatchMinutes", 6.0, 0.05, 600);
    public static final ModConfigSpec.DoubleValue GROW_MINUTES = BUILDER
            .comment("How long a hatchling takes to grow up by itself. Feeding it makes it faster.")
            .defineInRange("growMinutes", 25.0, 0.1, 1200);

    static { BUILDER.pop(); }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private DinoConfig() {}
}
