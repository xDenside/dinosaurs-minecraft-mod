package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.DinosaursMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Where a volcano is erupting and how many ticks it has left (0 = it has stopped), for the ash and the rumble on the client. */
public record EruptionSync(double x, double y, double z, int left) implements CustomPacketPayload {
    public static final Type<EruptionSync> TYPE = new Type<>(DinosaursMod.id("eruption"));
    public static final StreamCodec<ByteBuf, EruptionSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, EruptionSync::x, ByteBufCodecs.DOUBLE, EruptionSync::y, ByteBufCodecs.DOUBLE, EruptionSync::z, ByteBufCodecs.VAR_INT, EruptionSync::left,
            EruptionSync::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC);
    }

    @Override
    public Type<EruptionSync> type() {
        return TYPE;
    }
}
