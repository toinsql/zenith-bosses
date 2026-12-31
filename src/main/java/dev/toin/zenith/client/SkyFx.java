package dev.toin.zenith.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.trial.Trial;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.lwjgl.opengl.GL11;

/** The sky of the running fight, with fog and daylight to match. */
public final class SkyFx {
    private static final Vec3 SUN = new Vec3(.28, .56, .78).normalize();
    private static final float[] DAY = {.20F, .74F, .55F, .06F, .46F, .42F, .56F, .62F, .60F, .60F, .34F, .72F, .50F, .30F, .24F, .16F, .95F};
    private static final float[][] FOG = {{.10F, .05F, .19F}, {.80F, .40F, .14F}, {.20F, .30F, .32F}, {.03F, .012F, .006F}, {.07F, .20F, .24F}, {.24F, .07F, .03F}, {.20F, .28F, .36F}, {.36F, .16F, .24F}, {.16F, .20F, .28F}, {.26F, .19F, .09F}, {.05F, .16F, .13F}, {.62F, .46F, .24F}, {.10F, .30F, .42F}, {.12F, .05F, .20F}, {.02F, .025F, .07F}, {.16F, .02F, .035F}, {.86F, .62F, .50F}};
    private static final int VEIL = 13, COSMOS = 14, ABYSS = 15, DAWN = 16;
    /** The sun has come up among the stars, and stays until they go home. */
    private static boolean risen;
    private static int mode, before;
    private static float fade, old, turn = 1, oldTurn = 1;

    private SkyFx() {}

    static void tick(ZBoss boss) {
        old = fade;
        oldTurn = turn;
        var level = Minecraft.getInstance().level;
        if (boss instanceof dev.toin.zenith.entity.Titan t) risen = t.dawn();
        int above = level.dimension() == Trial.VEIL ? VEIL : level.dimension() == Trial.COSMOS ? risen ? DAWN : COSMOS : -1, want = above >= 0 ? above : boss == null ? mode : of(boss);
        boolean on = above >= 0 || boss != null && ZenithConfig.sky() && level.dimensionType().hasSkyLight();
        if (above >= 0 && fade <= 0) {
            // These skies are always there.
            mode = above;
            fade = old = 1;
        }
        turn = Math.min(1, turn + .045F);
        if (on && want != mode && turn >= 1) {
            before = mode;
            mode = want;
            turn = oldTurn = fade <= 0 ? 1 : 0;
        }
        fade = on ? Math.min(1, fade + .02F) : Math.max(0, fade - .025F);
    }

    private static int of(ZBoss b) {
        return switch (b.animator.rig.name) {
            case "vesper" -> 0;
            case "heliarch" -> (b.flags() & 2) != 0 ? 3 : 1;
            case "orogath" -> 2;
            case "maravel" -> 4;
            case "ignaroth" -> 5;
            case "zephyra" -> 6;
            case "sylvaris" -> 7;
            case "noctavar" -> 8;
            case "kronvael" -> 9;
            case "mordrake" -> 10;
            case "ismare" -> b.phase() == 1 ? 11 : b.phase() == 2 ? ((dev.toin.zenith.entity.Ismare) b).fury() ? ABYSS : 12 : VEIL;
            default -> COSMOS;
        };
    }

    /** The clear air of the two skies: nothing fades before the edge of the world. */
    static void clear(ViewportEvent.RenderFog e) {
        if (mode != VEIL && mode != COSMOS && mode != DAWN || fade() < .5F) return;
        e.setNearPlaneDistance(mode != VEIL ? 420 : 120);
        e.setFarPlaneDistance(mode != VEIL ? 640 : 320);
        e.setCanceled(true);
    }

    static void reset() {
        fade = old = 0;
        risen = false;
        turn = oldTurn = 1;
    }

    private static float partial() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** How far the sky has changed from the earlier mode to the current one. */
    private static float turn() {
        return Mth.lerp(partial(), oldTurn, turn);
    }

    public static float fade() {
        return Mth.lerp(partial(), old, fade);
    }

    public static float daylight() {
        return Mth.lerp(fade(), 1, Mth.lerp(turn(), DAY[before], DAY[mode]));
    }

    static void fog(ViewportEvent.ComputeFogColor e) {
        float f = fade();
        if (f <= 0) return;
        float k = turn();
        float[] a = FOG[before], b = FOG[mode], c = {Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2])};
        e.setRed(Mth.lerp(f, e.getRed(), c[0]));
        e.setGreen(Mth.lerp(f, e.getGreen(), c[1]));
        e.setBlue(Mth.lerp(f, e.getBlue(), c[2]));
    }

    /** While a pack draws the world it lets nobody else paint, so the sky goes in afterwards, behind everything that has a depth. */
    static void behind(RenderLevelStageEvent e) {
        if (fade() <= .003F) return;
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(e.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        GL11.glDepthRange(1, 1);
        try {
            draw(e, true);
        } finally {
            GL11.glDepthRange(0, 1);
            RenderSystem.restoreProjectionMatrix();
        }
    }

    static void render(RenderLevelStageEvent e) {
        if (!Packs.active()) draw(e, false);
    }

    private static void draw(RenderLevelStageEvent e, boolean behind) {
        float f = fade();
        if (f <= .003F || FxShaders.sky == null || FxShaders.sky2 == null) return;
        Pen p = FxWorld.pen(e);
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity().mul(e.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            if (behind) {
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(GL11.GL_LEQUAL);
            } else RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
            for (var s : new net.minecraft.client.renderer.ShaderInstance[] {FxShaders.sky, FxShaders.sky2}) s.safeGetUniform("Dir").set((float) SUN.x, (float) SUN.y, (float) SUN.z);
            float k = turn();
            if (k < 1) box(p, before, f);
            box(p, mode, f * k);
        } finally {
            stack.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void box(Pen p, int mode, float fade) {
        p.begin(mode < 4 ? FxShaders.sky : FxShaders.sky2, mode < 4 ? mode : mode - 4, fade, 0, 0);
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
    }
}
