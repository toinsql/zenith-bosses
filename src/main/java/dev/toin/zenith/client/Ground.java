package dev.toin.zenith.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A decal grid that follows the terrain. Heights are read once, when the effect starts. */
final class Ground {
    private final Vec3 c;
    private final double r;
    private final int n;
    private final float[] h;

    Ground(Vec3 c, double r) {
        this.c = c;
        this.r = r;
        n = Mth.clamp((int) (r * 1.6), 4, 30);
        h = new float[(n + 1) * (n + 1)];
        Level l = Minecraft.getInstance().level;
        for (int i = 0; i <= n; i++) for (int j = 0; j <= n; j++) h[i * (n + 1) + j] = l == null ? 0 : (float) (height(l, x(i), z(j), c.y) - c.y);
    }

    private double x(int i) {
        return c.x + r * (2.0 * i / n - 1);
    }

    private double z(int j) {
        return c.z + r * (2.0 * j / n - 1);
    }

    static double height(Level l, double x, double z, double y) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int top = Mth.floor(y) + 3;
        for (int k = 0; k < 9; k++) {
            m.set(Mth.floor(x), top - k, Mth.floor(z));
            var s = l.getBlockState(m).getCollisionShape(l, m);
            if (!s.isEmpty()) return k == 0 ? y : Math.max(m.getY() + s.max(Direction.Axis.Y) + .06, y - 6);
        }
        return y;
    }

    /** Draws the grid with uv going from -s to s. Cells outside the unit circle of the uv space are skipped. */
    void draw(Pen p, double s, int rgb, double a) {
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            double u0 = (2.0 * i / n - 1) * s, u1 = (2.0 * (i + 1) / n - 1) * s, v0 = (2.0 * j / n - 1) * s, v1 = (2.0 * (j + 1) / n - 1) * s;
            double mu = Math.min(Math.abs(u0), Math.abs(u1)), mv = Math.min(Math.abs(v0), Math.abs(v1));
            if (u0 * u1 > 0 && v0 * v1 > 0 && mu * mu + mv * mv > 1) continue;
            float a0 = h[i * (n + 1) + j], a1 = h[(i + 1) * (n + 1) + j], a2 = h[(i + 1) * (n + 1) + j + 1], a3 = h[i * (n + 1) + j + 1];
            p.v(x(i), c.y + a0, z(j), u0, v0, rgb, a);
            p.v(x(i + 1), c.y + a1, z(j), u1, v0, rgb, a);
            p.v(x(i + 1), c.y + a2, z(j + 1), u1, v1, rgb, a);
            p.v(x(i), c.y + a3, z(j + 1), u0, v1, rgb, a);
        }
    }
}
