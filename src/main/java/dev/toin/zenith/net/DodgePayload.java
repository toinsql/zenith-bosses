package dev.toin.zenith.net;

import dev.toin.zenith.Zenith;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DodgePayload() implements CustomPacketPayload {
    public static final Type<DodgePayload> TYPE = new Type<>(Zenith.id("dodge"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DodgePayload> CODEC = StreamCodec.unit(new DodgePayload());

    @Override
    public Type<DodgePayload> type() {
        return TYPE;
    }
}
