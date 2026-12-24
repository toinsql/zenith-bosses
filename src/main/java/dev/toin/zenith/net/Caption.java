package dev.toin.zenith.net;

import dev.toin.zenith.Zenith;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Words on the screen: what the boss says, what to do now, and the title of a chapter. more is the line under the text. */
public record Caption(Kind kind, Component text, Component more, int color, int life, int have, int of) implements CustomPacketPayload {
    public enum Kind {
        /** Spoken line, written letter by letter at the bottom. */
        SAY,
        /** Task under the bar. have of of; life counts down when it is above 0. Empty text clears it. */
        GOAL,
        /** Large title in the middle, with a line under it. */
        CHAPTER,
        /** The names at the end. */
        ERA
    }

    public static final Type<Caption> TYPE = new Type<>(Zenith.id("caption"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Caption> CODEC = StreamCodec.of((buf, c) -> {
        buf.writeEnum(c.kind);
        ComponentSerialization.STREAM_CODEC.encode(buf, c.text);
        ComponentSerialization.STREAM_CODEC.encode(buf, c.more);
        buf.writeInt(c.color);
        buf.writeVarInt(c.life);
        buf.writeVarInt(c.have);
        buf.writeVarInt(c.of);
    }, buf -> new Caption(buf.readEnum(Kind.class), ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf), buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
    /** Set by the client entry point. */
    public static Consumer<Caption> handler = c -> {};

    public static void send(ServerLevel w, Vec3 at, Caption c) {
        PacketDistributor.sendToPlayersNear(w, null, at.x, at.y, at.z, 224, c);
    }

    @Override
    public Type<Caption> type() {
        return TYPE;
    }
}
