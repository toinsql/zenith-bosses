package dev.toin.zenith.shrine;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The blocks of one place, worked out once around its floor and then written wherever they are needed. */
public final class Site {
    interface Floor {
        /** The block at x, z, or null for none. d is the distance to the middle, a the angle. */
        BlockState at(int x, int z, double d, double a);
    }

    private record Column(int x, int z, int depth, BlockState s) {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final List<Column> footing = new ArrayList<>();
    final RandomSource r;
    public final int radius, height;

    Site(long seed, int radius, int height) {
        r = RandomSource.create(seed);
        this.radius = radius;
        this.height = height;
    }

    void set(int x, int y, int z, BlockState s) {
        blocks.put(BlockPos.asLong(x, y, z), s);
    }

    void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    BlockState get(int x, int y, int z) {
        BlockState s = blocks.get(BlockPos.asLong(x, y, z));
        return s == null ? AIR : s;
    }

    /** A round floor with air over it and solid ground below. The edge opens like a bowl, so hills do not end in a wall. */
    void disc(int R, int clear, BlockState under, Floor f) {
        for (int x = -R - 7; x <= R + 7; x++) for (int z = -R - 7; z <= R + 7; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > R + 7) continue;
            int from = d <= R ? 1 : (int) (1 + (d - R) * 1.6 + r.nextInt(2));
            for (int y = from; y <= clear; y++) set(x, y, z, AIR);
            if (d > R) continue;
            BlockState s = f.at(x, z, d, Math.atan2(z, x));
            if (s == null) continue;
            set(x, 0, z, s);
            footing.add(new Column(x, z, (int) (3 + (R - d) * 1.35 + r.nextInt(3)), under));
        }
    }

    /** Solid ground under a column until it meets the terrain, at most depth blocks. */
    void foot(int x, int z, int depth, Block b) {
        footing.add(new Column(x, z, depth, b.defaultBlockState()));
    }

    /** Free-standing column of w by w blocks with a cap. */
    void pillar(double a, double d, int h, int w, Block body, Block cap) {
        int bx = (int) Math.round(Math.cos(a) * d), bz = (int) Math.round(Math.sin(a) * d);
        for (int x = -1; x <= w; x++) for (int z = -1; z <= w; z++) set(bx + x, 1, bz + z, cap);
        for (int y = 2; y <= h; y++) for (int x = 0; x < w; x++) for (int z = 0; z < w; z++) set(bx + x, y, bz + z, body);
        if (h > 8) for (int x = -1; x <= w; x++) for (int z = -1; z <= w; z++) set(bx + x, h + 1, bz + z, cap);
    }

    void line(double x0, double y0, double z0, double x1, double y1, double z1, double thick, BlockState s) {
        double L = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int n = (int) (L * 2) + 1, t = (int) Math.ceil(thick);
        for (int i = 0; i <= n; i++) {
            double k = i / (double) n, x = x0 + (x1 - x0) * k, y = y0 + (y1 - y0) * k, z = z0 + (z1 - z0) * k;
            for (int a = -t; a <= t; a++) for (int b = -t; b <= t; b++) for (int c = -t; c <= t; c++)
                if (a * a + b * b + c * c <= thick * thick) set((int) Math.round(x + a), (int) Math.round(y + b), (int) Math.round(z + c), s);
        }
    }

    void ball(double cx, double cy, double cz, double rad, BlockState s) {
        int t = (int) Math.ceil(rad);
        for (int a = -t; a <= t; a++) for (int b = -t; b <= t; b++) for (int c = -t; c <= t; c++)
            if (a * a + b * b + c * c <= rad * rad) set((int) Math.round(cx + a), (int) Math.round(cy + b), (int) Math.round(cz + c), s);
    }

    /** Writes the part of the site that lies in box, or all of it. */
    public void write(LevelAccessor w, BlockPos o, BoundingBox box) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Column c : footing) {
            int x = o.getX() + c.x, z = o.getZ() + c.z;
            if (box != null && (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ())) continue;
            for (int i = 1; i <= c.depth; i++) {
                m.set(x, o.getY() - i, z);
                if (w.isOutsideBuildHeight(m)) break;
                BlockState at = w.getBlockState(m);
                if (i > 3 && at.isSolidRender(w, m)) break;
                w.setBlock(m, c.s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        for (var e : blocks.long2ObjectEntrySet()) {
            long k = e.getLongKey();
            m.set(o.getX() + BlockPos.getX(k), o.getY() + BlockPos.getY(k), o.getZ() + BlockPos.getZ(k));
            if (box != null && !box.isInside(m) || w.isOutsideBuildHeight(m)) continue;
            BlockState s = e.getValue();
            if (s.isAir() && w.isEmptyBlock(m)) continue;
            w.setBlock(m, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (!s.getFluidState().isEmpty()) w.scheduleTick(m.immutable(), s.getFluidState().getType(), 0);
        }
    }
}
