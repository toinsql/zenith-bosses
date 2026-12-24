package dev.toin.zenith.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;

/** Draws camera-relative geometry with one effect shader at a time. Colours are premultiplied, so light adds and smoke covers. */
final class Pen {
    final Vec3 cam, right, up, look;
    final float time, partial;
    /** True while drawing the glow mask. */
    boolean mask;
    /** Share of the light that feeds the glow. */
    double dim = .46;
    /** Draws flares in front of what they touch, so that the floor does not cut them. */
    boolean lift;
    private ShaderInstance shader;
    private BufferBuilder buf;

    Pen(Vec3 cam, Vec3 right, Vec3 up, Vec3 look, float time, float partial) {
        this.cam = cam;
        this.right = right;
        this.up = up;
        this.look = look;
        this.time = time;
        this.partial = partial;
    }

    Pen begin(ShaderInstance s, double p0, double p1, double p2, double p3) {
        shader = s;
        s.safeGetUniform("Time").set(time);
        s.safeGetUniform("P").set((float) p0, (float) p1, (float) p2, (float) p3);
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        return this;
    }

    void end() {
        MeshData m = buf.build();
        buf = null;
        if (m == null) return;
        ShaderInstance s = shader;
        RenderSystem.setShader(() -> s);
        BufferUploader.drawWithShader(m);
    }

    void v(double x, double y, double z, double u, double w, int rgb, double a) {
        if (mask) a *= dim;
        buf.addVertex((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).setUv((float) u, (float) w)
                .setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Math.clamp(a, 0, 1) * 255));
    }

    void v(Vec3 p, double u, double w, int rgb, double a) {
        v(p.x, p.y, p.z, u, w, rgb, a);
    }

    /** Quad around c along the axes x and y, with uv from -1 to 1. */
    void quad(Vec3 c, Vec3 x, Vec3 y, int rgb, double a) {
        v(c.x - x.x - y.x, c.y - x.y - y.y, c.z - x.z - y.z, -1, -1, rgb, a);
        v(c.x + x.x - y.x, c.y + x.y - y.y, c.z + x.z - y.z, 1, -1, rgb, a);
        v(c.x + x.x + y.x, c.y + x.y + y.y, c.z + x.z + y.z, 1, 1, rgb, a);
        v(c.x - x.x + y.x, c.y - x.y + y.y, c.z - x.z + y.z, -1, 1, rgb, a);
    }

    void board(Vec3 c, double size, int rgb, double a) {
        quad(c, right.scale(size), up.scale(size), rgb, a);
    }

    /** Beam from a to b that always shows its full width to the camera. */
    void beam(Vec3 a, Vec3 b, double half, double alpha, int rgb, double voidCore, double seed) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < .01) return;
        begin(FxShaders.beam, len / Math.max(.35, half) * .55, 1, voidCore, seed);
        ribbon(a, b, half, rgb, alpha);
        end();
    }

    void ribbon(Vec3 a, Vec3 b, double half, int rgb, double alpha) {
        Vec3 d = b.subtract(a), dn = d.normalize();
        int n = Math.max(1, (int) Math.min(24, d.length() / 4));
        for (int i = 0; i < n; i++) {
            Vec3 p = a.add(d.scale((double) i / n)), q = a.add(d.scale((i + 1.0) / n));
            Vec3 sp = side(dn, p).scale(half), sq = side(dn, q).scale(half);
            v(p.subtract(sp), (double) i / n, -1, rgb, alpha);
            v(q.subtract(sq), (i + 1.0) / n, -1, rgb, alpha);
            v(q.add(sq), (i + 1.0) / n, 1, rgb, alpha);
            v(p.add(sp), (double) i / n, 1, rgb, alpha);
        }
    }

    private Vec3 side(Vec3 d, Vec3 p) {
        Vec3 s = d.cross(cam.subtract(p));
        return s.lengthSqr() < 1e-6 ? right : s.normalize();
    }

    void sphere(Vec3 c, double r, int rgb, double a) {
        shader.safeGetUniform("Center").set((float) (c.x - cam.x), (float) (c.y - cam.y), (float) (c.z - cam.z));
        int n = r > 20 ? 40 : 28, m = n / 2;
        for (int i = 0; i < m; i++) for (int j = 0; j < n; j++) {
            ball(c, r, i, j, n, m, rgb, a);
            ball(c, r, i, j + 1, n, m, rgb, a);
            ball(c, r, i + 1, j + 1, n, m, rgb, a);
            ball(c, r, i + 1, j, n, m, rgb, a);
        }
    }

    private void ball(Vec3 c, double r, int i, int j, int n, int m, int rgb, double a) {
        double p = Math.PI * i / m, t = Math.TAU * j / n;
        v(c.x + r * Math.sin(p) * Math.cos(t), c.y + r * Math.cos(p), c.z + r * Math.sin(p) * Math.sin(t), (double) j / n, (double) i / m, rgb, a);
    }
}
