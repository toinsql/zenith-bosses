package dev.toin.zenith.shrine;

import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Keeps the rite of one place: who sleeps here, how far the rite has come and when it can be done again. */
public class ShrineEntity extends BlockEntity {
    private static final Set<ShrineEntity> LOADED = Collections.newSetFromMap(new IdentityHashMap<>());
    private UUID boss;
    /** Game time from which the rite works again. */
    private long rest;
    private int step;
    private long last;
    private final int[] tune = new int[5];
    private int playing = -1, hour = 4;
    private final Map<UUID, Long> greeted = new HashMap<>();
    private final Map<UUID, Integer> gaze = new HashMap<>();

    public ShrineEntity(BlockPos pos, BlockState s) {
        super(ZenithRegistry.SHRINE_ENTITY.get(), pos, s);
    }

    public int who() {
        return getBlockState().getValue(ShrineBlock.BOSS);
    }

    public static ShrineEntity near(Level level, BlockPos p, double range, int who) {
        ShrineEntity best = null;
        double d = range * range;
        for (ShrineEntity e : LOADED) if (e.level == level && !e.isRemoved() && e.who() == who && e.worldPosition.distSqr(p) < d) {
            d = e.worldPosition.distSqr(p);
            best = e;
        }
        return best;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel w) {
            LOADED.add(this);
            SiteBook.of(w).add(worldPosition, who());
        }
    }

    @Override
    public void setRemoved() {
        LOADED.remove(this);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        LOADED.remove(this);
        super.onChunkUnloaded();
    }

    /** Middle of the floor, one block above it. */
    public Vec3 middle() {
        BlockPos c = Sites.core(who());
        return new Vec3(worldPosition.getX() - c.getX() + .5, worldPosition.getY() - c.getY() + 1, worldPosition.getZ() - c.getZ() + .5);
    }

    private ServerLevel world() {
        return (ServerLevel) level;
    }

    private ZBoss find() {
        return boss != null && world().getEntity(boss) instanceof ZBoss b && !b.isRemoved() ? b : null;
    }

    public boolean owns(ZBoss b) {
        return b.getUUID().equals(boss);
    }

    private void say(Player p, String key, Object... a) {
        p.displayClientMessage(Component.translatable("shrine.zenith." + key, a).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
    }

    private void fx(Fx.Kind k, Vec3 a, Vec3 b, double p, double q, int color, int life) {
        Fx.send(world(), k, 0, a, b, Vec3.ZERO, p, q, color, life);
    }

    private void sound(Vec3 at, SoundEvent s, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.BLOCKS, vol, pitch);
    }

    /** Whether the rite can go on now; tells the player why not. */
    public boolean ready(Player p) {
        ZBoss b = find();
        if (b != null && !b.dormant()) return false;
        long left = rest - level.getGameTime();
        if (left > 0) {
            say(p, "resting", Math.max(1, (left + 1199) / 1200));
            return false;
        }
        return true;
    }

    // ---- every tick ----
    static void tick(Level level, BlockPos pos, BlockState s, ShrineEntity e) {
        e.run(level.getGameTime());
    }

    private boolean sleeps() {
        return switch (who()) {
            case Sites.VESPER, Sites.IGNAROTH, Sites.SYLVARIS, Sites.OROGATH -> true;
            default -> false;
        };
    }

    private void run(long now) {
        if (now % 10 == worldPosition.getX() * 3L % 10) greet(now);
        ZBoss b = find();
        if (b != null && !b.dormant()) return;
        if (now < rest) return;
        switch (who()) {
            case Sites.IGNAROTH -> {
                int n = fires();
                if (n != step && now % 5 == 0) {
                    if (n > step) sound(middle(), ZenithSounds.FIRE.get(), 3, .7F + n * .12F);
                    step = n;
                    if (n == 4) {
                        fx(Fx.Kind.GROUND, middle().add(0, .08, 0), Vec3.ZERO, 6, 1, 0xff7a1e, 200);
                        sound(middle(), ZenithSounds.RUMBLE.get(), 4, 1.2F);
                    }
                }
            }
            case Sites.ZEPHYRA -> song(now);
            case Sites.NOCTAVAR -> stare(now);
            case Sites.KRONVAEL -> {
                if (now % 40 == 0 && !level.players().isEmpty()) dial(42);
            }
            case Sites.HELIARCH -> {
                if (now % 20 == 0 && level.isDay()) for (int i = 0; i < 4; i++) {
                    BlockPos m = mirrorAt(i);
                    BlockState s = level.getBlockState(m);
                    if (s.getBlock() instanceof SunMirrorBlock) ray(m, s.getValue(SunMirrorBlock.TURN), 21);
                }
            }
            default -> {}
        }
        if (sleeps() && b == null && now % 20 == 0) {
            Player p = level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 90, false);
            Vec3 m = middle();
            if (p != null && level.isLoaded(BlockPos.containing(m))) lay(m);
        }
    }

    private void lay(Vec3 m) {
        ZBoss b = ZenithRegistry.boss(Sites.NAMES.get(who())).create(world());
        if (b == null) return;
        b.moveTo(m.x, m.y, m.z, 0, 0);
        b.sleep(worldPosition);
        world().addFreshEntity(b);
        boss = b.getUUID();
        setChanged();
    }

    private void greet(long now) {
        Vec3 m = middle();
        double r = Sites.radius(who()) + 6;
        for (Player p : level.players()) {
            if (p.position().distanceToSqr(m) > r * r || p.isSpectator()) continue;
            Long t = greeted.get(p.getUUID());
            greeted.put(p.getUUID(), now);
            if (t != null && now - t < 2400 || !(p instanceof ServerPlayer sp)) continue;
            ZBoss b = find();
            if (b != null && !b.dormant()) continue;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new Fx(Fx.Kind.HINT, 0, m, Vec3.ZERO, Vec3.ZERO, now < rest ? 1 : 0, who(), color(), 140));
        }
        if (now % 200 < 10) greeted.values().removeIf(t -> now - t > 12000);
    }

    private int color() {
        return new int[]{0xb06bff, 0xffc24a, 0x43e8c8, 0x35dfe8, 0xff7a1e, 0x7fd4ff, 0xff5c86, 0xbcd8ff, 0xffc24a, 0x3dffb4, 0x4fd8ff}[who()];
    }

    // ---- rites ----
    /** A hand on the heart of the place. */
    public void touched(Player p) {
        if (!ready(p)) return;
        long now = level.getGameTime();
        switch (who()) {
            case Sites.ZEPHYRA -> {
                if (playing >= 0) return;
                for (int i = 0; i < tune.length; i++) {
                    tune[i] = level.random.nextInt(4);
                    if (i > 0 && tune[i] == tune[i - 1]) tune[i] = (tune[i] + 1) % 4;
                }
                playing = 0;
                step = 0;
                last = now + 10;
                say(p, "listen");
            }
            case Sites.KRONVAEL -> {
                if (step == 9) return;
                hour = (hour + (p.isShiftKeyDown() ? 3 : 5)) % 12;
                sound(middle(), ZenithSounds.TICK.get(), 3, 1);
                if (hour == 0) {
                    step = 9;
                    sound(middle(), ZenithSounds.BELL.get(), 8, .7F);
                    dial(60);
                    wake(p);
                } else dial(42);
            }
            default -> say(p, "hint." + Sites.NAMES.get(who()));
        }
    }

    /** Someone touched or struck the sleeper. */
    public void stirred(ZBoss b, Player p, boolean struck) {
        if (!b.dormant() || level.getGameTime() < rest) return;
        long now = level.getGameTime();
        switch (who()) {
            case Sites.VESPER -> {
                if (struck) say(p, "vesper.struck");
                else if (level.isDay() && level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime()) say(p, "vesper.day");
                else wake(p);
            }
            case Sites.IGNAROTH -> {
                if (fires() < 4) say(p, "ignaroth.cold", fires());
                else if (!struck) say(p, "ignaroth.strike");
                else {
                    sound(b.position(), ZenithSounds.CLANG.get(), 5, .6F);
                    wake(p);
                }
            }
            case Sites.SYLVARIS -> {
                var s = p.getMainHandItem();
                if (struck || !s.is(Items.BONE_MEAL)) {
                    say(p, "sylvaris.hungry");
                    return;
                }
                if (now - last < 8) return;
                last = now;
                s.consume(1, p);
                step++;
                sound(b.position(), ZenithSounds.VINE.get(), 3, .8F + step * .1F);
                fx(Fx.Kind.PETALS, b.position().add(0, 7, 0), Vec3.ZERO, 3, 16, 0xff5c86, 60);
                fx(Fx.Kind.BURST, b.position().add(0, 7, 0), Vec3.ZERO, 24, .7, 0x9dff6a, 30);
                if (step >= 5) wake(p);
                else say(p, "sylvaris.more", 5 - step);
            }
            case Sites.OROGATH -> {
                if (!struck) {
                    say(p, "orogath.touch");
                    return;
                }
                if (now - last < 9) return;
                if (now - last > 200) step = 0;
                last = now;
                step++;
                sound(p.position(), ZenithSounds.RUMBLE.get(), 4, 1.5F - step * .1F);
                fx(Fx.Kind.SHAKE, p.position(), Vec3.ZERO, .3 + step * .15, 60, 0, 14);
                fx(Fx.Kind.ROCKS, p.position(), Vec3.ZERO, 2, 10 + step * 4, 0x6a6e72, 34);
                if (step >= 5) wake(p);
                else say(p, "orogath.stir" + Math.min(4, step));
            }
            default -> {}
        }
    }

    private int fires() {
        int n = 0;
        BlockPos m = BlockPos.containing(middle());
        for (int i = 0; i < 4; i++) {
            BlockState s = level.getBlockState(m.offset(i == 0 ? 8 : i == 2 ? -8 : 0, 0, i == 1 ? 8 : i == 3 ? -8 : 0));
            if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) n++;
        }
        return n;
    }

    // Heliarch: four mirrors, by day
    private BlockPos mirrorAt(int i) {
        return worldPosition.offset(i == 0 || i == 3 ? 15 : -15, 2, i < 2 ? 15 : -15);
    }

    private void ray(BlockPos m, int turn, int life) {
        Vec3 a = Vec3.atCenterOf(m).add(0, .2, 0), d = ZBoss.dir(turn * 45);
        boolean right = turn == SunMirrorBlock.towards(m, worldPosition);
        Vec3 b = right ? middle().add(0, .3, 0) : a.add(d.scale(12));
        fx(Fx.Kind.BEAM, a, b, right ? .16 : .07, 0, right ? 0xffe39a : 0xc8b478, life);
    }

    void mirror(Player p, BlockPos pos, int turn) {
        if (!ready(p)) return;
        if (!level.isDay() && !level.dimensionType().hasFixedTime()) {
            say(p, "heliarch.night");
            return;
        }
        ray(pos, turn, 14);
        int n = 0;
        for (int i = 0; i < 4; i++) {
            BlockState s = level.getBlockState(mirrorAt(i));
            if (s.getBlock() instanceof SunMirrorBlock && s.getValue(SunMirrorBlock.TURN) == SunMirrorBlock.towards(mirrorAt(i), worldPosition)) n++;
        }
        if (n < 4) {
            say(p, "heliarch.count", n);
            return;
        }
        for (int i = 0; i < 4; i++) fx(Fx.Kind.BEAM, Vec3.atCenterOf(mirrorAt(i)), middle().add(0, 1, 0), .4, 0, 0xffd98a, 60);
        fx(Fx.Kind.PILLAR, middle(), Vec3.ZERO, 2.4, 0, 0xffd98a, 70);
        for (int i = 0; i < 4; i++) level.setBlock(mirrorAt(i), level.getBlockState(mirrorAt(i)).setValue(SunMirrorBlock.TURN, level.random.nextInt(8)), 3);
        wake(p);
    }

    // Zephyra: repeat the song of the chimes
    private void song(long now) {
        if (playing < 0) return;
        if (playing < tune.length) {
            if (now < last) return;
            BlockPos m = BlockPos.containing(middle());
            int i = tune[playing++];
            BlockPos c = m.offset(i == 0 ? 11 : i == 2 ? -11 : 0, 2, i == 1 ? 11 : i == 3 ? -11 : 0);
            WindChimeBlock.ring(world(), c, i);
            fx(Fx.Kind.PILLAR, Vec3.atBottomCenterOf(c).add(0, -2, 0), Vec3.ZERO, .5, 0, WindChimeBlock.COLORS[i], 14);
            last = now + 16;
        } else if (now - last > 400) {
            playing = -1;
            step = 0;
        }
    }

    /** The chime that has to ring next, or -1 while the song is still being played. */
    public int nextNote() {
        return playing < tune.length ? -1 : tune[step];
    }

    void note(Player p, int note) {
        if (!ready(p)) return;
        if (playing < tune.length) {
            if (playing < 0) say(p, "hint.zephyra");
            return;
        }
        last = level.getGameTime();
        if (tune[step] != note) {
            say(p, "zephyra.wrong");
            sound(middle(), ZenithSounds.THUNDER.get(), 3, 1.4F);
            playing = -1;
            step = 0;
            return;
        }
        if (++step == tune.length) {
            playing = -1;
            wake(p);
        } else say(p, "zephyra.notes", step, tune.length);
    }

    // Maravel: three slow strokes of the bell
    void toll(Player p, BlockPos bell) {
        if (!ready(p)) return;
        long now = level.getGameTime(), gap = now - last;
        last = now;
        if (step > 0 && gap < 50) {
            step = 0;
            say(p, "maravel.fast");
            return;
        }
        if (gap > 300) step = 0;
        step++;
        fx(Fx.Kind.SHOCK, middle().add(0, .1, 0), Vec3.ZERO, 8 + step * 7, .8, 0x35dfe8, 40);
        fx(Fx.Kind.GROUND, middle().add(0, -1.8 + step * .3, 0), Vec3.ZERO, 9.4, 0, 0x35dfe8, 70);
        fx(Fx.Kind.SHAKE, middle(), Vec3.ZERO, .2 * step, 60, 0, 20);
        if (step >= 3) wake(p);
        else say(p, "maravel.echo" + step);
    }

    // Noctavar: hold your own gaze
    private void stare(long now) {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        for (Player p : level.players()) {
            boolean looks = !p.isSpectator() && p.getEyePosition().distanceToSqr(c) < 11 * 11 && p.pick(11, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && h.getBlockPos().distSqr(worldPosition) <= 3;
            int n = looks ? gaze.merge(p.getUUID(), 1, Integer::sum) : 0;
            if (!looks) {
                gaze.remove(p.getUUID());
                continue;
            }
            if (n % 20 == 1) {
                sound(c, ZenithSounds.GLASS.get(), 1.4F, .6F + n * .006F);
                fx(Fx.Kind.SEAL, c.add(0, 0, .7), new Vec3(0, 0, 1), 1.4 + n * .022, 0, 0xbcd8ff, 22);
            }
            if (n == 40) say(p, "noctavar.look");
            if (n >= 100) {
                gaze.clear();
                fx(Fx.Kind.NOVA, c, Vec3.ZERO, 9, 0, 0xbcd8ff, 16);
                sound(c, ZenithSounds.SHATTER.get(), 5, 1);
                wake(p);
                return;
            }
        }
    }

    // Kronvael: bring the hour to twelve
    private void dial(int life) {
        Fx.send(world(), Fx.Kind.GROUND, 0, middle().add(0, .05, 0), Vec3.ZERO, new Vec3(180 + hour * 30, 0, 0), 4.6, 2, 0xffc24a, life);
    }

    // Mordrake: dig where the X is
    void dig(Player p, int n) {
        Vec3 m = middle();
        fx(Fx.Kind.DUST, m, Vec3.ZERO, 2.4, 18, 0xd8c48a, 30);
        fx(Fx.Kind.GROUND, m.add(0, .1, 0), Vec3.ZERO, 2.6 + n * 1.6, 7, 0x3dffb4, 60);
        if (n >= 3) wake(p);
        else say(p, "mordrake.dig" + n);
    }

    /** The rite is complete. */
    private void wake(Player p) {
        step = who() == Sites.KRONVAEL ? 9 : 0;
        ZBoss b = find();
        Vec3 m = middle();
        if (b == null) {
            b = ZenithRegistry.boss(Sites.NAMES.get(who())).create(world());
            if (b == null) return;
            b.moveTo(m.x, m.y, m.z, 180, 0);
            b.sleep(worldPosition);
            world().addFreshEntity(b);
            boss = b.getUUID();
        }
        b.setTarget(p);
        b.awaken();
        rest = level.getGameTime() + 100;
        setChanged();
    }

    // ---- called by the boss ----
    public void abandoned() {
        settle(200);
    }

    public void defeated() {
        settle(ZenithConfig.cooldown() * 1200L);
    }

    private void settle(long ticks) {
        boss = null;
        step = 0;
        hour = 4;
        playing = -1;
        rest = level.getGameTime() + ticks;
        BlockPos m = BlockPos.containing(middle());
        if (who() == Sites.MORDRAKE) {
            BlockState s = level.getBlockState(m);
            level.setBlock(m, (s.getBlock() instanceof XMarkBlock ? s : ZenithRegistry.X_MARK.get().defaultBlockState()).setValue(XMarkBlock.DUG, 0), 3);
        }
        if (who() == Sites.IGNAROTH) for (int i = 0; i < 4; i++) {
            BlockPos c = m.offset(i == 0 ? 8 : i == 2 ? -8 : 0, 0, i == 1 ? 8 : i == 3 ? -8 : 0);
            BlockState s = level.getBlockState(c);
            if (s.isAir() || s.getBlock() instanceof CampfireBlock) level.setBlock(c, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false), 3);
        }
        setChanged();
    }

    /** For tests and commands: the rite is done at once. */
    public void force(Player p) {
        rest = 0;
        wake(p);
    }

    // ---- storage ----
    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        ZBoss b = level instanceof ServerLevel ? find() : null;
        if (boss != null && (b == null || !b.dormant())) t.putUUID("Boss", boss);
        t.putLong("Rest", rest);
        t.putInt("Hour", hour);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        boss = t.hasUUID("Boss") ? t.getUUID("Boss") : null;
        rest = t.getLong("Rest");
        hour = t.contains("Hour") ? t.getInt("Hour") : 4;
    }
}
