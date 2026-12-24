package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.ZenithSounds;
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

    public final void play(String clip) {
        int i = animator.rig.clip(clip);
        serial = serial + 1 & 255;
        animator.play(i, tickCount, 0);
        entityData.set(CLIP, level().getGameTime() << 16 | (long) serial << 8 | i);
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

    // ---- contract ----
    /** Picks the next clip to use as an attack, or null to wait. */
    protected abstract String choose(LivingEntity target, double dist);

    protected abstract void attackTick(String a, int t, LivingEntity target);

    /** Movement while no attack is running. */
    protected abstract void roam(LivingEntity target, double dist);

    protected abstract void onPhase(int phase);

    protected abstract float maxPosture();

    public abstract int color();

    /** 0 to 1, for the bar on the screen. */
    public float barProgress() {
        return getHealth() / getMaxHealth();
    }

    protected int restTime() {
        return phase() >= 2 ? 10 + random.nextInt(12) : 20 + random.nextInt(18);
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
        begin("spawn");
        LivingEntity t = getTarget();
        if (t == null) t = findTarget();
        if (t != null) {
            setTarget(t);
            setYRot(yawTo(t.position()));
        }
        fx(Fx.Kind.INTRO, position(), Vec3.ZERO, 0, 0, color(), 130);
    }

    protected void begin(String a) {
        attack = a;
        attackTick = 0;
        play(a);
    }

    protected void endAttack() {
        if (!"spawn".equals(attack) && !"stagger".equals(attack)) {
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
        if (isNoAi()) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || target.distanceTo(this) > 110 || tickCount % 60 == 0 || target instanceof Player p && (p.isCreative() || p.isSpectator())) {
            LivingEntity n = findTarget();
            if (n != null || !(target != null && target.isAlive() && !(target instanceof Player))) setTarget(target = n);
        }
        if (target == null) {
            // Nobody left to fight: rest and recover, so that a wipe restarts the encounter.
            if (++lonely == 200 && !dying) {
                heal(getMaxHealth());
                setPhase(1);
                onReset();
            }
        } else lonely = 0;
        if (stun == 0 && posture() > 0 && tickCount % 4 == 0) entityData.set(POSTURE, Math.max(0, posture() - .004F));
        if (attack != null) {
            int t = attackTick++;
            attackTick(attack, t, target);
            if (attack != null && t >= animator.rig.clips[animator.rig.clip(attack)].length) {
                boolean gone = dying && attack.equals("death");
                if (gone) vanish();
                else endAttack();
            }
            return;
        }
        if (target == null) {
            if (!animator.clip().equals("idle")) play("idle");
            return;
        }
        double dist = Math.sqrt(horizontal(target.position()));
        if (phase() == 1 && barProgress() < phaseThreshold() && hasClip("ascend")) {
            setPhase(2);
            onPhase(2);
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

    protected void clearTasks() {
        tasks.clear();
    }

    // ---- being hit ----
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        if (dying || "spawn".equals(attack) || "ascend".equals(attack)) return false;
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypeTags.IS_DROWNING) || src.getEntity() instanceof ZBoss) return false;
        boolean down = "stagger".equals(attack);
        if (down) amount *= 1.5F;
        boolean hit = super.hurt(src, Math.min(amount, getMaxHealth() * .08F));
        if (hit && !level().isClientSide && !down && maxPosture() > 0) addPosture(amount / maxPosture());
        return hit;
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

    private DamageSource killer;

    protected void onDying() {}

    private void vanish() {
        fx(Fx.Kind.FELLED, position(), Vec3.ZERO, 0, 0, color(), 150);
        fx(Fx.Kind.BURST, center(), Vec3.ZERO, 160, 1.8, color(), 60);
        fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 18, 0, color(), 26);
        fx(Fx.Kind.SHAKE, position(), Vec3.ZERO, 1.6, 90, 0, 24);
        sound(ZenithSounds.FELLED.get(), 6, 1);
        DamageSource s = killer == null ? damageSources().genericKill() : killer;
        if (level() instanceof ServerLevel) dropAllDeathLoot((ServerLevel) level(), s);
        discard();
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
        boolean hit = e.hurt(source(damageType()), dmg * ZenithConfig.damage());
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) setPhase(Math.max(1, tag.getByte("Phase")));
        entityData.set(FLAGS, tag.getInt("BossFlags"));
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
