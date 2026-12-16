package com.xdenside.dinosaurs.client.journal;

import com.mojang.blaze3d.platform.InputConstants;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.journal.JournalItem;
import com.xdenside.dinosaurs.journal.JournalNotes;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.network.JournalSync;
import com.xdenside.dinosaurs.world.site.Site;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** This player's copy of the journal, and the key that opens it. */
public final class JournalClient {
    static final KeyMapping KEY = new KeyMapping("key.dinosaurs.journal", InputConstants.KEY_J, KeyMapping.Category.INVENTORY);

    static JournalNotes notes = JournalNotes.EMPTY;

    private JournalClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(KEY));
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, event -> event.register(JournalSync.TYPE, (payload, context) -> receive(payload)));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            while (KEY.consumeClick()) {
                open();
            }
        });
        JournalItem.opener = JournalClient::open;
    }

    public static void open() {
        Minecraft.getInstance().gui.setScreen(new JournalScreen());
    }

    private static void receive(JournalSync payload) {
        notes = payload.notes();
        for (DinosaurSpecies species : Species.ALL) {
            for (Note note : Note.values()) {
                if (note.key(species).equals(payload.fresh())) {
                    JournalScreen.turnTo(species);
                    Minecraft.getInstance().gui.toastManager().addToast(new JournalToast(Component.translatable("entity.dinosaurs." + species.id()), Component.translatable("journal.dinosaurs.note." + note.id())));
                }
            }
        }
        for (Site place : JournalNotes.PLACES) {
            if (JournalNotes.key(place).equals(payload.fresh())) {
                JournalScreen.turnTo(place);
                toast(Component.translatable("journal.dinosaurs.place." + place.id()), "found");
            }
        }
        for (Site place : JournalNotes.PLACES) {
            if (("spotted/" + place.id()).equals(payload.fresh())) {
                JournalScreen.turnTo(place);
                toast(Component.translatable("journal.dinosaurs.place." + place.id()), "spotted");
            }
        }
        for (DinosaurSpecies species : com.xdenside.dinosaurs.entity.dinosaur.Species.ALL) {
            if (com.xdenside.dinosaurs.journal.FieldJournal.photoKey(species).equals(payload.fresh())) {
                JournalScreen.turnTo(species);
                toast(Component.translatable("entity.dinosaurs." + species.id()), "photo.new");
            }
        }
        if (payload.fresh().startsWith("fossil/")) {
            String what = payload.fresh().substring("fossil/".length());
            JournalScreen.turnToFossils();
            toast(what.equals("first") ? Component.translatable("journal.dinosaurs.fossils") : Component.translatable("block.dinosaurs." + what + "_skull"), "fossils.new");
        }
        if (payload.lead()) {
            JournalScreen.turnTo(Species.TYRANNOSAURUS);
            Minecraft.getInstance().gui.toastManager().addToast(new JournalToast(Component.translatable("entity.dinosaurs.tyrannosaurus"), Component.translatable("journal.dinosaurs.lead")));
        }
    }

    private static void toast(Component title, String line) {
        Minecraft.getInstance().gui.toastManager().addToast(new JournalToast(title, Component.translatable("journal.dinosaurs." + line)));
    }
}
