package com.xdenside.dinosaurs.network;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.journal.JournalNotes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The whole journal, sent when a player joins and after every new note.
 *
 * @param fresh the note that was just written, or nothing
 * @param lead  whether it also gave away where the T. rex nests
 */
public record JournalSync(JournalNotes notes, String fresh, boolean lead) implements CustomPacketPayload {
    public static final Type<JournalSync> TYPE = new Type<>(DinosaursMod.id("journal"));
    public static final StreamCodec<ByteBuf, JournalSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(JournalNotes.CODEC), JournalSync::notes, ByteBufCodecs.STRING_UTF8, JournalSync::fresh, ByteBufCodecs.BOOL, JournalSync::lead, JournalSync::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC);
    }

    @Override
    public Type<JournalSync> type() {
        return TYPE;
    }
}
