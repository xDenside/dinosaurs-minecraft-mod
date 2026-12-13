package com.xdenside.dinosaurs.network;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The rider pressed attack: the animal under them uses its horns, its voice, its tail or its claws. */
public record RideAttack() implements CustomPacketPayload {
    public static final RideAttack INSTANCE = new RideAttack();
    public static final Type<RideAttack> TYPE = new Type<>(DinosaursMod.id("ride_attack"));
    public static final StreamCodec<ByteBuf, RideAttack> CODEC = StreamCodec.unit(INSTANCE);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> {
            if (context.player().getControlledVehicle() instanceof CompanionEntity mount) {
                mount.rideAttack();
            }
        });
    }

    @Override
    public Type<RideAttack> type() {
        return TYPE;
    }
}
