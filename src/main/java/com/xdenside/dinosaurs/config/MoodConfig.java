package com.xdenside.dinosaurs.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Each player's own picture settings (a client config): the weather moods can be switched off on a slow computer. */
public final class MoodConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static { BUILDER.push("ambience"); }

    public static final ModConfigSpec.BooleanValue WEATHER_MOODS = BUILDER
            .comment("Morning valley fog, heat shimmer and dust devils in the hot lands, falling ginkgo leaves and dripping jungle leaves after rain.")
            .define("weatherMoods", true);

    static { BUILDER.pop(); }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private MoodConfig() {}

    public static boolean moods() {
        return !SPEC.isLoaded() || WEATHER_MOODS.get();
    }
}
