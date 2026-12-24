package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;

/** Orogath, Bearer of the Sky: a walking mountain. Only its five sigils can be hurt, and three of them need a climb. */
public class Orogath extends ZBoss implements BossPart.Parted {
    public static final int TEAL = 0x35e8cc, WARN = 0xff5b3a;
    public static final int ANKLE_R = 0, ANKLE_L = 1, PAD_R = 2, PAD_L = 3, CROWN = 4;
    private static final String[] BONES = {"sig_ankle_r", "sig_ankle_l", "sig_pad_r", "sig_pad_l", "sig_crown"};
    private static final float[] SHARE = {.09F, .09F, .17F, .17F, .48F};
    /** Loaded colossi of both sides; collision lookups go through this instead of a world search. */
    /** By identity: in single player the server and the client hold two entities with the same id, which count as equal. */
    public static final Set<Orogath> LOADED = Collections.synchronizedSet(Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    /** The five sigils, then the rough stone that can only be struck in its sleep. */
    private final BossPart[] parts = new BossPart[9];
    private static final String[] STONE = {"hand_r", "shin_l", "shin_r", "foot_l"};
    private final float[] hp = new float[5];
    /** Solid shape at the end of the last tick, and the one before it. */
    public ColossusShape shape, before;
    /** Client only: the shape that players stand on until the end of the tick. */
    public ColossusShape stand;
    private int riders, sinceShake, sinceRiders;
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO, to = Vec3.ZERO;

    public Orogath(EntityType<? extends Orogath> type, Level level) {
        super(type, level, Rig.OROGATH);
        for (int i = 0; i < 5; i++) parts[i] = new BossPart(this, i, BONES[i], i == CROWN ? 3.2F : 2.9F, i == CROWN ? 4 : 3.3F);
        for (int i = 0; i < 4; i++) parts[5 + i] = new BossPart(this, 5 + i, STONE[i], i == 0 ? 9 : 8, i == 0 ? 9 : 10);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        setNoGravity(true);
        noPhysics = true;
        if (!level.isClientSide) {
            scaleHealth(500);
            refill();
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 110);
    }

    private void refill() {
        for (int i = 0; i < 5; i++) hp[i] = SHARE[i] * getMaxHealth();
    }

    // ---- parts ----
    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) if (parts[i] != null) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    public boolean broken(int i) {
        return (flags() & 1 << i) != 0;
    }

    /** The crown stays sealed until both shoulders are broken. */
    public boolean sealed() {
        return !broken(PAD_R) || !broken(PAD_L);
    }

    @Override
    protected void placeParts() {
        before = shape;
        shape = new ColossusShape(animator.rig, pose(), position(), getYRot());
        if (before == null) before = shape;
        for (BossPart p : parts) {
            Vector3f v = shape.world[animator.rig.bone(p.bone)].getTranslation(new Vector3f());
            p.active = p.index > CROWN ? dormant() : !dormant() && !broken(p.index);
            p.place(shape.origin.add(v.x, v.y + (p.index == CROWN ? .8 : p.index >= PAD_R ? .4 : 0), v.z));
        }
        if (!level().isClientSide) countRiders();
    }

    private void countRiders() {
        riders = 0;
        for (Player p : level().players()) {
            if (p.isSpectator() || !shape.touches(p.getBoundingBox().inflate(1))) continue;
            if (shape.solid(p.getBoundingBox().inflate(.45, .6, .45)) < 0) continue;
            // The client simulates its own footing here, so the server must not read it as flying.
            if (p instanceof ServerPlayer s) s.connection.aboveGroundTickCount = 0;
            if (!p.onGround() || p.getY() > ground(p.getX(), p.getZ(), p.getY()) + 1.5) riders++;
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        LOADED.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        LOADED.remove(this);
    }

    @Override
    public boolean hurtPart(BossPart part, DamageSource s, float amount) {
        if (level().isClientSide) return true;
        if (dormant()) return hurt(s, amount);
        int i = part.index;
        if (i > CROWN || dying || broken(i) || rising() || s.getEntity() instanceof ZBoss) return false;
        if (i == CROWN && sealed()) {
            soundAt(part.position(), ZenithSounds.CLANG.get(), 2, .8F);
            fx(Fx.Kind.BURST, part.position().add(0, 1.5, 0), Vec3.ZERO, 8, .5, TEAL, 14);
            return false;
        }
        // Arrows chip the shoulders and the crown, but only a climber can break them in reasonable time.
        if (i >= PAD_R && s.getDirectEntity() instanceof Projectile) amount *= .25F;
        amount = Math.min(amount, getMaxHealth() * .06F);
        hp[i] -= amount;
        soundAt(part.position(), ZenithSounds.CLANG.get(), 2.5F, 1.15F);
        fx(Fx.Kind.BURST, part.position().add(0, 1.4, 0), Vec3.ZERO, 14, .6, TEAL, 20);
        if (hp[i] <= 0) shatter(i, s);
        float sum = 0;
        for (int k = 0; k < 5; k++) sum += broken(k) ? 0 : Math.max(0, hp[k]);
        if (sum <= 0) die(s);
        else setHealth(Math.max(1, sum));
        return true;
    }

    private void shatter(int i, DamageSource s) {
        hp[i] = 0;
        flag(1 << i, true);
        Vec3 p = parts[i].position().add(0, 1.6, 0);
        fx(Fx.Kind.NOVA, p, Vec3.ZERO, 9, 0, TEAL, 16);
        fx(Fx.Kind.BURST, p, Vec3.ZERO, 110, 1.5, TEAL, 46);
        fx(Fx.Kind.PILLAR, p, Vec3.ZERO, 1.6, 0, TEAL, 50);
        fx(Fx.Kind.FLASH, p, Vec3.ZERO, .5, 0, 0xd8fff6, 14);
        fx(Fx.Kind.RIPPLE, p, Vec3.ZERO, 1, 0, 0, 16);
        soundAt(p, ZenithSounds.SHATTER.get(), 8, 1);
        shake(1.6, 80, 26);
        if (i == CROWN) return;
        clearTasks();
        if (broken(ANKLE_R) && broken(ANKLE_L) && i <= ANKLE_L) begin("kneel");
        else begin("roar");
        if (broken(PAD_R) && broken(PAD_L) && phase() == 1) setPhase(2);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        return false;
    }

    // ---- traits ----
    @Override
    protected String damageType() {
        return "titan";
    }

    @Override
    protected float maxPosture() {
        return 0;
    }

    @Override
    public int color() {
        return TEAL;
    }

    @Override
    public void travel(Vec3 v) {}

    @Override
    public Vec3 center() {
        return position().add(0, 30, 0);
    }

    @Override
    protected int restTime() {
        return (phase() >= 2 ? 18 : 30) + random.nextInt(24);
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        sinceShake++;
        if (riders > 0 && sinceRiders++ > 60) {
            sinceRiders = 0;
            String a = last.equals("shake") ? "swat" : last.equals("swat") ? "roar" : "shake";
            return a;
        }
        boolean two = phase() >= 2;
        List<String> bag = new ArrayList<>();
        if (dist < 16) add(bag, "stomp", 4);
        if (dist > 17 && dist < 36) add(bag, "slam", 5);
        if (dist > 10 && dist < 30) add(bag, "sweep", 3);
        if (dist > 26) add(bag, "boulder", 4);
        if (dist > 14) add(bag, "gaze", two ? 4 : 2);
        if (two) add(bag, "roar", 2);
        return bag.isEmpty() ? null : bag.get(random.nextInt(bag.size()));
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        if (riders == 0) face(target.position(), 1.1F);
        boolean go = dist > 24 && Math.abs(net.minecraft.util.Mth.wrapDegrees(yawTo(target.position()) - getYRot())) < 50;
        stride(go ? .17 : 0);
        String want = go ? "walk" : "idle";
        if (!animator.clip().equals(want)) play(want);
        if (go) {
            int t = (int) animator.time(tickCount) % 96;
            if (t == 1 || t == 48) footfall(t == 1 ? "foot_r" : "foot_l", .8);
        }
    }

    private void stride(double v) {
        Vec3 d = dir(getYRot()).scale(v);
        double y = ground(getX(), getZ(), getY() + 6);
        setPos(getX() + d.x, getY() + Math.clamp(y - getY(), -.3, .3), getZ() + d.z);
    }

    private void footfall(String foot, double power) {
        Vec3 p = onGround(bone(foot));
        fx(Fx.Kind.DUST, p, Vec3.ZERO, 6, 40 * power, 0x9a9484, 44);
        fx(Fx.Kind.ROCKS, p, Vec3.ZERO, 4, 10 * power, 0x6d6f70, 34);
        fx(Fx.Kind.SHAKE, p, Vec3.ZERO, .75 * power, 70, 0, 14);
        soundAt(p, ZenithSounds.FOOTSTEP.get(), (float) (6 * power), 1);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(20)) : target.position();
        boolean two = phase() >= 2;
        switch (a) {
            case "spawn", "wake" -> {
                if (t < 90 && t % 6 == 0) {
                    fx(Fx.Kind.ROCKS, onGround(position()), Vec3.ZERO, 14, 40, 0x6a6e72, 50);
                    fx(Fx.Kind.DUST, onGround(position()), Vec3.ZERO, 16, 60, 0x9a9484, 60);
                    shake(1.1, 110, 10);
                }
                if (t == 2) {
                    fx(Fx.Kind.CRACK, onGround(position()).add(0, .06, 0), Vec3.ZERO, 26, 0, TEAL, 150);
                    sound(ZenithSounds.RUMBLE.get(), 12, 1);
                }
                if (t == 160) roar();
            }
            case "stomp" -> {
                if (t < 26) face(tp, 1.4F);
                if (t == 12) fx(Fx.Kind.WARN_CIRCLE, onGround(position().add(dir(getYRot()).scale(9)).add(dir(getYRot() + 90).scale(6))).add(0, .1, 0), Vec3.ZERO, 8, 0, WARN, 26);
                if (t == 38) {
                    Vec3 p = onGround(bone("foot_r").add(dir(getYRot()).scale(1.5)));
                    crash(p, 8, 20, 1);
                    shock(p, 40, .95, 11, TEAL);
                    if (two) after(12, () -> shock(p, 40, .95, 11, 0xd8fff6));
                }
            }
            case "slam" -> {
                if (t < 38) face(tp, 1.5F);
                if (t == 20) fx(Fx.Kind.WARN_CIRCLE, onGround(position().add(dir(getYRot()).scale(28)).add(dir(getYRot() + 90).scale(4))).add(0, .1, 0), Vec3.ZERO, 9, 0, WARN, 27);
                if (t == 47) {
                    Vec3 p = onGround(bone("hand_r").add(0, 3, 0));
                    crash(p, 9, 28, 1.5);
                    shock(p, 36, 1, 12, TEAL);
                    if (two) for (int i = 0; i < 5; i++) {
                        Vec3 q = onGround(p.add(dir(getYRot() + (i - 2) * 26).scale(13)));
                        fx(Fx.Kind.WARN_CIRCLE, q.add(0, .1, 0), Vec3.ZERO, 3.6, 0, WARN, 20 + i * 3);
                        after(20 + i * 3, () -> spire(q));
                    }
                }
            }
            case "sweep" -> {
                if (t < 30) face(tp, 1.6F);
                if (t == 14) fx(Fx.Kind.WARN_CONE, onGround(position()).add(0, .12, 0), dir(getYRot()), 33, 74, WARN, 30);
                if (t == 42) sound(ZenithSounds.SLASH.get(), 9, .35F);
                if (t >= 44 && t <= 58) {
                    Vec3 h = bone("hand_r"), e = bone("fore_r");
                    Vec3 low = new Vec3(h.x, onGround(h).y + 2, h.z), el = new Vec3(e.x, low.y + 1, e.z);
                    Vec3 push = dir(getYRot() + 90).scale(-1.8).add(0, .7, 0);
                    hitIf(new AABB(low, el).inflate(6), x -> x.getBoundingBox().inflate(3.6).clip(low, el).isPresent() || x.getBoundingBox().inflate(3.6).contains(low), 22, x -> push);
                    if (t % 2 == 0) fx(Fx.Kind.DUST, onGround(h), Vec3.ZERO, 5, 26, 0x9a9484, 40);
                    if (t % 3 == 0) fx(Fx.Kind.ROCKS, onGround(h), Vec3.ZERO, 3, 12, 0x6a6e72, 36);
                }
                if (t == 48) shake(1.2, 70, 20);
            }
            case "boulder" -> {
                if (t < 74) face(tp, 1.8F);
                if (t == 28) {
                    Vec3 p = onGround(bone("hand_r"));
                    crash(p, 6, 14, .8);
                }
                if (t == 79) {
                    int n = two ? 3 : 1;
                    for (int i = 0; i < n; i++) {
                        Vec3 s = bone("head").add(dir(getYRot()).scale(12)).add(0, 4, 0);
                        Vec3 lead = target == null ? Vec3.ZERO : new Vec3(target.getDeltaMovement().x, 0, target.getDeltaMovement().z).scale(16);
                        Vec3 g = onGround(tp.add(lead).add(dir(getYRot() + 90).scale((i - (n - 1) / 2.0) * 13)));
                        double T = Math.max(22, Math.sqrt(s.subtract(g).horizontalDistanceSqr()) / 1.5);
                        ZBolt b = new ZBolt(ZenithRegistry.BOLT.get(), level());
                        b.setup(this, ZBolt.BOULDER, null, 24);
                        b.setPos(s);
                        b.setDeltaMovement((g.x - s.x) / T, (g.y - s.y) / T + .045 * (T + 1) / 2, (g.z - s.z) / T);
                        level().addFreshEntity(b);
                        fx(Fx.Kind.WARN_CIRCLE, g.add(0, .1, 0), Vec3.ZERO, 6, 0, WARN, (int) T);
                    }
                    sound(ZenithSounds.SLASH.get(), 8, .45F);
                }
            }
            case "gaze" -> {
                if (t < 34) face(tp, 1.4F);
                if (t == 8) {
                    sound(ZenithSounds.CHARGE.get(), 10, .55F);
                    fx(Fx.Kind.SUN, bone("head").add(dir(getYRot()).scale(8)).add(0, 4, 0), Vec3.ZERO, 2.4, 0, TEAL, 36);
                }
                if (t == 32) {
                    Vec3 side = dir(getYRot() + 90);
                    from = onGround(tp.add(side.scale(18)));
                    to = onGround(tp.add(side.scale(-18)));
                    fx(Fx.Kind.WARN_LINE, from.add(0, .12, 0), to.add(0, .12, 0), 2.2, 0, WARN, 13);
                }
                if (t == 44 || t == 86) {
                    if (t == 86) {
                        from = to;
                        to = onGround(tp.add(flat(tp.subtract(from)).scale(9)));
                    }
                    fx(Fx.Kind.BEAM_SWEEP, eye(), from, to, 1.7, animator.rig.bone("head"), TEAL, 41);
                    sound(ZenithSounds.BEAM.get(), 10, .7F);
                    shake(.6, 100, 40);
                }
                if (t >= 44 && t < 126) {
                    Vec3 tip = Heliarch.sweep(from, to, (t - (t < 86 ? 44 : 86)) / 41.0);
                    beam(eye(), tip, 1.3, 16);
                    if (t % 3 == 0) {
                        Vec3 g = onGround(tip.add(0, 1, 0));
                        fx(Fx.Kind.CRACK, g.add(0, .07, 0), Vec3.ZERO, 3.4, 0, TEAL, 60);
                        after(14, () -> spire(g));
                    }
                }
            }
            case "roar" -> {
                if (t == 30) roar();
                if (two && t > 34 && t < 92 && t % 4 == 0) for (Player p : level().players()) {
                    if (!foe(p) || p.distanceTo(this) > 90 || shape.solid(p.getBoundingBox().inflate(.5)) >= 0) continue;
                    double r = random.nextInt(3) == 0 ? 0 : 3 + random.nextDouble() * 12, q = random.nextDouble() * Math.TAU;
                    Vec3 g = onGround(p.position().add(Math.cos(q) * r, 0, Math.sin(q) * r));
                    fx(Fx.Kind.WARN_CIRCLE, g.add(0, .1, 0), Vec3.ZERO, 3, 0, WARN, 26);
                    fx(Fx.Kind.METEOR, g.add(random.nextInt(20) - 10, 52, random.nextInt(20) - 10), g, 1.1, 0, TEAL, 26);
                    after(26, () -> {
                        circle(g, 3, 4, 13, .6, .4);
                        fx(Fx.Kind.ROCKS, g, Vec3.ZERO, 1.6, 14, 0x6a6e72, 36);
                        fx(Fx.Kind.BURST, g.add(0, .4, 0), Vec3.ZERO, 16, .8, TEAL, 24);
                        soundAt(g, ZenithSounds.IMPACT.get(), 2.4F, 1.2F);
                    });
                }
            }
            case "shake" -> {
                if (t == 4) sound(ZenithSounds.OROGATH_VOICE.get(), 10, 1.2F);
                if (t > 20 && t < 98 && t % 7 == 0) {
                    shake(.8, 80, 8);
                    fx(Fx.Kind.ROCKS, center().add(0, 6, 0), Vec3.ZERO, 9, 8, 0x6a6e72, 50);
                    sound(ZenithSounds.FOOTSTEP.get(), 5, 1.3F);
                }
            }
            case "swat" -> {
                if (t == 10) {
                    sound(ZenithSounds.CHARGE.get(), 6, .8F);
                    fx(Fx.Kind.SEAL, bone("sig_pad_r").add(0, .4, 0), new Vec3(0, 1, 0), 7, 0, WARN, 34);
                }
                if (t == 44) {
                    Vec3 h = bone("hand_l"), c = bone("sig_pad_r"), m = h.distanceTo(c) < 14 ? h : c;
                    fx(Fx.Kind.NOVA, m, Vec3.ZERO, 8, 0, TEAL, 12);
                    fx(Fx.Kind.ROCKS, m, Vec3.ZERO, 5, 26, 0x6a6e72, 44);
                    shake(1.4, 70, 18);
                    soundAt(m, ZenithSounds.IMPACT.get(), 7, .9F);
                    Vec3 c2 = c;
                    hitIf(new AABB(c, c).inflate(8), e -> e.position().distanceTo(c2) < 7.5, 14, e -> flat(e.position().subtract(position())).scale(1.1).add(0, .5, 0));
                }
            }
            case "kneel" -> {
                if (t == 0) sound(ZenithSounds.OROGATH_VOICE.get(), 10, .8F);
                if (t == 22) {
                    crash(onGround(bone("shin_r")), 9, 10, 1.6);
                    crash(onGround(bone("hand_r")), 7, 10, 1);
                    for (int i = 0; i < 2; i++) fx(Fx.Kind.DUST, onGround(position()), Vec3.ZERO, 18, 90, 0x9a9484, 70);
                }
                // After the first knee, the next attacks come from above: riders are taken up with the body.
                if (t == 352) roar();
            }
            case "death" -> {
                if (t == 2) sound(ZenithSounds.OROGATH_VOICE.get(), 12, .7F);
                if (t % 9 == 0 && t < 180) {
                    Vec3 p = bone(animator.rig.bones[random.nextInt(animator.rig.bones.length)].name());
                    fx(Fx.Kind.PILLAR, p, Vec3.ZERO, .8 + random.nextDouble(), 0, TEAL, 60);
                    fx(Fx.Kind.BURST, p, Vec3.ZERO, 40, 1.2, TEAL, 40);
                    fx(Fx.Kind.ROCKS, p, Vec3.ZERO, 3, 16, 0x6a6e72, 60);
                    shake(.7, 90, 10);
                }
                if (t == 90 || t == 178) {
                    crash(onGround(position().add(dir(getYRot()).scale(t == 90 ? 0 : 18))), 12, 0, 2.4);
                    fx(Fx.Kind.SHOCK, onGround(position()), Vec3.ZERO, 60, 1.5, TEAL, 40);
                    for (int i = 0; i < 3; i++) fx(Fx.Kind.DUST, onGround(position().add(dir(getYRot()).scale(i * 9))), Vec3.ZERO, 16, 90, 0x9a9484, 80);
                }
            }
            default -> {}
        }
    }

    private Vec3 eye() {
        return toWorld(pose()[animator.rig.bone("head")].transformPosition(new Vector3f(0, 4.2F, 5.6F)));
    }

    private void roar() {
        sound(ZenithSounds.OROGATH_VOICE.get(), 14, 1);
        Vec3 m = eye();
        fx(Fx.Kind.NOVA, m, Vec3.ZERO, 26, 0, TEAL, 20);
        fx(Fx.Kind.RIPPLE, m, Vec3.ZERO, 1.6, 0, 0, 26);
        fx(Fx.Kind.SHOCK, onGround(position()), Vec3.ZERO, 50, 2, TEAL, 25);
        shake(1.8, 120, 50);
    }

    private void crash(Vec3 p, double r, float dmg, double power) {
        if (dmg > 0) circle(p, r, 6, dmg, 1.4, .8);
        fx(Fx.Kind.CRACK, p.add(0, .06, 0), Vec3.ZERO, r * 1.6, 0, TEAL, 110);
        fx(Fx.Kind.ROCKS, p, Vec3.ZERO, r * .7, 60 * power, 0x6a6e72, 56);
        fx(Fx.Kind.DUST, p, Vec3.ZERO, r * 1.2, 70 * power, 0x9a9484, 56);
        fx(Fx.Kind.BURST, p.add(0, .6, 0), Vec3.ZERO, 60, 1.3, TEAL, 34);
        fx(Fx.Kind.SHAKE, p, Vec3.ZERO, 1.7 * power, 100, 0, 24);
        fx(Fx.Kind.RIPPLE, p, Vec3.ZERO, .8 * power, 0, 0, 14);
        soundAt(p, ZenithSounds.IMPACT.get(), 9, .62F);
    }

    /** A blade of light that breaks out of the ground. */
    private void spire(Vec3 g) {
        circle(g, 3, 7, 11, .4, .75);
        fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1.7, 1, TEAL, 14);
        fx(Fx.Kind.ROCKS, g, Vec3.ZERO, 1.6, 10, 0x6a6e72, 34);
        fx(Fx.Kind.BURST, g.add(0, .4, 0), Vec3.ZERO, 14, 1, TEAL, 24);
        soundAt(g, ZenithSounds.PILLAR.get(), 2, .7F);
    }

    @Override
    protected double blind() {
        return 13;
    }

    /** True while the clip throws off anyone who is not holding on. */
    public boolean bucking() {
        float t = animator.time(tickCount);
        return animator.clip().equals("shake") && t > 20 && t < 98;
    }

    @Override
    protected void onPhase(int phase) {}

    @Override
    protected void onReset() {
        entityData.set(FLAGS, 0);
        refill();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        for (int i = 0; i < 5; i++) tag.putFloat("Sigil" + i, hp[i]);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Sigil0")) for (int i = 0; i < 5; i++) hp[i] = tag.getFloat("Sigil" + i);
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity e) {
        return false;
    }

    /** Test hook: breaks a sigil as if it had been destroyed. */
    public void debugBreak(int i) {
        if (!broken(i)) hurtPartRaw(i);
    }

    private void hurtPartRaw(int i) {
        hp[i] = .01F;
        hurtPart(parts[i], damageSources().generic(), 1);
    }
}
