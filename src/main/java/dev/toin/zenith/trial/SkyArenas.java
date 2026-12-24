package dev.toin.zenith.trial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** The two floors above the world. Built again before each fight, so nothing that was broken stays broken. */
final class SkyArenas {
    private SkyArenas() {}

    private static void set(ServerLevel w, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState s) {
        m.set(x, y, z);
        if (w.getBlockState(m) != s) w.setBlock(m, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** A torn island over nothing: pale stone, purple veins, four pedestals and broken arches. */
    static void veil(ServerLevel w) {
        RandomSource r = RandomSource.create(77);
        SimplexNoise n = new SimplexNoise(r);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int F = Trial.FLOOR, R = 46;
        for (int x = -R - 2; x <= R + 2; x++) for (int z = -R - 2; z <= R + 2; z++) {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x), edge = R - 5 + 5 * n.getValue(Math.cos(a) * 1.7, Math.sin(a) * 1.7);
            for (int y = F + 1; y <= F + 26; y++) if (!w.getBlockState(m.set(x, y, z)).isAir()) set(w, m, x, y, z, Blocks.AIR.defaultBlockState());
            if (d > edge) continue;
            double k = 1 - d / edge;
            int deep = (int) (2 + 25 * Math.pow(k, .65) * (.75 + .5 * n.getValue(x * .07, z * .07)));
            for (int y = 0; y < deep; y++) {
                boolean vein = Math.abs(n.getValue(x * .06 + y * .05, z * .06)) < .06;
                set(w, m, x, F - y, z, y == 0 ? top(x, z, d, a, n, r) : (vein ? Blocks.CRYING_OBSIDIAN : y > deep - 3 ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState());
            }
            if (d > 34 && r.nextInt(60) == 0) for (int y = 1; y <= 1 + r.nextInt(4); y++) set(w, m, x, F + y, z, Blocks.OBSIDIAN.defaultBlockState());
            if (d > 31 && r.nextInt(38) == 0) set(w, m, x, F + 1, z, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
        }
        // Pedestals of the crystals
        for (int i = 0; i < 4; i++) {
            int px = (int) Math.round(Math.cos(Math.PI / 4 + i * Math.PI / 2) * 27), pz = (int) Math.round(Math.sin(Math.PI / 4 + i * Math.PI / 2) * 27);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (x * x + z * z < 11) set(w, m, px + x, F, pz + z, (x * x + z * z < 3 ? Blocks.CRYING_OBSIDIAN : Blocks.PURPUR_BLOCK).defaultBlockState());
        }
        // Broken arches around the rim, and islands that drift behind them
        for (int i = 0; i < 10; i++) {
            double a = i * Math.TAU / 10 + .3;
            arch(w, m, r, Math.cos(a) * 38, Math.sin(a) * 38, a, 8 + r.nextInt(9));
        }
        for (int i = 0; i < 16; i++) {
            double a = i * Math.TAU / 16 + r.nextDouble() * .3, d = 66 + r.nextDouble() * 46;
            blob(w, m, r, (int) (Math.cos(a) * d), F - 14 + r.nextInt(38), (int) (Math.sin(a) * d), 3 + r.nextInt(6), Blocks.END_STONE, Blocks.OBSIDIAN);
        }
    }

    private static BlockState top(int x, int z, double d, double a, SimplexNoise n, RandomSource r) {
        if (Math.abs(d - 31) < .6 || Math.abs(d - 12) < .6) return Blocks.PURPUR_BLOCK.defaultBlockState();
        double ray = Math.abs(((a / Math.TAU * 8) % 1 + 1) % 1 - .5) * d * .78;
        if (d > 12 && d < 31 && ray < .7) return Blocks.PURPUR_PILLAR.defaultBlockState();
        if (d < 3.2) return Blocks.CRYING_OBSIDIAN.defaultBlockState();
        double v = n.getValue(x * .09, z * .09);
        return (Math.abs(v) < .05 ? Blocks.CRYING_OBSIDIAN : v > .5 ? Blocks.OBSIDIAN : r.nextInt(5) == 0 && d < 31 ? Blocks.END_STONE_BRICKS : Blocks.END_STONE).defaultBlockState();
    }

    private static void arch(ServerLevel w, BlockPos.MutableBlockPos m, RandomSource r, double cx, double cz, double a, int h) {
        double tx = -Math.sin(a), tz = Math.cos(a);
        int full = 16 + r.nextInt(6);
        for (int i = 0; i <= full; i++) {
            double q = Math.PI * i / full;
            if (i > full * .4 && i < full * (.55 + r.nextDouble() * .2)) continue;
            int x = (int) Math.round(cx + tx * Math.cos(q) * 5), z = (int) Math.round(cz + tz * Math.cos(q) * 5), y = Trial.FLOOR + 1 + (int) (Math.sin(q) * h);
            for (int k = 0; k < 2; k++) for (int j = 0; j < 2; j++) set(w, m, x + j, y - k, z, (r.nextInt(5) == 0 ? Blocks.END_STONE_BRICKS : Blocks.PURPUR_PILLAR).defaultBlockState());
        }
    }

    private static void blob(ServerLevel w, BlockPos.MutableBlockPos m, RandomSource r, int cx, int cy, int cz, int s, Block a, Block b) {
        for (int x = -s; x <= s; x++) for (int y = -s * 2; y <= 1; y++) for (int z = -s; z <= s; z++) {
            double k = Math.sqrt(x * x + z * z) / s + (y < 0 ? -y / (s * 2.0) : y * .4);
            if (k < .85 + r.nextDouble() * .2) set(w, m, cx + x, cy + y, cz + z, (r.nextInt(5) == 0 ? b : a).defaultBlockState());
        }
    }

    /** A disc of night glass and gold that hangs in space. */
    static void cosmos(ServerLevel w) {
        RandomSource r = RandomSource.create(99);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int F = Trial.FLOOR;
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            for (int y = F + 1; y <= F + 24; y++) if (!w.getBlockState(m.set(x, y, z)).isAir()) set(w, m, x, y, z, Blocks.AIR.defaultBlockState());
            if (d > 27.4) continue;
            double star = Math.abs(((a / Math.TAU * 12) % 1 + 1) % 1 - .5) * d * .52;
            Block t = d > 26.2 ? Blocks.GILDED_BLACKSTONE : Math.abs(d - 24) < .6 || Math.abs(d - 14) < .6 ? Blocks.GOLD_BLOCK : d < 3.4 ? Blocks.SEA_LANTERN : Math.abs(d - 4) < .7 ? Blocks.GOLD_BLOCK
                    : d < 14 && star < .5 ? Blocks.AMETHYST_BLOCK : d > 14 && star < .4 ? Blocks.CRYING_OBSIDIAN : r.nextInt(9) == 0 ? Blocks.CRYING_OBSIDIAN : r.nextInt(5) == 0 ? Blocks.BLACK_CONCRETE : Blocks.OBSIDIAN;
            set(w, m, x, F, z, t.defaultBlockState());
            int deep = (int) (14 * Math.pow(1 - d / 28, .8) * (.7 + r.nextDouble() * .5));
            for (int y = 1; y <= deep; y++) set(w, m, x, F - y, z, (r.nextInt(6) == 0 ? Blocks.AMETHYST_BLOCK : r.nextInt(7) == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
        }
        for (int i = 0; i < 12; i++) {
            double a = i * Math.TAU / 12 + Math.PI / 12;
            // Open towards her, so that nothing stands between the players and the hands.
            if (Math.sin(a) < -.4) continue;
            int x = (int) Math.round(Math.cos(a) * 25.4), z = (int) Math.round(Math.sin(a) * 25.4), h = 2 + i % 3 * 2;
            for (int y = 1; y <= h; y++) set(w, m, x, F + y, z, (y == h ? Blocks.GOLD_BLOCK : Blocks.OBSIDIAN).defaultBlockState());
            set(w, m, x, F + h + 1, z, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        }
        for (int i = 0; i < 18; i++) {
            double a = Math.PI * (r.nextDouble() * 1.2 - .1), d = 44 + r.nextDouble() * 50;
            blob(w, m, r, (int) (Math.cos(a) * d), F - 20 + r.nextInt(44), (int) (Math.sin(a) * d), 2 + r.nextInt(4), Blocks.OBSIDIAN, Blocks.AMETHYST_BLOCK);
        }
    }
}
