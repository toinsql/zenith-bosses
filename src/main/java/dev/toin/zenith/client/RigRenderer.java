package dev.toin.zenith.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.toin.zenith.rig.Rig;
import java.util.function.IntPredicate;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Emits the boxes of a rig. Face order and texture axes match tools/art/rig.py. */
final class RigRenderer {
    private static final float[][] N = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final float[][] U = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {-1, 0, 0}};
    private static final float[][] V = {{0, -1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, -1, 0}};
    private static final int[][] C = {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}};

    private RigRenderer() {}

    interface Out {
        void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz, float fu, float fv);
    }

    static void walk(Rig rig, Matrix4f root, Matrix4f[] pose, int need, int skip, IntPredicate hidden, Out out) {
        Matrix4f m = new Matrix4f();
        Vector3f p = new Vector3f(), n = new Vector3f();
        int last = -1;
        for (Rig.Box b : rig.boxes) {
            if ((b.flags() & need) != need || (b.flags() & skip) != 0 || hidden.test(b.bone())) continue;
            if (b.bone() != last) {
                root.mul(pose[b.bone()], m);
                last = b.bone();
            }
            Vector3f h = b.h(), c = b.c();
            for (int f = 0; f < 6; f++) {
                float[] uv = b.uv()[f];
                if (uv == null) continue;
                n.set(N[f]);
                if (b.rot() != null) b.rot().transform(n);
                m.transformDirection(n).normalize();
                for (int[] k : C) {
                    p.set((N[f][0] + U[f][0] * k[0] + V[f][0] * k[1]) * h.x, (N[f][1] + U[f][1] * k[0] + V[f][1] * k[1]) * h.y, (N[f][2] + U[f][2] * k[0] + V[f][2] * k[1]) * h.z);
                    if (b.rot() != null) b.rot().transform(p);
                    p.add(c);
                    m.transformPosition(p);
                    float fu = k[0] > 0 ? 1 : 0, fv = k[1] > 0 ? 1 : 0;
                    out.vertex(p.x, p.y, p.z, k[0] > 0 ? uv[2] : uv[0], k[1] > 0 ? uv[3] : uv[1], n.x, n.y, n.z, fu, fv);
                }
            }
        }
    }

    /** whole also draws the boxes that are windows into something else, which only have a shape here. */
    static void entity(Rig rig, Matrix4f root, Matrix4f[] pose, IntPredicate hidden, VertexConsumer vc, int color, int overlay, int light, boolean whole) {
        walk(rig, root, pose, 0, whole ? 0 : Rig.GALAXY, hidden, (x, y, z, u, v, nx, ny, nz, fu, fv) -> vc.addVertex(x, y, z).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz));
    }

    static Matrix4f root(float yaw) {
        return new Matrix4f().rotationY(-yaw * Mth.DEG_TO_RAD);
    }

    /** Boxes with the given flag, in world space, for the effect shaders. */
    static void solid(Pen pen, Rig rig, Matrix4f[] pose, Vec3 at, Matrix4f root, int need, int rgb, double a) {
        walk(rig, root, pose, need, 0, b -> false, (x, y, z, u, v, nx, ny, nz, fu, fv) -> pen.v(at.x + x, at.y + y, at.z + z, fu, fv, rgb, a));
    }
}
