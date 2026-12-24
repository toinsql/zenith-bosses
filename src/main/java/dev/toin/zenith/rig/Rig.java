package dev.toin.zenith.rig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Box skeleton with keyframed clips, shared by both sides. The server reads the same bones that the client draws,
 * so hit points and the walkable collision of the colossus always follow the animation.
 */
public final class Rig {
    public static final int NOCOL = 1, CLIMB = 2, GALAXY = 4, GLOW = 8, HIDDEN = 16;
    private static final Map<String, Rig> ALL = new java.util.concurrent.ConcurrentHashMap<>();
    public static final Rig VESPER = of("vesper"), HELIARCH = of("heliarch"), OROGATH = of("orogath");

    public final String name;
    /** Index of the living material of the GALAXY boxes. */
    public final int material;
    public final Bone[] bones;
    public final Box[] boxes;
    public final Clip[] clips;
    private final Map<String, Integer> boneIndex = new HashMap<>(), clipIndex = new HashMap<>();

    public record Bone(String name, int parent, float x, float y, float z, float rx, float ry, float rz) {}

    /** Centre and half size in bone space. uv holds one {u0,v0,u1,v1} per face, or null for a skipped face. */
    public record Box(int bone, Vector3f c, Vector3f h, Matrix3f rot, float[][] uv, int flags) {}

    public static final class Track {
        final float[] t, v;
        final byte[] e;

        Track(JsonArray keys) {
            int n = keys.size();
            t = new float[n];
            v = new float[n * 3];
            e = new byte[n];
            for (int i = 0; i < n; i++) {
                JsonArray k = keys.get(i).getAsJsonArray();
                t[i] = k.get(0).getAsFloat();
                for (int j = 0; j < 3; j++) v[i * 3 + j] = k.get(j + 1).getAsFloat();
                e[i] = k.get(4).getAsByte();
            }
        }

        void sample(float time, float[] out, int o) {
            int n = t.length, i = 0;
            while (i < n && t[i] < time) i++;
            if (i == 0 || i == n) {
                int k = i == 0 ? 0 : (n - 1) * 3;
                out[o] = v[k];
                out[o + 1] = v[k + 1];
                out[o + 2] = v[k + 2];
                return;
            }
            float k = ease(e[i], (time - t[i - 1]) / Math.max(t[i] - t[i - 1], 1e-6F));
            for (int j = 0; j < 3; j++) out[o + j] = v[(i - 1) * 3 + j] * (1 - k) + v[i * 3 + j] * k;
        }
    }

    public static final class Clip {
        public final String name;
        public final float length;
        public final boolean loop;
        final Track[][] tracks;

        Clip(String name, float length, boolean loop, int bones) {
            this.name = name;
            this.length = length;
            this.loop = loop;
            tracks = new Track[bones][3];
        }

        float wrap(float t) {
            return loop ? ((t % length) + length) % length : Math.clamp(t, 0, length);
        }
    }

    private Rig(String name, JsonObject json) {
        this.name = name;
        material = java.util.Arrays.asList("galaxy", "water", "lava", "ghost", "mirror", "storm", "petal", "time", "tide", "cosmos").indexOf(json.has("mat") ? json.get("mat").getAsString() : "galaxy");
        JsonArray jb = json.getAsJsonArray("bones");
        bones = new Bone[jb.size()];
        float[][] piv = new float[bones.length][];
        for (int i = 0; i < bones.length; i++) {
            JsonObject o = jb.get(i).getAsJsonObject();
            piv[i] = floats(o.getAsJsonArray("piv"));
            int p = o.get("p").getAsInt();
            float[] r = o.has("r") ? floats(o.getAsJsonArray("r")) : new float[3];
            float[] q = p < 0 ? new float[3] : piv[p];
            bones[i] = new Bone(o.get("n").getAsString(), p, piv[i][0] - q[0], piv[i][1] - q[1], piv[i][2] - q[2], r[0], r[1], r[2]);
            boneIndex.put(bones[i].name, i);
        }
        List<Box> list = new ArrayList<>();
        for (JsonElement el : json.getAsJsonArray("boxes")) {
            JsonObject o = el.getAsJsonObject();
            float[] c = floats(o.getAsJsonArray("c")), h = floats(o.getAsJsonArray("h"));
            Matrix3f rot = null;
            if (o.has("r")) {
                float[] r = floats(o.getAsJsonArray("r"));
                rot = new Matrix3f().rotationYXZ(rad(r[1]), rad(r[0]), rad(r[2]));
            }
            float[][] uv = new float[6][];
            JsonArray ju = o.getAsJsonArray("uv");
            for (int f = 0; f < 6; f++) uv[f] = ju.get(f).isJsonNull() ? null : floats(ju.get(f).getAsJsonArray());
            list.add(new Box(o.get("b").getAsInt(), new Vector3f(c[0], c[1], c[2]), new Vector3f(h[0], h[1], h[2]), rot, uv,
                    o.has("f") ? o.get("f").getAsInt() : 0));
        }
        boxes = list.toArray(Box[]::new);
        List<Clip> cl = new ArrayList<>();
        for (var en : json.getAsJsonObject("anims").entrySet()) {
            JsonObject o = en.getValue().getAsJsonObject();
            Clip clip = new Clip(en.getKey(), o.get("len").getAsFloat(), o.get("loop").getAsBoolean(), bones.length);
            for (var tr : o.getAsJsonObject("t").entrySet()) {
                int b = boneIndex.get(tr.getKey());
                for (var ch : tr.getValue().getAsJsonObject().entrySet())
                    clip.tracks[b]["rps".indexOf(ch.getKey())] = new Track(ch.getValue().getAsJsonArray());
            }
            clipIndex.put(clip.name, cl.size());
            cl.add(clip);
        }
        clips = cl.toArray(Clip[]::new);
    }

    /** Rigs are read once, from the jar. */
    public static Rig of(String name) {
        return ALL.computeIfAbsent(name, Rig::load);
    }

    public int bone(String n) {
        return boneIndex.get(n);
    }

    public boolean has(String bone) {
        return boneIndex.containsKey(bone);
    }

    public int clip(String n) {
        return clipIndex.get(n);
    }

    /** Fills out with model-space bone matrices, blending from clip a at ta to clip b at tb by k. */
    public Matrix4f[] pose(int a, float ta, int b, float tb, float k, Matrix4f[] out) {
        if (out == null) {
            out = new Matrix4f[bones.length];
            for (int i = 0; i < out.length; i++) out[i] = new Matrix4f();
        }
        Clip ca = clips[a], cb = clips[b];
        ta = ca.wrap(ta);
        tb = cb.wrap(tb);
        float[] va = new float[3], vb = new float[3], r = new float[9];
        for (int i = 0; i < bones.length; i++) {
            Bone bone = bones[i];
            for (int ch = 0; ch < 3; ch++) {
                float rest = ch == 2 ? 1 : 0;
                Track x = ca.tracks[i][ch], y = cb.tracks[i][ch];
                if (y != null) y.sample(tb, vb, 0);
                else vb[0] = vb[1] = vb[2] = rest;
                if (k < 1) {
                    if (x != null) x.sample(ta, va, 0);
                    else va[0] = va[1] = va[2] = rest;
                    for (int j = 0; j < 3; j++) r[ch * 3 + j] = va[j] * (1 - k) + vb[j] * k;
                } else for (int j = 0; j < 3; j++) r[ch * 3 + j] = vb[j];
            }
            Matrix4f m = out[i];
            if (bone.parent < 0) m.identity();
            else m.set(out[bone.parent]);
            m.translate(bone.x + r[3], bone.y + r[4], bone.z + r[5])
                    .rotateYXZ(rad(bone.ry + r[1]), rad(bone.rx + r[0]), rad(bone.rz + r[2]))
                    .scale(r[6], r[7], r[8]);
        }
        return out;
    }

    static float ease(byte e, float t) {
        return switch (e) {
            case 0 -> t;
            case 1 -> t * t * (3 - 2 * t);
            case 2 -> t * t * t;
            case 3 -> 1 - (1 - t) * (1 - t) * (1 - t);
            case 4 -> 1 + 2.2F * (t - 1) * (t - 1) * (t - 1) + 1.2F * (t - 1) * (t - 1);
            default -> t < 1 ? 0 : 1;
        };
    }

    private static float rad(float d) {
        return (float) Math.toRadians(d);
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    private static Rig load(String name) {
        try (var in = Rig.class.getResourceAsStream("/assets/zenith/rig/" + name + ".json")) {
            if (in == null) throw new IllegalStateException("Missing rig " + name);
            return new Rig(name, JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
