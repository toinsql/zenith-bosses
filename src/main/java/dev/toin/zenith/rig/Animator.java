package dev.toin.zenith.rig;

import org.joml.Matrix4f;

/** Current and previous clip of one entity, counted in that entity's own ticks. */
public final class Animator {
    private static final float BLEND = 5;
    public final Rig rig;
    private int prev, cur;
    private float prevTime;
    private int start;
    /** Optional last touch on the pose, for bodies that follow a path. */
    public Shaper shaper;

    public interface Shaper {
        void shape(String clip, float time, Matrix4f[] pose);
    }

    public Animator(Rig rig, String first) {
        this.rig = rig;
        prev = cur = rig.clip(first);
    }

    public void play(int clip, int now, int age) {
        prevTime = now - start;
        prev = cur;
        cur = clip;
        start = now - age;
    }

    public String clip() {
        return rig.clips[cur].name;
    }

    public float time(float now) {
        return now - start;
    }

    public Matrix4f[] pose(float now, Matrix4f[] out) {
        float t = now - start, k = Math.clamp(t / BLEND, 0, 1);
        k = k * k * (3 - 2 * k);
        float len = rig.clips[prev].length;
        out = rig.pose(prev, rig.clips[prev].loop ? prevTime + t : Math.min(prevTime + t, len), cur, t, k, out);
        if (shaper != null) shaper.shape(rig.clips[cur].name, t, out);
        return out;
    }
}
