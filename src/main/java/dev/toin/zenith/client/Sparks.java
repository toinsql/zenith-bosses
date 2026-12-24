package dev.toin.zenith.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.Vec3;

/** Light particle system of the effects: one draw call, no per-particle entity. */
final class Sparks {
    static final int GLOW = 0, SHARD = 1, STREAK = 2, SMOKE = 3, STAR = 4, FLAME = 5;
    private static final int MAX = 5200;
    private static final List<P> LIST = new ArrayList<>();
    static final Random RND = new Random();

    static final class P {
        double x, y, z, ox, oy, oz, vx, vy, vz;
        float size, end, drag = .94F, grav, alpha = 1, rot, spin;
        int kind, color, age, life;

        P grow(double to) {
            end = (float) to;
            return this;
        }

        P drag(double d) {
            drag = (float) d;
            return this;
        }

        P grav(double g) {
            grav = (float) g;
            return this;
        }

        P alpha(double a) {
            alpha = (float) a;
            return this;
        }
    }

    private Sparks() {}

    static P add(int kind, Vec3 at, Vec3 v, double size, int color, int life) {
        P p = new P();
        p.kind = kind;
        p.x = p.ox = at.x;
        p.y = p.oy = at.y;
        p.z = p.oz = at.z;
        p.vx = v.x;
        p.vy = v.y;
        p.vz = v.z;
        p.size = (float) size;
        p.end = 0;
        p.color = color;
        p.life = Math.max(2, life);
        p.rot = RND.nextFloat() * 6.28F;
        p.spin = (RND.nextFloat() - .5F) * .25F;
        if (LIST.size() < MAX || kind == SMOKE && LIST.size() < MAX + 400) LIST.add(p);
        return p;
    }

    static Vec3 ball() {
        double y = RND.nextDouble() * 2 - 1, a = RND.nextDouble() * Math.TAU, r = Math.sqrt(1 - y * y);
        return new Vec3(r * Math.cos(a), y, r * Math.sin(a));
    }

    static void clear() {
        LIST.clear();
    }

    static int count() {
        return LIST.size();
    }

    static void tick() {
        int w = 0;
        for (int i = 0; i < LIST.size(); i++) {
            P p = LIST.get(i);
            if (++p.age >= p.life) continue;
            p.ox = p.x;
            p.oy = p.y;
            p.oz = p.z;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vx *= p.drag;
            p.vy = p.vy * p.drag - p.grav;
            p.vz *= p.drag;
            p.rot += p.spin;
            LIST.set(w++, p);
        }
        while (LIST.size() > w) LIST.removeLast();
    }

    static void draw(Pen pen) {
        if (LIST.isEmpty()) return;
        pen.begin(FxShaders.spark, 0, 0, 0, 0);
        for (P p : LIST) {
            if (pen.mask && (p.kind == SMOKE || p.kind == SHARD && p.alpha < 1)) continue;
            float t = pen.partial;
            double x = p.ox + (p.x - p.ox) * t, y = p.oy + (p.y - p.oy) * t, z = p.oz + (p.z - p.oz) * t;
            float k = (p.age + t) / p.life, s = p.size + (p.end - p.size) * k, a = p.alpha * Math.min(1, (1 - k) * 2.2F);
            if (p.kind == SMOKE) a *= Math.min(1, (p.age + t) / 4);
            if (s <= .004 || a <= .01) continue;
            Vec3 r, u;
            if (p.kind == STREAK) {
                Vec3 v = new Vec3(p.x - p.ox, p.y - p.oy, p.z - p.oz);
                double sp = v.length();
                if (sp < 1e-4) continue;
                r = v.scale((s * 2.2 + sp * .9) / sp);
                Vec3 q = v.cross(pen.cam.subtract(x, y, z));
                if (q.lengthSqr() < 1e-9) continue;
                u = q.normalize().scale(s * .55);
            } else {
                double c = Math.cos(p.rot) * s, d = Math.sin(p.rot) * s;
                if (p.kind == FLAME) {
                    c = s;
                    d = 0;
                }
                r = pen.right.scale(c).add(pen.up.scale(d));
                u = pen.up.scale(c).subtract(pen.right.scale(d));
            }
            int o = p.kind * 2;
            pen.v(x - r.x - u.x, y - r.y - u.y, z - r.z - u.z, o + .001, 0, p.color, a);
            pen.v(x + r.x - u.x, y + r.y - u.y, z + r.z - u.z, o + .999, 0, p.color, a);
            pen.v(x + r.x + u.x, y + r.y + u.y, z + r.z + u.z, o + .999, 1, p.color, a);
            pen.v(x - r.x + u.x, y - r.y + u.y, z - r.z + u.z, o + .001, 1, p.color, a);
        }
        pen.end();
    }
}
