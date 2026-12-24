package dev.toin.zenith.client;

import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The larger cues: waves, storms, lightning, living marks on the ground. */
final class Wonders {
    private Wonders() {}

    private static double out(double k) {
        k = Math.clamp(k, 0, 1);
        return 1 - (1 - k) * (1 - k) * (1 - k);
    }

    private static double gate(double t, double life, double a, double b) {
        return Math.clamp(t / a, 0, 1) * Math.clamp((life - t) / b, 0, 1);
    }

    private static Entity entity(int id) {
        var l = Minecraft.getInstance().level;
        return l == null ? null : l.getEntity(id);
    }

    private static Vec3 follow(Fx f, double t, float partial) {
        Vec3 a = f.a().add(f.b().scale(t));
        if (f.c().y > 0 && f.kind() == Fx.Kind.TORNADO && entity(f.entity()) != null) {
            Vec3 e = entity(f.entity()).getPosition(partial);
            return new Vec3(e.x, a.y, e.z);
        }
        return a;
    }

    // ---- particles ----
    static void tick(Fx f, int age) {
        Random r = Sparks.RND;
        int c = f.color(), life = f.ticks();
        double k = age / (double) Math.max(1, life);
        Vec3 a = f.a();
        switch (f.kind()) {
            case WAVE -> {
                Vec3 v = f.b(), d = v.normalize(), s = new Vec3(-d.z, 0, d.x), o = a.add(v.scale(age));
                double w = f.p(), h = f.c().z * grow(age, life);
                for (int i = 0; i < 16; i++) {
                    double x = (r.nextDouble() * 2 - 1) * w;
                    if (Math.abs(x - f.c().x) < f.c().y) continue;
                    Vec3 q = o.add(s.scale(x));
                    if (i % 3 == 0) Sparks.add(Sparks.SMOKE, q.add(0, h * (.75 + r.nextDouble() * .3), 0), d.scale(.35).add(0, .1, 0), .5, 0xd6eef4, 18).grow(1.6).alpha(.5);
                    else Sparks.add(Sparks.STREAK, q.add(0, h * r.nextDouble(), 0), d.scale(.5 + r.nextDouble() * .5).add(0, .2 + r.nextDouble() * .3, 0), .09, i % 2 == 0 ? 0xffffff : c, 16).grav(.05);
                }
            }
            case GROUND -> {
                if (age >= life - 3) return;
                int m = (int) f.q();
                double R = f.p(), q = r.nextDouble() * Math.TAU, d = R * Math.sqrt(r.nextDouble());
                Vec3 p = a.add(f.b().scale(age)).add(Math.cos(q) * d, .1, Math.sin(q) * d);
                int n = R > 9 ? 3 : 1;
                for (int i = 0; i < n; i++) switch (m) {
                    case 0 -> Sparks.add(Sparks.STREAK, p, new Vec3(-Math.sin(q), .12, Math.cos(q)).scale(.35), .08, 0xe8fbff, 14).grav(.02);
                    case 1 -> {
                        if (r.nextInt(2) == 0) Sparks.add(r.nextInt(3) == 0 ? Sparks.FLAME : Sparks.GLOW, p, new Vec3(0, .06 + r.nextDouble() * .12, 0), .12 + r.nextDouble() * .2, i == 0 ? 0xffd27a : c, 24).drag(.98);
                    }
                    case 5, 3, 6 -> Sparks.add(m == 3 ? Sparks.GLOW : Sparks.STAR, p, new Vec3(0, .05 + r.nextDouble() * .07, 0), .12, r.nextInt(3) == 0 ? 0xffffff : c, 26).drag(1);
                    default -> {
                        if (age % 3 == 0) Sparks.add(Sparks.STAR, p, new Vec3(0, .05, 0), .12, c, 20).drag(1);
                    }
                }
            }
            case TORNADO -> {
                Vec3 o = follow(f, age, 1);
                for (int i = 0; i < (f.p() > 4 ? 9 : 4); i++) {
                    double h = r.nextDouble(), q = r.nextDouble() * Math.TAU, R = f.p() * profile(h) * (1 + r.nextDouble() * .3);
                    Vec3 p = o.add(Math.cos(q) * R, h * f.q(), Math.sin(q) * R);
                    if (i % 4 == 0) Sparks.add(Sparks.SMOKE, p, new Vec3(-Math.sin(q), .12, Math.cos(q)).scale(.5), .5, 0x9fb0ba, 18).grow(1.3).alpha(.3);
                    else Sparks.add(Sparks.STREAK, p, new Vec3(-Math.sin(q), .35, Math.cos(q)).scale(.8), .08, i % 2 == 0 ? 0xffffff : c, 9);
                }
            }
            case RING_WALL -> {
                double R = f.p() + (f.c().y - f.p()) * k;
                for (int i = 0; i < Math.min(18, 4 + R * .5); i++) {
                    double q = r.nextDouble() * Math.TAU;
                    Sparks.add(i % 3 == 0 ? Sparks.STAR : Sparks.STREAK, a.add(Math.cos(q) * R, r.nextDouble() * f.q() * .6, Math.sin(q) * R), new Vec3(-Math.sin(q) * .4, .15, Math.cos(q) * .4), .12, i % 4 == 0 ? 0xffffff : c, 16);
                }
            }
            case GEYSER -> {
                if (age > life * .6) return;
                for (int i = 0; i < 5 + f.p() * 2; i++) {
                    double q = r.nextDouble() * Math.TAU, s = f.p() * r.nextDouble() * .7;
                    Vec3 v = new Vec3(Math.cos(q) * .16, .5 + r.nextDouble() * Math.sqrt(f.q()) * .28, Math.sin(q) * .16);
                    if (i % 3 == 0) Sparks.add(Sparks.SMOKE, a.add(Math.cos(q) * s, .4, Math.sin(q) * s), v.scale(.6), f.p() * .22, 0xe4f3f7, 26).grow(f.p() * .7).alpha(.4);
                    else Sparks.add(Sparks.STREAK, a.add(Math.cos(q) * s, .3, Math.sin(q) * s), v, .1, i % 2 == 0 ? 0xffffff : c, 24).grav(.045);
                }
            }
            case SPIKES -> {
                if (age == 0) for (int i = 0; i < 6; i++) Sparks.add(Sparks.SHARD, a.add(Sparks.ball().scale(f.p() * .6)), Sparks.ball().scale(.25).add(0, .3, 0), .12, c, 22).grav(.03);
            }
            default -> {}
        }
    }

    /** All at once. */
    static void burst(Fx f) {
        Random r = Sparks.RND;
        Vec3 a = f.a();
        int c = f.color();
        if (f.kind() == Fx.Kind.PETALS) {
            for (int i = 0; i < f.q(); i++) {
                double q = r.nextDouble() * Math.TAU, d = f.p() * Math.sqrt(r.nextDouble());
                Sparks.P p = Sparks.add(Sparks.SHARD, a.add(Math.cos(q) * d, (r.nextDouble() - .3) * f.p() * .5, Math.sin(q) * d), new Vec3(-Math.sin(q) * .12, .05 + r.nextDouble() * .10, Math.cos(q) * .12), .13 + r.nextDouble() * .12, i % 4 == 0 ? 0xffffff : c, (int) (f.life() * (.5 + .5 * r.nextDouble()))).drag(.985).grav(.0035);
                p.end = p.size * .7F;
            }
        } else {
            Vec3 d = f.b().normalize();
            for (int i = 0; i < 22; i++) {
                Vec3 v = d.scale(.45 + r.nextDouble() * .75).add(Sparks.ball().scale(.13 * f.p()));
                if (i % 5 == 0) Sparks.add(Sparks.SMOKE, a.add(d.scale(1.5)), v.scale(.8).add(0, .05, 0), .5, 0x2c211c, 26).grow(2.2).alpha(.4);
                else Sparks.add(i % 3 == 0 ? Sparks.GLOW : Sparks.FLAME, a.add(Sparks.ball().scale(.3 * f.p())), v, (.45 + r.nextDouble() * .7) * Math.max(1, f.p()), (c & 255) > (c >> 16 & 255) ? i % 7 == 0 ? 0xe6f6ff : i % 2 == 0 ? Effect.shade(c, .6) : c : i % 7 == 0 ? 0xffe0a0 : i % 2 == 0 ? 0xff3c0a : c, (int) (f.life() * (.5 + .5 * r.nextDouble()))).grow(1.5).drag(.95).alpha(.5);
            }
        }
    }

    private static double grow(double t, double life) {
        return out((t + 2) / 9) * Math.clamp((life - t) / 9, 0, 1);
    }

    private static double profile(double h) {
        return .42 + .75 * Math.pow(h, 1.5);
    }

    // ---- drawing ----
    static void draw(Effect e, Pen p, double t, double life, double k, double seed) {
        Fx f = e.f;
        int c = f.color();
        Vec3 a = f.a(), b = f.b();
        switch (f.kind()) {
            case WAVE -> wave(f, p, t, life, seed);
            case SPIKES -> spikes(f, p, t, life, seed);
            case BOLT -> {
                double g = gate(t, life, .6, life * .7);
                p.begin(FxShaders.beam, 9, 1, 0, seed);
                strand(p, new Random((long) (seed * 977) + (long) (t / 2)), a, b, f.p(), c, g, (int) f.q(), 0);
                p.end();
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.glow(p, b, 2.4 + f.p() * 4, c, g);
                Effect.star(p, b, 3 + f.p() * 4, 0xffffff, g * .8);
                p.end();
            }
            case GROUND -> ground(e, p, t, life, k, seed);
            case TORNADO -> {
                Vec3 o = follow(f, t, p.partial);
                double g = gate(t, life, 8, 10);
                p.dim = .16;
                for (int l = 0; l < 2; l++) {
                    p.begin(FxShaders.wall, f.c().x, k, seed + l * 3, 6);
                    tube(p, o, f.p() * (l == 0 ? 1 : .55), f.q() * (l == 0 ? 1 : .92), 0, c, g * (l == 0 ? .85 : 1), true, t * .05 * (l == 0 ? 1 : -1.6));
                    p.end();
                }
                p.dim = .46;
            }
            case RING_WALL -> {
                double R = f.p() + (f.c().y - f.p()) * k, g = gate(t, life, 8, 10);
                p.dim = f.c().x == 0 ? .12 : .3;
                p.begin(FxShaders.wall, f.c().x, k, seed, Math.max(6, R * 6.28 / f.q()));
                tube(p, a, R, f.q() * out((t + 1) / 10) * Math.clamp((life - t) / 8, .2, 1), 0, c, g, false, 0);
                p.end();
                p.dim = .46;
            }
            case GEYSER -> {
                double h = f.q() * out(t / 6) * Math.clamp((life - t) / (life * .5), 0, 1), g = gate(t, life, 1, 6);
                int m = c == 0xffd98a && f.p() < 2 ? 3 : (c & 255) > (c >> 16) ? 0 : 4;
                p.dim = .18;
                p.begin(FxShaders.wall, m, k, seed, 5);
                tube(p, a.add(0, -.2, 0), f.p() * .55, h, 0, c, g, false, t * .06);
                tube(p, a.add(0, -.2, 0), f.p() * .85, h * .55, 0, c, g * .7, true, -t * .05);
                p.end();
                p.dim = .46;
            }
            case LINK -> {
                Entity s = entity(f.entity()), o = entity((int) f.q());
                if (s == null || o == null) return;
                Vec3 x = s instanceof ZBoss z ? z.getPosition(p.partial).add(z.center().subtract(z.position())) : s.getPosition(p.partial).add(0, s.getBbHeight() / 2, 0), y = o.getPosition(p.partial).add(0, o.getBbHeight() * .65, 0);
                p.beam(y, x, f.p() * (1.1 + .25 * Math.sin(t * .5)), .75, c, 0, f.q());
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.glow(p, y, f.p() * 9, c, .5);
                p.end();
            }
            case CHAIN -> {
                Vec3 s = e.origin(p.partial, 0, 0, 0);
                double g = gate(t, life, 2, 6), q = out(t / 5) * (t > life * .5 && f.color() == 0x3dffb4 ? Math.max(.1, 1 - (t - life * .5) / (life * .5)) : 1);
                Vec3 end = f.b().equals(f.a()) ? bossCentre(f, p) : f.b();
                p.beam(s, s.lerp(end, q), f.p(), g, c, 0, seed);
            }
            default -> {}
        }
    }

    private static Vec3 bossCentre(Fx f, Pen p) {
        return entity(f.entity()) instanceof ZBoss z ? z.getPosition(p.partial).add(z.center().subtract(z.position())) : f.b();
    }

    private static void strand(Pen p, Random r, Vec3 a, Vec3 b, double w, int c, double g, int forks, int depth) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        int n = Math.max(3, Math.min(14, (int) (len / 3.2)));
        Vec3 x = Math.abs(d.y) > len * .8 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), s = d.cross(x).normalize(), u = d.cross(s).normalize(), last = a;
        for (int i = 1; i <= n; i++) {
            double j = i == n ? 0 : len * .055;
            Vec3 q = a.add(d.scale(i / (double) n)).add(s.scale((r.nextDouble() - .5) * 2 * j)).add(u.scale((r.nextDouble() - .5) * 2 * j));
            p.ribbon(last, q, w * (depth == 0 ? 1.7 : 1), c, g);
            if (depth == 0) p.ribbon(last, q, w * .6, 0xffffff, g);
            if (depth == 0 && forks > 0 && r.nextInt(3) == 0) {
                forks--;
                strand(p, r, q, q.add(d.scale(.16 + r.nextDouble() * .14)).add(s.scale((r.nextDouble() - .5) * len * .3)).add(u.scale((r.nextDouble() - .5) * len * .3)), w * .55, c, g * .8, 0, 1);
            }
            last = q;
        }
    }

    /** Standing tube of wall shader. */
    private static void tube(Pen p, Vec3 o, double R, double h, double lean, int c, double g, boolean funnel, double turn) {
        int n = R > 12 ? 48 : 20, m = funnel ? 7 : 2;
        for (int j = 0; j < m; j++) {
            double v0 = j / (double) m, v1 = (j + 1.0) / m, r0 = R * (funnel ? profile(v0) : 1), r1 = R * (funnel ? profile(v1) : 1);
            double sx0 = funnel ? Math.sin(v0 * 5 + turn * 9) * R * .16 * v0 : 0, sx1 = funnel ? Math.sin(v1 * 5 + turn * 9) * R * .16 * v1 : 0;
            for (int i = 0; i < n; i++) {
                double q0 = Math.TAU * i / n + turn, q1 = Math.TAU * (i + 1) / n + turn, u0 = i / (double) n, u1 = (i + 1.0) / n;
                p.v(o.x + Math.cos(q0) * r0 + sx0, o.y + v0 * h, o.z + Math.sin(q0) * r0, u0, v0, c, g);
                p.v(o.x + Math.cos(q1) * r0 + sx0, o.y + v0 * h, o.z + Math.sin(q1) * r0, u1, v0, c, g);
                p.v(o.x + Math.cos(q1) * r1 + sx1, o.y + v1 * h, o.z + Math.sin(q1) * r1, u1, v1, c, g);
                p.v(o.x + Math.cos(q0) * r1 + sx1, o.y + v1 * h, o.z + Math.sin(q0) * r1, u0, v1, c, g);
            }
        }
    }

    private static void wave(Fx f, Pen p, double t, double life, double seed) {
        Vec3 v = f.b(), d = v.normalize(), s = new Vec3(-d.z, 0, d.x), o = f.a().add(v.scale(t));
        double w = f.p(), h = f.c().z * grow(t, life), gap = f.c().x, open = f.c().y;
        int n = Math.max(12, (int) (w * 1.7));
        p.dim = .10;
        // Three sheets, one behind the other, give the wall a body and a curling crest.
        for (int l = 0; l < 3; l++) {
            double back = l * -1.5, hh = h * (1 - l * .17), lean = (l == 0 ? 1.5 : .5) * h / 7;
            p.begin(FxShaders.wall, 0, t / life, seed + l * 4, 2 * w / Math.max(1, hh));
            for (int i = 0; i < n; i++) {
                double x0 = -w + 2 * w * i / n, x1 = -w + 2 * w * (i + 1) / n;
                if (open > 0) {
                    if (x0 > gap - open && x1 < gap + open) continue;
                    if (x0 < gap - open && x1 > gap - open) x1 = gap - open;
                    if (x0 < gap + open && x1 > gap + open) x0 = gap + open;
                }
                double e0 = edge(x0, w, gap, open) * crest(x0, seed + l, t), e1 = edge(x1, w, gap, open) * crest(x1, seed + l, t), b0 = bend(x0, seed, t), b1 = bend(x1, seed, t);
                Vec3 p0 = o.add(s.scale(x0)).add(d.scale(back + b0)), p1 = o.add(s.scale(x1)).add(d.scale(back + b1));
                int m = 4;
                for (int j = 0; j < m; j++) {
                    double y0 = j / (double) m, y1 = (j + 1.0) / m, c0 = lean * y0 * y0, c1 = lean * y1 * y1;
                    p.v(p0.add(d.scale(c0)).add(0, y0 * hh * e0 - .3, 0), i / (double) n, y0, f.color(), 1);
                    p.v(p1.add(d.scale(c0)).add(0, y0 * hh * e1 - .3, 0), (i + 1.0) / n, y0, f.color(), 1);
                    p.v(p1.add(d.scale(c1)).add(0, y1 * hh * e1 - .3, 0), (i + 1.0) / n, y1, f.color(), 1);
                    p.v(p0.add(d.scale(c1)).add(0, y1 * hh * e0 - .3, 0), i / (double) n, y1, f.color(), 1);
                }
            }
            p.end();
        }
        p.dim = .46;
    }

    private static double bend(double x, double seed, double t) {
        return Math.sin(x * .22 + seed + t * .06) * .9;
    }

    private static double edge(double x, double w, double gap, double open) {
        double q = Math.clamp((w - Math.abs(x)) / 7 + .04, 0, 1);
        q = Math.sin(q * Math.PI / 2);
        return open > 0 ? q * Math.min(1, .3 + (Math.abs(x - gap) - open) / 4) : q;
    }

    private static double crest(double x, double seed, double t) {
        return .86 + .10 * Math.sin(x * .55 + seed * 3 + t * .13) + .07 * Math.sin(x * 1.37 - t * .21 + seed);
    }

    private static void spikes(Fx f, Pen p, double t, double life, double seed) {
        Random r = new Random((long) (seed * 991));
        double up = out((t + .8) / 3.4) * Math.clamp((life - t) / 7, 0, 1), R = f.p(), H = f.q();
        int n = (int) Math.clamp(4 + R * 2.2, 5, 16);
        p.dim = .14;
        int root = shade(f.color(), .22), waist = shade(f.color(), .62);
        p.begin(FxShaders.galaxy, 1.1, f.life() >> 16, 0, 0);
        for (int i = 0; i < n; i++) {
            double q = Math.TAU * i / n + r.nextDouble() * .6, d = i == 0 ? 0 : R * (.35 + .5 * r.nextDouble()), h = H * (i == 0 ? 1 : .45 + .4 * r.nextDouble()) * up, w = .22 + H * .055;
            Vec3 b = f.a().add(Math.cos(q) * d, -.2, Math.sin(q) * d), tip = b.add(Math.cos(q) * d * .55 + (r.nextDouble() - .5), h, Math.sin(q) * d * .55 + (r.nextDouble() - .5)), mid = b.lerp(tip, .5).add(Math.cos(q) * w * .8, 0, Math.sin(q) * w * .8);
            for (int j = 0; j < 4; j++) {
                double a0 = Math.PI / 2 * j + q, a1 = a0 + Math.PI / 2;
                Vec3 x0 = new Vec3(Math.cos(a0) * w, 0, Math.sin(a0) * w), x1 = new Vec3(Math.cos(a1) * w, 0, Math.sin(a1) * w);
                p.v(b.add(x0), 0, 1, root, 1);
                p.v(b.add(x1), 1, 1, root, 1);
                p.v(mid.add(x1.scale(.62)), 1, .5, waist, 1);
                p.v(mid.add(x0.scale(.62)), 0, .5, waist, 1);
                p.v(mid.add(x0.scale(.62)), 0, .5, waist, 1);
                p.v(mid.add(x1.scale(.62)), 1, .5, waist, 1);
                p.v(tip, .55, 0, f.color(), 1);
                p.v(tip, .45, 0, f.color(), 1);
            }
        }
        p.end();
        p.dim = .46;
    }

    private static int shade(int c, double k) {
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    private static void ground(Effect e, Pen p, double t, double life, double k, double seed) {
        Fx f = e.f;
        int m = (int) f.q();
        double g = gate(t, life, m == 2 && life < 60 ? 1 : 7, m == 2 && life < 60 ? 2 : 10), p1 = m == 4 ? Math.min(1, t / 14) : k, p3 = 0;
        if (m == 2) {
            // Hands of the clock, given as the yaw at the start and the turn per tick.
            p1 = -Math.toRadians(f.c().x + f.c().y * (t + 1));
            p3 = -Math.toRadians(f.c().x + f.c().z * (t + 1));
        }
        p.dim = m == 0 || m == 8 ? .10 : m == 4 ? .16 : .34;
        p.begin(FxShaders.ground, m, p1, seed, p3);
        double s = m == 0 || m == 1 ? .55 + .45 * out(t / 12) : 1;
        if (e.ground != null) e.ground.draw(p, 1.01 / s, f.color(), g);
        else p.quad(f.a().add(f.b().scale(t)), new Vec3(f.p(), 0, 0), new Vec3(0, 0, f.p()), f.color(), g);
        p.end();
        p.dim = .46;
        if (m == 6) {
            p.begin(FxShaders.spark, 0, 0, 0, 0);
            Effect.glow(p, f.a().add(0, .8, 0), f.p() * 1.5, f.color(), .5 * g);
            p.end();
        }
    }
}
