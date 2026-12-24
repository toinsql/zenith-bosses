package dev.toin.zenith.entity;

import dev.toin.zenith.rig.Rig;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The colossus as solid ground. Every box of the rig is an oriented box in the world. A query cuts the nearby boxes into
 * thin vertical columns with exact heights, so any slope or moving limb behaves like small blocks that can be stepped on.
 */
public final class ColossusShape {
    private static final double CELL = .25;
    private final int n;
    private final int[] bone, flags;
    private final float[] cx, cy, cz, hx, hy, hz, ex, ey, ez;
    private final Matrix3f[] inv;
    /** World matrix of each bone, relative to the origin. */
    public final Matrix4f[] world;
    public final Vec3 origin;
    public final float yaw;
    private final AABB bounds;

    public ColossusShape(Rig rig, Matrix4f[] pose, Vec3 origin, float yaw) {
        this.origin = origin;
        this.yaw = yaw;
        int c = 0;
        for (Rig.Box b : rig.boxes) if ((b.flags() & Rig.NOCOL) == 0) c++;
        n = c;
        bone = new int[n];
        flags = new int[n];
        cx = new float[n];
        cy = new float[n];
        cz = new float[n];
        hx = new float[n];
        hy = new float[n];
        hz = new float[n];
        ex = new float[n];
        ey = new float[n];
        ez = new float[n];
        inv = new Matrix3f[n];
        world = new Matrix4f[pose.length];
        Matrix4f turn = new Matrix4f().rotationY(-yaw * Mth.DEG_TO_RAD);
        for (int i = 0; i < pose.length; i++) world[i] = turn.mul(pose[i], new Matrix4f());
        float x0 = 1e9F, y0 = 1e9F, z0 = 1e9F, x1 = -1e9F, y1 = -1e9F, z1 = -1e9F;
        int i = 0;
        for (Rig.Box b : rig.boxes) {
            if ((b.flags() & Rig.NOCOL) != 0) continue;
            Matrix4f w = world[b.bone()];
            Matrix3f r = w.get3x3(new Matrix3f());
            if (b.rot() != null) r.mul(b.rot());
            Vector3f p = w.transformPosition(b.c(), new Vector3f());
            bone[i] = b.bone();
            flags[i] = b.flags();
            cx[i] = p.x;
            cy[i] = p.y;
            cz[i] = p.z;
            hx[i] = b.h().x;
            hy[i] = b.h().y;
            hz[i] = b.h().z;
            ex[i] = Math.abs(r.m00) * hx[i] + Math.abs(r.m10) * hy[i] + Math.abs(r.m20) * hz[i];
            ey[i] = Math.abs(r.m01) * hx[i] + Math.abs(r.m11) * hy[i] + Math.abs(r.m21) * hz[i];
            ez[i] = Math.abs(r.m02) * hx[i] + Math.abs(r.m12) * hy[i] + Math.abs(r.m22) * hz[i];
            inv[i] = r.transpose(new Matrix3f());
            x0 = Math.min(x0, p.x - ex[i]);
            x1 = Math.max(x1, p.x + ex[i]);
            y0 = Math.min(y0, p.y - ey[i]);
            y1 = Math.max(y1, p.y + ey[i]);
            z0 = Math.min(z0, p.z - ez[i]);
            z1 = Math.max(z1, p.z + ez[i]);
            i++;
        }
        bounds = new AABB(x0, y0, z0, x1, y1, z1).move(origin);
    }

    private boolean near(int i, double x0, double y0, double z0, double x1, double y1, double z1) {
        return cx[i] - ex[i] <= x1 && cx[i] + ex[i] >= x0 && cy[i] - ey[i] <= y1 && cy[i] + ey[i] >= y0 && cz[i] - ez[i] <= z1 && cz[i] + ez[i] >= z0;
    }

    public boolean touches(AABB q) {
        return bounds.intersects(q);
    }

    /** Height interval of box i over the point x, z, relative to the origin. Returns false when the line misses it. */
    private boolean column(int i, double x, double z, double[] out) {
        Matrix3f m = inv[i];
        double dx = x - cx[i], dy = -cy[i], dz = z - cz[i], lo = -1e9, hi = 1e9;
        for (int a = 0; a < 3; a++) {
            double r0 = a == 0 ? m.m00 : a == 1 ? m.m01 : m.m02, r1 = a == 0 ? m.m10 : a == 1 ? m.m11 : m.m12, r2 = a == 0 ? m.m20 : a == 1 ? m.m21 : m.m22;
            double o = r0 * dx + r1 * dy + r2 * dz, h = a == 0 ? hx[i] : a == 1 ? hy[i] : hz[i];
            if (Math.abs(r1) < 1e-4) {
                if (Math.abs(o) > h) return false;
            } else {
                double t0 = (-h - o) / r1, t1 = (h - o) / r1;
                lo = Math.max(lo, Math.min(t0, t1));
                hi = Math.min(hi, Math.max(t0, t1));
            }
        }
        out[0] = lo;
        out[1] = hi;
        return hi > lo;
    }

    /** Adds the columns that a body moving inside q could touch. */
    public void collect(AABB q, List<VoxelShape> out) {
        if (!bounds.intersects(q)) return;
        double x0 = q.minX - origin.x, y0 = q.minY - origin.y, z0 = q.minZ - origin.z, x1 = q.maxX - origin.x, y1 = q.maxY - origin.y, z1 = q.maxZ - origin.z;
        double[] iv = new double[2];
        // Cells are aligned to the world grid, so they do not crawl while the colossus stands still.
        long gx0 = (long) Math.floor(q.minX / CELL), gx1 = (long) Math.floor(q.maxX / CELL), gz0 = (long) Math.floor(q.minZ / CELL), gz1 = (long) Math.floor(q.maxZ / CELL);
        if ((gx1 - gx0 + 1) * (gz1 - gz0 + 1) > 900) return;
        int[] hits = new int[n];
        int k = 0;
        for (int i = 0; i < n; i++) if (near(i, x0 - CELL, y0, z0 - CELL, x1 + CELL, y1, z1 + CELL)) hits[k++] = i;
        if (k == 0) return;
        for (long gx = gx0; gx <= gx1; gx++) for (long gz = gz0; gz <= gz1; gz++) {
            double x = (gx + .5) * CELL - origin.x, z = (gz + .5) * CELL - origin.z;
            for (int j = 0; j < k; j++) {
                if (!column(hits[j], x, z, iv)) continue;
                double lo = Math.max(iv[0], y0 - 1), hi = Math.min(iv[1], y1 + 1);
                if (hi - lo < 1e-3 || iv[1] < y0 || iv[0] > y1) continue;
                out.add(Shapes.create(gx * CELL, origin.y + lo, gz * CELL, (gx + 1) * CELL, origin.y + hi, (gz + 1) * CELL));
            }
        }
    }

    /** Highest surface under the footprint of box b, no higher than maxY and no lower than minY. Negative infinity if none. */
    public double top(AABB b, double minY, double maxY, int[] boneOut) {
        double best = Double.NEGATIVE_INFINITY;
        double[] iv = new double[2];
        for (int i = 0; i < n; i++) {
            if (!near(i, b.minX - origin.x, minY - origin.y, b.minZ - origin.z, b.maxX - origin.x, maxY - origin.y, b.maxZ - origin.z)) continue;
            for (int a = 0; a <= 3; a++) for (int c = 0; c <= 3; c++) {
                if (!column(i, Mth.lerp(a / 3.0, b.minX, b.maxX) - origin.x, Mth.lerp(c / 3.0, b.minZ, b.maxZ) - origin.z, iv)) continue;
                double y = iv[1] + origin.y;
                if (y <= maxY && y >= minY && y > best) {
                    best = y;
                    if (boneOut != null) boneOut[0] = bone[i];
                }
            }
        }
        return best;
    }

    /** Bone whose climbable fur touches the box, or -1. */
    public int fur(AABB q) {
        return touch(q, Rig.CLIMB);
    }

    public int solid(AABB q) {
        return touch(q, 0);
    }

    private int touch(AABB q, int need) {
        if (!bounds.intersects(q)) return -1;
        double[] iv = new double[2];
        double x0 = q.minX - origin.x, y0 = q.minY - origin.y, z0 = q.minZ - origin.z, x1 = q.maxX - origin.x, y1 = q.maxY - origin.y, z1 = q.maxZ - origin.z;
        for (int i = 0; i < n; i++) {
            if ((flags[i] & need) != need || !near(i, x0, y0, z0, x1, y1, z1)) continue;
            for (int a = 0; a <= 4; a++) for (int c = 0; c <= 4; c++)
                if (column(i, Mth.lerp(a / 4.0, x0, x1), Mth.lerp(c / 4.0, z0, z1), iv) && iv[1] > y0 && iv[0] < y1) return bone[i];
        }
        return -1;
    }

    /** Where a point fixed to a bone of this shape ends up in the next shape. */
    public Vec3 carry(ColossusShape next, int b, Vec3 p) {
        Vector3f v = new Vector3f((float) (p.x - origin.x), (float) (p.y - origin.y), (float) (p.z - origin.z));
        new Matrix4f(world[b]).invertAffine().transformPosition(v);
        next.world[b].transformPosition(v);
        return next.origin.add(v.x, v.y, v.z);
    }

    /** Change of heading of a bone between two shapes, in degrees. */
    public float turned(ColossusShape next, int b) {
        Vector3f a = world[b].transformDirection(new Vector3f(1, 0, 0)), c = next.world[b].transformDirection(new Vector3f(1, 0, 0));
        if (a.x * a.x + a.z * a.z < .2F || c.x * c.x + c.z * c.z < .2F) return 0;
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(c.z, c.x) - Math.atan2(a.z, a.x)));
    }
}
