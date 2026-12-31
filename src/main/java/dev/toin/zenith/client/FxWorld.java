package dev.toin.zenith.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Runs every effect: cues, particles, boss materials, glow and the screen pass. */
public final class FxWorld {
    private static final List<Effect> LIST = new ArrayList<>();
    /** Extra draws of the current frame, added by the boss renderers. */
    private static final List<Consumer<Pen>> LATE = new ArrayList<>();
    /** Bodies that go over the picture of a shader pack. */
    private static final List<Runnable> OVER = new ArrayList<>();
    private static final List<Glow> GLOWS = new ArrayList<>();
    private static TextureTarget scene, mask;
    private static final TextureTarget[] A = new TextureTarget[3], B = new TextureTarget[3];
    private static boolean broken;
    static float flash, flashDecay, ripple = 2, rippleStrength;
    static int flashColor = 0xffffff;
    static Fx tint;
    static int tintAge;

    private record Glow(Rig rig, Matrix4f root, Matrix4f[] pose, ResourceLocation tex, IntPredicate hidden, float power) {}

    private FxWorld() {}

    static void receive(Fx f) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        switch (f.kind()) {
            case FLASH -> {
                double d = mc.player.position().distanceTo(f.a());
                float s = (float) (f.p() * Math.clamp(1.4 - d / 90, 0, 1)) * ZenithConfig.flash();
                if (s > flash) {
                    flash = Math.min(s, 1);
                    flashDecay = flash / Math.max(1, f.life());
                    flashColor = f.color();
                }
            }
            case RIPPLE -> {
                ripple = 0;
                rippleStrength = f.p() * (float) Math.clamp(1.3 - mc.player.position().distanceTo(f.a()) / 70, 0, 1);
            }
            case SHAKE -> ClientPlay.shake(f);
            case INTRO, FELLED -> BossHud.title(f);
            case HINT -> BossHud.hint(f);
            case TINT -> {
                tint = f;
                tintAge = 0;
            }
            case CHUNKS -> Chunk.burst(f);
            case PETALS, FLAMES -> Wonders.burst(f);
            case BURST, DUST, ROCKS, SMOKE -> Effect.burst(f);
            case AFTERIMAGE -> {
                Effect.burst(f);
                LIST.add(new Effect(f));
            }
            default -> {
                if (LIST.size() < 320) LIST.add(new Effect(f));
            }
        }
    }

    static void tick() {
        for (int i = 0; i < LIST.size(); i++) {
            Effect e = LIST.get(i);
            e.tick();
            if (e.age > e.f.ticks() + 1) LIST.remove(i--);
        }
        Sparks.tick();
        if (tint != null && ++tintAge > tint.life()) tint = null;
        flash = Math.max(0, flash - flashDecay);
        if (ripple < 2) ripple += .075F;
    }

    static void clear() {
        OVER.clear();
        LATE.clear();
        GLOWS.clear();
        LIST.clear();
        Sparks.clear();
        flash = 0;
        ripple = 2;
        tint = null;
    }

    static void late(Consumer<Pen> c) {
        if (!Packs.shadow()) LATE.add(c);
    }

    static void over(Runnable r) {
        if (!Packs.shadow()) OVER.add(r);
    }

    static void glow(Rig rig, Matrix4f root, Matrix4f[] pose, ResourceLocation tex, IntPredicate hidden, float power) {
        if (!Packs.shadow()) GLOWS.add(new Glow(rig, root, pose, tex, hidden, power));
    }

    static void bindScene(ShaderInstance s) {
        RenderSystem.setShaderTexture(0, scene.getColorTextureId());
        RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
        s.safeGetUniform("Screen").set((float) m.width, (float) m.height);
    }

    static Pen pen(RenderLevelStageEvent e) {
        var cam = e.getCamera();
        Vector3f l = cam.getLeftVector(), u = cam.getUpVector(), f = cam.getLookVector();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        long gt = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime() % 24000;
        return new Pen(cam.getPosition(), new Vec3(-l.x, -l.y, -l.z), new Vec3(u.x, u.y, u.z), new Vec3(f.x, f.y, f.z), (gt + pt) / 20F, pt);
    }

    static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (Packs.shadow()) return;
        if (mc.level != null && Packs.active()) SkyFx.behind(e);
        boolean busy = !LIST.isEmpty() || Sparks.count() > 0 || !LATE.isEmpty() || !GLOWS.isEmpty();
        if (!busy && OVER.isEmpty() && flash <= 0 && ripple >= 2 || mc.level == null) {
            OVER.clear();
            LATE.clear();
            GLOWS.clear();
            return;
        }
        RenderTarget main = mc.getMainRenderTarget();
        try {
            targets(main);
            var stack = RenderSystem.getModelViewStack();
            stack.pushMatrix();
            stack.identity().mul(e.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            RenderSystem.backupProjectionMatrix();
            Pen pen;
            try {
                pen = pen(e);
                RenderSystem.setProjectionMatrix(e.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                if (!OVER.isEmpty()) {
                    main.bindWrite(true);
                    float fog = RenderSystem.getShaderFogStart();
                    RenderSystem.setShaderFogStart(Float.MAX_VALUE);
                    RenderSystem.enablePolygonOffset();
                    RenderSystem.polygonOffset(-1, -2);
                    try {
                        for (Runnable r : OVER) r.run();
                    } finally {
                        RenderSystem.polygonOffset(0, 0);
                        RenderSystem.disablePolygonOffset();
                        RenderSystem.setShaderFogStart(fog);
                    }
                }
                if (busy) {
                    copy(main, scene);
                    main.bindWrite(true);
                    state();
                    all(pen);
                    if (ZenithConfig.bloom() > 0) {
                        mask.clear(Minecraft.ON_OSX);
                        mask.copyDepthFrom(main);
                        mask.bindWrite(true);
                        state();
                        pen.mask = true;
                        for (Glow g : GLOWS) glowPass(g);
                        state();
                        all(pen);
                    }
                }
            } finally {
                RenderSystem.restoreProjectionMatrix();
                stack.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
            RenderSystem.disableDepthTest();
            if (busy && ZenithConfig.bloom() > 0) bloom(main);
            if (flash > .004 || ripple < 1.2) screen(main, pen);
        } catch (RuntimeException x) {
            if (!broken) Zenith.LOGGER.error("Zenith effects failed to draw", x);
            broken = true;
        } finally {
            OVER.clear();
            LATE.clear();
            GLOWS.clear();
            main.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    private static void state() {
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
    }

    private static void all(Pen pen) {
        for (Consumer<Pen> c : LATE) {
            c.accept(pen);
            state();
        }
        // Ground marks first, then light, so that telegraphs never cover the attack itself.
        for (int pass = 0; pass < 3; pass++) for (Effect x : LIST) {
            int at = switch (x.f.kind()) {
                case WARN_CIRCLE, WARN_CONE, WARN_LINE, CRACK, SHOCK, SEAL -> 1;
                case GROUND -> 0;
                default -> 2;
            };
            if (at == pass) x.draw(pen);
        }
        Sparks.draw(pen);
    }

    private static void glowPass(Glow g) {
        RenderSystem.disableBlend();
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1, -2);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, g.tex);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int c = Math.min(255, (int) (g.power * 255));
        RigRenderer.walk(g.rig, g.root, g.pose, 0, Rig.GALAXY, g.hidden, (x, y, z, u, v, nx, ny, nz, fu, fv) -> b.addVertex(x, y, z).setUv(u, v).setColor(c, c, c, 255));
        MeshData m = b.build();
        if (m != null) BufferUploader.drawWithShader(m);
        RenderSystem.polygonOffset(0, 0);
        RenderSystem.disablePolygonOffset();
    }

    // ---- targets and screen passes ----
    private static void targets(RenderTarget main) {
        if (scene != null && scene.width == main.width && scene.height == main.height) return;
        release();
        scene = target(main.width, main.height, false);
        mask = target(main.width, main.height, true);
        for (int i = 0; i < 3; i++) {
            int d = 2 << i;
            A[i] = target(Math.max(1, main.width / d), Math.max(1, main.height / d), false);
            B[i] = target(A[i].width, A[i].height, false);
        }
    }

    private static TextureTarget target(int w, int h, boolean depth) {
        TextureTarget t = new TextureTarget(w, h, depth, Minecraft.ON_OSX);
        t.setClearColor(0, 0, 0, 0);
        t.setFilterMode(GL11.GL_LINEAR);
        return t;
    }

    static void release() {
        if (scene == null) return;
        scene.destroyBuffers();
        mask.destroyBuffers();
        for (int i = 0; i < 3; i++) {
            A[i].destroyBuffers();
            B[i].destroyBuffers();
        }
        scene = null;
    }

    private static void copy(RenderTarget from, RenderTarget to) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, from.frameBufferId);
    }

    private static void full(ShaderInstance s, RenderTarget to) {
        to.bindWrite(true);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(-1, -1, 0);
        b.addVertex(1, -1, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(-1, 1, 0);
        RenderSystem.setShader(() -> s);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void bloom(RenderTarget main) {
        RenderSystem.disableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderTarget src = mask;
        for (int i = 0; i < 3; i++) {
            RenderSystem.setShaderTexture(0, src.getColorTextureId());
            FxShaders.blur.safeGetUniform("Dir").set(1.6F / A[i].width, 0);
            full(FxShaders.blur, A[i]);
            RenderSystem.setShaderTexture(0, A[i].getColorTextureId());
            FxShaders.blur.safeGetUniform("Dir").set(0, 1.6F / A[i].height);
            full(FxShaders.blur, B[i]);
            src = B[i];
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        for (int i = 0; i < 3; i++) RenderSystem.setShaderTexture(i, B[i].getColorTextureId());
        FxShaders.bloom.safeGetUniform("Strength").set(ZenithConfig.bloom());
        full(FxShaders.bloom, main);
    }

    private static void screen(RenderTarget main, Pen pen) {
        copy(main, scene);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, scene.getColorTextureId());
        ShaderInstance s = FxShaders.screen;
        float r = ripple + pen.partial * .075F, k = Math.max(0, 1 - r) * rippleStrength, fl = Math.max(0, flash - flashDecay * pen.partial);
        s.safeGetUniform("Time").set(pen.time);
        s.safeGetUniform("P").set(k * .75F + fl * .45F, fl * .15F, r * .9F, k);
        s.safeGetUniform("Tint").set((flashColor >> 16 & 255) / 255F, (flashColor >> 8 & 255) / 255F, (flashColor & 255) / 255F, Math.min(.5F, fl * .62F));
        full(s, main);
    }
}
