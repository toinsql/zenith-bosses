package dev.toin.zenith.client;

import dev.toin.zenith.Zenith;

/** Development only: turns the shader packs of the test run on and off while the game is open. */
final class QaIris {
    private QaIris() {}

    static void use(String pack) {
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object c = iris.getMethod("getIrisConfig").invoke(null);
            boolean on = !pack.equals("none");
            if (on) c.getClass().getMethod("setShaderPackName", String.class).invoke(c, pack + ".zip");
            c.getClass().getMethod("setShadersEnabled", boolean.class).invoke(c, on);
            c.getClass().getMethod("save").invoke(c);
            long t = System.currentTimeMillis();
            iris.getMethod("reload").invoke(null);
            Zenith.LOGGER.info("[QA] pack {} is {} after {} ms", pack, iris.getMethod("getCurrentPackName").invoke(null), System.currentTimeMillis() - t);
        } catch (ReflectiveOperationException x) {
            Zenith.LOGGER.error("[QA] FAIL pack " + pack, x);
        }
    }
}
