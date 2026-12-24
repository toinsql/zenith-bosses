package dev.toin.zenith.api;

import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.entity.Ismare;
import dev.toin.zenith.trial.Trial;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Entry points for other mods. Together with {@link BossEvent} they let a server mod start the last fight on an island of
 * its own and wrap its own scenes around it. Nothing here builds blocks.
 */
public final class ZenithApi {
    private ZenithApi() {}

    /** Wakes the goddess anywhere. radius is the size of the open ground around pos; her waves and marks keep to it. */
    public static Ismare awakenGoddess(ServerLevel level, Vec3 pos, double radius) {
        Ismare b = ZenithRegistry.ISMARE.get().create(level);
        if (b == null) return null;
        b.moveTo(pos.x, pos.y, pos.z, 0, 0);
        b.setReach(radius);
        level.addFreshEntity(b);
        b.awaken();
        return b;
    }

    /** Wakes her at the place set before, or returns null when there is none or she already fights. */
    public static Ismare awakenGoddess(MinecraftServer server) {
        return Trial.of(server).throne(server);
    }

    /** Remembers where the goddess wakes. It can be any place in any dimension. */
    public static void setGoddessPlace(ServerLevel level, Vec3 pos, double radius) {
        Trial.of(level.getServer()).throne(level, pos, radius);
    }

    /** Real time of her last fall in milliseconds, or 0. For a server that lets her sleep for some days. */
    public static long lastVictory(MinecraftServer server) {
        return Trial.of(server).wonAt();
    }

    /** Names of those who made her fall the last time. */
    public static java.util.List<String> champions(MinecraftServer server) {
        return Trial.of(server).champions();
    }

    /** Whether the third or fourth phase is being fought beyond the world. */
    public static boolean trialRunning(MinecraftServer server) {
        return Trial.of(server).running();
    }
}
