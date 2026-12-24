package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Maravel, Queen of the Drowned: her scales turn every blow, but the throat shines before the great jet. A harpoon there brings her down. */
public class Maravel extends PartedBoss {
    public static final int AQUA = 0x35dfe8;
    private static final int THROAT = 1, OPEN = 1;
    /** Half circle that the body follows in a breach. */
    private static final float ARC = 15, FLOOR = -4, SEG = 2.1F;
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO, to = Vec3.ZERO;
    private int pierced;

    public Maravel(EntityType<? extends Maravel> type, Level level) {
        super(type, level, Rig.of("maravel"), new Spec("head", 0, 1.3F, 1.6F, 4, 3.4F), new Spec("throat", 0, 0, .4F, 3.2F, 4.4F), new Spec("s12", 0, 1, 0, 3, 3), new Spec("s10", 0, 1, 0, 3.4F, 3.4F), new Spec("s8", 0, 1, 0, 3.8F, 3.8F), new Spec("s6", 0, 1, 0, 4, 4),
                new Spec("t7", 0, 1, 0, 2.4F, 2.4F), new Spec("t5", 0, 1, 0, 2.8F, 2.8F));
        setNoGravity(true);
        noPhysics = true;
        if (!level.isClientSide) scaleHealth(420);
        animator.shaper = this::breach;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 110);
    }

    /** In a breach the whole body runs along an arc over the arena, each segment behind the head. */
    private void breach(String clip, float t, Matrix4f[] m) {
        if (!clip.equals("breach")) return;
        Rig r = animator.rig;
        float head = -5 + (t - 14) * 1.35F;
        for (int i = 0; i < 15; i++) track(m[r.bone("s" + i)], head - (15 - i) * SEG, 0);
        track(m[r.bone("head")], head, -90);
        child(m, r.bone("jaw"), 44);
        child(m, r.bone("throat"), 0);
    }

    private void child(Matrix4f[] m, int b, float pitch) {
        Rig.Bone q = animator.rig.bones[b];
        m[b].set(m[q.parent()]).translate(q.x(), q.y(), q.z()).rotateX((float) Math.toRadians(pitch));
    }

    private static void track(Matrix4f m, float q, float extra) {
        double a = Math.clamp(q / ARC, 0, Math.PI);
        double y = q < 0 ? FLOOR + q : q > ARC * Math.PI ? FLOOR - (q - ARC * Math.PI) : FLOOR + ARC * Math.sin(a), z = ARC - ARC * Math.cos(a);
        m.identity().translate(0, (float) y, (float) z).rotateX((float) (a + Math.toRadians(extra)));
    }

    @Override
    protected float factor(BossPart p, DamageSource s) {
        boolean down = "stagger".equals(attack);
        if (down) return p.index <= 2 ? 1 : .5F;
        if (p.index == THROAT && (flags() & OPEN) != 0 && (s.getDirectEntity() instanceof Projectile || s.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE))) {
            boolean harpoon = s.getDirectEntity() instanceof ZBolt b && b.kind() == ZBolt.HARPOON;
            pierced += harpoon ? 4 : 1;
            fx(Fx.Kind.BURST, p.position().add(0, 2, 0), Vec3.ZERO, 40, 1.1, 0xffffff, 24);
            fx(Fx.Kind.FLASH, p.position(), Vec3.ZERO, .15, 0, AQUA, 6);
            soundAt(p.position(), ZenithSounds.MARAVEL_VOICE.get(), 4, 1.5F);
            if (pierced >= 4) {
                flag(OPEN, false);
                addPosture(1);
            }
            return 1;
        }
        if (p.index >= 6) return .35F;
        return p.index == 0 && ("bite".equals(attack) && attackTick > 38) ? .6F : .1F;
    }

    @Override
    protected String damageType() {
        return "tide";
    }

    @Override
    protected float maxPosture() {
        return 0;
    }

    @Override
    public int color() {
        return AQUA;
    }

    @Override
    public void travel(Vec3 v) {}

    @Override
    public Vec3 center() {
        return at("s11", 0, 1, 0);
    }

    @Override
    protected double blind() {
        return 5;
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        List<String> bag = new ArrayList<>();
        if (dist > 30 || dist < 7) return "dive";
        if (dist > 11 && dist < 26) add(bag, "bite", 4);
        add(bag, "beam", 5);
        if (dist < 26) add(bag, "tail", 3);
        add(bag, "tide", 3);
        add(bag, "orbs", 2);
        add(bag, "dive", 2);
        add(bag, "whirl", two ? 3 : 1);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 2.4F);
        if (!animator.clip().equals("idle")) play("idle");
    }

    private void splash(Vec3 p, double r) {
        fx(Fx.Kind.GEYSER, p, Vec3.ZERO, r, r * 3.4, AQUA, 26);
        fx(Fx.Kind.DUST, p, Vec3.ZERO, r * 1.6, 30, 0xd8f6fa, 34);
        fx(Fx.Kind.SHAKE, p, Vec3.ZERO, .8, 60, 0, 14);
        soundAt(p, ZenithSounds.SPLASH.get(), 6, .8F);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(16)) : target.position();
        boolean two = phase() >= 2;
        switch (a) {
            case "spawn" -> {
                if (t == 2) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .07, 0), Vec3.ZERO, 8, 0, AQUA, 60);
                    sound(ZenithSounds.RUMBLE.get(), 8, 1);
                }
                if (t < 60 && t % 8 == 0) shake(.5, 80, 8);
                if (t == 46) splash(onGround(position()), 5);
                if (t == 82) {
                    sound(ZenithSounds.MARAVEL_VOICE.get(), 12, 1);
                    fx(Fx.Kind.NOVA, bone("head"), Vec3.ZERO, 22, 0, AQUA, 20);
                    fx(Fx.Kind.RIPPLE, bone("head"), Vec3.ZERO, 1.4, 0, 0, 24);
                    fx(Fx.Kind.SHOCK, onGround(position()), Vec3.ZERO, 40, 1.4, AQUA, 29);
                    shake(1.3, 100, 40);
                }
            }
            case "bite" -> {
                if (t < 28) face(tp, 4);
                if (t == 28) {
                    aim = onGround(position().add(dir(getYRot()).scale(21)));
                    warn(aim, 5, 11);
                    sound(ZenithSounds.MARAVEL_VOICE.get(), 6, 1.2F);
                }
                if (t == 39) {
                    crush(aim, 5.4, 22, two ? 26 : 0, 0x9fb7b8);
                    splash(aim, 2);
                }
                if (two && t == 62) for (int i = -1; i <= 1; i++) spikes(aim.add(dir(getYRot() + i * 60).scale(6)), 18, 2.6, 5, 11, 1);
            }
            case "beam" -> {
                if (t == 0) pierced = 0;
                if (t < 86) face(tp, 2.2F);
                if (t == 24) {
                    flag(OPEN, true);
                    sound(ZenithSounds.CHARGE.get(), 9, .7F);
                    fx(Fx.Kind.SUN, at("throat", 0, 0, 1.4), Vec3.ZERO, 2.2, 0, AQUA, 66);
                }
                if (t > 24 && t < 92 && t % 16 == 0) fx(Fx.Kind.SEAL, at("throat", 0, 0, 2.2), dir(getYRot()), 4, 0, 0xffffff, 18);
                if (t == 90) {
                    flag(OPEN, false);
                    Vec3 side = dir(getYRot() + 90);
                    from = onGround(tp.add(side.scale(17)));
                    to = onGround(tp.add(side.scale(-17)));
                    warnLine(from, to, 2.4, 12);
                }
                if (t == 100 || two && t == 126) {
                    if (t == 126) {
                        from = to;
                        to = onGround(tp.add(flat(tp.subtract(from)).scale(8)));
                    }
                    fx(Fx.Kind.BEAM_SWEEP, bone("head"), from, to, 1.9, animator.rig.bone("head"), AQUA, two ? 26 : 50);
                    sound(ZenithSounds.BEAM.get(), 9, .8F);
                    shake(.6, 90, 48);
                }
                if (t >= 100 && t < 152) {
                    double k = two ? (t < 126 ? t - 100 : t - 126) / 26.0 : (t - 100) / 50.0;
                    Vec3 tip = Heliarch.sweep(from, to, Math.min(1, k));
                    beam(at("head", 0, 1, 4), tip, 1.5, 17);
                    if (t % 4 == 0) {
                        Vec3 g = onGround(tip.add(0, 1, 0));
                        fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 1.4, 5, AQUA, 18);
                        if (two) spikes(g, 16, 2, 4, 9, 1);
                    }
                }
            }
            case "tail" -> {
                if (t < 24) face(tp, 3);
                Vec3 f = dir(getYRot()), r = dir(getYRot() - 90), base = position().add(f.scale(12)).add(r.scale(14));
                if (t == 6) fx(Fx.Kind.GROUND, onGround(base).add(0, .08, 0), Vec3.ZERO, 3.4, 0, AQUA, 118);
                if (t == 20) splash(onGround(base), 2.4);
                if (t == 32 || t == 80) warnLine(onGround(base), onGround(base.add(r.scale(-24))), 2.6, 19);
                if (t == 51 || t == 99) {
                    Vec3 e = base.add(r.scale(-24));
                    for (int i = 1; i < 5; i++) {
                        Vec3 p = onGround(base.lerp(e, i / 4.4));
                        fx(Fx.Kind.CRACK, p.add(0, .06, 0), Vec3.ZERO, 4, 0, AQUA, 50);
                        fx(Fx.Kind.ROCKS, p, Vec3.ZERO, 2, 10, 0x7d8f90, 36);
                        fx(Fx.Kind.GEYSER, p, Vec3.ZERO, 1.2, 5, AQUA, 16);
                    }
                    Vec3 l = onGround(base).add(0, 1, 0), l2 = onGround(e).add(0, 1, 0);
                    hitIf(new AABB(l, l2).inflate(4), x -> x.getBoundingBox().inflate(2).clip(l, l2).isPresent() || x.getBoundingBox().inflate(2).contains(l), 19, x -> new Vec3(0, .9, 0));
                    fx(Fx.Kind.SHAKE, l, Vec3.ZERO, 1.2, 70, 0, 16);
                    soundAt(l2, ZenithSounds.IMPACT.get(), 6, .8F);
                    shock(onGround(base.lerp(e, .6)), two ? 24 : 16, .9, 9, AQUA);
                }
            }
            case "tide" -> {
                if (t < 24) face(tp, 3);
                if (t == 26) sound(ZenithSounds.MARAVEL_VOICE.get(), 10, .8F);
                int n = two ? 4 : 3;
                for (int i = 0; i < n; i++) if (t == 40 + i * 22) {
                    float yaw = getYRot() + (two && i % 2 == 1 ? 90 : 0);
                    Vec3 f = dir(yaw), s = home().add(f.scale(-34));
                    wave(onGroundFar(s), f, 32, 7 + i, random.nextInt(34) - 17, 3.6, .92, 74, 16);
                    sound(ZenithSounds.WAVE.get(), 8, .9F + i * .06F);
                    shake(.5, 90, 26);
                }
            }
            case "orbs" -> {
                face(tp, 4);
                if (t == 24 || t == 48 || t == 72) {
                    Vec3 m = at("head", 0, 1, 5);
                    int n = two ? 5 : 3;
                    for (int i = 0; i < n; i++) bolt(ZBolt.WATER, m, dir(getYRot() + (i - (n - 1) / 2F) * 26).add(0, .25, 0).scale(.55), target, 9);
                    sound(ZenithSounds.SPLASH.get(), 5, 1.4F);
                }
            }
            case "dive" -> {
                if (t == 26) splash(onGround(position()), 4.5);
                if (t == 60) {
                    if (random.nextInt(two ? 2 : 3) == 0) {
                        // Comes out of one side of the arena and falls on the other.
                        Vec3 f = flat(tp.subtract(home()).add(random.nextGaussian(), 0, random.nextGaussian()));
                        Vec3 s = onGround(tp.subtract(f.scale(ARC)));
                        place(s, f);
                        begin("breach");
                    } else {
                        double q = random.nextDouble() * Math.TAU, r = 6 + random.nextDouble() * 10;
                        Vec3 s = onGround(home().add(Math.cos(q) * r, 0, Math.sin(q) * r));
                        place(s, flat(tp.subtract(s)));
                        begin("rise");
                    }
                }
            }
            case "breach" -> {
                Vec3 f = dir(getYRot()), end = position().add(f.scale(ARC * 2));
                if (t == 1) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 5, 0, AQUA, 80);
                    fx(Fx.Kind.GROUND, onGround(end).add(0, .08, 0), Vec3.ZERO, 5, 0, AQUA, 96);
                    warnLine(onGround(position()), onGround(end), 3, 26);
                    sound(ZenithSounds.RUMBLE.get(), 7, 1.2F);
                }
                if (t == 18) splash(onGround(position()), 4);
                if (t == 22) sound(ZenithSounds.MARAVEL_VOICE.get(), 9, 1.1F);
                if (t > 18 && t < 60) {
                    Vec3 h = bone("head");
                    if (h.y < position().y + 5) circle(new Vec3(h.x, position().y, h.z), 4, 7, 20, 1.2, .8);
                    if (t % 3 == 0) for (int i = 0; i < 2; i++) fx(Fx.Kind.METEOR, bone("s" + (6 + random.nextInt(8))), onGround(bone("s" + (6 + random.nextInt(8)))), .3, 0, AQUA, 9);
                }
                if (t == 50) {
                    splash(onGround(end), 5);
                    shock(onGround(end), 30, 1, 12, AQUA);
                }
                if (t == 92) {
                    place(onGround(end), flat(tp.subtract(end)));
                    begin("rise");
                }
            }
            case "rise" -> {
                if (t == 0) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 5.5, 0, AQUA, 40);
                    warn(onGround(position()), 5, 12);
                }
                if (t == 12) {
                    splash(onGround(position()), 4);
                    circle(position(), 5, 8, 15, 1.3, .9);
                }
                face(tp, 4);
            }
            case "whirl" -> {
                if (t == 14) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .09, 0), Vec3.ZERO, 26, 0, AQUA, 146);
                    fx(Fx.Kind.TORNADO, onGround(position()), Vec3.ZERO, new Vec3(1, 0, 0), 9, 15, 0xbff4ff, 146);
                    sound(ZenithSounds.WAVE.get(), 9, .6F);
                }
                if (t > 20 && t < 156) {
                    for (LivingEntity p : prey(28)) {
                        Vec3 d = position().subtract(p.position()), f = flat(d);
                        double k = .062 * (1.3 - Math.min(1, Math.sqrt(horizontal(p.position())) / 28));
                        p.setDeltaMovement(p.getDeltaMovement().add(f.scale(k)).add(new Vec3(-f.z, 0, f.x).scale(k * 1.1)));
                        p.hurtMarked = true;
                    }
                    if (t % 10 == 0) circle(position(), 6, 8, 8, -.2, .5);
                    if (t % (two ? 12 : 18) == 0) for (LivingEntity p : prey(40)) meteor(lead(p, 10).add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2), 22, 2.4, 10, .5);
                }
                if (t == 160) {
                    shock(onGround(position()), 34, 1.1, 12, AQUA);
                    splash(onGround(position()), 5);
                }
            }
            case "ascend" -> {
                if (t == 40) {
                    sound(ZenithSounds.MARAVEL_VOICE.get(), 14, .75F);
                    fx(Fx.Kind.NOVA, bone("head"), Vec3.ZERO, 34, 0, AQUA, 28);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xd8ffff, 18);
                    fx(Fx.Kind.RIPPLE, bone("head"), Vec3.ZERO, 1.6, 0, 0, 24);
                    shake(1.8, 100, 50);
                    for (int i = 0; i < 6; i++) {
                        double q = i * Math.TAU / 6;
                        splash(onGround(position().add(Math.cos(q) * 14, 0, Math.sin(q) * 14)), 3);
                    }
                }
            }
            case "stagger" -> {
                if (t == 0) {
                    flag(OPEN, false);
                    sound(ZenithSounds.MARAVEL_VOICE.get(), 10, 1.4F);
                }
                if (t == 22) {
                    Vec3 h = onGround(bone("head"));
                    crush(h, 4, 0, 0, 0x9fb7b8);
                    splash(h, 2);
                }
                if (t > 30 && t < 180 && t % 22 == 0) fx(Fx.Kind.SEAL, bone("head").add(0, 3.6, 0), new Vec3(0, 1, 0), 3, 0, 0xffffff, 24);
            }
            case "death" -> {
                if (t == 2) sound(ZenithSounds.MARAVEL_VOICE.get(), 14, .7F);
                if (t % 8 == 0 && t < 150) splash(onGround(position().add(random.nextGaussian() * 8, 0, random.nextGaussian() * 8)), 1.5 + random.nextDouble() * 2);
                if (t == 108) crush(onGround(bone("head")), 6, 0, 0, 0x9fb7b8);
            }
            default -> {}
        }
    }

    private Vec3 onGroundFar(Vec3 p) {
        // The waves come from outside the arena, where the ground may be far below.
        return new Vec3(p.x, home().y, p.z);
    }

    private void place(Vec3 p, Vec3 look) {
        setPos(p.x, home().y, p.z);
        setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        yRotO = getYRot();
    }

    @Override
    protected void onPhase(int phase) {}

    @Override
    protected float staggerLength() {
        return 220;
    }

    @Override
    protected void onReset() {
        flag(OPEN, false);
    }

    public boolean open() {
        return (flags() & OPEN) != 0;
    }
}
