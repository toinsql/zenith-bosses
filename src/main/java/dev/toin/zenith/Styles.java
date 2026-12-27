package dev.toin.zenith;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** Asks Fighting Arts, when it is installed, whether a player fights with one of its styles. They bring their own dash. */
public final class Styles {
    private static MethodHandle active;
    private static boolean asked;

    private Styles() {}

    /** Works on both sides. Always false without the other mod. */
    public static boolean fighting(Player p) {
        if (!asked) {
            asked = true;
            if (ModList.get().isLoaded("fightingarts")) try {
                active = MethodHandles.publicLookup().findStatic(Class.forName("fightingarts.CombatRestrictions"), "active", MethodType.methodType(boolean.class, Player.class));
            } catch (ReflectiveOperationException | LinkageError x) {
                Zenith.LOGGER.warn("This version of Fighting Arts does not tell who is fighting, so both dashes stay on", x);
            }
        }
        if (active == null) return false;
        try {
            return (boolean) active.invokeExact(p);
        } catch (Throwable x) {
            Zenith.LOGGER.warn("Fighting Arts could not tell who is fighting", x);
            active = null;
            return false;
        }
    }
}
