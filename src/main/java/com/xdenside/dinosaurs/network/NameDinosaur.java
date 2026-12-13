package com.xdenside.dinosaurs.network;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The player wrote a name on the tag they are holding. */
public record NameDinosaur(int entity, String name) implements CustomPacketPayload {
    public static final Type<NameDinosaur> TYPE = new Type<>(DinosaursMod.id("name"));
    public static final StreamCodec<ByteBuf, NameDinosaur> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, NameDinosaur::entity,
            ByteBufCodecs.stringUtf8(CompanionEntity.LONGEST_NAME), NameDinosaur::name, NameDinosaur::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> {
            if (context.player().level().getEntity(payload.entity()) instanceof CompanionEntity dino) {
                dino.christen(context.player(), payload.name());
            }
        });
    }

    @Override
    public Type<NameDinosaur> type() {
        return TYPE;
    }
}
