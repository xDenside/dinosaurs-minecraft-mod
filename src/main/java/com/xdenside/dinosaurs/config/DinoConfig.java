package com.xdenside.dinosaurs.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Gameplay toggles. Every survival extra from the design doc gets a switch here so difficulty can be tuned
 * without code changes. Phase 0 only has the switches; the systems behind them come in later phases.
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

    static { BUILDER.pop(); }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private DinoConfig() {}
}
