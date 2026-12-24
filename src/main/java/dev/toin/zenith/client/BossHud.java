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
import dev.toin.zenith.net.Caption;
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
    private static Caption say, goal, chapter;
    private static int sayAge, goalAge, chapterAge;
    /** Bar colours of her four forms. */
    private static final int[] FORMS = {0x4fd8ff, 0x3a7bff, 0xc86bff, 0xffcf6a};

    private BossHud() {}

    static void title(Fx f) {
        // The last page is the victory.
        if (f.kind() == Fx.Kind.FELLED && chapter != null && chapter.kind() == Caption.Kind.ERA) return;
        title = f;
        titleAge = 0;
    }

    static void caption(Caption c) {
        switch (c.kind()) {
            case SAY -> {
                say = c;
                sayAge = 0;
            }
            case GOAL -> {
                if (goal == null || !goal.text().equals(c.text())) goalAge = 0;
                goal = c.text().getString().isEmpty() ? null : c;
                goalTicks = c.life();
            }
            default -> {
                chapter = c;
                chapterAge = 0;
            }
        }
    }

    private static int goalTicks;

    static void hint(Fx f) {
        hint = f;
        hintAge = 0;
    }

    static void clear() {
        hint = null;
        say = goal = null;
        // The last page stays while the way home opens.
        if (chapter != null && chapter.kind() != Caption.Kind.ERA) chapter = null;
        title = null;
        last = null;
        seen = 0;
    }

    static void tick(ZBoss b) {
        if (title != null && ++titleAge > title.life()) title = null;
        if (hint != null && ++hintAge > hint.life()) hint = null;
        if (say != null && ++sayAge > say.life() + 20) say = null;
        if (chapter != null && ++chapterAge > chapter.life()) chapter = null;
        if (goal != null) {
            goalAge++;
            if (goal.life() > 0 && --goalTicks <= 0) goal = null;
        }
        if (b != last) {
            if (b != null) {
                last = b;
                shown = trail = b.barProgress();
            }
        }
        boolean on = b != null && !b.rising() && !(b instanceof dev.toin.zenith.entity.Titan t && t.dawn());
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
        if (say != null) speech(g, mc.font, sayAge + pt);
        if (goal != null && seen > .01F) task(g, mc.font, goalAge + pt);
        if (chapter != null) page(g, mc.font, chapterAge + pt);
        else if (title != null) card(g, mc.font, titleAge + pt);
        else if (hint != null) riddle(g, mc.font, hintAge + pt);
        if (ClientPlay.showStamina > 0) ring(g);
    }

    /** The same colour, light enough to read on any sky. */
    private static int pale(int c) {
        int r = 0;
        for (int k = 0; k <= 16; k += 8) r |= (int) ((c >> k & 255) * .55 + 255 * .45) << k;
        return r;
    }

    private static int fade(int rgb, float a) {
        return (int) (Math.clamp(a, 0, 1) * 255) << 24 | rgb & 0xffffff;
    }

    /** What she says, letter by letter. */
    private static void speech(GuiGraphics g, Font font, float t) {
        float a = Math.clamp(Math.min(t / 6, (say.life() + 20 - t) / 16), 0, 1);
        if (a <= .02F) return;
        String s = say.text().getString();
        int n = Math.min(s.length(), (int) (t * 1.15F) + 1), cx = g.guiWidth() / 2, cy = g.guiHeight() - 62, w = Math.min(g.guiWidth() / 2 - 8, font.width(s) / 2 + 40);
        g.fillGradient(cx - w, cy - 8, cx + w, cy + 6, fade(0, 0), fade(0x02040a, a * .62F));
        g.fillGradient(cx - w, cy + 6, cx + w, cy + 20, fade(0x02040a, a * .62F), fade(0, 0));
        // The line keeps its place while it is being written.
        g.drawString(font, Component.literal(s.substring(0, n)).withStyle(net.minecraft.ChatFormatting.ITALIC), cx - font.width(s) / 2, cy + 2, fade(pale(say.color()), a), true);
    }

    /** What to do now, and how long is left for it. */
    private static void task(GuiGraphics g, Font font, float t) {
        float a = Math.clamp(t / 8, 0, 1) * seen;
        if (a <= .02F) return;
        String s = goal.text().getString() + (goal.of() > 0 ? "  " + goal.have() + "/" + goal.of() : "") + (goalTicks > 0 ? "  " + (goalTicks + 19) / 20 + "s" : "");
        int cx = g.guiWidth() / 2, y = 42, w = font.width(s) / 2 + 8;
        g.fillGradient(cx - w, y - 3, cx + w, y + 11, fade(0x05070d, a * .55F), fade(0x05070d, a * .30F));
        g.drawString(font, s, cx - font.width(s) / 2, y, fade(goalTicks > 0 && goalTicks < 100 && goalTicks % 20 < 10 ? 0xff9a7a : 0xfff0c8, a), true);
    }

    /** Name of a new chapter, or the last page with everyone who was there. */
    private static void page(GuiGraphics g, Font font, float t) {
        float life = chapter.life(), a = Math.clamp(Math.min(t / 14, (life - t) / 30), 0, 1);
        if (a <= .02F) return;
        boolean era = chapter.kind() == Caption.Kind.ERA;
        Component line = era ? Component.translatable("chapter.zenith.era.line") : chapter.more();
        int cx = g.guiWidth() / 2, cy = era ? g.guiHeight() * 2 / 5 : g.guiHeight() / 3, c = Effect.shade(chapter.color(), 1.4);
        var names = era ? font.split(chapter.more(), Math.min(360, g.guiWidth() - 40)) : java.util.List.<net.minecraft.util.FormattedCharSequence>of();
        int low = 34 + names.size() * 11;
        g.fillGradient(0, cy - 44, g.guiWidth(), cy - 8, fade(0, 0), fade(0, a * .5F));
        g.fill(0, cy - 8, g.guiWidth(), cy + low - 20, fade(0, a * .5F));
        g.fillGradient(0, cy + low - 20, g.guiWidth(), cy + low + 6, fade(0, a * .5F), fade(0, 0));
        float s = Math.min((era ? 3.4F : 2.8F) * (1 + t * .0005F), (g.guiWidth() - 24F) / Math.max(1, font.width(chapter.text())));
        var ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy - 4.5F * s - 6, 0);
        ps.scale(s, s, 1);
        g.drawString(font, chapter.text(), -font.width(chapter.text()) / 2, 0, fade(c, a), true);
        ps.popPose();
        int lw = (int) (Math.min(1, t / 34) * 120);
        g.fill(cx - lw, cy + 9, cx + lw, cy + 10, fade(c, a * .8F));
        g.drawCenteredString(font, line, cx, cy + 14, fade(0xe6dfcf, a));
        float b = a * Math.clamp((t - 34) / 24, 0, 1);
        if (b > .02F) for (int i = 0; i < names.size(); i++) g.drawString(font, names.get(i), cx - font.width(names.get(i)) / 2, cy + 32 + i * 11, fade(0xffe6a8, b), true);
    }

    private static void bar(GuiGraphics g, Font font) {
        boolean goddess = last.animator.rig.name.equals("ismare") || last.animator.rig.name.equals("titan");
        boolean fury = last instanceof dev.toin.zenith.entity.Ismare i0 && i0.fury();
        int x = (g.guiWidth() - W) / 2, y = 14, c = !goddess || fury ? last.color() : FORMS[Math.clamp(last.phase() - 1, 0, 3)], in = W - 20;
        float a = seen;
        Component name = last.getDisplayName();
        g.drawString(font, name, x + 11, y - 7, fade(0xf4ecdc, Math.max(a, .02F)), true);
        int bx = x + 10, by = y + 6;
        g.fill(bx, by, bx + in, by + 7, fade(0x0b0a10, a * .85F));
        g.fill(bx, by, bx + (int) (in * trail), by + 7, fade(0xe8d9a0, a * .8F));
        int w = (int) (in * shown);
        g.fillGradient(bx, by, bx + w, by + 7, fade(Effect.shade(c, 1.15), a), fade(Effect.shade(c, .5), a));
        g.fill(bx, by, bx + w, by + 1, fade(0xffffff, a * .45F));
        if (goddess) mood(g, bx, by, w, in, a, fury);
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
        if (goddess) {
            Component form = Component.translatable(fury ? "phase.zenith.fury" : "phase.zenith." + Math.clamp(last.phase(), 1, 4));
            g.drawString(font, form, bx + in - 42 - font.width(form), y - 7, fade(pale(c), Math.max(a, .02F)), true);
        }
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

    /** Closed in ice while nothing reaches her, bright when she is down, and burning in her fury. */
    private static void mood(GuiGraphics g, int bx, int by, int w, int in, float a, boolean fury) {
        long t = System.currentTimeMillis();
        String clip = last.animator.clip();
        boolean closed = last instanceof dev.toin.zenith.entity.Ismare i && i.untouchable() || last instanceof dev.toin.zenith.entity.Titan k && k.untouchable();
        boolean weak = clip.startsWith("stagger") || last instanceof dev.toin.zenith.entity.Titan k && k.open() && !closed;
        if (closed) {
            g.fill(bx, by, bx + in, by + 7, fade(0xbfe2ff, a * .30F));
            for (int i = 0; i < in; i += 12) {
                int p = (int) ((i + t / 40) % in);
                for (int r = 0; r < 7; r++) g.fill(bx + Math.min(in - 1, p + r / 2), by + 6 - r, bx + Math.min(in, p + 3 + r / 2), by + 7 - r, fade(0xeaf6ff, a * .5F));
            }
            g.renderOutline(bx - 1, by - 1, in + 2, 9, fade(0xd8efff, a * .9F));
        } else if (weak) {
            float q = .35F + .35F * (float) Math.sin(t / 90.0);
            g.fill(bx, by, bx + w, by + 7, fade(0xfff6d8, a * q));
            g.renderOutline(bx - 1, by - 1, in + 2, 9, fade(0xffe9a8, a * (.5F + q)));
        } else if (fury) {
            for (int i = 0; i < w; i += 3) {
                int h = (int) (2.5 + 2.5 * Math.sin(t / 70.0 + i * .9) + 1.5 * Math.sin(t / 43.0 + i * .37));
                g.fill(bx + i, by - Math.max(0, h - 2), bx + Math.min(w, i + 2), by + 1, fade(0xff7a4a, a * .55F));
            }
        }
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
