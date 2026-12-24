package dev.toin.zenith;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Round fighting floors, built on command only. */
final class Arenas {
    private Arenas() {}

    static void build(ServerLevel w, BlockPos c, String boss) {
        RandomSource r = RandomSource.create(c.asLong());
        switch (boss) {
            case "vesper" -> {
                disc(w, c, 30, 16, (x, z, d, a) -> {
                    if (d > 28.4) return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                    if (Math.abs(d - 25) < .6 || Math.abs(d - 9) < .6) return Blocks.CRYING_OBSIDIAN.defaultBlockState();
                    double cx = x - 5, crescent = Math.sqrt(cx * cx + z * z);
                    if (d < 8.4 && crescent > 7) return Blocks.AMETHYST_BLOCK.defaultBlockState();
                    if (Math.abs(Math.sin(a * 4)) < .05 + .5 / Math.max(d, 1) && d > 9) return Blocks.PURPUR_BLOCK.defaultBlockState();
                    return r.nextInt(6) == 0 ? Blocks.OBSIDIAN.defaultBlockState() : r.nextInt(4) == 0 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
                });
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.TAU / 12;
                    pillar(w, c, a, 28, i % 3 == 0 ? 13 : 5 + r.nextInt(5), Blocks.POLISHED_BLACKSTONE_BRICKS, i % 3 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.CHISELED_POLISHED_BLACKSTONE, true);
                }
            }
            case "heliarch" -> {
                disc(w, c, 36, 30, (x, z, d, a) -> {
                    if (d > 34.4) return Blocks.CHISELED_SANDSTONE.defaultBlockState();
                    if (Math.abs(d - 31) < .6 || Math.abs(d - 12) < .7) return Blocks.GOLD_BLOCK.defaultBlockState();
                    if (d < 5) return Blocks.SHROOMLIGHT.defaultBlockState();
                    double ray = Math.abs(((a / Math.TAU * 16) % 1 + 1) % 1 - .5) * d * .39;
                    if (d < 31 && ray < .55) return d < 12 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CUT_COPPER.defaultBlockState();
                    return r.nextInt(5) == 0 ? Blocks.CUT_SANDSTONE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
                });
                for (int i = 0; i < 16; i++) pillar(w, c, i * Math.TAU / 16, 34, 4 + r.nextInt(12), Blocks.QUARTZ_PILLAR, Blocks.GOLD_BLOCK, false);
            }
            default -> {
                disc(w, c, 58, 26, (x, z, d, a) -> {
                    if (Math.abs(d - 50) < 1.2 || Math.abs(d - 20) < .8) return r.nextInt(3) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                    double ray = Math.abs(((a / Math.TAU * 8) % 1 + 1) % 1 - .5) * d * .78;
                    if (d > 20 && d < 50 && ray < 1.1) return r.nextInt(3) == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                    return r.nextInt(7) == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                });
                for (int i = 0; i < 20; i++) pillar(w, c, i * Math.TAU / 20 + .1, 54, 4 + r.nextInt(14), Blocks.STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS, false);
            }
        }
    }

    private interface Floor {
        BlockState at(int x, int z, double d, double a);
    }

    private static void disc(ServerLevel w, BlockPos c, int radius, int clear, Floor f) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > radius) continue;
            BlockState s = f.at(x, z, d, Math.atan2(z, x));
            if (s != null) w.setBlock(m.set(c.getX() + x, c.getY(), c.getZ() + z), s, Block.UPDATE_CLIENTS);
            for (int y = 1; y <= clear; y++) {
                m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                if (!w.getBlockState(m).isAir()) w.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (int y = 1; y <= 3; y++) {
                m.set(c.getX() + x, c.getY() - y, c.getZ() + z);
                if (w.getBlockState(m).isAir()) w.setBlock(m, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void pillar(ServerLevel w, BlockPos c, double a, double d, int h, Block body, Block cap, boolean rod) {
        BlockPos b = c.offset((int) Math.round(Math.cos(a) * d), 1, (int) Math.round(Math.sin(a) * d));
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) w.setBlock(b.offset(x, 0, z), cap.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int y = 1; y < h; y++) for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) w.setBlock(b.offset(x, y, z), body.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (h > 8) w.setBlock(b.offset(x, h, z), cap.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (rod && h > 8) w.setBlock(b.above(h + 1), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP), Block.UPDATE_CLIENTS);
    }
}
