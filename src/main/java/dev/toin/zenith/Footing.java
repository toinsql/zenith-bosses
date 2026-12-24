package dev.toin.zenith;

import dev.toin.zenith.entity.ColossusShape;
import dev.toin.zenith.entity.Orogath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Collision hooks for the walkable colossus. */
public final class Footing {
    private Footing() {}

    /**
     * Shape that everyone collides with during a tick. On the client it changes only at the end of the tick,
     * together with the players that it carries.
     */
    public static ColossusShape solid(Orogath o) {
        return o.level().isClientSide && o.stand != null ? o.stand : o.shape;
    }

    public static List<VoxelShape> add(Entity e, Vec3 motion, List<VoxelShape> found) {
        if (Orogath.LOADED.isEmpty() || !applies(e)) return found;
        List<VoxelShape> out = null;
        synchronized (Orogath.LOADED) {
            for (Orogath o : Orogath.LOADED) {
                if (o.level() != e.level()) continue;
                ColossusShape s = solid(o);
                AABB q = e.getBoundingBox().expandTowards(motion).inflate(.02, 0, .02).expandTowards(0, e.maxUpStep() + .05, 0).expandTowards(0, -.05, 0);
                if (s == null || !s.touches(q)) continue;
                if (out == null) out = new ArrayList<>(found);
                s.collect(q, out);
            }
        }
        return out == null ? found : out;
    }

    /** Each client decides the footing of its own player; the server trusts it, as it does for all movement. */
    private static boolean applies(Entity e) {
        if (e instanceof ServerPlayer || e.noPhysics) return false;
        if (e instanceof Player p) return p.isLocalPlayer();
        return !e.level().isClientSide && (e instanceof LivingEntity || e instanceof ItemEntity);
    }

    public static boolean onFur(Player p) {
        if (Orogath.LOADED.isEmpty() || p.isSpectator()) return false;
        AABB q = p.getBoundingBox().inflate(.14, 0, .14);
        synchronized (Orogath.LOADED) {
            for (Orogath o : Orogath.LOADED) {
                if (o.level() != p.level()) continue;
                ColossusShape s = solid(o);
                if (s != null && s.touches(q) && s.fur(q) >= 0) return true;
            }
        }
        return false;
    }
}
