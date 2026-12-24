package dev.toin.zenith.shrine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.toin.zenith.ZenithRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Places a site in the world when the ground suits it. */
public class SiteStructure extends Structure {
    public static final MapCodec<SiteStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Codec.STRING.fieldOf("boss").forGetter(s -> Sites.NAMES.get(s.boss))).apply(i, (s, n) -> new SiteStructure(s, Math.max(0, Sites.NAMES.indexOf(n)))));
    private final int boss;

    public SiteStructure(StructureSettings s, int boss) {
        super(s);
        this.boss = boss;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ(), sea = c.chunkGenerator().getSeaLevel(), R = Sites.radius(boss) - 6;
        int sum = 0, min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, wet = 0, n = 0;
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI / 4, d = i == 8 ? 0 : R;
            int px = x + (int) (Math.cos(a) * d), pz = z + (int) (Math.sin(a) * d);
            int h = c.chunkGenerator().getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
            if (h < sea - 1) wet++;
            sum += h;
            min = Math.min(min, h);
            max = Math.max(max, h);
            n++;
        }
        int y;
        if (Sites.ocean(boss)) {
            if (wet < 9 || max > sea - 5) return Optional.empty();
            y = sea;
        } else {
            if (wet > 1 || max - min > (boss == Sites.ZEPHYRA ? 60 : boss == Sites.OROGATH ? 22 : 28)) return Optional.empty();
            y = Math.max(sea + 1, sum / n);
        }
        BlockPos o = new BlockPos(x, y, z);
        long seed = c.random().nextLong();
        return Optional.of(new GenerationStub(o, b -> b.addPiece(new Piece(boss, seed, o))));
    }

    @Override
    public StructureType<?> type() {
        return ZenithRegistry.SITE_TYPE.get();
    }

    public static class Piece extends StructurePiece {
        private final int boss;
        private final long seed;
        private final BlockPos origin;
        /** Worked out at the first chunk and shared by the others. */
        private Site site;

        public Piece(int boss, long seed, BlockPos o) {
            super(ZenithRegistry.SITE_PIECE.get(), 0, box(boss, o));
            this.boss = boss;
            this.seed = seed;
            origin = o;
        }

        public Piece(CompoundTag t) {
            super(ZenithRegistry.SITE_PIECE.get(), t);
            boss = t.getInt("Who");
            seed = t.getLong("Seed");
            origin = BlockPos.of(t.getLong("Origin"));
        }

        private static BoundingBox box(int boss, BlockPos o) {
            int r = Sites.radius(boss) + 7;
            return new BoundingBox(o.getX() - r, o.getY(), o.getZ() - r, o.getX() + r, o.getY() + 26, o.getZ() + r);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag t) {
            t.putInt("Who", boss);
            t.putLong("Seed", seed);
            t.putLong("Origin", origin.asLong());
        }

        @Override
        public void postProcess(WorldGenLevel w, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox box, ChunkPos c, BlockPos p) {
            Site s;
            synchronized (this) {
                if (site == null) site = Sites.of(boss, seed);
                s = site;
            }
            // The chunk box is open to all heights, so foundations reach down below the piece.
            s.write(w, origin, new BoundingBox(box.minX(), w.getMinBuildHeight(), box.minZ(), box.maxX(), w.getMaxBuildHeight(), box.maxZ()));
        }
    }
}
