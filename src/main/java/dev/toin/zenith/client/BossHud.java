package dev.toin.zenith.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Bar, titles and the grip ring. */
final class BossHud {
    private static final ResourceLocation FRAME = Zenith.id("textures/gui/bar.png");
    private static final int W = 256, H = 32;
    private static Fx title;
    private static int titleAge;
    private static float shown = 1, trail = 1, seen;
    private static ZBoss last;
    private static Fx hint;
    private static int hintAge;

    private BossHud() {}

    static void title(Fx f) {
        title = f;
        titleAge = 0;
    }

    static void hint(Fx f) {
        hint = f;
        hintAge = 0;
    }

    static void clear() {
        hint = null;
        title = null;
        last = null;
        seen = 0;
    }

    static void tick(ZBoss b) {
        if (title != null && ++titleAge > title.life()) title = null;
        if (hint != null && ++hintAge > hint.life()) hint = null;
        if (b != last) {
            if (b != null) {
                last = b;
                shown = trail = b.barProgress();
            }
        }
        boolean on = b != null && !b.rising();
        seen = Math.clamp(seen + (on ? .06F : -.05F), 0, 1);
        if (last != null) {
            float now = last.animator.clip().equals("death") || last.isRemoved() ? 0 : last.barProgress();
            shown += (now - shown) * .45F;
            if (trail < shown) trail = shown;
            else trail = Math.max(shown, trail - .0045F);
        }
    }

    static void draw(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.level == null) return;
        if (ZenithConfig.bar() && last != null && seen > .01F) bar(g, mc.font);
        float pt = d.getGameTimeDeltaPartialTick(false);
        if (FxWorld.tint != null) tint(g, FxWorld.tintAge + pt);
        if (title != null) card(g, mc.font, titleAge + pt);
        else if (hint != null) riddle(g, mc.font, hintAge + pt);
        if (ClientPlay.showStamina > 0) ring(g);
    }

    private static int fade(int rgb, float a) {
        return (int) (Math.clamp(a, 0, 1) * 255) << 24 | rgb & 0xffffff;
    }

    private static void bar(GuiGraphics g, Font font) {
        int x = (g.guiWidth() - W) / 2, y = 14, c = last.color(), in = W - 20;
        float a = seen;
        Component name = last.getDisplayName();
        g.drawString(font, name, x + 11, y - 7, fade(0xf4ecdc, Math.max(a, .02F)), true);
        int bx = x + 10, by = y + 6;
        g.fill(bx, by, bx + in, by + 7, fade(0x0b0a10, a * .85F));
        g.fill(bx, by, bx + (int) (in * trail), by + 7, fade(0xe8d9a0, a * .8F));
        int w = (int) (in * shown);
        g.fillGradient(bx, by, bx + w, by + 7, fade(Effect.shade(c, 1.15), a), fade(Effect.shade(c, .5), a));
        g.fill(bx, by, bx + w, by + 1, fade(0xffffff, a * .45F));
        if (last instanceof Orogath o) {
            for (int i = 0; i < 5; i++) {
                int cx = g.guiWidth() / 2 - 34 + i * 17, cy = by + 15, col = o.broken(i) ? 0x3a3f42 : i == 4 && o.sealed() ? 0x5d8f88 : Orogath.TEAL;
                for (int k = 0; k < 4; k++) {
                    g.fill(cx - k, cy - 3 + k, cx + k + 1, cy - 2 + k, fade(col, a));
                    g.fill(cx - k, cy + 3 - k, cx + k + 1, cy + 4 - k, fade(col, a));
                }
            }
        } else {
            int pw = (int) ((in - 60) * last.posture()), px = g.guiWidth() / 2;
            if (pw > 0) g.fill(px - pw / 2, by + 11, px + pw / 2 + 1, by + 13, fade(last.posture() > .75F && last.postureColor() == 0xf2c14e ? 0xff7a3c : last.postureColor(), a));
        }
        boolean goddess = last.animator.rig.name.equals("ismare") || last.animator.rig.name.equals("titan");
        if (goddess) for (int i = 0; i < 4; i++) {
            // One diamond for each of her forms; the ones behind her are spent.
            int cx = bx + in - 34 + i * 10, cy = y - 3, col = i + 1 < last.phase() ? 0x3a3a48 : i + 1 == last.phase() ? 0xffffff : c;
            for (int k = 0; k < 3; k++) {
                g.fill(cx - k, cy - 2 + k, cx + k + 1, cy - 1 + k, fade(col, a));
                g.fill(cx - k, cy + 2 - k, cx + k + 1, cy + 3 - k, fade(col, a));
            }
        }
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, a);
        g.blit(FRAME, x, y - 6, 0, 0, W, H, W, H);
        g.setColor(1, 1, 1, 1);
    }

    private static void card(GuiGraphics g, Font font, float t) {
        float life = title.life(), a = Math.clamp(Math.min(t / 14, (life - t) / 26), 0, 1);
        if (a <= .02F) return;
        boolean won = title.kind() == Fx.Kind.FELLED;
        var e = last;
        Component big = won ? Component.translatable("title.zenith.felled") : e == null ? Component.empty() : e.getDisplayName();
        String id = e == null ? "vesper" : e.animator.rig.name;
        Component small = won ? Component.empty() : Component.translatable("title.zenith." + id);
        int cx = g.guiWidth() / 2, cy = won ? g.guiHeight() / 2 - 14 : g.guiHeight() * 2 / 3;
        int hh = won ? 30 : 24;
        g.fillGradient(0, cy - hh - 10, g.guiWidth(), cy, fade(0, 0), fade(0, a * .72F));
        g.fillGradient(0, cy, g.guiWidth(), cy + hh + 10, fade(0, a * .72F), fade(0, 0));
        float s = (won ? 3 : 2.6F) * (1 + t * .0007F);
        float max = (g.guiWidth() - 24F) / Math.max(1, font.width(big));
        s = Math.min(s, max);
        int color = won ? 0xf6d878 : Effect.shade(title.color(), 1.5);
        var ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy - 4.5F * s - (won ? 0 : 5), 0);
        ps.scale(s, s, 1);
        float spread = Math.min(6, t * .08F) * (won ? 1 : 0);
        if (won) {
            g.drawString(font, big, (int) (-font.width(big) / 2F - spread), 0, fade(color, a * .18F), false);
            g.drawString(font, big, (int) (-font.width(big) / 2F + spread), 0, fade(color, a * .18F), false);
        }
        g.drawString(font, big, -font.width(big) / 2, 0, fade(color, a), true);
        ps.popPose();
        if (!won) {
            g.drawCenteredString(font, small, cx, cy + 14, fade(0xe6dfcf, a));
            int lw = (int) (Math.min(1, t / 30) * 110);
            g.fill(cx - lw, cy + 9, cx + lw, cy + 10, fade(color, a * .8F));
        }
    }

    /** Name and riddle of a sleeping place. */
    private static void riddle(GuiGraphics g, Font font, float t) {
        float a = Math.clamp(Math.min(t / 16, (hint.life() - t) / 26), 0, 1);
        if (a <= .02F) return;
        String n = dev.toin.zenith.shrine.Sites.NAMES.get(Math.clamp((int) hint.q(), 0, 10));
        Component place = Component.translatable("shrine.zenith.place." + n), line = Component.translatable(hint.p() > 0 ? "shrine.zenith.quiet" : "shrine.zenith.hint." + n);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 4, c = Effect.shade(hint.color(), 1.3), w = (int) (Math.min(1, t / 24) * 90);
        g.fillGradient(cx - 170, cy - 26, cx + 170, cy, fade(0, 0), fade(0, a * .5F));
        g.fillGradient(cx - 170, cy, cx + 170, cy + 28, fade(0, a * .5F), fade(0, 0));
        var ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy - 14, 0);
        ps.scale(1.5F, 1.5F, 1);
        g.drawString(font, place, -font.width(place) / 2, 0, fade(c, a), true);
        ps.popPose();
        g.fill(cx - w, cy + 2, cx + w, cy + 3, fade(c, a * .8F));
        int yy = cy + 8;
        for (var l : font.split(line, 300)) {
            g.drawString(font, l, cx - font.width(l) / 2, yy, fade(0xe6dfcf, a), true);
            yy += 10;
        }
    }

    private static void tint(GuiGraphics g, float t) {
        Fx f = FxWorld.tint;
        float a = Math.clamp(Math.min(t / 10, (f.life() - t) / 12), 0, 1) * f.p();
        if (a <= .01F) return;
        int w = g.guiWidth(), h = g.guiHeight();
        g.fillGradient(0, 0, w, h / 3, fade(f.color(), a * .55F), fade(f.color(), a * .12F));
        g.fill(0, h / 3, w, h * 2 / 3, fade(f.color(), a * .12F));
        g.fillGradient(0, h * 2 / 3, w, h, fade(f.color(), a * .12F), fade(f.color(), a * .55F));
    }

    /** Ring around the crosshair, as in the games that this fight salutes. */
    private static void ring(GuiGraphics g) {
        float a = Math.min(1, ClientPlay.showStamina / 12F), s = ClientPlay.stamina;
        float cx = g.guiWidth() / 2F, cy = g.guiHeight() / 2F;
        int col = s < .25F ? 0xff5a3c : ClientPlay.gripping ? 0xffffff : 0x7ff0dc;
        arc(g, cx, cy, 11, 14.5F, 1, fade(0x101418, a * .55F));
        arc(g, cx, cy, 11.6F, 13.9F, s, fade(col, a * .95F));
    }

    private static void arc(GuiGraphics g, float cx, float cy, float r0, float r1, float k, int argb) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int n = Math.max(2, (int) (48 * k));
        for (int i = 0; i <= n; i++) {
            double q = -Math.PI / 2 + Math.TAU * k * i / n;
            float c = (float) Math.cos(q), s = (float) Math.sin(q);
            b.addVertex(m, cx + c * r0, cy + s * r0, 0).setColor(argb);
            b.addVertex(m, cx + c * r1, cy + s * r1, 0).setColor(argb);
        }
        MeshData d = b.build();
        if (d != null) BufferUploader.drawWithShader(d);
        RenderSystem.enableCull();
    }
}
