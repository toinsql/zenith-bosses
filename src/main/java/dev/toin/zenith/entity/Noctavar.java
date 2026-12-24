package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Noctavar, the Mirror Duelist: his reflections hold the rapier in the other hand. Strike the true one and all the mirrors break. */
public class Noctavar extends ZBoss {
    public static final int GLASS = 0xbcd8ff, ROSE = 0xff3d6e;
    private static final int COPY = 2;
    private Noctavar self;
    private final List<Noctavar> copies = new ArrayList<>();
    private int copyLife;
    private Vec3 aim = Vec3.ZERO;

    public Noctavar(EntityType<? extends Noctavar> type, Level level) {
        super(type, level, Rig.of("noctavar"));
        if (!level.isClientSide) scaleHealth(360);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 360).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.2).add(Attributes.FOLLOW_RANGE, 96).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    @Override
    public boolean isCopy() {
        return (flags() & COPY) != 0;
    }

    @Override
    public Vec3 toWorld(Vector3f m) {
        return super.toWorld(isCopy() ? new Vector3f(-m.x, m.y, m.z) : m);
    }

    @Override
    protected String damageType() {
        return "mirror";
    }

    @Override
    protected float maxPosture() {
        return 90;
    }

    @Override
    public int color() {
        return GLASS;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (isCopy()) {
            if (level().isClientSide || !(s.getEntity() instanceof LivingEntity e) || e instanceof ZBoss || isRemoved()) return false;
            crackle();
            // The mirror answers.
            if (self != null && e instanceof Player) {
                self.strike(e, 7, flat(e.position().subtract(position())).scale(.9).add(0, .3, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
            }
            return true;
        }
        if (!level().isClientSide && !dormant() && !dying && !copies.isEmpty() && s.getEntity() instanceof Player && !rising()) {
            shatterAll();
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .3, 0, 0xffffff, 8);
            addPosture(.5F);
            amount *= 2;
        }
        boolean down = "stagger".equals(attack);
        return super.hurt(s, down ? amount * 1.2F : amount * .55F);
    }

    private void crackle() {
        fx(Fx.Kind.BURST, center(), Vec3.ZERO, 50, 1, GLASS, 32);
        fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 3.4, 0, GLASS, 9);
        sound(ZenithSounds.GLASS.get(), 3, 1);
        discard();
    }

    private void shatterAll() {
        for (Noctavar c : copies) if (!c.isRemoved()) c.crackle();
        copies.clear();
        sound(ZenithSounds.SHATTER.get(), 5, 1.1F);
    }

    @Override
    protected void customServerAiStep() {
        if (isCopy()) {
            if (self == null || self.isRemoved() || self.dying || --copyLife <= 0) {
                crackle();
                return;
            }
            setTarget(self.getTarget());
        } else copies.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        super.customServerAiStep();
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        List<String> bag = new ArrayList<>();
        if (dist < 9) add(bag, "thrusts", 4);
        if (dist < 6) add(bag, "slash", 4);
        add(bag, "shards", dist > 7 ? 4 : 1);
        add(bag, "step", dist > 6 ? 5 : 2);
        if (!isCopy()) {
            add(bag, "laser", 2);
            if (copies.isEmpty()) add(bag, "split", two ? 6 : 4);
            if (two || dist < 12) add(bag, "waltz", two ? 3 : 1);
        }
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 14);
        Vec3 d = dir(getYRot());
        double go = dist > 5.5 ? .3 : dist < 3 ? -.2 : 0;
        // Circles like a fencer while waiting for an opening.
        double side = dist < 14 ? .15 * ((tickCount / 70 + getId()) % 2 == 0 ? 1 : -1) : 0;
        Vec3 v = d.scale(go).add(new Vec3(-d.z, 0, d.x).scale(side));
        setDeltaMovement(v.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .42 : 0), v.z);
        String want = go > .1 ? "walk" : "idle";
        if (!animator.clip().equals(want)) play(want);
    }

    @Override
    protected int restTime() {
        return isCopy() ? 24 + random.nextInt(24) : phase() >= 2 ? 6 + random.nextInt(10) : 16 + random.nextInt(14);
    }

    private void lunge(Vec3 tp, double most) {
        Vec3 d = dir(getYRot());
        double v = Math.min(most, Math.max(.2, (Math.sqrt(horizontal(tp)) - 2.6) * .42));
        setDeltaMovement(d.x * v, getDeltaMovement().y, d.z * v);
    }

    private void stab(float dmg) {
        Vec3 s = position().add(0, 2.2, 0), e = s.add(dir(getYRot()).scale(7));
        beam(s, e, .9, dmg);
        fx(Fx.Kind.CUT, s.add(dir(getYRot()).scale(1.6)), e.add(dir(getYRot()).scale(1.6)), .16, 0, isCopy() ? GLASS : ROSE, 9);
        sound(ZenithSounds.CUT.get(), 2.4F, 1.4F);
        if (phase() >= 2 && !isCopy()) {
            Vec3 a = e, b = e.add(dir(getYRot()).scale(13));
            fx(Fx.Kind.CUT, a, b, .5, 9, GLASS, 20);
            after(9, () -> beam(a.add(0, -.6, 0), b.add(0, -.6, 0), 1, 10));
        }
    }

    /** Steps through a mirror and comes out somewhere else. */
    private void blink(Vec3 to, Vec3 look) {
        fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, GLASS, 16);
        fx(Fx.Kind.BURST, center(), Vec3.ZERO, 26, .7, GLASS, 22);
        Vec3 g = onGround(to);
        if (Math.abs(g.y - getY()) > 6) g = position();
        teleportTo(g.x, g.y, g.z);
        setYRot(yawTo(look));
        yRotO = getYRot();
        fx(Fx.Kind.BURST, center(), Vec3.ZERO, 26, .7, GLASS, 22);
        sound(ZenithSounds.GLASS.get(), 2.4F, 1.4F);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(4)) : target.position();
        boolean two = phase() >= 2, copy = isCopy();
        float k = copy ? .55F : 1;
        setDeltaMovement(getDeltaMovement().multiply(.6, 1, .6));
        switch (a) {
            case "spawn" -> {
                if (t == 2) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 9, 4, GLASS, 98);
                    sound(ZenithSounds.GLASS.get(), 4, .6F);
                }
                if (t == 50) {
                    sound(ZenithSounds.NOCTAVAR_VOICE.get(), 8, 1);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 14, 0, GLASS, 18);
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 120, 1.6, 0xffffff, 50);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1, 0, 0, 18);
                }
            }
            case "thrusts" -> {
                if (t < 15 || t > 22 && t < 29 || t > 36 && t < 54) face(tp, 16);
                if (t == 15 || t == 29 || t == 54) lunge(tp, 1.7);
                if (t == 17 || t == 31) stab(13 * k);
                if (t == 56) stab(18 * k);
                if (t == 46) fx(Fx.Kind.BURST, bone("blade_b"), Vec3.ZERO, 10, .3, ROSE, 12);
            }
            case "slash" -> {
                if (t < 19 || t > 26 && t < 34) face(tp, 14);
                if (t == 19 || t == 33) lunge(tp, 1.1);
                if (t == 21 || t == 35) {
                    fx(Fx.Kind.ARC, position().add(0, 2.2, 0), new Vec3(getYRot(), 6, t == 21 ? 8 : 172), 6, 200, copy ? GLASS : ROSE, 10);
                    sound(ZenithSounds.SLASH.get(), 2, 1.5F);
                }
                if (t == 22 || t == 36) cone(position(), getYRot(), 6, 75, 1.5, 3.6, 13 * k, .6, .2);
                if (two && !copy && (t == 23 || t == 37)) fx3(t == 23 ? 20 : -20);
            }
            case "shards" -> {
                face(tp, 12);
                if (t == 22 || t == 44) {
                    int n = copy ? 3 : two ? 9 : 6;
                    Vec3 s = center().add(0, 1, 0);
                    for (int i = 0; i < n; i++) {
                        Vec3 q = dir(getYRot() + 90).scale((i - (n - 1) / 2.0) * .7).add(0, 1.4 - Math.abs(i - (n - 1) / 2.0) * .25, 0), p = s.add(q);
                        Vec3 v = (target == null ? tp : lead(target, 6)).add(0, 1, 0).add(q.scale(t == 22 ? .9 : .3)).subtract(p).normalize().scale(1.35);
                        bolt(ZBolt.SHARD, p, v, null, 8 * k);
                    }
                    sound(ZenithSounds.GLASS.get(), 3, 1.2F);
                }
            }
            case "step" -> {
                if (t == 12) blink(tp.add(dir(target == null ? 0 : target.getYRot() + (random.nextInt(3) - 1) * 80 + 180).scale(3.6)), tp);
                if (t > 12 && t < 28) face(tp, 14);
                if (t == 30) {
                    fx(Fx.Kind.ARC, position().add(0, 2.2, 0), new Vec3(getYRot(), 6, 172), 6, 200, copy ? GLASS : ROSE, 10);
                    sound(ZenithSounds.SLASH.get(), 2, 1.5F);
                }
                if (t == 31) cone(position(), getYRot(), 6, 80, 1.5, 3.6, 16 * k, .8, .3);
            }
            case "split" -> {
                if (t == 6) sound(ZenithSounds.CHARGE.get(), 5, 1.5F);
                if (t == 20) fx(Fx.Kind.GROUND, onGround(tp).add(0, .08, 0), Vec3.ZERO, 12, 4, GLASS, 60);
                if (t == 56) {
                    aim = onGround(tp);
                    int n = two ? 5 : 3, mine = random.nextInt(n + 1);
                    float off = random.nextFloat() * 360;
                    for (int i = 0; i <= n; i++) {
                        Vec3 g = aim.add(dir(off + i * 360F / (n + 1)).scale(8.5));
                        if (i == mine) blink(g, aim);
                        else reflect(g, aim);
                    }
                    sound(ZenithSounds.NOCTAVAR_VOICE.get(), 6, 1.2F);
                    fx(Fx.Kind.RIPPLE, aim, Vec3.ZERO, .9, 0, 0, 16);
                }
            }
            case "laser" -> {
                // Mirrors hang around the arena and pass one ray along.
                if (t == 10) sound(ZenithSounds.CHARGE.get(), 6, 1.3F);
                if (t >= 24 && t < 104 && (t - 24) % (two ? 12 : 16) == 0) {
                    Vec3 p = position().add(0, 4.4, 0);
                    int col = (t - 24) / (two ? 12 : 16) % 2 == 0 ? GLASS : ROSE;
                    Vec3 at = onGround(target == null ? tp : lead(target, 8)).add(0, 1, 0);
                    for (int b = 0; b < (two ? 4 : 3); b++) {
                        Vec3 far = b == 0 ? at.add(flat(at.subtract(p)).scale(9)) : home().add(dir(random.nextFloat() * 360).scale(16 + random.nextInt(4))).add(0, 1.6, 0);
                        if (b > 0) far = far.lerp(at, -.2);
                        Vec3 s = p, e = far;
                        fx(Fx.Kind.CUT, s, e, .34, 15, col, 24);
                        fx(Fx.Kind.SEAL, e, s.subtract(e).normalize(), 1.6, 0, GLASS, 26);
                        after(15, () -> beam(s, e, .7, 12));
                        p = far;
                    }
                }
                if (t >= 39 && (t - 39) % (two ? 12 : 16) == 0 && t < 120) sound(ZenithSounds.CUT.get(), 4, 1.2F);
                if (t == 112) {
                    fx(Fx.Kind.ARC, position().add(0, 2.2, 0), new Vec3(getYRot(), 6, 8), 9, 300, ROSE, 12);
                    circle(position(), 9, 4, 14, 1, .4);
                }
            }
            case "waltz" -> {
                if (t == 4) warn(onGround(position()), 6, 14);
                if (t >= 16 && t < 128) {
                    Vec3 d = flat(tp.subtract(position()));
                    double v = Math.min(two ? .42 : .33, Math.sqrt(horizontal(tp)) * .1);
                    Vec3 sw = new Vec3(-d.z, 0, d.x).scale(Math.sin(t * .13) * .28);
                    setDeltaMovement(d.x * v + sw.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .42 : 0), d.z * v + sw.z);
                    if (t % 7 == 2) {
                        circle(position(), 5.6, 4, 8, .6, .15);
                        fx(Fx.Kind.ARC, position().add(0, 2 + random.nextDouble(), 0), new Vec3(t * 37, random.nextInt(16) - 8, random.nextInt(30) - 15), 5.8, 330, t % 14 == 2 ? ROSE : GLASS, 9);
                        sound(ZenithSounds.SLASH.get(), 2.4F, 1.5F);
                    }
                    if (t % (two ? 10 : 16) == 0) {
                        Vec3 f = dir(t * 41);
                        bolt(ZBolt.SHARD, center(), f.scale(.9), null, 8);
                        bolt(ZBolt.SHARD, center(), f.scale(-.9), null, 8);
                    }
                }
                if (t > 128 && t < 140) face(tp, 16);
                if (t == 140) lunge(tp, 2);
                if (t == 142) stab(22);
            }
            case "stagger" -> {
                if (t == 0) {
                    shatterAll();
                    sound(ZenithSounds.NOCTAVAR_VOICE.get(), 6, 1.4F);
                }
            }
            case "ascend" -> {
                if (t == 4) shatterAll();
                if (t == 14) fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 24, 4, GLASS, 100);
                if (t == 56) {
                    sound(ZenithSounds.NOCTAVAR_VOICE.get(), 10, .8F);
                    sound(ZenithSounds.SHATTER.get(), 8, .7F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 24, 0, GLASS, 22);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xffffff, 14);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.5, 0, 0, 22);
                    circle(position(), 9, 6, 9, 2, .6);
                    for (int i = 0; i < 24; i++) bolt(ZBolt.SHARD, center(), dir(i * 15).scale(.8), null, 8);
                }
            }
            case "death" -> {
                if (t == 2) shatterAll();
                if (t % 9 == 0) {
                    fx(Fx.Kind.BURST, center().add(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()), Vec3.ZERO, 26, .9, GLASS, 34);
                    sound(ZenithSounds.GLASS.get(), 2, .8F + t * .004F);
                }
            }
            default -> {}
        }
    }

    private void fx3(int roll) {
        Vec3 d = dir(getYRot()).scale(1.1), from = position().add(0, 1.6, 0);
        fx(Fx.Kind.CRESCENT, from, d, 5, roll, GLASS, 20);
        java.util.Set<Integer> hit = new java.util.HashSet<>();
        run(t -> {
            Vec3 p = from.add(d.scale(t));
            for (LivingEntity e : prey(40)) if (e.position().add(0, 1, 0).distanceTo(p) < 2.6 && !hit.contains(e.getId()) && strike(e, 9, null)) hit.add(e.getId());
            return t < 20;
        });
    }

    private void reflect(Vec3 at, Vec3 look) {
        if (!(level() instanceof ServerLevel w)) return;
        Noctavar c = ZenithRegistry.NOCTAVAR.get().create(w);
        if (c == null) return;
        c.self = this;
        c.copyLife = phase() >= 2 ? 420 : 340;
        c.flag(COPY, true);
        c.home = home();
        c.setPhase(phase());
        Vec3 g = onGround(at);
        if (Math.abs(g.y - getY()) > 6) g = new Vec3(g.x, getY(), g.z);
        c.moveTo(g.x, g.y, g.z, 0, 0);
        c.setYRot(c.yawTo(look));
        c.setTarget(getTarget());
        c.cooldown = 24 + random.nextInt(40);
        w.addFreshEntity(c);
        c.play("idle");
        copies.add(c);
        c.fx(Fx.Kind.BURST, c.center(), Vec3.ZERO, 26, .7, GLASS, 22);
    }

    @Override
    public boolean shouldBeSaved() {
        return !isCopy() && super.shouldBeSaved();
    }

    @Override
    protected void onReset() {
        shatterAll();
    }

    @Override
    protected void onPhase(int phase) {}
}
