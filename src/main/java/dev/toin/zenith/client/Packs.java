package dev.toin.zenith.client;

import dev.toin.zenith.Zenith;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.neoforged.fml.ModList;

/** Asks Iris, when it is there, what kind of frame is being drawn. Without Iris every answer is no. */
public final class Packs {
    private static final MethodHandle ACTIVE = find("isShaderPackInUse"), SHADOW = find("isRenderingShadowPass");

    private Packs() {}

    private static MethodHandle find(String name) {
        if (!ModList.get().isLoaded("iris")) return null;
        try {
            Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return MethodHandles.publicLookup().findVirtual(c, name, MethodType.methodType(boolean.class))
                    .bindTo(c.getMethod("getInstance").invoke(null)).asType(MethodType.methodType(boolean.class));
        } catch (ReflectiveOperationException | LinkageError x) {
            Zenith.LOGGER.warn("Iris is here, but its {} did not answer", name, x);
            return null;
        }
    }

    private static boolean ask(MethodHandle h) {
        if (h == null) return false;
        try {
            return (boolean) h.invokeExact();
        } catch (Throwable x) {
            return false;
        }
    }

    /** A shader pack draws the world: surfaces are lit later, and what a mod draws has to follow the rules of the pack. */
    public static boolean active() {
        return ask(ACTIVE);
    }

    /** The world is being drawn from the sun, only to know where shadows fall. */
    public static boolean shadow() {
        return ask(SHADOW);
    }
}
