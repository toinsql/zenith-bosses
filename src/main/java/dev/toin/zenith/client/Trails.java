package dev.toin.zenith.client;

import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Ribbon that follows the real path of the sword, sampled four times per tick. */
final class Trails {
    private static final int STEPS = 4, KEEP = 26, SUB = 4;
    private static final Map<ZBoss, ArrayDeque<S>> MAP = new WeakHashMap<>();

    private record S(Vec3 a, Vec3 b, double heat) {}

    private Trails() {}

    static void tick(Vesper v) {
        ArrayDeque<S> q = MAP.computeIfAbsent(v, k -> new ArrayDeque<>());
        Rig rig = v.animator.rig;
        int ia = rig.bone("blade_a"), ib = rig.bone("blade_b");
        Matrix4f[] m = null;
        for (int i = 1; i <= STEPS; i++) {
            float f = (float) i / STEPS;
            m = v.animator.pose(v.tickCount - 1 + f, m);
            Vec3 at = v.getPosition(f);
            float yaw = Mth.rotLerp(f, v.yRotO, v.getYRot());
            Vec3 a = BossRenderer.world(at, yaw, m[ia].getTranslation(new Vector3f())), b = BossRenderer.world(at, yaw, m[ib].getTranslation(new Vector3f()));
            double sp = q.isEmpty() ? 0 : q.getLast().b.distanceTo(b);
            if (sp > 7) q.clear();
            q.addLast(new S(a, b, Math.clamp((sp - .18) * 2.6, 0, 1)));
            while (q.size() > KEEP) q.removeFirst();
        }
    }

    /** Rounds the corners between the samples of a fast swing. */
    private static List<S> smooth(List<S> l) {
        List<S> out = new ArrayList<>(l.size() * SUB);
        for (int i = 0; i + 1 < l.size(); i++) {
            S p = l.get(Math.max(0, i - 1)), a = l.get(i), b = l.get(i + 1), n = l.get(Math.min(l.size() - 1, i + 2));
            for (int k = 0; k < SUB; k++) {
                double t = (double) k / SUB;
                out.add(new S(curve(p.a, a.a, b.a, n.a, t), curve(p.b, a.b, b.b, n.b, t), Mth.lerp(t, a.heat, b.heat)));
            }
        }
        out.add(l.getLast());
        return out;
    }

    private static Vec3 curve(Vec3 p, Vec3 a, Vec3 b, Vec3 n, double t) {
        double t2 = t * t, t3 = t2 * t;
        return p.scale(-.5 * t3 + t2 - .5 * t).add(a.scale(1.5 * t3 - 2.5 * t2 + 1)).add(b.scale(-1.5 * t3 + 2 * t2 + .5 * t)).add(n.scale(.5 * t3 - .5 * t2));
    }

    static void draw(Pen p, ZBoss e) {
        ArrayDeque<S> q = MAP.get(e);
        if (q == null || q.size() < 4) return;
        List<S> l = smooth(new ArrayList<>(q));
        double max = 0;
        for (S s : l) max = Math.max(max, s.heat);
        if (max < .05) return;
        // The newest samples belong to the end of this tick, so the head of the ribbon is cut back to the drawn moment.
        int end = l.size() - 1 - (int) ((1 - p.partial) * STEPS * SUB);
        p.begin(FxShaders.slash, .05, e.phase() >= 2 ? 1 : .55, 3, 1);
        for (int i = 0; i < end; i++) {
            S s = l.get(i), n = l.get(i + 1);
            double u = (double) i / end, w = (i + 1.0) / end;
            p.v(s.a, u, 0, Vesper.VIOLET, s.heat);
            p.v(n.a, w, 0, Vesper.VIOLET, n.heat);
            p.v(n.b, w, 1, Vesper.VIOLET, n.heat);
            p.v(s.b, u, 1, Vesper.VIOLET, s.heat);
        }
        p.end();
    }
}
