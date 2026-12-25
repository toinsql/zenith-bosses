package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Caption;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Animator;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Shared fight logic: clip playback, attack timeline, posture, area damage and cues. */
public abstract class ZBoss extends Monster {
    /** start tick << 16 | serial << 8 | clip index, in one value so that a client never sees half of a change. */
    private static final EntityDataAccessor<Long> CLIP = SynchedEntityData.defineId(ZBoss.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(ZBoss.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> POSTURE = SynchedEntityData.defineId(ZBoss.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> FLAGS = SynchedEntityData.defineId(ZBoss.class, EntityDataSerializers.INT);

    public final Animator animator;
    private long seenClip = -1;
    private int serial;
    /** Current attack clip, or null between attacks. */
    protected String attack;
    protected int attackTick, cooldown = 40, stun;
    private final List<Task> tasks = new ArrayList<>();
    protected String last = "", last2 = "";
    protected boolean dying;
    private int lonely;
    /** Asleep at its own place until someone performs the rite. */
    protected static final int DORMANT = 1 << 20;
    /** Centre of the arena, and the shrine that called it, or null. */
    protected Vec3 home;
    protected BlockPos shrine;
    /** Everyone who fought, for the spoils. */
    protected final java.util.Set<java.util.UUID> fighters = new java.util.HashSet<>();
    private Matrix4f[] scratch;

    private static final class Task {
        final IntPredicate run;
        final boolean keep;
        int age;

        Task(IntPredicate run, boolean keep) {
            this.run = run;
            this.keep = keep;
        }
    }

    protected ZBoss(EntityType<? extends ZBoss> type, Level level, Rig rig) {
        super(type, level);
        animator = new Animator(rig, "idle");
        noCulling = true;
        xpReward = 500;
        setPersistenceRequired();
    }

    // ---- synced state ----
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CLIP, 0L);
        b.define(PHASE, (byte) 1);
        b.define(POSTURE, 0F);
        b.define(FLAGS, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == CLIP && level().isClientSide && animator != null) {
            long v = entityData.get(CLIP);
            if (v == seenClip) return;
            seenClip = v;
            int age = (int) Math.clamp(level().getGameTime() - (v >> 16), 0, 6000);
            animator.play((int) (v & 255), tickCount, age <= 4 ? 0 : age);
        }
    }

    public void play(String clip) {
        int i = animator.rig.clip(clip);
        serial = serial + 1 & 255;
        animator.play(i, tickCount, 0);
        entityData.set(CLIP, level().getGameTime() << 16 | (long) serial << 8 | i);
    }

    /** Whether this clip, or the form of it that suits the phase, is running. */
    protected boolean playing(String clip) {
        return animator.clip().equals(clip);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    protected void setPhase(int p) {
        entityData.set(PHASE, (byte) p);
    }

    public float posture() {
        return entityData.get(POSTURE);
    }

    public int flags() {
        return entityData.get(FLAGS);
    }

    protected void flag(int bit, boolean on) {
        entityData.set(FLAGS, on ? flags() | bit : flags() & ~bit);
    }

    public boolean dormant() {
        return (flags() & DORMANT) != 0;
    }

    /** Puts the boss to sleep at its shrine. */
    public void sleep(BlockPos shrine) {
        this.shrine = shrine;
        home = position();
        flag(DORMANT, true);
        play(hasClip("sleep") ? "sleep" : "spawn");
    }

    /** Entrance clip: the way out of the sleep, or the usual one. */
    private String entrance() {
        return dormant() && hasClip("wake") ? "wake" : "spawn";
    }

    /** A reflection of the real one: no bar, no spoils. */
    public boolean isCopy() {
        return false;
    }

    public boolean rising() {
        return "spawn".equals(attack) || "wake".equals(attack);
    }

    /** Someone struck or touched the sleeper. */
    protected void stirred(Player p, boolean struck) {
        if (shrine != null && level().getBlockEntity(shrine) instanceof dev.toin.zenith.shrine.ShrineEntity e) e.stirred(this, p, struck);
    }

    public Vec3 home() {
        return home == null ? position() : home;
    }

    // ---- contract ----
    /** Picks the next clip to use as an attack, or null to wait. */
    protected abstract String choose(LivingEntity target, double dist);

    protected abstract void attackTick(String a, int t, LivingEntity target);

    /** Movement while no attack is running. */
    protected abstract void roam(LivingEntity target, double dist);

    protected abstract void onPhase(int phase);

    protected abstract float maxPosture();

    public abstract int color();

    /** Colour of the small bar under the health. */
    public int postureColor() {
        return 0xf2c14e;
    }

    /** 0 to 1, for the bar on the screen. */
    public float barProgress() {
        return getHealth() / getMaxHealth();
    }

    protected int restTime() {
        return phase() >= 2 ? 10 + random.nextInt(12) : 20 + random.nextInt(18);
    }

    /** Most of the health that one hit can take. */
    protected float hitCap() {
        return .08F;
    }

    protected float staggerLength() {
        return 100;
    }

    protected boolean interruptible() {
        return true;
    }

    // ---- brain ----
    @Override
    protected void registerGoals() {}

    /** Called once, right after the entity is placed by an item, an egg or a command. */
    public void awaken() {
        String in = entrance();
        flag(DORMANT, false);
        if (home == null) home = position();
        scaleParty();
        begin(in);
        LivingEntity t = getTarget();
        if (t == null) t = findTarget();
        if (t != null) {
            setTarget(t);
            if (in.equals("spawn") && turnsOnSpawn()) setYRot(yawTo(t.position()));
        }
        dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.AWAKEN);
        fx(Fx.Kind.INTRO, position(), Vec3.ZERO, 0, 0, color(), 130);
    }

    protected boolean turnsOnSpawn() {
        return true;
    }

    /** More health for each player beyond the first. */
    private void scaleParty() {
        int n = 0;
        for (Player p : level().players()) if (!p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) < 80 * 80) n++;
        var a = getAttribute(Attributes.MAX_HEALTH);
        if (a == null || n < 2) return;
        a.setBaseValue(a.getBaseValue() * (1 + ZenithConfig.party() * (Math.min(n, 12) - 1)));
        setHealth(getMaxHealth());
        onParty(n);
    }

    protected void onParty(int players) {}

    /** Everyone who struck it, for the names at the end. */
    public java.util.Set<java.util.UUID> fighters() {
        return java.util.Collections.unmodifiableSet(fighters);
    }

    protected void begin(String a) {
        attack = a;
        attackTick = 0;
        play(clipOf(a));
    }

    /** Clip that an attack uses. A long scene may borrow the pose of another one. */
    protected String clipOf(String a) {
        return a;
    }

    protected int lengthOf(String a) {
        return (int) animator.rig.clips[animator.rig.clip(clipOf(a))].length;
    }

    /** Ticks without anyone to fight after which it all starts again. */
    protected int patience() {
        return 200;
    }

    /** How much harder it hits. */
    protected float might() {
        return 1;
    }

    protected void endAttack() {
        if (!rising() && !"stagger".equals(attack)) {
            last2 = last;
            last = attack == null ? "" : attack;
        }
        attack = null;
        cooldown = restTime();
        play("idle");
    }

    public void forceAttack(String a) {
        tasks.removeIf(t -> !t.keep);
        begin(a);
    }

    public boolean hasClip(String a) {
        for (var c : animator.rig.clips) if (c.name.equals(a)) return true;
        return false;
    }

    private LivingEntity findTarget() {
        Player best = null;
        double d = 96 * 96;
        for (Player p : level().players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            double q = p.distanceToSqr(this);
            if (q < d) {
                d = q;
                best = p;
            }
        }
        return best;
    }

    @Override
    protected void customServerAiStep() {
        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            if (!t.run.test(t.age++)) tasks.remove(i--);
        }
        if (shrine != null && tickCount % 40 == 0 && level().isLoaded(shrine) && !(level().getBlockEntity(shrine) instanceof dev.toin.zenith.shrine.ShrineEntity e && e.owns(this))) {
            // Its place called another one, or is gone.
            discard();
            return;
        }
        if (isNoAi() || dormant()) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || target.distanceTo(this) > 110 || tickCount % 60 == 0 || target instanceof Player p && (p.isCreative() || p.isSpectator())) {
            LivingEntity n = findTarget();
            if (n != null || !(target != null && target.isAlive() && !(target instanceof Player))) setTarget(target = n);
        }
        if (target == null) {
            // Nobody left to fight: rest and recover, so that a wipe restarts the encounter.
            if (++lonely == patience() && !dying) {
                if (shrine != null) {
                    // Nobody is left: the rite can be done again.
                    if (level().getBlockEntity(shrine) instanceof dev.toin.zenith.shrine.ShrineEntity e) e.abandoned();
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 60, 1, color(), 40);
                    discard();
                    return;
                }
                heal(getMaxHealth());
                setPhase(firstPhase());
                onReset();
            }
        } else lonely = 0;
        if (stun == 0 && posture() > 0 && tickCount % 4 == 0) entityData.set(POSTURE, Math.max(0, posture() - .004F));
        if (attack != null) {
            int t = attackTick++;
            attackTick(attack, t, target);
            if (attack != null && attackTick > t && t >= lengthOf(attack)) {
                boolean gone = dying && attack.equals("death");
                if (gone) vanish();
                else endAttack();
            }
            return;
        }
        if (target == null) {
            if (!playing("idle")) play("idle");
            return;
        }
        double dist = Math.sqrt(horizontal(target.position()));
        if (phase() == 1 && barProgress() < phaseThreshold() && hasClip("ascend")) {
            setPhase(2);
            onPhase(2);
            dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.PHASE);
            begin("ascend");
            return;
        }
        if (cooldown > 0) cooldown--;
        if (cooldown <= 0) {
            String a = choose(target, dist);
            if (a != null) {
                begin(a);
                return;
            }
        }
        roam(target, dist);
    }

    protected int firstPhase() {
        return 1;
    }

    protected float phaseThreshold() {
        return .55F;
    }

    protected void onReset() {}

    /** Runs every tick until it returns false. Tasks marked keep survive a stagger. */
    protected void run(IntPredicate task) {
        tasks.add(new Task(task, false));
    }

    protected void runKeep(IntPredicate task) {
        tasks.add(new Task(task, true));
    }

    protected void after(int ticks, Runnable r) {
        run(t -> {
            if (t < ticks) return true;
            r.run();
            return false;
        });
    }

    protected void clearLoose() {
        tasks.removeIf(t -> !t.keep);
    }

    /** For the tests: nothing that was started goes on. */
    void tasksOff() {
        tasks.clear();
        attack = null;
    }

    protected void clearTasks() {
        tasks.clear();
    }

    // ---- being hit ----
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        if (dormant()) {
            if (src.getEntity() instanceof Player p && !level().isClientSide) stirred(p, true);
            return false;
        }
        if (dying || rising() || "ascend".equals(attack)) return false;
        if (src.getEntity() instanceof Player p) fighters.add(p.getUUID());
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypeTags.IS_DROWNING) || src.getEntity() instanceof ZBoss) return false;
        boolean down = "stagger".equals(attack);
        if (down) amount *= 1.5F;
        boolean hit = super.hurt(src, Math.min(amount, getMaxHealth() * hitCap()));
        if (hit && !level().isClientSide && !down && !dying && getHealth() > 1 && maxPosture() > 0) addPosture(amount / maxPosture());
        return hit;
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player p, net.minecraft.world.InteractionHand hand) {
        if (!dormant()) return super.mobInteract(p, hand);
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && !level().isClientSide) stirred(p, false);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    protected void addPosture(float v) {
        float p = posture() + v;
        if (p >= 1 && interruptible()) {
            entityData.set(POSTURE, 0F);
            tasks.removeIf(t -> !t.keep);
            begin("stagger");
            sound(ZenithSounds.STAGGER.get(), 3, 1);
            fx(Fx.Kind.BURST, center(), Vec3.ZERO, 50, 1.1, color(), 30);
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .35, 0, 0xffffff, 8);
        } else entityData.set(POSTURE, Math.min(p, 1));
    }

    @Override
    public void die(DamageSource src) {
        if (level().isClientSide || dying) return;
        dying = true;
        setHealth(1);
        clearTasks();
        killer = src;
        begin("death");
        fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .8, 0, 0xffffff, 20);
        fx(Fx.Kind.DEATH_LIGHT, center(), Vec3.ZERO, getBbHeight(), 0, color(), (int) animator.rig.clips[animator.rig.clip("death")].length);
        onDying();
    }

    protected DamageSource killer;

    protected void onDying() {}

    protected void vanish() {
        dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.DEFEATED);
        fx(Fx.Kind.FELLED, position(), Vec3.ZERO, 0, 0, color(), 150);
        fx(Fx.Kind.BURST, center(), Vec3.ZERO, 160, 1.8, color(), 60);
        fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 18, 0, color(), 26);
        fx(Fx.Kind.SHAKE, position(), Vec3.ZERO, 1.6, 90, 0, 24);
        sound(ZenithSounds.FELLED.get(), 6, 1);
        DamageSource s = killer == null ? damageSources().genericKill() : killer;
        if (level() instanceof ServerLevel w) spoils(w, s);
        discard();
    }

    /** Every player who took part gets a share of the loot at their feet. */
    protected void spoils(ServerLevel w, DamageSource s) {
        if (shrine != null && w.getBlockEntity(shrine) instanceof dev.toin.zenith.shrine.ShrineEntity e) e.defeated();
        List<ServerPlayer> took = new ArrayList<>();
        for (ServerPlayer p : w.players()) if (!p.isSpectator() && (fighters.contains(p.getUUID()) && p.distanceToSqr(this) < 200 * 200 || p.distanceToSqr(this) < 48 * 48)) took.add(p);
        boolean sky = dev.toin.zenith.trial.Trial.sky(w);
        // Beyond the veil nobody who fought is left out, not even whoever fell a moment before the end.
        if (sky) for (ServerPlayer p : w.getServer().getPlayerList().getPlayers()) if (p.level() != w && fighters.contains(p.getUUID())) took.add(p);
        for (ServerPlayer p : took) net.minecraft.advancements.CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(p, this, s);
        if (took.isEmpty() || !ZenithConfig.shareLoot()) {
            dropAllDeathLoot(w, s);
            return;
        }
        Vec3 at = position();
        for (ServerPlayer p : took) {
            if (p.level() == w) setPos(p.position());
            captureDrops(new ArrayList<>());
            dropFromLootTable(s, true);
            for (var i : captureDrops(null)) {
                if (sky) {
                    // Nothing may be lost to the void: it goes to the hand.
                    dev.toin.zenith.trial.Trial.owe(p, i.getItem());
                    continue;
                }
                i.setPos(p.getX(), p.getY() + .3, p.getZ());
                i.setDeltaMovement(0, .12, 0);
                i.setTarget(p.getUUID());
                i.setUnlimitedLifetime();
                i.setGlowingTag(true);
                w.addFreshEntity(i);
            }
            if (sky) p.giveExperiencePoints(xpReward);
            else net.minecraft.world.entity.ExperienceOrb.award(w, p.position(), xpReward);
            setPos(at);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return true;
    }

    @Override
    public boolean isDeadOrDying() {
        return !dying && super.isDeadOrDying();
    }

    // ---- damage helpers ----
    public DamageSource source(String type) {
        ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, Zenith.id(type));
        return new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), this, this);
    }

    protected abstract String damageType();

    protected boolean foe(Entity e) {
        return e != this && e.isAlive() && e instanceof LivingEntity && !(e instanceof ZBoss) && (!(e instanceof Player p) || !p.isCreative() && !p.isSpectator());
    }

    protected boolean strike(Entity e, float dmg, Vec3 push) {
        if (!foe(e)) return false;
        boolean hit = e.hurt(source(damageType()), dmg * ZenithConfig.damage() * might());
        if (hit && push != null) {
            e.setDeltaMovement(e.getDeltaMovement().scale(.3).add(push));
            e.hurtMarked = true;
        }
        return hit;
    }

    protected int hitIf(AABB box, Predicate<Entity> test, float dmg, java.util.function.Function<Entity, Vec3> push) {
        int n = 0;
        for (Entity e : level().getEntities(this, box, e -> foe(e))) if (test.test(e) && strike(e, dmg, push == null ? null : push.apply(e))) n++;
        return n;
    }

    /** Sector on the ground around origin; half is the half angle in degrees. */
    protected int cone(Vec3 o, float yaw, double r, double half, double below, double above, float dmg, double kb, double up) {
        return hitIf(new AABB(o, o).inflate(r + 1, Math.max(below, above) + 1, r + 1), e -> {
            double dx = e.getX() - o.x, dz = e.getZ() - o.z, d = Math.sqrt(dx * dx + dz * dz);
            if (d - e.getBbWidth() / 2 > r || e.getY() > o.y + above || e.getY() + e.getBbHeight() < o.y - below) return false;
            return half >= 180 || d < 1.2 || Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw)) <= half;
        }, dmg, e -> flat(e.position().subtract(o)).scale(kb).add(0, up, 0));
    }

    protected int circle(Vec3 o, double r, double height, float dmg, double kb, double up) {
        return cone(o, 0, r, 180, 3, height, dmg, kb, up);
    }

    protected int beam(Vec3 a, Vec3 b, double r, float dmg) {
        return hitIf(new AABB(a, b).inflate(r + 1), e -> e.getBoundingBox().inflate(r).clip(a, b).isPresent() || e.getBoundingBox().inflate(r).contains(a), dmg, null);
    }

    /** A low ring that runs over the ground. Jump over it. */
    protected void shock(Vec3 o, double max, double speed, float dmg, int color) {
        int life = (int) Math.ceil(max / speed);
        fx(Fx.Kind.SHOCK, o, Vec3.ZERO, max, speed, color, life);
        java.util.Set<Integer> done = new java.util.HashSet<>();
        runKeep(t -> {
            double r = speed * (t + 1);
            for (Entity e : level().getEntities(this, new AABB(o, o).inflate(r + 1, 5, r + 1), this::foe)) {
                double d = Math.sqrt(flat(e.position().subtract(o), false).lengthSqr());
                if (Math.abs(d - r) > speed * .5 + .7 || done.contains(e.getId())) continue;
                double lift = e.getY() - ground(e.getX(), e.getZ(), o.y + 3);
                if (lift < .75 && Math.abs(e.getY() - o.y) < 5 && strike(e, dmg, flat(e.position().subtract(o)).scale(.7).add(0, .45, 0))) done.add(e.getId());
            }
            return t < life;
        });
    }

    /** A crystal, an hourglass or another piece of the fight was destroyed. */
    protected void propBroken(ZProp p) {}

    /** An orb came back. */
    protected void orbBack(ZBolt orb) {
        orb.discard();
    }

    /** Pieces of the real floor jump into the air and fall back. Nothing is broken. */
    protected void chunks(Vec3 at, double r, int n) {
        fx(Fx.Kind.CHUNKS, at, Vec3.ZERO, r, n, 0, 40);
    }

    // ---- words ----
    protected void say(String key, int life) {
        if (level() instanceof ServerLevel w) Caption.send(w, position(), new Caption(Caption.Kind.SAY, Component.translatable("say.zenith." + key), Component.empty(), color(), life, 0, 0));
    }

    /** What to do now: have out of of, with the ticks that are left, or 0 for no clock. */
    protected void goal(String key, int life, int have, int of) {
        if (level() instanceof ServerLevel w) Caption.send(w, position(), new Caption(Caption.Kind.GOAL, key.isEmpty() ? Component.empty() : Component.translatable("goal.zenith." + key), Component.empty(), postureColor(), life, have, of));
    }

    protected void chapter(String key, int color) {
        if (level() instanceof ServerLevel w) Caption.send(w, position(), new Caption(Caption.Kind.CHAPTER, Component.translatable("chapter.zenith." + key), Component.translatable("chapter.zenith." + key + ".line"), color, 90, 0, 0));
    }

    /** Players who are fighting now. */
    protected List<Player> party() {
        List<Player> l = new ArrayList<>();
        for (Player p : level().players()) if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) < 120 * 120) l.add(p);
        return l;
    }

    protected void minionFell(Minion m, DamageSource s) {}

    protected ZProp prop(int kind, Vec3 at, float hp) {
        ZProp p = new ZProp(dev.toin.zenith.ZenithRegistry.PROP.get(), level()).setup(this, kind, hp);
        p.setPos(at);
        level().addFreshEntity(p);
        return p;
    }

    protected Minion minion(int kind, Vec3 at) {
        Minion m = (kind == 0 ? dev.toin.zenith.ZenithRegistry.CREW : kind == 1 ? dev.toin.zenith.ZenithRegistry.FALLEN : dev.toin.zenith.ZenithRegistry.ECHO).get().create(level());
        if (m == null) return null;
        m.serve(this);
        m.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
        level().addFreshEntity(m);
        fx(Fx.Kind.BURST, at.add(0, 1, 0), Vec3.ZERO, 26, .7, m.color(), 26);
        return m;
    }

    // ---- shared moves ----
    /** Adds an attack to the bag, never twice in a row. */
    protected void add(List<String> bag, String a, int w) {
        if (a.equals(last)) return;
        if (a.equals(last2)) w = Math.max(1, w / 2);
        for (int i = 0; i < w; i++) bag.add(a);
    }

    protected String draw(List<String> bag) {
        return bag.isEmpty() ? null : bag.get(random.nextInt(bag.size()));
    }

    /** Players in range, and the current target if it is something else. */
    protected List<LivingEntity> prey(double range) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(range, 60, range), e -> foe(e) && e instanceof Player || e == getTarget() && foe(e));
    }

    protected void crush(Vec3 c, double r, float dmg, double wave, int dust) {
        circle(c, r, 3.5, dmg, 1, .5);
        if (wave > 0) shock(c, wave, .85, dmg * .55F, color());
        fx(Fx.Kind.CRACK, c.add(0, .05, 0), Vec3.ZERO, r * 1.35, 0, color(), 70);
        fx(Fx.Kind.ROCKS, c, Vec3.ZERO, r * .6, 10 + r * 2.4, dust, 40);
        fx(Fx.Kind.DUST, c, Vec3.ZERO, r, 14 + r * 3, dust, 36);
        fx(Fx.Kind.BURST, c.add(0, .4, 0), Vec3.ZERO, 30 + r * 3, .9, color(), 30);
        fx(Fx.Kind.RIPPLE, c, Vec3.ZERO, .4, 0, 0, 12);
        fx(Fx.Kind.SHAKE, c, Vec3.ZERO, Math.min(1.8, .4 + r * .13), 50, 0, 14);
        soundAt(c, ZenithSounds.IMPACT.get(), 4, 1);
    }

    protected void warn(Vec3 g, double r, int life) {
        fx(Fx.Kind.WARN_CIRCLE, g.add(0, .09, 0), Vec3.ZERO, r, 0, 0xff3b4b, life);
    }

    protected void warnLine(Vec3 a, Vec3 b, double half, int life) {
        fx(Fx.Kind.WARN_LINE, a.add(0, .1, 0), b.add(0, .1, 0), half, 0, 0xff3b4b, life);
    }

    /** Something falls from the sky on a marked spot. */
    protected void meteor(Vec3 at, int delay, double r, float dmg, double size) {
        Vec3 g = onGround(at);
        warn(g, r, delay);
        fx(Fx.Kind.METEOR, g.add(random.nextDouble() * 16 - 8, 40, random.nextDouble() * 16 - 8), g, size, 0, color(), delay);
        after(delay, () -> {
            circle(g, r, 3, dmg, .5, .35);
            fx(Fx.Kind.BURST, g.add(0, .3, 0), Vec3.ZERO, 16, .7, color(), 22);
            fx(Fx.Kind.CRACK, g.add(0, .05, 0), Vec3.ZERO, r * 1.2, 0, color(), 40);
            soundAt(g, ZenithSounds.CUT.get(), 1.6F, .8F);
        });
    }

    protected void drag(Vec3 to, double range, double force) {
        for (LivingEntity p : prey(range)) {
            Vec3 d = to.subtract(p.position());
            p.setDeltaMovement(p.getDeltaMovement().add(flat(d).scale(force * (1.25 - Math.min(1, d.length() / range)))));
            p.hurtMarked = true;
        }
    }

    /**
     * A wall of water that runs along dir. Players pass through its gap, or jump clean over a low one.
     * Half width w, height h, gap centre along the wall and gap half width.
     */
    protected void wave(Vec3 from, Vec3 dir, double w, double h, double gap, double open, double speed, int life, float dmg) {
        Vec3 f = flat(dir), side = new Vec3(-f.z, 0, f.x);
        fx(Fx.Kind.WAVE, from, f.scale(speed), new Vec3(gap, open, h), w, 0, color(), life);
        java.util.Set<Integer> done = new java.util.HashSet<>();
        runKeep(t -> {
            Vec3 c = from.add(f.scale(speed * t));
            for (LivingEntity p : prey(110)) {
                Vec3 d = p.position().subtract(c);
                double along = d.dot(f), lat = d.dot(side);
                if (Math.abs(along) > speed * .6 + .8 || Math.abs(lat) > w || Math.abs(lat - gap) < open || d.y > h * .8 || d.y < -3 || !done.add(p.getId())) continue;
                strike(p, dmg, f.scale(1.3).add(0, .55, 0));
            }
            return t < life;
        });
    }

    /** Spikes that burst out of the ground after a warning. */
    protected void spikes(Vec3 at, int delay, double r, double h, float dmg, int material) {
        Vec3 g = onGround(at);
        warn(g, r, delay);
        after(delay, () -> {
            circle(g, r, h, dmg, .3, .75);
            fx(Fx.Kind.SPIKES, g, Vec3.ZERO, r, h, color(), 26 | material << 16);
            fx(Fx.Kind.ROCKS, g, Vec3.ZERO, r * .6, 8, 0x6a5c4a, 30);
            soundAt(g, ZenithSounds.IMPACT.get(), 1.4F, 1.5F);
        });
    }

    protected void lightning(Vec3 at, int delay, double r, float dmg) {
        Vec3 g = onGround(at);
        warn(g, r, delay);
        after(delay, () -> {
            circle(g, r, 6, dmg, .4, .4);
            fx(Fx.Kind.BOLT, g.add(random.nextDouble() * 10 - 5, 44, random.nextDouble() * 10 - 5), g, .55, 3, color(), 9);
            fx(Fx.Kind.BURST, g.add(0, .4, 0), Vec3.ZERO, 20, .9, color(), 20);
            fx(Fx.Kind.CRACK, g.add(0, .05, 0), Vec3.ZERO, r * 1.3, 0, color(), 40);
            fx(Fx.Kind.FLASH, g, Vec3.ZERO, .10, 0, color(), 5);
            soundAt(g, ZenithSounds.THUNDER.get(), 3, 1.1F);
        });
    }

    protected ZBolt bolt(int kind, Vec3 from, Vec3 v, LivingEntity prey, float dmg) {
        ZBolt b = new ZBolt(dev.toin.zenith.ZenithRegistry.BOLT.get(), level());
        b.setup(this, kind, prey, dmg);
        b.setPos(from);
        b.setDeltaMovement(v);
        level().addFreshEntity(b);
        return b;
    }

    /** Speed that lands on g after T ticks under gravity k. */
    protected static Vec3 lob(Vec3 from, Vec3 g, double T, double k) {
        return new Vec3((g.x - from.x) / T, (g.y - from.y) / T + k * (T + 1) / 2, (g.z - from.z) / T);
    }

    /** A sample of the target's path a few ticks ahead. */
    protected static Vec3 lead(LivingEntity e, double ticks) {
        return e.position().add(new Vec3(e.getDeltaMovement().x, 0, e.getDeltaMovement().z).scale(ticks));
    }

    // ---- geometry ----
    public static Vec3 flat(Vec3 v) {
        return flat(v, true);
    }

    static Vec3 flat(Vec3 v, boolean norm) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return !norm ? f : f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    public static Vec3 dir(float yaw) {
        float r = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    protected double horizontal(Vec3 p) {
        double x = p.x - getX(), z = p.z - getZ();
        return x * x + z * z;
    }

    protected float yawTo(Vec3 p) {
        return (float) Math.toDegrees(Math.atan2(getX() - p.x, p.z - getZ()));
    }

    protected void face(Vec3 p, float max) {
        if (horizontal(p) < blind() * blind()) return;
        setYRot(Mth.approachDegrees(getYRot(), yawTo(p), max));
    }

    /** Closer than this the boss does not turn, so the colossus never spins after someone on its back. */
    protected double blind() {
        return .2;
    }

    public Vec3 center() {
        return position().add(0, getBbHeight() * .55, 0);
    }

    /** Top of the solid ground at x, z, searched downwards from around y. */
    public double ground(double x, double z, double y) {
        BlockPos.MutableBlockPos m = BlockPos.containing(x, y, z).mutable();
        for (int i = 0; i < 40; i++, m.move(0, -1, 0)) {
            var s = level().getBlockState(m);
            var shape = s.getCollisionShape(level(), m);
            if (!shape.isEmpty()) return m.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    public Vec3 onGround(Vec3 p) {
        return new Vec3(p.x, ground(p.x, p.z, p.y + 4), p.z);
    }

    public Matrix4f[] pose() {
        return scratch = animator.pose(tickCount, scratch);
    }

    public Vec3 bone(String name) {
        return toWorld(pose()[animator.rig.bone(name)].getTranslation(new Vector3f()));
    }

    public Vec3 toWorld(Vector3f m) {
        double r = Math.toRadians(-getYRot()), c = Math.cos(r), s = Math.sin(r);
        return new Vec3(getX() + m.x * c + m.z * s, getY() + m.y, getZ() - m.x * s + m.z * c);
    }

    // ---- cues ----
    protected void fx(Fx.Kind k, Vec3 a, Vec3 b, double p, double q, int color, int life) {
        fx(k, a, b, Vec3.ZERO, p, q, color, life);
    }

    protected void fx(Fx.Kind k, Vec3 a, Vec3 b, Vec3 c, double p, double q, int color, int life) {
        if (level() instanceof ServerLevel s) Fx.send(s, k, getId(), a, b, c, p, q, color, life);
    }

    protected void shake(double strength, double range, int life) {
        fx(Fx.Kind.SHAKE, position(), Vec3.ZERO, strength, range, 0, life);
    }

    protected void sound(SoundEvent s, float vol, float pitch) {
        soundAt(position(), s, vol, pitch);
    }

    protected void soundAt(Vec3 p, SoundEvent s, float vol, float pitch) {
        level().playSound(null, p.x, p.y, p.z, s, SoundSource.HOSTILE, vol, pitch * (.96F + random.nextFloat() * .08F));
    }

    // ---- engine details ----
    @Override
    protected float tickHeadTurn(float yRot, float step) {
        yBodyRot = yHeadRot = getYRot();
        return step;
    }

    @Override
    public void tick() {
        super.tick();
        yBodyRot = yHeadRot = getYRot();
        PartEntity<?>[] parts = getParts();
        if (parts != null) placeParts();
    }

    protected void placeParts() {}

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 400 * 400;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    /** Sleepers belong to their shrine, which lays them down again; in the skies of the goddess the trial calls them back. */
    @Override
    public boolean shouldBeSaved() {
        return !dormant() && !dev.toin.zenith.trial.Trial.sky(level()) && super.shouldBeSaved();
    }

    @Override
    public void checkDespawn() {}

    @Override
    public boolean canBeAffected(MobEffectInstance e) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void knockback(double a, double b, double c) {}

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) {
        return false;
    }

    @Override
    protected boolean canRide(Entity e) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Phase", (byte) phase());
        tag.putInt("BossFlags", flags());
        if (shrine != null) tag.putLong("Shrine", shrine.asLong());
        if (home != null) {
            tag.putDouble("HomeX", home.x);
            tag.putDouble("HomeY", home.y);
            tag.putDouble("HomeZ", home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) setPhase(Math.max(1, tag.getByte("Phase")));
        entityData.set(FLAGS, tag.getInt("BossFlags"));
        if (tag.contains("Shrine")) shrine = BlockPos.of(tag.getLong("Shrine"));
        if (tag.contains("HomeX")) home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        if (dormant()) play(hasClip("sleep") ? "sleep" : "spawn");
    }

    protected void scaleHealth(double base) {
        var a = getAttribute(Attributes.MAX_HEALTH);
        if (a == null) return;
        boolean full = getHealth() >= getMaxHealth();
        a.setBaseValue(base * ZenithConfig.health());
        if (full) setHealth(getMaxHealth());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
    }
}
