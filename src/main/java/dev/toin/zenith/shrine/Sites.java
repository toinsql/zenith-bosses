package dev.toin.zenith.shrine;

import dev.toin.zenith.ZenithRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What the place of each boss looks like. */
public final class Sites {
    /** Order of the bosses. The number of a boss is stored in the state of its shrine, so only add at the end. */
    public static final List<String> NAMES = List.of("vesper", "heliarch", "orogath", "maravel", "ignaroth", "zephyra", "sylvaris", "noctavar", "kronvael", "mordrake", "ismare");
    public static final int VESPER = 0, HELIARCH = 1, OROGATH = 2, MARAVEL = 3, IGNAROTH = 4, ZEPHYRA = 5, SYLVARIS = 6, NOCTAVAR = 7, KRONVAEL = 8, MORDRAKE = 9, ISMARE = 10;
    private static final int[] RADIUS = {30, 36, 50, 30, 30, 30, 30, 27, 31, 28, 46}, CLEAR = {16, 22, 30, 16, 16, 20, 16, 14, 16, 16, 24};

    private Sites() {}

    public static int radius(int boss) {
        return RADIUS[boss];
    }

    /** Sites that rise out of the sea. */
    public static boolean ocean(int boss) {
        return boss == MARAVEL || boss == MORDRAKE || boss == ISMARE;
    }

    /** Where the shrine stands, seen from the middle of the floor. */
    public static BlockPos core(int boss) {
        return switch (boss) {
            case MARAVEL -> new BlockPos(0, 0, 21);
            case NOCTAVAR -> new BlockPos(0, 3, -19);
            case MORDRAKE -> new BlockPos(0, -3, 0);
            default -> BlockPos.ZERO;
        };
    }

    private static BlockState state(int boss) {
        return ZenithRegistry.SHRINE.get().defaultBlockState().setValue(ShrineBlock.BOSS, boss);
    }

    public static Site of(int boss, long seed) {
        Site s = new Site(seed, RADIUS[boss] + 7, CLEAR[boss]);
        switch (boss) {
            case VESPER -> vesper(s);
            case HELIARCH -> heliarch(s);
            case OROGATH -> orogath(s);
            case MARAVEL -> maravel(s);
            case IGNAROTH -> ignaroth(s);
            case ZEPHYRA -> zephyra(s);
            case SYLVARIS -> sylvaris(s);
            case NOCTAVAR -> noctavar(s);
            case KRONVAEL -> kronvael(s);
            case MORDRAKE -> mordrake(s);
            default -> ismare(s);
        }
        if (boss != ISMARE) {
            BlockPos c = core(boss);
            s.set(c.getX(), c.getY(), c.getZ(), state(boss));
        }
        // Unseen lights: these floors must stay readable at midnight
        int R = RADIUS[boss] - 3;
        for (int x = -R; x <= R; x += 6) for (int z = -R; z <= R; z += 6)
            if (x * x + z * z <= R * R && s.get(x, 4, z).isAir()) s.set(x, 4, z, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, boss == HELIARCH || boss == ISMARE ? 13 : 10));
        return s;
    }

    private static boolean ring(double d, double at, double half) {
        return Math.abs(d - at) < half;
    }

    /** Distance to the nearest of n rays, in blocks. */
    private static double ray(double a, double d, int n) {
        return Math.abs(((a / Math.TAU * n) % 1 + 1) % 1 - .5) * d * Math.TAU / n;
    }

    private static BlockState pick(RandomSource r, Block... b) {
        return b[r.nextInt(b.length)].defaultBlockState();
    }

    private static final Direction[] FOUR = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    private static void vesper(Site s) {
        RandomSource r = s.r;
        s.disc(30, 16, Blocks.DEEPSLATE.defaultBlockState(), (x, z, d, a) -> {
            if (d > 28.4) return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            if (ring(d, 25, .6) || ring(d, 9, .6)) return Blocks.CRYING_OBSIDIAN.defaultBlockState();
            if (d < 8.4 && Math.sqrt((x - 5) * (x - 5) + z * z) > 7) return Blocks.AMETHYST_BLOCK.defaultBlockState();
            if (d > 9 && ray(a, d, 8) < .5) return Blocks.PURPUR_BLOCK.defaultBlockState();
            return r.nextInt(6) == 0 ? Blocks.OBSIDIAN.defaultBlockState() : r.nextInt(4) == 0 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
        });
        for (int i = 0; i < 12; i++) {
            double a = i * Math.TAU / 12;
            int h = i % 3 == 0 ? 13 : 4 + r.nextInt(6);
            s.pillar(a, 27, h, 2, Blocks.POLISHED_BLACKSTONE_BRICKS, i % 3 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.CHISELED_POLISHED_BLACKSTONE);
            if (i % 3 == 0) s.set((int) Math.round(Math.cos(a) * 27), h + 2, (int) Math.round(Math.sin(a) * 27), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        }
        // A broken moon stands behind the kneeling queen.
        for (double q = -2.1; q <= 2.1; q += .06) {
            if (Math.abs(q - .9) < .16) continue;
            double w = 1.7 - Math.abs(q) * .62;
            s.ball(Math.sin(q) * 10, 11 - Math.cos(q) * 10 + 1, -21, w, (r.nextInt(5) == 0 ? Blocks.AMETHYST_BLOCK : r.nextInt(3) == 0 ? Blocks.CALCITE : Blocks.SMOOTH_QUARTZ).defaultBlockState());
        }
    }

    private static void heliarch(Site s) {
        RandomSource r = s.r;
        s.disc(36, 22, Blocks.SANDSTONE.defaultBlockState(), (x, z, d, a) -> {
            if (d > 34.4) return Blocks.CHISELED_SANDSTONE.defaultBlockState();
            if (ring(d, 31, .6) || ring(d, 12, .7)) return Blocks.GOLD_BLOCK.defaultBlockState();
            if (d < 5) return Blocks.SHROOMLIGHT.defaultBlockState();
            if (d < 31 && ray(a, d, 16) < .55) return (d < 12 ? Blocks.GOLD_BLOCK : Blocks.CUT_COPPER).defaultBlockState();
            return (r.nextInt(5) == 0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
        });
        for (int i = 0; i < 16; i++) s.pillar(i * Math.TAU / 16, 33, 4 + r.nextInt(12), 2, Blocks.QUARTZ_PILLAR, Blocks.GOLD_BLOCK);
        for (int i = 0; i < 4; i++) {
            int x = i == 0 || i == 3 ? 15 : -15, z = i < 2 ? 15 : -15;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) s.set(x + a, 0, z + b, Blocks.GOLD_BLOCK);
            s.set(x, 1, z, Blocks.CHISELED_SANDSTONE);
            s.set(x, 2, z, ZenithRegistry.SUN_MIRROR.get().defaultBlockState().setValue(SunMirrorBlock.TURN, r.nextInt(8)));
        }
        // The gnomon of the sundial lies broken at the rim.
        s.line(-8, 1, -27, 9, 3, -25, 1.4, Blocks.QUARTZ_BRICKS.defaultBlockState());
        s.line(9, 3, -25, 13, 6, -25, .9, Blocks.GOLD_BLOCK.defaultBlockState());
    }

    private static void orogath(Site s) {
        RandomSource r = s.r;
        s.disc(50, 30, Blocks.STONE.defaultBlockState(), (x, z, d, a) -> {
            if (ring(d, 45, 1.2) || ring(d, 20, .8)) return pick(r, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS);
            if (d > 20 && d < 45 && ray(a, d, 8) < 1.1) return pick(r, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE);
            double n = Math.sin(x * .21 + Math.sin(z * .13) * 2) + Math.sin(z * .19 + Math.sin(x * .11) * 2.3) + r.nextDouble() * .7;
            return n > 1.25 ? Blocks.MOSS_BLOCK.defaultBlockState() : n < -1.05 ? pick(r, Blocks.COARSE_DIRT, Blocks.PODZOL) : Blocks.GRASS_BLOCK.defaultBlockState();
        });
        for (int x = -48; x <= 48; x++) for (int z = -48; z <= 48; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 48 || d < 13) continue;
            BlockState on = s.get(x, 0, z);
            boolean moss = on.is(Blocks.MOSS_BLOCK);
            if (!on.is(Blocks.GRASS_BLOCK) && !moss) continue;
            int k = r.nextInt(100);
            Block b = k < 22 ? Blocks.SHORT_GRASS : k < 26 ? Blocks.FERN : k < 27 ? Blocks.AZURE_BLUET : k < 28 && moss ? Blocks.FLOWERING_AZALEA : k < 31 && moss ? Blocks.MOSS_CARPET : null;
            if (b != null) s.set(x, 1, z, b);
        }
        for (int i = 0; i < 16; i++) {
            double a = r.nextDouble() * Math.TAU, d = 25 + r.nextDouble() * 18;
            int bx = (int) (Math.cos(a) * d), bz = (int) (Math.sin(a) * d), q = 1 + r.nextInt(2);
            for (int x = -q; x <= q; x++) for (int y = 0; y <= q; y++) for (int z = -q; z <= q; z++) if (x * x + y * y + z * z <= q * q + r.nextInt(2)) s.set(bx + x, 1 + y, bz + z, pick(r, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE));
        }
        for (int i = 0; i < 20; i++) s.pillar(i * Math.TAU / 20 + .1, 47, 4 + r.nextInt(14), 2, Blocks.STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS);
    }

    private static void maravel(Site s) {
        RandomSource r = s.r;
        s.disc(30, 16, Blocks.PRISMARINE.defaultBlockState(), (x, z, d, a) -> {
            if (d < 9.6) return null;
            if (d < 11.2) return Blocks.DARK_PRISMARINE.defaultBlockState();
            // A gap where the tail comes up
            if ((x + 14) * (x + 14) + (z - 12) * (z - 12) < 3.2 * 3.2) return Blocks.WATER.defaultBlockState();
            if (d > 28.6) return pick(r, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICKS, Blocks.MOSSY_COBBLESTONE);
            if (ring(d, 24, .6)) return Blocks.DARK_PRISMARINE.defaultBlockState();
            if (ray(a, d, 12) < .45 && d > 12) return Blocks.SEA_LANTERN.defaultBlockState();
            return pick(r, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE);
        });
        // The pool: deep enough to look bottomless, dressed in dark stone.
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 10.8) continue;
            for (int y = -9; y <= 0; y++) s.set(x, y, z, d >= 9.6 || y == -9 ? Blocks.DARK_PRISMARINE : y == 0 ? Blocks.AIR : Blocks.WATER);
        }
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (x * x + z * z < 11) for (int y = -4; y <= -1; y++) s.set(-14 + x, y, 12 + z, x * x + z * z < 9 && y > -4 ? Blocks.WATER : Blocks.DARK_PRISMARINE);
        // The bell hangs in the ribs of a dead whale.
        for (int i = -1; i <= 1; i += 2) {
            s.line(i * 6, 0, 25, i * 5, 5, 25, .8, Blocks.BONE_BLOCK.defaultBlockState());
            s.line(i * 5, 5, 25, 0, 8, 25, .8, Blocks.BONE_BLOCK.defaultBlockState());
        }
        for (int y = 5; y <= 7; y++) s.set(0, y, 25, Blocks.CHAIN);
        s.set(0, 4, 25, ZenithRegistry.DROWNED_BELL.get());
        s.set(0, 1, 25, Blocks.DARK_PRISMARINE);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 6 + i * Math.TAU / 6;
            int x = (int) Math.round(Math.cos(a) * 21), z = (int) Math.round(Math.sin(a) * 21);
            s.set(x, 1, z, Blocks.DARK_PRISMARINE);
            s.set(x, 2, z, ZenithRegistry.HARPOON.get());
        }
        for (int i = 0; i < 9; i++) s.pillar(i * Math.TAU / 9 + .2, 27.5, 3 + r.nextInt(9), 2, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE);
    }

    private static void ignaroth(Site s) {
        RandomSource r = s.r;
        s.disc(30, 16, Blocks.BLACKSTONE.defaultBlockState(), (x, z, d, a) -> {
            for (int i = 0; i < 4; i++) {
                double q = Math.PI / 4 + i * Math.PI / 2, dx = x - Math.cos(q) * 12, dz = z - Math.sin(q) * 12, e = Math.sqrt(dx * dx + dz * dz);
                if (e < 2.4) return Blocks.CUT_COPPER.defaultBlockState();
                if (e < 3.6) return Blocks.PRISMARINE_BRICKS.defaultBlockState();
            }
            if (d > 28.4) return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            if (ring(d, 24, .6) || ring(d, 6, .6)) return Blocks.GILDED_BLACKSTONE.defaultBlockState();
            if (d < 5.4) return (r.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_BLACKSTONE).defaultBlockState();
            double crack = Math.abs(Math.sin(x * .33 + Math.sin(z * .27) * 1.9) + Math.sin(z * .29 + Math.sin(x * .21) * 1.7));
            if (crack < .09 && d > 7) return Blocks.MAGMA_BLOCK.defaultBlockState();
            return pick(r, Blocks.POLISHED_DEEPSLATE, Blocks.SMOOTH_BASALT, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICKS);
        });
        for (int i = 0; i < 4; i++) {
            Direction q = FOUR[i];
            int x = q.getStepX() * 8, z = q.getStepZ() * 8;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) s.set(x + a, 0, z + b, Blocks.GILDED_BLACKSTONE);
            s.set(x, 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        }
        // Four chimneys and an anvil line
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            int x = (int) Math.round(Math.cos(a) * 25), z = (int) Math.round(Math.sin(a) * 25);
            for (int y = 1; y <= 14; y++) {
                int w = y < 4 ? 3 : 2;
                for (int c = -w; c <= w; c++) for (int d = -w; d <= w; d++) if (Math.max(Math.abs(c), Math.abs(d)) == w || y == 1) s.set(x + c, y, z + d, y % 5 == 0 ? Blocks.CUT_COPPER.defaultBlockState() : pick(r, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS));
                else s.set(x + c, y, z + d, y == 2 ? Blocks.MAGMA_BLOCK : Blocks.AIR);
            }
            for (int y = 2; y <= 3; y++) s.set(x - (int) Math.signum(x) * 3, y, z - (int) Math.signum(z) * 3, Blocks.IRON_BARS);
        }
        for (int i = 0; i < 10; i++) {
            double a = r.nextDouble() * Math.TAU, d = 17 + r.nextDouble() * 6;
            s.set((int) (Math.cos(a) * d), 1, (int) (Math.sin(a) * d), i % 3 == 0 ? Blocks.ANVIL : i % 3 == 1 ? Blocks.RAW_IRON_BLOCK : Blocks.CHAIN);
        }
    }

    private static void zephyra(Site s) {
        RandomSource r = s.r;
        s.disc(30, 20, Blocks.CALCITE.defaultBlockState(), (x, z, d, a) -> {
            if (d > 28.4) return Blocks.CUT_COPPER.defaultBlockState();
            double swirl = ((a + Math.log(d + 2) * 2.4) / Math.TAU * 5 % 1 + 1) % 1;
            if (ring(d, 12, .6) || ring(d, 24, .5)) return Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
            if (swirl < .16 && d > 3) return Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
            if (swirl > .5 && swirl < .58) return Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
            return pick(r, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.POLISHED_DIORITE, Blocks.CALCITE);
        });
        for (int i = 0; i < 4; i++) {
            Direction q = FOUR[i];
            int x = q.getStepX() * 11, z = q.getStepZ() * 11;
            boolean ew = q.getAxis() == Direction.Axis.X;
            for (int k = -2; k <= 2; k += 4) for (int y = 1; y <= 5; y++) s.set(ew ? x : x + k, y, ew ? z + k : z, Blocks.WAXED_OXIDIZED_CUT_COPPER);
            for (int k = -3; k <= 3; k++) s.set(ew ? x : x + k, 6, ew ? z + k : z, Blocks.WAXED_OXIDIZED_COPPER);
            s.set(x, 5, z, Blocks.CHAIN);
            s.set(x, 4, z, Blocks.CHAIN);
            s.set(x, 3, z, ZenithRegistry.WIND_CHIME.get().defaultBlockState().setValue(WindChimeBlock.NOTE, i));
        }
        // Tall sails of stone, all bent by the same wind
        for (int i = 0; i < 10; i++) {
            double a = i * Math.TAU / 10 + .3, h = 10 + r.nextInt(8), x = Math.cos(a) * 26, z = Math.sin(a) * 26;
            for (double k = 0; k <= 1; k += .03) {
                double b = k * k * 7;
                s.ball(x - Math.sin(a) * b, 1 + k * h, z + Math.cos(a) * b, 1.5 * (1 - k) + .3, (r.nextInt(6) == 0 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.SMOOTH_QUARTZ).defaultBlockState());
            }
        }
    }

    private static void sylvaris(Site s) {
        RandomSource r = s.r;
        s.disc(30, 16, Blocks.ROOTED_DIRT.defaultBlockState(), (x, z, d, a) -> {
            if (d < 3.4) return Blocks.ROOTED_DIRT.defaultBlockState();
            double petal = 7 + 3.4 * Math.abs(Math.sin(a * 2.5));
            if (Math.abs(d - petal) < .55) return Blocks.PINK_TERRACOTTA.defaultBlockState();
            for (int i = 0; i < 4; i++) {
                double q = Math.PI / 4 + i * Math.PI / 2, dx = x - Math.cos(q) * 14, dz = z - Math.sin(q) * 14;
                if (dx * dx + dz * dz < 7) return Blocks.ROOTED_DIRT.defaultBlockState();
            }
            double n = Math.sin(x * .23 + Math.sin(z * .17) * 2) + Math.sin(z * .21 + Math.sin(x * .13) * 2);
            return n > .55 ? Blocks.MOSS_BLOCK.defaultBlockState() : n < -1.2 ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
        });
        Block[] bloom = {Blocks.PINK_TULIP, Blocks.RED_TULIP, Blocks.ALLIUM, Blocks.POPPY, Blocks.PINK_PETALS, Blocks.LILY_OF_THE_VALLEY};
        for (int x = -28; x <= 28; x++) for (int z = -28; z <= 28; z++) {
            double d = Math.sqrt(x * x + z * z);
            BlockState on = s.get(x, 0, z);
            if (d < 8 || d > 28 || !on.is(Blocks.GRASS_BLOCK) && !on.is(Blocks.MOSS_BLOCK)) continue;
            int k = r.nextInt(100);
            if (k < 14 + d * .7) s.set(x, 1, z, k < 10 ? bloom[r.nextInt(bloom.length)] : on.is(Blocks.MOSS_BLOCK) ? Blocks.MOSS_CARPET : k < 22 ? Blocks.SHORT_GRASS : Blocks.FERN);
        }
        // Thorned arms close the garden
        for (int i = 0; i < 14; i++) {
            double a = i * Math.TAU / 14 + r.nextDouble() * .2, h = 7 + r.nextInt(9), x = Math.cos(a) * 28, z = Math.sin(a) * 28;
            for (double k = 0; k <= 1; k += .025) {
                double in = k * k * 3.5;
                double px = x - Math.cos(a) * in + Math.sin(k * 7 + i) * 1.2, py = 1 + Math.sin(k * 2.1) * h, pz = z - Math.sin(a) * in + Math.cos(k * 6 + i) * 1.2;
                s.ball(px, py, pz, 1.4 * (1 - k) + .25, (r.nextInt(5) == 0 ? Blocks.MOSS_BLOCK : Blocks.MANGROVE_ROOTS).defaultBlockState());
                if (k > .5 && r.nextInt(5) == 0) s.ball(px, py + 1, pz, 1.2, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            }
        }
    }

    private static void noctavar(Site s) {
        RandomSource r = s.r;
        s.disc(27, 14, Blocks.SMOOTH_QUARTZ.defaultBlockState(), (x, z, d, a) -> {
            if (d > 25.6) return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            if (ring(d, 21, .5) || ring(d, 7, .5)) return Blocks.IRON_BLOCK.defaultBlockState();
            boolean odd = (Math.floorDiv(x + 1, 3) + Math.floorDiv(z + 1, 3) & 1) == 0;
            return (odd ? Blocks.POLISHED_BLACKSTONE : Blocks.SMOOTH_QUARTZ).defaultBlockState();
        });
        for (int i = 0; i < 14; i++) {
            double a = -Math.PI / 2 + i * Math.TAU / 14;
            mirror(s, a, i == 0 ? 19 : 23, i == 0 ? 3 : 2, i == 0 ? 9 : 5 + r.nextInt(3), i != 0 && r.nextInt(4) == 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.TAU / 6 + .5;
            int x = (int) Math.round(Math.cos(a) * 12), z = (int) Math.round(Math.sin(a) * 12);
            for (int y = 9; y <= 12; y++) s.set(x, y, z, Blocks.CHAIN);
            s.set(x, 8, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            s.set(x, 13, z, Blocks.POLISHED_BLACKSTONE);
        }
    }

    private static void mirror(Site s, double a, double d, int half, int h, boolean broken) {
        double tx = -Math.sin(a), tz = Math.cos(a);
        for (double k = -half - 1; k <= half + 1; k += .5) for (int y = 1; y <= h + 1; y++) {
            boolean frame = Math.abs(k) > half || y == 1 || y > h - (Math.abs(k) > half - 1 ? 1 : 0);
            if (broken && !frame && s.r.nextInt(2) == 0) continue;
            int x = (int) Math.round(Math.cos(a) * d + tx * k), z = (int) Math.round(Math.sin(a) * d + tz * k);
            if (!frame) s.set(x + (int) Math.round(Math.cos(a)), y, z + (int) Math.round(Math.sin(a)), Blocks.POLISHED_BLACKSTONE);
            s.set(x, y, z, frame ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
    }

    private static void kronvael(Site s) {
        RandomSource r = s.r;
        s.disc(31, 16, Blocks.TUFF.defaultBlockState(), (x, z, d, a) -> {
            if (d > 29.4) return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            if (ring(d, 25, .6) || ring(d, 15, .5) || ring(d, 5, .5)) return Blocks.GOLD_BLOCK.defaultBlockState();
            double h = ray(a + Math.PI / 12, d, 12);
            if (d > 17 && d < 25 && h < (Math.abs(ray(a + Math.PI / 4, d, 4)) < 1.2 ? 1.1 : .55)) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
            if (d < 15 && d > 5 && ray(a, d, 24) < .3) return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            return pick(r, Blocks.POLISHED_TUFF, Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.POLISHED_DEEPSLATE);
        });
        // Twelve hours, each one taller than the last
        for (int i = 0; i < 12; i++) {
            double a = -Math.PI / 2 + i * Math.TAU / 12;
            int h = 3 + (i == 0 ? 12 : i);
            s.pillar(a, 28, h, 2, Blocks.TUFF_BRICKS, i % 3 == 0 ? Blocks.GOLD_BLOCK : Blocks.WAXED_CUT_COPPER);
        }
        // Gears of the clock that fell, half sunk in the floor
        gear(s, .52, 27, 8.4, 3.2);
        gear(s, 2.62, 26.5, 6.6, 2);
        gear(s, 4.05, 27.5, 5.2, 1.4);
        gear(s, 5.5, 26.5, 7.2, 1);
    }

    private static void gear(Site s, double a, double d, double R, double up) {
        double cx = Math.cos(a) * d, cz = Math.sin(a) * d;
        int teeth = (int) Math.round(R * 1.7), t = (int) Math.ceil(R + 3);
        for (int x = (int) cx - t; x <= cx + t; x++) for (int z = (int) cz - t; z <= cz + t; z++) {
            double u = -Math.sin(a) * (x - cx) + Math.cos(a) * (z - cz), w = Math.cos(a) * (x - cx) + Math.sin(a) * (z - cz);
            if (Math.abs(w) > 1) continue;
            for (int y = 1; y <= up + R + 3; y++) {
                double v = y - up, r = Math.sqrt(u * u + v * v), q = Math.atan2(v, u);
                boolean tooth = Math.sin(q * teeth) > 0 && r < R + 1.7, rim = r > R - 1.7 && r < R + .3, hub = r < 1.7, spoke = r < R && Math.abs(Math.sin(q * 2.5)) * r < .75;
                if (rim || tooth && r >= R || hub || spoke) s.set(x, y, z, hub ? Blocks.GOLD_BLOCK : rim ? Blocks.WAXED_CUT_COPPER : s.r.nextInt(5) == 0 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.WAXED_COPPER_BLOCK);
            }
        }
    }

    private static void mordrake(Site s) {
        RandomSource r = s.r;
        s.disc(28, 16, Blocks.SANDSTONE.defaultBlockState(), (x, z, d, a) -> {
            double edge = 24 + 3 * Math.sin(a * 3 + 1) + 1.4 * Math.sin(a * 7);
            if (d > edge) return d > edge + 1.4 ? null : Blocks.SANDSTONE.defaultBlockState();
            return (r.nextInt(12) == 0 ? Blocks.GRAVEL : r.nextInt(30) == 0 ? Blocks.SUSPICIOUS_SAND : Blocks.SAND).defaultBlockState();
        });
        // Sand must not fall into the sea.
        for (int x = -28; x <= 28; x++) for (int z = -28; z <= 28; z++) if (!s.get(x, 0, z).isAir()) s.set(x, -1, z, Blocks.SANDSTONE);
        for (int y = -3; y <= -1; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) s.set(x, y, z, Blocks.SANDSTONE);
        s.set(0, 1, 0, ZenithRegistry.X_MARK.get());
        // Half of a ship: ribs, keel and a leaning mast
        BlockState wood = Blocks.DARK_OAK_PLANKS.defaultBlockState(), log = Blocks.DARK_OAK_LOG.defaultBlockState();
        s.line(-20, 1, -13, 7, 1, -21, .9, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int i = 0; i < 8; i++) {
            double k = i / 7.0, x = -19 + 25 * k, z = -13.3 - 7.6 * k, w = 4.4 * Math.sin(.6 + k * 2);
            for (int q = -1; q <= 1; q += 2) for (double u = 0; u <= 1; u += .08) {
                double out = Math.sin(u * 1.7) * w;
                if (q > 0 && u > .55 + r.nextDouble() * .3) break;
                s.set((int) Math.round(x + q * out * .29), (int) Math.round(1 + u * 6), (int) Math.round(z + q * out * .96), log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                if (i < 7 && q < 0 && u < .8 && r.nextInt(5) > 0) for (int e = 1; e < 4; e++) s.set((int) Math.round(x + e + q * out * .29), (int) Math.round(1 + u * 6), (int) Math.round(z - e * .3 + q * out * .96), wood);
            }
        }
        s.line(-6, 1, -17, 2, 14, -12, .6, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        for (int i = -4; i <= 4; i++) for (int j = 0; j < 5; j++) if (r.nextInt(6) > 0) s.set(i, 11 - j, -13 + (Math.abs(i) < 3 ? 1 : 0), Blocks.GRAY_WOOL);
        for (int i = 0; i < 5; i++) {
            double a = .4 + i * 1.1, d = 17 + r.nextInt(4);
            int x = (int) (Math.cos(a) * d), z = (int) (Math.sin(a) * d), h = 4 + r.nextInt(3);
            if (z < -9) continue;
            for (int y = 1; y <= h; y++) s.set(x + (y > h / 2 ? 1 : 0), y, z, Blocks.JUNGLE_LOG);
            for (int q = 0; q < 8; q++) for (int k = 1; k <= 3; k++) s.set(x + 1 + (int) Math.round(Math.cos(q * Math.PI / 4) * k), h + (k < 3 ? 1 : 0), z + (int) Math.round(Math.sin(q * Math.PI / 4) * k), Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.TAU / 6;
            int x = (int) Math.round(Math.cos(a) * 10), z = (int) Math.round(Math.sin(a) * 10);
            s.set(x, 1, z, Blocks.DARK_OAK_FENCE);
            s.set(x, 2, z, i % 2 == 0 ? Blocks.SOUL_LANTERN : Blocks.SKELETON_SKULL);
        }
    }

    /** Her own island: white terraces, a temple without a roof and water that runs in rings. */
    private static void ismare(Site s) {
        RandomSource r = s.r;
        s.disc(46, 24, Blocks.STONE.defaultBlockState(), (x, z, d, a) -> {
            double edge = 43 + 2 * Math.sin(a * 5) + Math.sin(a * 11);
            if (d > edge) return null;
            if (d > 39) return r.nextInt(3) == 0 ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            if (ring(d, 36, .7) || ring(d, 20, .6) || ring(d, 6, .6)) return Blocks.GOLD_BLOCK.defaultBlockState();
            if (ring(d, 34, 1.1)) return Blocks.SEA_LANTERN.defaultBlockState();
            // Six open wings laid into the floor
            double w = Math.abs(Math.sin(a * 3)), f = 8 + 24 * Math.pow(w, 1.4);
            if (d > 7 && d < 33 && Math.abs(d - f) < .9) return Blocks.GOLD_BLOCK.defaultBlockState();
            if (d < f && d > 7) return (r.nextInt(7) == 0 ? Blocks.QUARTZ_BRICKS : Blocks.SMOOTH_QUARTZ).defaultBlockState();
            return pick(r, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE);
        });
        for (int i = 0; i < 16; i++) {
            double a = i * Math.TAU / 16;
            int h = i % 2 == 0 ? 17 : 7 + r.nextInt(6);
            s.pillar(a, 38, h, 2, Blocks.QUARTZ_PILLAR, i % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_QUARTZ_BLOCK);
        }
        // Arches between the tall columns, broken here and there
        for (int i = 0; i < 8; i++) {
            if (i == 2 || i == 5) continue;
            double a0 = i * Math.TAU / 8, a1 = (i + 1) * Math.TAU / 8;
            for (double k = 0; k <= 1; k += .02) {
                double a = a0 + (a1 - a0) * k;
                s.ball(Math.cos(a) * 38.5, 17 + Math.sin(k * Math.PI) * 5, Math.sin(a) * 38.5, .9, (r.nextInt(6) == 0 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ).defaultBlockState());
            }
        }
    }
}
