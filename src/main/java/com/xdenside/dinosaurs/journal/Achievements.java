package com.xdenside.dinosaurs.journal;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.world.site.Site;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * The advancement tab. Everything the shared journal knows counts for both players, so whoever was not there when the
 * Spinosaurus was first seen still gets it ticked; hatching, armour and the cart go to whoever did it. The tab itself is
 * written by tools/gen_advancements.py.
 */
public final class Achievements {
    private static final Map<String, String> LAND_BIOMES = Map.of(
            "river_swamp", "swamp", "volcanic_badlands", "badlands", "volcano_slopes", "badlands", "red_canyons", "canyon",
            "snowfields", "snow", "snow_forest", "snow", "ice_sheet", "snow", "open_sea", "sea");

    private Achievements() {}

    public static void award(ServerPlayer player, String advancement) {
        award(player, advancement, "done");
    }

    public static boolean done(ServerPlayer player, String advancement) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(DinosaursMod.id(advancement));
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    public static void award(ServerPlayer player, String advancement, String criterion) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(DinosaursMod.id(advancement));
        if (holder != null && !player.getAdvancements().getOrStartProgress(holder).isDone()) {
            player.getAdvancements().award(holder, criterion);
        }
    }

    /** Every couple of seconds: what the book says, and which land this player stands in. */
    public static void sync(ServerPlayer player, JournalNotes notes) {
        award(player, "field_notes");
        for (var species : Species.ALL) {
            if (notes.has(species, Note.SEEN)) {
                award(player, "first_sighting");
                award(player, "field_guide", species.id());
            }
            if (Note.FRIEND.fits(species) && notes.has(species, Note.FRIEND)) {
                award(player, "new_friend");
                award(player, "whole_menagerie", species.id());
            }
            if (notes.has(species, Note.RIDDEN)) {
                award(player, "saddle_up");
            }
        }
        if (notes.entries().containsKey(JournalNotes.fossilKey("first"))) {
            award(player, "first_fossil");
        }
        for (String skull : JournalNotes.SKULLS) {
            if (notes.entries().containsKey(JournalNotes.fossilKey(skull))) {
                award(player, "skull_collector", skull);
            }
        }
        long photos = notes.entries().keySet().stream().filter(key -> key.startsWith("photo/")).count();
        if (photos > 0) {
            award(player, "say_cheese");
        }
        if (photos >= 10) {
            award(player, "photo_album");
        }
        if (notes.has(Site.TITAN)) {
            award(player, "the_titan");
        }
        if (notes.has(Site.VALLEY)) {
            award(player, "hidden_valley");
        }
        player.level().getBiome(player.blockPosition()).unwrapKey().ifPresent(biome -> {
            String land = biome.identifier().getNamespace().equals(DinosaursMod.MOD_ID) ? LAND_BIOMES.get(biome.identifier().getPath()) : null;
            if (land != null) {
                award(player, "far_lands", land);
            }
        });
    }
}
