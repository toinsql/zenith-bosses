package dev.toin.zenith.client;

import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** One running cue. Drawn twice per frame: on the scene and on the glow mask. */
final class Effect {
    final Fx f;
    final double seed = Sparks.RND.nextDouble() * 50;
    int age;
    Ground ground;
    private Matrix4f[] ghost;
    private float ghostYaw;
    private dev.toin.zenith.rig.Rig ghostRig;

    Effect(Fx f) {
        this.f = f;
        double pad = switch (f.kind()) {
            case WARN_CIRCLE, WARN_CONE, CRACK -> f.p() * 1.02;
            case SHOCK -> f.p() * 1.08;
            case GROUND -> f.b().equals(Vec3.ZERO) && f.life() > 22 ? f.p() * 1.01 : 0;
            default -> 0;
        };
        if (pad > 0) ground = new Ground(f.a(), pad);
        if (f.kind() == Fx.Kind.AFTERIMAGE && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(f.entity()) instanceof ZBoss b) {
            ghost = b.animator.pose(b.tickCount, null);
            ghostYaw = (float) f.b().x;
            ghostRig = b.animator.rig;
        }
    }

    private static double out(double k) {
        k = Math.clamp(k, 0, 1);
        return 1 - (1 - k) * (1 - k) * (1 - k);
    }

    private static double in(double k) {
        k = Math.clamp(k, 0, 1);
        return k * k;
    }

    /** 1 in the middle, 0 at both ends. */
    private static double gate(double t, double life, double a, double b) {
        return Math.clamp(t / a, 0, 1) * Math.clamp((life - t) / b, 0, 1);
    }

    private Vec3 origin(float partial) {
        String n = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(f.entity()) instanceof ZBoss b ? b.animator.rig.name : "";
        return switch (n) {
            case "heliarch" -> origin(partial, 0, 1.5F, 1.6F);
            case "orogath" -> origin(partial, 0, 4.2F, 5.6F);
            case "maravel" -> origin(partial, 0, 1, 4.4F);
            default -> origin(partial, 0, 0, 0);
        };
    }

    Vec3 origin(float partial, float ox, float oy, float oz) {
        var l = Minecraft.getInstance().level;
        if (l != null && l.getEntity(f.entity()) instanceof ZBoss b) {
            Matrix4f[] m = b.animator.pose(b.tickCount - 1 + partial, null);
            Vector3f v = m[(int) f.q()].transformPosition(new Vector3f(ox, oy, oz));
            double r = Math.toRadians(-net.minecraft.util.Mth.rotLerp(partial, b.yRotO, b.getYRot())), c = Math.cos(r), s = Math.sin(r);
            Vec3 p = b.getPosition(partial);
            return new Vec3(p.x + v.x * c + v.z * s, p.y + v.y, p.z - v.x * s + v.z * c);
        }
        return f.a();
    }

    Vec3 dome(double t) {
        if (f.b().equals(Vec3.ZERO)) return f.a();
        double q = Math.toRadians(f.c().x + f.c().y * t);
        return f.b().add(Math.cos(q) * f.c().z, 0, Math.sin(q) * f.c().z);
    }

    // ---- simulation: particles only ----
    void tick() {
        var r = Sparks.RND;
        int col = f.color(), life = f.life();
        double k = (double) age / Math.max(1, life);
        Vec3 a = f.a();
        switch (f.kind()) {
            case BLACK_HOLE -> {
                for (int i = 0; i < 7; i++) {
                    Vec3 d = Sparks.ball(), p = a.add(d.scale(f.p() * (1.2 + r.nextDouble()))), tan = d.cross(new Vec3(.2, 1, .1)).normalize();
                    Sparks.add(Sparks.STREAK, p, d.scale(-.42).add(tan.scale(.5)), .11, i % 3 == 0 ? 0xffffff : col, 13).drag(1.03);
                }
            }
            case SUN -> {
                double R = sunRadius(age);
                for (int i = 0; i < (f.q() > 0 ? 9 : 5); i++) {
                    Vec3 d = Sparks.ball();
                    Sparks.add(Sparks.STREAK, a.add(d.scale(R * 1.4 + 5 + r.nextDouble() * R)), d.scale(-.5 - R * .035), .13 + R * .012, i % 3 == 0 ? 0xfff0c4 : col, 14).drag(1.02);
                }
            }
            case BEAM_SWEEP -> {
                Vec3 tip = Heliarch.sweep(f.b(), f.c(), k);
                for (int i = 0; i < 9; i++) Sparks.add(i % 2 == 0 ? Sparks.STREAK : Sparks.GLOW, tip, Sparks.ball().add(0, .8, 0).scale(.35 + r.nextDouble() * .7), .12 + r.nextDouble() * .16, i % 3 == 0 ? 0xffffff : col, 16).grav(.03);
                for (int i = 0; i < 3; i++) Sparks.add(Sparks.SMOKE, tip.add(0, .4, 0), Sparks.ball().scale(.12).add(0, .1, 0), .9, 0x3a332c, 34).grow(2.6).alpha(.5);
            }
            case PILLAR -> {
                if (f.p() > .6) for (int i = 0; i < 3; i++) {
                    double q = r.nextDouble() * Math.TAU;
                    Sparks.add(Sparks.GLOW, a.add(Math.cos(q) * f.p(), r.nextDouble() * 2, Math.sin(q) * f.p()), new Vec3(0, .4 + r.nextDouble() * .6, 0), .14, col, 24).drag(.99);
                }
            }
            case METEOR, MOON -> {
                Vec3 p = fall(k);
                boolean moon = f.kind() == Fx.Kind.MOON;
                for (int i = 0; i < (moon ? 12 : 3); i++) Sparks.add(moon ? Sparks.FLAME : Sparks.GLOW, p.add(Sparks.ball().scale(f.p() * (moon ? .95 : .3))), new Vec3(0, .25, 0).add(Sparks.ball().scale(.08)),
                        f.p() * (moon ? .16 : .5), i % 4 == 0 ? 0xffffff : col, moon ? 24 : 12);
            }
            case CRESCENT -> {
                Vec3 p = a.add(f.b().scale(age));
                for (int i = 0; i < 3; i++) Sparks.add(Sparks.STAR, p.add(Sparks.ball().scale(f.p() * .4)), Sparks.ball().scale(.04), .16, i == 0 ? 0xffffff : col, 16);
            }
            case SHOCK -> {
                double R = f.p() * Math.min(1, (age + 1.0) / life);
                int n = (int) Math.min(26, 5 + R * .8);
                for (int i = 0; i < n; i++) {
                    double q = r.nextDouble() * Math.TAU;
                    Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)), p = a.add(d.scale(R));
                    p = new Vec3(p.x, Ground.height(Minecraft.getInstance().level, p.x, p.z, a.y), p.z);
                    Sparks.add(i % 3 == 0 ? Sparks.SMOKE : Sparks.STREAK, p, d.scale(.18).add(0, .16 + r.nextDouble() * .22, 0), i % 3 == 0 ? .7 : .09, i % 3 == 0 ? 0x57525e : col, 16).grav(.025).grow(i % 3 == 0 ? 1.5 : 0).alpha(i % 3 == 0 ? .45 : 1);
                }
            }
            case SEAL -> {
                if (age % 2 == 0) {
                    double q = r.nextDouble() * Math.TAU, R = f.p() * Math.sqrt(r.nextDouble());
                    if (f.b().y > .9) Sparks.add(Sparks.STAR, a.add(Math.cos(q) * R, 0, Math.sin(q) * R), new Vec3(0, .09, 0), .16, col, 30).drag(1);
                }
            }
            case DEATH_LIGHT -> {
                for (int i = 0; i < 3; i++) Sparks.add(Sparks.GLOW, a.add(Sparks.ball().scale(f.p() * .4)), new Vec3(0, .12 + r.nextDouble() * .2, 0), .2, i == 0 ? 0xffffff : col, 40).drag(1);
            }
            case DOME -> {
                Vec3 p = dome(age);
                double q = r.nextDouble() * Math.TAU;
                Sparks.add(Sparks.STAR, p.add(Math.cos(q) * f.p(), .2, Math.sin(q) * f.p()), new Vec3(0, .12, 0), .18, col, 24).drag(1);
            }
            default -> Wonders.tick(f, age);
        }
        age++;
    }

    /** Particles that come out all at once. */
    static void burst(Fx f) {
        var r = Sparks.RND;
        Vec3 a = f.a();
        int col = f.color();
        switch (f.kind()) {
            case BURST -> {
                int n = (int) f.p();
                for (int i = 0; i < n; i++) {
                    Vec3 v = Sparks.ball().scale(f.q() * (.25 + .75 * r.nextDouble())).add(0, f.q() * .18, 0);
                    int kind = i % 5 == 0 ? Sparks.SHARD : i % 5 == 1 ? Sparks.STAR : i % 5 == 2 ? Sparks.GLOW : Sparks.STREAK;
                    Sparks.add(kind, a, v, (.07 + r.nextDouble() * .15) * (1 + f.q() * .35), i % 4 == 0 ? 0xffffff : col, (int) (f.life() * (.45 + .55 * r.nextDouble()))).drag(.9).grav(kind == Sparks.SHARD ? .03 : .008);
                }
            }
            case DUST -> {
                for (int i = 0; i < f.q(); i++) {
                    double q = r.nextDouble() * Math.TAU, s = f.p() * (.2 + .8 * r.nextDouble());
                    Sparks.add(Sparks.SMOKE, a.add(Math.cos(q) * s * .5, .3 + r.nextDouble(), Math.sin(q) * s * .5), new Vec3(Math.cos(q) * s * .055, .04 + r.nextDouble() * .1, Math.sin(q) * s * .055), f.p() * .16, shade(col, .75 + r.nextDouble() * .3), (int) (f.life() * (.6 + .6 * r.nextDouble())))
                            .grow(f.p() * .5).alpha(.55).drag(.93);
                }
            }
            case ROCKS -> {
                for (int i = 0; i < f.q(); i++) {
                    double q = r.nextDouble() * Math.TAU, s = f.p() * Math.sqrt(r.nextDouble());
                    Sparks.P p = Sparks.add(Sparks.ROCK, a.add(Math.cos(q) * s, .2, Math.sin(q) * s), new Vec3(Math.cos(q) * .22, .35 + r.nextDouble() * .75, Math.sin(q) * .22).scale(.6 + f.p() * .05), .12 + r.nextDouble() * .16 + f.p() * .02, shade(col, .4 + r.nextDouble() * .5), f.life()).grav(.055).drag(.98).alpha(.99);
                    p.end = p.size * .8F;
                }
            }
            case AFTERIMAGE -> {
                for (int i = 0; i < 14; i++) Sparks.add(Sparks.GLOW, a.add(Sparks.ball().scale(.5)).add(0, 1, 0), Sparks.ball().scale(.05), .16, col, 14);
            }
            default -> {}
        }
    }

    static int shade(int c, double k) {
        int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
        return r << 16 | g << 8 | b;
    }

    private Vec3 fall(double k) {
        return f.a().lerp(f.b(), f.kind() == Fx.Kind.MOON ? Math.pow(Math.clamp(k, 0, 1), 1.7) : in(k));
    }

    private double sunRadius(double t) {
        double life = f.life(), k = t / life;
        if (f.q() > 0) return f.p() * (.12 + .88 * Math.pow(Math.clamp(k * 1.03, 0, 1), 1.6)) * (1 + .03 * Math.sin(t * .9)) * (k > .955 ? Math.max(.05, 1 - (k - .955) / .045) : 1);
        return f.p() * out(t / 10) * Math.clamp((life - t) / 5, 0, 1);
    }

    // ---- drawing ----
    void draw(Pen p) {
        double t = age - 1 + p.partial, life = f.ticks();
        if (t < 0) t = 0;
        double k = Math.clamp(t / life, 0, 1);
        int c = f.color();
        Vec3 a = f.a(), b = f.b();
        switch (f.kind()) {
            case WARN_CIRCLE -> {
                p.begin(FxShaders.decal, 0, k, seed, 1);
                ground.draw(p, 1.02, c, gate(t, life + 2, 3, 2) * .95);
                p.end();
            }
            case WARN_CONE -> {
                // The cone shader opens towards +x, so the grid is turned by the uv.
                p.begin(FxShaders.decal, 4, k, seed, Math.toRadians(f.q()));
                double yaw = Math.atan2(b.z, b.x), cs = Math.cos(yaw), sn = Math.sin(yaw);
                Vec3 x = new Vec3(cs, 0, sn), z = new Vec3(-sn, 0, cs);
                p.quad(a, x.scale(f.p()), z.scale(f.p()), c, gate(t, life + 2, 4, 3));
                p.end();
            }
            case WARN_LINE -> {
                Vec3 d = b.subtract(a), n = new Vec3(-d.z, 0, d.x).normalize().scale(f.p()), m = a.add(b).scale(.5);
                p.begin(FxShaders.decal, 5, k, seed, d.length() / f.p());
                p.quad(m, d.scale(.5), n, c, gate(t, life + 2, 2, 2));
                p.end();
            }
            case SEAL -> {
                Vec3 n = b.normalize(), x = Math.abs(n.y) > .9 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0)).normalize(), y = n.cross(x);
                double g = gate(t, life, 3, 10);
                p.begin(FxShaders.decal, 1, Math.min(1, t / Math.min(18, life * .4)), Math.floor(seed), 1);
                p.quad(a, x.scale(f.p()), y.scale(f.p()), c, g);
                p.end();
                p.begin(FxShaders.decal, 1, Math.min(1, t / Math.min(26, life * .5)), Math.floor(seed) + 5, 1);
                p.quad(a.add(n.scale(.25 + f.p() * .03)), y.scale(f.p() * .62), x.scale(f.p() * .62), 0xffffff, g * .4);
                p.end();
            }
            case SHOCK -> {
                double R = Math.max(.4, f.p() * Math.min(1, (t + 1) / life));
                p.begin(FxShaders.decal, 2, k, seed, 1);
                ground.draw(p, f.p() * 1.08 / R * .93, c, 1 - k * k * k);
                p.end();
            }
            case CRACK -> {
                p.begin(FxShaders.decal, 3, k, seed, 1);
                ground.draw(p, 1.02, c, Math.clamp(t / 2, 0, 1));
                p.end();
            }
            case BEAM -> p.beam(a, b, f.p() * (1.5 - k * .6), gate(t, life, 1.5, life * .6), c, f.q(), seed);
            case BEAM_SWEEP -> {
                Vec3 o = origin(p.partial), tip = Heliarch.sweep(b, f.c(), k);
                double g = gate(t, life, 3, 4);
                p.beam(o, tip, f.p() * 1.9 * (.6 + .4 * g), g, c, 0, seed);
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                glow(p, tip.add(0, .4, 0), f.p() * 4.4, c, g);
                glow(p, o, f.p() * 3.2, c, g);
                star(p, tip.add(0, .4, 0), f.p() * 5, 0xffffff, g * .7);
                p.end();
            }
            case BEAM_CROSS -> {
                double g = gate(t, life, 4, 4);
                for (int i = 0; i < (int) f.p(); i++) {
                    double y = Math.toRadians(b.x + b.y * (t + 1) + i * 360.0 / (int) f.p());
                    Vec3 d = new Vec3(-Math.sin(y), 0, Math.cos(y));
                    p.beam(a, a.add(d.scale(b.z)), f.q() * 2.1, g, c, 0, seed + i);
                }
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                glow(p, a, 6, c, g);
                p.end();
            }
            case PILLAR -> {
                double g = gate(t, life, 2, Math.min(14, life * .6)), h = f.q() > 0 ? 11 * out(t / 4) : 90;
                p.beam(a.add(0, -.6, 0), a.add(0, h, 0), f.p() * 2 * (.75 + .25 * g), g, c, 0, seed);
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                glow(p, a.add(0, .6, 0), f.p() * 4, c, g * .9);
                p.end();
            }
            case ARC -> arc(p, t, life, c);
            case CRESCENT -> crescent(p, t, life, c);
            case BLACK_HOLE -> {
                double g = out(t / 12) * (life - t < 7 ? in((life - t) / 7) : 1);
                if (p.mask) p.begin(FxShaders.blackholeGlow, g, .24, seed, 0);
                else {
                    p.begin(FxShaders.blackhole, g, .24, seed, 0);
                    FxWorld.bindScene(FxShaders.blackhole);
                }
                p.board(a, f.p() * 2.1, c, 1);
                p.end();
                p.begin(FxShaders.decal, 2, .25, seed, 1);
                Vec3 x = new Vec3(1, 0, 0), z = new Vec3(0, .12, 1);
                for (int i = 0; i < 2; i++) {
                    double q = 1 - ((t * .045 + i * .5) % 1);
                    p.quad(a, x.scale(f.p() * 2.6 * q), z.scale(f.p() * 2.6 * q), c, g * .35 * (1 - q));
                }
                p.end();
            }
            case MOON -> {
                Vec3 m = fall(k);
                p.dim = .16;
                p.begin(FxShaders.astro, 1, k, Math.floor(seed), .6);
                p.board(m, f.p() / .6 * (.35 + .65 * out(t / 30)), c, Math.clamp(t / 8, 0, 1));
                p.end();
                p.begin(FxShaders.shell, 1, .35, seed, f.p());
                p.sphere(m.add(0, -f.p() * .08, 0), f.p() * 1.09, c, in(k) * .35);
                p.end();
                p.dim = .46;
            }
            case SUN -> {
                double R = sunRadius(t);
                p.dim = .22;
                p.begin(FxShaders.astro, 0, k, Math.floor(seed), .42);
                p.board(a, R / .42, c, 1);
                p.end();
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                star(p, a, R * 4.2, 0xffe9b8, .26);
                p.end();
                p.dim = .46;
            }
            case NOVA -> {
                double R = f.p() * out(k);
                p.dim = .2;
                p.begin(FxShaders.shell, 1, k, seed, R);
                p.sphere(a, R, c, .9);
                p.end();
                if (f.p() > 10) {
                    p.begin(FxShaders.shell, 1, Math.min(1, k * 1.35), seed + 9, R);
                    p.sphere(a, R * .72, 0xffffff, .35);
                    p.end();
                }
                p.dim = .46;
            }
            case DOME -> {
                p.begin(FxShaders.shell, 0, k, seed, f.p());
                p.sphere(dome(t), f.p() * out(t / 10), c, gate(t, life, 6, 6) * (t > life - 30 ? .7 + .3 * Math.sin(t * 1.4) : 1));
                p.end();
            }
            case METEOR -> {
                Vec3 q = fall(k), tail = f.a().lerp(q, .55);
                p.beam(tail.lerp(q, .35), q, f.p() * 1.3, Math.min(1, t / 4), c, 0, seed);
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                glow(p, q, f.p() * 4.5, c, 1);
                star(p, q, f.p() * 6, 0xffffff, .9);
                p.end();
            }
            case CUT -> {
                double d = f.q();
                if (t < d) p.beam(a, b, .10 + .05 * Math.sin(t * 2.4), Math.min(1, t / 3) * .85, 0xffd9ff, 0, seed);
                else {
                    double q = (t - d) / (life - d), w = f.p() * (q < .12 ? q / .12 : Math.pow(1 - (q - .12) / .88, 1.6));
                    p.beam(a, b, Math.max(.02, w * 1.7), Math.min(1, (1 - q) * 3), c, 1, seed);
                }
            }
            case DEATH_LIGHT -> {
                int n = (int) (2 + 16 * k);
                java.util.Random r = new java.util.Random((long) (seed * 1000));
                for (int i = 0; i < n; i++) {
                    Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian() * .8 + .3, r.nextGaussian()).normalize().yRot((float) (t * .012 * (i % 2 == 0 ? 1 : -1)));
                    p.beam(a, a.add(d.scale(f.p() * (1.2 + 3 * k))), f.p() * (.04 + .06 * k), .75, i % 3 == 0 ? 0xffffff : c, 0, i);
                }
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                p.lift = true;
                glow(p, a, f.p() * (.45 + .75 * k), c, .55 + .25 * k);
                p.lift = false;
                p.end();
            }
            case AFTERIMAGE -> {
                if (ghost == null) return;
                p.begin(FxShaders.galaxy, 1.1, ghostRig.material, 0, 0);
                RigRenderer.solid(p, ghostRig, ghost, a, RigRenderer.root(ghostYaw), 0, c, .55 * (1 - k));
                p.end();
            }
            default -> Wonders.draw(this, p, t, life, k, seed);
        }
    }

    static void glow(Pen p, Vec3 c, double s, int rgb, double a) {
        sprite(p, 0, c, s, rgb, a);
    }

    static void star(Pen p, Vec3 c, double s, int rgb, double a) {
        sprite(p, 4, c, s, rgb, a);
    }

    private static void sprite(Pen p, int kind, Vec3 c, double s, int rgb, double a) {
        if (p.lift) {
            // Big flares move towards the eye at the same apparent size, so the floor does not cut them in a straight line.
            double far = c.distanceTo(p.cam), q = Math.min(.8, s * .8 / Math.max(.1, far));
            c = c.lerp(p.cam, q);
            s *= 1 - q;
        }
        Vec3 r = p.right.scale(s), u = p.up.scale(s);
        int o = kind * 2;
        p.v(c.subtract(r).subtract(u), o + .001, 0, rgb, a);
        p.v(c.add(r).subtract(u), o + .999, 0, rgb, a);
        p.v(c.add(r).add(u), o + .999, 1, rgb, a);
        p.v(c.subtract(r).add(u), o + .001, 1, rgb, a);
    }

    private void arc(Pen p, double t, double life, int c) {
        double head = out((t + .6) / (life * .38)), fade = Math.clamp((t - life * .3) / (life * .7), 0, 1);
        Vec3 fw = Vec3.directionFromRotation((float) f.b().y, (float) f.b().x), side = new Vec3(-fw.z, 0, fw.x).normalize(), up = side.cross(fw).normalize();
        double ro = Math.toRadians(f.b().z);
        Vec3 s2 = side.scale(Math.cos(ro)).add(up.scale(Math.sin(ro)));
        int n = Math.max(24, (int) (f.q() / 3.5));
        for (int layer = 0; layer < 2; layer++) {
            p.begin(FxShaders.slash, fade, layer == 0 ? 1 : 0, seed + layer * 3, 1);
            double R = f.p() * (layer == 0 ? 1 : 1.12), in = R * (layer == 0 ? .42 : .66);
            for (int i = 0; i < n; i++) {
                double u0 = (double) i / n, u1 = (i + 1.0) / n;
                if (u0 > head) break;
                strip(p, fw, s2, R, in, u0, Math.min(u1, head), head, c, layer == 0 ? 1 : .55);
            }
            p.end();
        }
    }

    private void strip(Pen p, Vec3 fw, Vec3 side, double R, double in, double u0, double u1, double head, int c, double al) {
        double sw = Math.toRadians(f.q()), a0 = (u0 - .5) * sw, a1 = (u1 - .5) * sw;
        Vec3 d0 = fw.scale(Math.cos(a0)).add(side.scale(-Math.sin(a0))), d1 = fw.scale(Math.cos(a1)).add(side.scale(-Math.sin(a1)));
        double t0 = u0 / head, t1 = u1 / head, i0 = R - (R - in) * Math.sqrt(Math.max(.02, t0)), i1 = R - (R - in) * Math.sqrt(Math.max(.02, t1));
        p.v(f.a().add(d0.scale(i0)), t0, 0, c, al);
        p.v(f.a().add(d1.scale(i1)), t1, 0, c, al);
        p.v(f.a().add(d1.scale(R)), t1, 1, c, al);
        p.v(f.a().add(d0.scale(R)), t0, 1, c, al);
    }

    private void crescent(Pen p, double t, double life, int c) {
        Vec3 v = f.b(), fw = v.normalize(), side = new Vec3(-fw.z, 0, fw.x).normalize(), up = side.cross(fw).normalize(), ctr = f.a().add(v.scale(t));
        double ro = Math.toRadians(f.q()), w = f.p() * .5 * out((t + 2) / 6), g = gate(t + 1, life + 1, 1, 6);
        Vec3 s = side.scale(Math.cos(ro)).add(up.scale(Math.sin(ro)));
        for (int layer = 0; layer < 2; layer++) {
            p.begin(FxShaders.slash, 0, layer == 0 ? .9 : 0, seed + layer, 1);
            int n = 30;
            double th = layer == 0 ? .52 : .85;
            for (int i = 0; i < n; i++) for (int e = 0; e < 1; e++) {
                double u0 = 2.0 * i / n - 1, u1 = 2.0 * (i + 1) / n - 1, a0 = u0 * 1.45, a1 = u1 * 1.45;
                double q0 = 1 - Math.abs(u0), q1 = 1 - Math.abs(u1), k0 = w * th * Math.pow(q0, .7), k1 = w * th * Math.pow(q1, .7);
                Vec3 d0 = s.scale(Math.sin(a0)).add(fw.scale(Math.cos(a0))), d1 = s.scale(Math.sin(a1)).add(fw.scale(Math.cos(a1)));
                Vec3 o = ctr.subtract(fw.scale(w * .7));
                double al = g * (layer == 0 ? 1 : .5);
                p.v(o.add(d0.scale(w)).subtract(fw.scale(k0)), q0, 0, c, al);
                p.v(o.add(d1.scale(w)).subtract(fw.scale(k1)), q1, 0, c, al);
                p.v(o.add(d1.scale(w)), q1, 1, c, al);
                p.v(o.add(d0.scale(w)), q0, 1, c, al);
            }
            p.end();
        }
        p.begin(FxShaders.spark, 0, 0, 0, 0);
        glow(p, ctr, w * 1.5, c, g * .35);
        p.end();
    }
}
