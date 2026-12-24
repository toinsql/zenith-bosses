package dev.toin.zenith.shrine;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Remembers every shrine that was ever loaded in a level, so the compass also finds places built by command. */
public final class SiteBook extends SavedData {
    private static final Factory<SiteBook> FACTORY = new Factory<>(SiteBook::new, SiteBook::load, null);
    private final Map<BlockPos, Integer> all = new HashMap<>();

    public static SiteBook of(ServerLevel w) {
        return w.getDataStorage().computeIfAbsent(FACTORY, "zenith_sites");
    }

    void add(BlockPos p, int who) {
        if (!Integer.valueOf(who).equals(all.put(p.immutable(), who))) setDirty();
    }

    public void remove(BlockPos p) {
        if (all.remove(p) != null) setDirty();
    }

    /** Nearest known shrine of a boss, or null. */
    public BlockPos nearest(int who, BlockPos from) {
        BlockPos best = null;
        double d = Double.MAX_VALUE;
        for (var e : all.entrySet()) if (e.getValue() == who) {
            double q = e.getKey().distSqr(from);
            if (q < d) {
                d = q;
                best = e.getKey();
            }
        }
        return best;
    }

    private static SiteBook load(CompoundTag t, HolderLookup.Provider r) {
        SiteBook b = new SiteBook();
        for (int i = 0; i < Sites.NAMES.size(); i++) for (Tag x : t.getList(Sites.NAMES.get(i), Tag.TAG_LONG)) b.all.put(BlockPos.of(((LongTag) x).getAsLong()), i);
        return b;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        for (int i = 0; i < Sites.NAMES.size(); i++) {
            var l = new net.minecraft.nbt.ListTag();
            for (var e : all.entrySet()) if (e.getValue() == i) l.add(LongTag.valueOf(e.getKey().asLong()));
            if (!l.isEmpty()) t.put(Sites.NAMES.get(i), l);
        }
        return t;
    }
}
