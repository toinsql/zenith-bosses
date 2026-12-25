package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Those who come when the goddess calls. The names may belong to other mods: a creature that is not installed is skipped,
 * and one of hers takes its place.
 */
public final class Host {
    public static final String TAG = "zenith_host", ECHO = "zenith_echo";
    private static final String SEEN = "zenith_health", LOST = "zenith_lost";
    private static final int BLUE = 0x4fb8ff;
    private final ZBoss boss;
    private final List<LivingEntity> here = new ArrayList<>();

    Host(ZBoss boss) {
        this.boss = boss;
    }

    /** The kind that this name stands for in the running game, or null. */
    static EntityType<?> kind(String id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).orElse(null);
    }

    int size() {
        here.removeIf(e -> e.isRemoved() || !e.isAlive());
        return here.size();
    }

    /** One of these kinds, whichever is installed, out of blue fire. */
    LivingEntity call(Vec3 at, String... kinds) {
        List<String> l = new ArrayList<>();
        for (String k : kinds) if (k.startsWith("zenith:") || kind(k) != null) l.add(k);
        if (l.isEmpty()) l.add("zenith:fallen");
        LivingEntity e = summon(boss, l.get(boss.getRandom().nextInt(l.size())), at);
        if (e != null) here.add(e);
        return e;
    }

    static LivingEntity summon(ZBoss boss, String id, Vec3 at) {
        ServerLevel w = (ServerLevel) boss.level();
        flames(w, at);
        if (id.equals("zenith:fallen")) return boss.minion(1, at);
        if (!(kind(id) instanceof EntityType<?> t) || !(t.create(w) instanceof Mob m)) return null;
        m.addTag(TAG);
        m.setPersistenceRequired();
        m.moveTo(at.x, at.y + .1, at.z, boss.getRandom().nextFloat() * 360, 0);
        if (m instanceof Drowned) {
            // A helmet, so that the morning does not end the fight for her.
            m.setItemSlot(EquipmentSlot.HEAD, Items.CHAINMAIL_HELMET.getDefaultInstance());
            m.setDropChance(EquipmentSlot.HEAD, 0);
        }
        w.addFreshEntity(m);
        hunt(m);
        return m;
    }

    private static void flames(ServerLevel w, Vec3 at) {
        for (int i = 0; i < 4; i++) Fx.send(w, Fx.Kind.FLAMES, 0, at.add(0, .1, 0), new Vec3((i - 1.5) * .12, .5 + i * .16, i % 2 * .2 - .1), Vec3.ZERO, 1, 0, BLUE, 26);
        Fx.send(w, Fx.Kind.GROUND, 0, at.add(0, .1, 0), Vec3.ZERO, Vec3.ZERO, 1.8, 5, BLUE, 30);
        w.playSound(null, at.x, at.y, at.z, ZenithSounds.FIRE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.4F, .7F);
    }

    /** Sends it after the nearest player. */
    static void hunt(Mob m) {
        Player p = m.level().getNearestPlayer(m.getX(), m.getY(), m.getZ(), 64, x -> x instanceof Player q && !q.isCreative() && !q.isSpectator() && q.isAlive());
        if (p == null) return;
        m.setTarget(p);
        if (m instanceof NeutralMob n) {
            n.setPersistentAngerTarget(p.getUUID());
            n.startPersistentAngerTimer();
        }
    }

    void tick() {
        if (boss.tickCount % 40 != 0) return;
        size();
        for (LivingEntity e : here) {
            if (e instanceof Mob m && !(m instanceof Minion) && (m.getTarget() == null || !m.getTarget().isAlive())) hunt(m);
            if (e.getY() < boss.home().y - 24) e.discard();
        }
    }

    /** They fall back into the water when the fight moves on. */
    void dismiss() {
        for (LivingEntity e : here) leave(e);
        here.clear();
    }

    static void leave(LivingEntity e) {
        if (e.isRemoved()) return;
        if (e.level() instanceof ServerLevel w) Fx.send(w, Fx.Kind.BURST, e.getId(), e.position().add(0, 1, 0), Vec3.ZERO, Vec3.ZERO, 24, .5, BLUE, 24);
        e.discard();
    }

    // ---- rules for the borrowed ones ----
    public static boolean of(net.minecraft.world.entity.Entity e) {
        return e != null && e.getTags().contains(TAG);
    }

    public static void drops(LivingDropsEvent e) {
        if (of(e.getEntity())) e.setCanceled(true);
    }

    public static void experience(LivingExperienceDropEvent e) {
        if (of(e.getEntity())) e.setCanceled(true);
    }

    public static void grief(EntityMobGriefingEvent e) {
        if (of(e.getEntity())) e.setCanGrief(false);
    }

    /** Some of the borrowed ones sleep, hide behind a shield or shrug blows off. A player strikes an echo: remember how it stood. */
    public static void struck(net.neoforged.neoforge.event.entity.player.AttackEntityEvent e) {
        if (e.getTarget() instanceof LivingEntity l && !l.level().isClientSide && l.getTags().contains(ECHO) && !l.getPersistentData().contains(SEEN)) l.getPersistentData().putFloat(SEEN, l.getHealth());
    }

    /** What was taken from an echo stays taken, even when its own habit is to rest and recover. */
    public static void mend(net.neoforged.neoforge.event.entity.living.LivingHealEvent e) {
        if (e.getEntity().getTags().contains(ECHO)) e.setCanceled(true);
    }

    /** After three blows in vain the next ones count anyway. */
    static void answer(LivingEntity l) {
        var d = l.getPersistentData();
        if (!d.contains(SEEN)) return;
        boolean vain = l.getHealth() >= d.getFloat(SEEN);
        d.remove(SEEN);
        int lost = vain ? d.getInt(LOST) + 1 : 0;
        d.putInt(LOST, lost);
        if (lost <= 3) return;
        l.setHealth(l.getHealth() - Math.max(7, l.getMaxHealth() * .06F));
        if (l.level() instanceof ServerLevel w) Fx.send(w, Fx.Kind.BURST, l.getId(), l.position().add(0, l.getBbHeight() * .6, 0), Vec3.ZERO, Vec3.ZERO, 14, .5, BLUE, 18);
    }

    /** Whoever puts one down gets a breath back. */
    public static void fell(LivingDeathEvent e) {
        if ((of(e.getEntity()) || e.getEntity() instanceof Minion m && m.goddess()) && e.getSource().getEntity() instanceof Player p) p.heal(4);
    }

    /** One that was saved with the world has nobody to serve any more. */
    public static void joined(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() && !e.getLevel().isClientSide && of(e.getEntity())) e.setCanceled(true);
    }
}
