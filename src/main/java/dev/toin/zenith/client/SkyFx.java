package dev.toin.zenith.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The sky of the running fight, with fog and daylight to match. */
public final class SkyFx {
    private static final Vec3 SUN = new Vec3(.28, .56, .78).normalize();
    private static final float[] DAY = {.20F, .92F, .62F, .06F};
    private static final float[][] FOG = {{.10F, .05F, .19F}, {.80F, .40F, .14F}, {.20F, .30F, .32F}, {.03F, .012F, .006F}};
    private static int mode;
    private static float fade, old;

    private SkyFx() {}

    static void tick(ZBoss boss) {
        old = fade;
        int want = boss instanceof Vesper ? 0 : boss instanceof Heliarch h ? (h.flags() & 2) != 0 ? 3 : 1 : 2;
        boolean on = boss != null && ZenithConfig.sky() && Minecraft.getInstance().level.dimensionType().hasSkyLight();
        if (on && (want == mode || fade <= 0)) {
            mode = want;
            fade = Math.min(1, fade + (mode == 3 ? .05F : .02F));
        } else fade = Math.max(0, fade - (on ? .09F : .025F));
    }

    static void reset() {
        fade = old = 0;
    }

    public static float fade() {
        return Mth.lerp(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false), old, fade);
    }

    public static float daylight() {
        return Mth.lerp(fade(), 1, DAY[mode]);
    }

    static void fog(ViewportEvent.ComputeFogColor e) {
        float f = fade();
        if (f <= 0) return;
        float[] c = FOG[mode];
        e.setRed(Mth.lerp(f, e.getRed(), c[0]));
        e.setGreen(Mth.lerp(f, e.getGreen(), c[1]));
        e.setBlue(Mth.lerp(f, e.getBlue(), c[2]));
    }

    static void render(RenderLevelStageEvent e) {
        float f = fade();
        if (f <= .003F || FxShaders.sky == null) return;
        Pen p = FxWorld.pen(e);
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity().mul(e.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        FxShaders.sky.safeGetUniform("Dir").set((float) SUN.x, (float) SUN.y, (float) SUN.z);
        p.begin(FxShaders.sky, mode, f, 0, 0);
        double s = 60;
        for (int face = 0; face < 6; face++) {
            Vec3 n = switch (face) {
                case 0 -> new Vec3(s, 0, 0);
                case 1 -> new Vec3(-s, 0, 0);
                case 2 -> new Vec3(0, s, 0);
                case 3 -> new Vec3(0, -s, 0);
                case 4 -> new Vec3(0, 0, s);
                default -> new Vec3(0, 0, -s);
            };
            Vec3 x = face < 2 ? new Vec3(0, 0, s) : new Vec3(s, 0, 0), y = face == 2 || face == 3 ? new Vec3(0, 0, s) : new Vec3(0, s, 0);
            p.quad(p.cam.add(n), x, y, 0xffffff, 1);
        }
        p.end();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
