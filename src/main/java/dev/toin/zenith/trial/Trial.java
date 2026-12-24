package dev.toin.zenith.trial;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.Ismare;
import dev.toin.zenith.entity.Titan;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Leads everyone through the skies of the goddess: who came, from where, and how they get back. */
public final class Trial extends SavedData {
    public static final ResourceKey<Level> VEIL = ResourceKey.create(Registries.DIMENSION, Zenith.id("veil")), COSMOS = ResourceKey.create(Registries.DIMENSION, Zenith.id("cosmos"));
    public static final int FLOOR = 80;
    private static final ResourceLocation LIGHT = Zenith.id("cosmos_gravity");
    private static final Factory<Trial> FACTORY = new Factory<>(Trial::new, Trial::load, null);

    /** 0 when no trial runs, else the phase that is being fought: 3 or 4. */
    private int stage;
    /** Where the fight started, and where the rift stays open for whoever fell. */
    private ResourceKey<Level> origin = Level.OVERWORLD;
    private Vec3 gate = Vec3.ZERO;
    private final Map<UUID, Home> homes = new HashMap<>();
    private int empty, closing = -1;
    private long bossSeen;

    /** Where she wakes, if somebody chose a place. */
    private ResourceKey<Level> seat;
    private Vec3 seatAt = Vec3.ZERO;
    private double seatSize = 40;

    /** When she last fell, in milliseconds of the real clock, and who was there. */
    private long wonAt;
    private String champions = "";

    private record Home(ResourceKey<Level> level, Vec3 at) {}

    public static Trial of(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "zenith_trial");
    }

    public static boolean sky(Level l) {
        return l.dimension() == VEIL || l.dimension() == COSMOS;
    }

    private static ServerLevel level(MinecraftServer s, int stage) {
        return s.getLevel(stage == 3 ? VEIL : COSMOS);
    }

    public boolean running() {
        return stage != 0;
    }

    public void victory(List<String> names) {
        wonAt = System.currentTimeMillis();
        champions = String.join(",", names);
        setDirty();
    }

    public long wonAt() {
        return wonAt;
    }

    public List<String> champions() {
        return champions.isEmpty() ? List.of() : List.of(champions.split(","));
    }

    public void throne(ServerLevel w, Vec3 at, double radius) {
        seat = w.dimension();
        seatAt = at;
        seatSize = radius;
        setDirty();
    }

    public Ismare throne(MinecraftServer s) {
        ServerLevel w = seat == null ? null : s.getLevel(seat);
        if (w == null || stage != 0 || Zenith.bossNear(w, seatAt, 120) instanceof Ismare) return null;
        return dev.toin.zenith.api.ZenithApi.awakenGoddess(w, seatAt, seatSize);
    }

    /** Builds the next arena while she is still leaving, so that nobody waits. */
    public static void prepare(ServerLevel w, int stage) {
        ServerLevel to = level(w.getServer(), stage);
        if (to == null) {
            Zenith.LOGGER.error("The dimension of phase {} is missing", stage);
            return;
        }
        for (Entity e : new ArrayList<>(java.util.stream.StreamSupport.stream(to.getAllEntities().spliterator(), false).toList())) if (!(e instanceof ServerPlayer)) e.discard();
        if (stage == 3) SkyArenas.veil(to);
        else SkyArenas.cosmos(to);
    }

    /** Takes everyone near the boss to the next sky and wakes her there. */
    public static void cross(ServerLevel w, ZBoss boss, int stage) {
        MinecraftServer s = w.getServer();
        ServerLevel to = level(s, stage);
        if (to == null) return;
        Trial t = of(s);
        List<ServerPlayer> go = new ArrayList<>();
        for (ServerPlayer p : w.players()) if (sky(w) || p.distanceToSqr(boss) < 110 * 110) go.add(p);
        if (!sky(w)) {
            t.origin = w.dimension();
            t.gate = boss.home();
            t.homes.clear();
        }
        t.stage = stage;
        t.empty = 0;
        t.closing = -1;
        t.bossSeen = to.getGameTime() + 100;
        for (ServerPlayer p : go) {
            if (!sky(w)) t.homes.put(p.getUUID(), new Home(w.dimension(), p.position()));
            t.enter(p, to);
        }
        t.setDirty();
        t.wake(to);
    }

    private void enter(ServerPlayer p, ServerLevel to) {
        double q = p.getRandom().nextDouble() * Math.PI, r = 12 + p.getRandom().nextDouble() * 5;
        Vec3 at = new Vec3(.5 + Math.cos(q) * r, FLOOR + 1.2, .5 + Math.sin(q) * r);
        p.stopRiding();
        p.fallDistance = 0;
        p.teleportTo(to, at.x, at.y, at.z, 180, 0);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        to.playSound(null, at.x, at.y, at.z, ZenithSounds.RIFT.get(), p.getSoundSource(), 1, 1);
    }

    private void wake(ServerLevel to) {
        ZBoss b = stage == 3 ? ZenithRegistry.ISMARE.get().create(to) : ZenithRegistry.TITAN.get().create(to);
        if (b == null) return;
        b.moveTo(.5, FLOOR + 1, stage == 3 ? -12 : .5, 0, 0);
        to.addFreshEntity(b);
        if (b instanceof Ismare i) i.arrive();
        else b.awaken();
    }

    /** The fight is over; the way back opens shortly after. */
    public static void won(ServerLevel w) {
        Trial t = of(w.getServer());
        if (!sky(w)) return;
        t.closing = 440;
        t.setDirty();
        for (ServerPlayer p : w.players()) p.displayClientMessage(Component.translatable("trial.zenith.won"), true);
    }

    /** Starts at a later phase, for tests and for other mods. */
    public static boolean jump(ServerPlayer p, int stage) {
        ServerLevel w = p.serverLevel(), to = level(w.getServer(), stage);
        if (to == null || stage < 3) return false;
        prepare(w, stage);
        Trial t = of(w.getServer());
        if (!sky(w)) {
            t.origin = w.dimension();
            t.gate = p.position();
            t.homes.clear();
            t.homes.put(p.getUUID(), new Home(w.dimension(), p.position()));
        }
        t.stage = stage;
        t.empty = 0;
        t.closing = -1;
        t.bossSeen = to.getGameTime() + 100;
        t.enter(p, to);
        t.setDirty();
        t.wake(to);
        return true;
    }

    private void home(ServerPlayer p) {
        Home h = homes.get(p.getUUID());
        ServerLevel w = h == null ? null : p.server.getLevel(h.level);
        gravity(p, false);
        p.fallDistance = 0;
        if (w == null) {
            ServerLevel o = p.server.overworld();
            BlockPos s = o.getSharedSpawnPos();
            p.teleportTo(o, s.getX() + .5, s.getY() + 1, s.getZ() + .5, 0, 0);
        } else p.teleportTo(w, h.at.x, h.at.y + .2, h.at.z, p.getYRot(), 0);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));
    }

    private void end(MinecraftServer s) {
        for (ResourceKey<Level> k : List.of(VEIL, COSMOS)) {
            ServerLevel w = s.getLevel(k);
            if (w == null) continue;
            for (ServerPlayer p : new ArrayList<>(w.players())) home(p);
            List<Entity> all = new ArrayList<>();
            w.getAllEntities().forEach(all::add);
            for (Entity e : all) if (!(e instanceof ServerPlayer)) e.discard();
        }
        stage = 0;
        closing = -1;
        homes.clear();
        setDirty();
    }

    // ---- the share of the victors ----
    private static final Map<UUID, List<ItemStack>> OWED = new HashMap<>();

    /** Puts something in the hands of a player as soon as they stand. */
    public static void owe(ServerPlayer p, ItemStack i) {
        OWED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(i);
    }

    private static void pay(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!p.isAlive()) continue;
            List<ItemStack> l = OWED.remove(p.getUUID());
            if (l != null) for (ItemStack i : l) ItemHandlerHelper.giveItemToPlayer(p, i);
        }
    }

    // ---- every tick ----
    public static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (!OWED.isEmpty()) pay(s);
        ServerLevel veil = s.getLevel(VEIL), cosmos = s.getLevel(COSMOS);
        if (veil == null || cosmos == null) return;
        Trial t = of(s);
        if (veil.players().isEmpty() && cosmos.players().isEmpty() && t.stage == 0) return;
        t.run(s, veil);
        t.run(s, cosmos);
        if (t.stage == 0) return;
        ServerLevel at = level(s, t.stage);
        long now = at.getGameTime();
        if (t.closing >= 0) {
            if (t.closing % 20 == 0 && t.closing <= 200) for (ServerPlayer p : at.players()) p.displayClientMessage(Component.translatable("trial.zenith.back", t.closing / 20), true);
            if (t.closing-- == 0) t.end(s);
            return;
        }
        boolean alive = false;
        for (ServerPlayer p : at.players()) if (p.isAlive() && !p.isSpectator()) alive = true;
        if (alive) {
            // Nobody watched for a while (all fell, or the server restarted): look for her first.
            if (t.empty > 0 || t.bossSeen == 0) t.bossSeen = now;
            t.empty = 0;
            // She does not outlive a wipe or a restart of the server: call her again.
            if (now % 40 == 0 && Zenith.bossNear(at, new Vec3(.5, FLOOR, .5), 300) != null) t.bossSeen = now;
            if (now - t.bossSeen > 100) {
                t.bossSeen = now;
                t.wake(at);
            }
        } else if (++t.empty == 240) {
            // Nobody stands for twelve seconds: this sky begins again. The rift stays open for the rest of the minute.
            List<Entity> gone = new ArrayList<>();
            at.getAllEntities().forEach(gone::add);
            for (Entity x : gone) if (x instanceof ZBoss) x.discard();
        } else if (t.empty > 1200) {
            t.end(s);
            return;
        }
        t.rift(s, now);
    }

    /** The way back in for whoever died, at the place where the fight began. */
    private void rift(MinecraftServer s, long now) {
        ServerLevel o = s.getLevel(origin);
        if (o == null || o.players().isEmpty()) return;
        Vec3 g = gate.add(0, .15, 0);
        if (now % 100 == 0) Fx.send(o, Fx.Kind.GROUND, 0, g, Vec3.ZERO, Vec3.ZERO, 3.4, 6, stage == 3 ? Ismare.VEIL : Titan.STAR, 104);
        if (now % 5 == 0) for (ServerPlayer p : new ArrayList<>(o.players())) if (p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(g) < 2.6 * 2.6) {
            homes.put(p.getUUID(), new Home(o.dimension(), p.position().add(4, 0, 0)));
            setDirty();
            enter(p, level(s, stage));
        }
    }

    private void run(MinecraftServer s, ServerLevel w) {
        boolean here = stage != 0 && level(s, stage) == w;
        for (ServerPlayer p : new ArrayList<>(w.players())) {
            gravity(p, w.dimension() == COSMOS);
            if (!here && !p.isCreative() && !p.isSpectator()) {
                home(p);
                continue;
            }
            if (p.getY() < FLOOR - 26 && p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                // The void gives everyone back, for a price.
                p.fallDistance = 0;
                Vec3 v = p.position();
                double d = Math.max(1, Math.sqrt(v.x * v.x + v.z * v.z)), r = Math.min(d, w.dimension() == COSMOS ? 17 : 20);
                p.teleportTo(w, v.x / d * r, FLOOR + 9, v.z / d * r, p.getYRot(), p.getXRot());
                p.setDeltaMovement(Vec3.ZERO);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
                p.hurt(p.damageSources().magic(), 7);
                Fx.send(w, Fx.Kind.BURST, p.getId(), p.position().add(0, 1, 0), Vec3.ZERO, Vec3.ZERO, 40, .9, Ismare.VEIL, 30);
            }
        }
    }

    private static void gravity(ServerPlayer p, boolean light) {
        for (var a : List.of(Attributes.GRAVITY, Attributes.SAFE_FALL_DISTANCE)) {
            var i = p.getAttribute(a);
            if (i == null || light == i.hasModifier(LIGHT)) continue;
            if (!light) i.removeModifier(LIGHT);
            else i.addTransientModifier(a == Attributes.GRAVITY ? new AttributeModifier(LIGHT, -.55, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) : new AttributeModifier(LIGHT, 40, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void changed(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) gravity(p, e.getTo() == COSMOS);
    }

    // ---- storage ----
    private static Trial load(CompoundTag tag, HolderLookup.Provider r) {
        Trial t = new Trial();
        t.stage = tag.getInt("Stage");
        t.wonAt = tag.getLong("WonAt");
        t.champions = tag.getString("Champions");
        t.closing = tag.contains("Closing") ? tag.getInt("Closing") : -1;
        t.origin = key(tag.getString("Origin"));
        if (tag.contains("Seat")) {
            t.seat = key(tag.getString("Seat"));
            t.seatAt = new Vec3(tag.getDouble("SeatX"), tag.getDouble("SeatY"), tag.getDouble("SeatZ"));
            t.seatSize = tag.getDouble("SeatSize");
        }
        t.gate = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
        for (Tag x : tag.getList("Homes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            t.homes.put(c.getUUID("Id"), new Home(key(c.getString("Level")), new Vec3(c.getDouble("X"), c.getDouble("Y"), c.getDouble("Z"))));
        }
        return t;
    }

    private static ResourceKey<Level> key(String s) {
        ResourceLocation l = ResourceLocation.tryParse(s);
        return l == null || s.isEmpty() ? Level.OVERWORLD : ResourceKey.create(Registries.DIMENSION, l);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider r) {
        tag.putInt("Stage", stage);
        tag.putInt("Closing", closing);
        tag.putLong("WonAt", wonAt);
        tag.putString("Champions", champions);
        tag.putString("Origin", origin.location().toString());
        if (seat != null) {
            tag.putString("Seat", seat.location().toString());
            tag.putDouble("SeatX", seatAt.x);
            tag.putDouble("SeatY", seatAt.y);
            tag.putDouble("SeatZ", seatAt.z);
            tag.putDouble("SeatSize", seatSize);
        }
        tag.putDouble("X", gate.x);
        tag.putDouble("Y", gate.y);
        tag.putDouble("Z", gate.z);
        ListTag l = new ListTag();
        homes.forEach((id, h) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", id);
            c.putString("Level", h.level.location().toString());
            c.putDouble("X", h.at.x);
            c.putDouble("Y", h.at.y);
            c.putDouble("Z", h.at.z);
            l.add(c);
        });
        tag.put("Homes", l);
        return tag;
    }
}
