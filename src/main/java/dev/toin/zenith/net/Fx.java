package dev.toin.zenith.net;

import dev.toin.zenith.Zenith;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** One visual cue sent to every player near the fight. Meaning of a, b, c, p and q depends on the kind. */
public record Fx(Kind kind, int entity, Vec3 a, Vec3 b, Vec3 c, float p, float q, int color, int life) implements CustomPacketPayload {
    public enum Kind {
        /** Ground warnings: circle at a with radius p; cone at a towards b, radius p, half angle q; line a to b, half width p. */
        WARN_CIRCLE, WARN_CONE, WARN_LINE,
        /** Magic circle at a, normal b, radius p. */
        SEAL,
        /** Expanding ground ring at a, final radius p. */
        SHOCK,
        /** Glowing cracks at a, radius p. */
        CRACK,
        /** Beam a to b, radius p, q=1 for a void core. */
        BEAM,
        /** Beam from bone q of the entity, tip moving from b to c, radius p. */
        BEAM_SWEEP,
        /** p rotating beams around a, starting angle b.x, turn per tick b.y, length b.z, radius q. */
        BEAM_CROSS,
        /** Light column over a, radius p. */
        PILLAR,
        /** Sword arc at a, yaw b.x, pitch b.y, roll b.z, radius p, sweep q in degrees. */
        ARC,
        /** Flying crescent from a with velocity b, width p, roll q. */
        CRESCENT,
        BLACK_HOLE, MOON, SUN,
        /** Fire shell that grows to radius p. */
        NOVA,
        DOME,
        /** Star lance falling from a to b. */
        METEOR,
        /** Space cut a to b: a thin line for q ticks, then the cut of width p. */
        CUT,
        /** Wall of water from a, moving by b each tick. p half width; c = gap centre, gap half width, height. */
        WAVE,
        /** Spikes at a, radius p, height q. The material is packed above the life. */
        SPIKES,
        /** Lightning a to b, width p, q forks. */
        BOLT,
        /** Living mark on the ground at a, radius p, mode q, moving by b; c = two free values. */
        GROUND,
        /** Turning column at a moving by b, radius p, height q, wall mode c.x. */
        TORNADO,
        /** Ring wall at a, radius from p to c.y, height q, wall mode c.x. */
        RING_WALL,
        /** Column of water and steam at a, radius p, height q. */
        GEYSER,
        /** Bond between the entity and the entity with id q, width p. */
        LINK,
        /** Chain from the bone q of the entity to b. */
        CHAIN,
        /** Tint over the whole screen, strength p. */
        TINT,
        PETALS,
        /** q pieces of the real floor around a, within p, that jump and fall back. */
        CHUNKS,
        /** Tongue of fire from a towards b, width p. */
        FLAMES,
        BURST, DUST, SMOKE, SHAKE, FLASH, RIPPLE, AFTERIMAGE, DEATH_LIGHT, ROCKS,
        /** Full-screen text: intro and victory. */
        INTRO, FELLED,
        /** Name and riddle of a sleeping place; q is the index of the boss. */
        HINT
    }

    /** Ticks that the cue lasts. */
    public int ticks() {
        return kind == Kind.SPIKES ? life & 0xffff : life;
    }

    public static final Type<Fx> TYPE = new Type<>(Zenith.id("fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((buf, f) -> {
        buf.writeEnum(f.kind);
        buf.writeVarInt(f.entity);
        vec(buf, f.a);
        vec(buf, f.b);
        vec(buf, f.c);
        buf.writeFloat(f.p);
        buf.writeFloat(f.q);
        buf.writeInt(f.color);
        buf.writeVarInt(f.life);
    }, buf -> new Fx(buf.readEnum(Kind.class), buf.readVarInt(), vec(buf), vec(buf), vec(buf), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readVarInt()));
    /** Set by the client entry point. */
    public static Consumer<Fx> handler = f -> {};

    private static void vec(RegistryFriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 vec(RegistryFriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void send(ServerLevel level, Kind kind, int entity, Vec3 a, Vec3 b, Vec3 c, double p, double q, int color, int life) {
        PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 224, new Fx(kind, entity, a, b, c, (float) p, (float) q, color, life));
    }

    @Override
    public Type<Fx> type() {
        return TYPE;
    }
}
