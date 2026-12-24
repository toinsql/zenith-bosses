package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Vesper, the Eclipse Blade: a duel against a knight who cuts space. */
public class Vesper extends ZBoss {
    public static final int VIOLET = 0x9a5cff, PALE = 0xd9c8ff, WARN = 0xff3b6b;
    private int strafe = 1;
    private Vec3 aim = Vec3.ZERO;
    private final List<Vec3> shelters = new ArrayList<>();

    public Vesper(EntityType<? extends Vesper> type, Level level) {
        super(type, level, Rig.VESPER);
        if (!level.isClientSide) scaleHealth(450);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 450).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.FOLLOW_RANGE, 96).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    @Override
    protected String damageType() {
        return "eclipse";
    }

    @Override
    protected float maxPosture() {
        return 95;
    }

    @Override
    public int color() {
        return VIOLET;
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        List<String> bag = new ArrayList<>();
        boolean two = phase() >= 2;
        if (dist < 7.5) add(bag, "combo", 5);
        if (dist > 5 && dist < 24) add(bag, "dash", 4);
        if (dist > 7) add(bag, "crescent", 3);
        if (dist > 4 && dist < 22) add(bag, "leap", 3);
        add(bag, "gravity", dist < 16 ? 2 : 1);
        add(bag, "stars", two ? 2 : 1);
        if (two) {
            add(bag, "cuts", 4);
            add(bag, "moonfall", 1);
        }
        return bag.isEmpty() ? null : bag.get(random.nextInt(bag.size()));
    }

    private void add(List<String> bag, String a, int w) {
        if (a.equals(last) && !a.equals("combo")) return;
        if (a.equals(last2)) w = Math.max(1, w / 2);
        for (int i = 0; i < w; i++) bag.add(a);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 14);
        if (random.nextInt(50) == 0) strafe = -strafe;
        Vec3 to = flat(target.position().subtract(position())), side = new Vec3(-to.z * strafe, 0, to.x * strafe);
        double pull = dist > 7 ? .30 : dist < 4 ? -.10 : .04;
        walk(to.scale(pull).add(side.scale(dist < 12 ? .10 : 0)));
        boolean moving = getDeltaMovement().horizontalDistanceSqr() > .006;
        String want = moving ? "walk" : "idle";
        if (!animator.clip().equals(want)) play(want);
    }

    private void walk(Vec3 v) {
        setDeltaMovement(v.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .5 : 0), v.z);
    }

    private void halt() {
        setDeltaMovement(getDeltaMovement().multiply(.4, 1, .4));
    }

    private void lunge(double speed) {
        Vec3 d = dir(getYRot()).scale(speed);
        setDeltaMovement(d.x, getDeltaMovement().y, d.z);
    }

    private void arc(double r, float pitch, float roll, float sweep, int life) {
        fx(Fx.Kind.ARC, position().add(0, 2.3, 0), new Vec3(getYRot(), pitch, roll), r, sweep, phase() >= 2 ? VIOLET : PALE, life);
    }

    private void swing(float pitch) {
        sound(ZenithSounds.SLASH.get(), 2.2F, pitch);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(8)) : target.position();
        boolean two = phase() >= 2;
        switch (a) {
            case "spawn" -> {
                halt();
                if (t == 0) {
                    fx(Fx.Kind.SEAL, position().add(0, .06, 0), new Vec3(0, 1, 0), 9, 0, VIOLET, 104);
                    sound(ZenithSounds.CHARGE.get(), 4, .7F);
                }
                if (t == 4) fx(Fx.Kind.PILLAR, position(), Vec3.ZERO, 2.4, 0, VIOLET, 66);
                if (t == 78) {
                    sound(ZenithSounds.VESPER_VOICE.get(), 5, 1);
                    burst(1.2, 90);
                    fx(Fx.Kind.SHOCK, position(), Vec3.ZERO, 16, .8, VIOLET, 20);
                    shake(.8, 50, 16);
                }
            }
            case "combo" -> {
                if (t < 14 || t > 22 && t < 29 || t > 36 && t < 57) face(tp, t > 36 ? 9 : 12);
                if (t == 13 || t == 28) swing(t == 13 ? 1 : 1.12F);
                if (t == 14 || t == 29) lunge(.95);
                else if (t == 58) lunge(1.15);
                else halt();
                if (t == 16) {
                    arc(7.4, 6, -8, 210, 12);
                    cone(position(), getYRot(), 6.6, 95, 1, 4, 11, .8, .25);
                }
                if (t == 31) {
                    arc(7.8, 4, 172, 210, 12);
                    cone(position(), getYRot(), 6.9, 95, 1, 4, 11, .8, .25);
                }
                if (t == 42) fx(Fx.Kind.WARN_CIRCLE, onGround(position().add(dir(getYRot()).scale(5.5))), Vec3.ZERO, 4.6, 0, WARN, 19);
                if (t == 58) swing(.72F);
                if (t == 62) {
                    Vec3 c = onGround(position().add(dir(getYRot()).scale(4.6)));
                    arc(8.6, 0, 90, 190, 13);
                    slam(c, 4.8, 17, two ? 22 : 14);
                }
            }
            case "dash" -> {
                if (t < 15) face(tp, 16);
                halt();
                if (t == 2) sound(ZenithSounds.CHARGE.get(), 2, 1.7F);
                if (t == 4) aim = position();
                if (t == 11) {
                    Vec3 d = dir(getYRot());
                    fx(Fx.Kind.WARN_LINE, onGround(position()).add(0, .08, 0), onGround(position().add(d.scale(17))).add(0, .08, 0), 1.5, 0, WARN, 7);
                }
                if (t == 17) {
                    aim = position();
                    swing(1.3F);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .12, 0, VIOLET, 5);
                }
                if (t >= 17 && t <= 21) {
                    lunge(3.1);
                    fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, VIOLET, 16);
                    cone(position(), getYRot(), 3.4, 180, 1, 4, 13, 1.1, .35);
                }
                if (t == 22) {
                    Vec3 s = aim.add(0, 1.5, 0), e = position().add(dir(getYRot()).scale(2)).add(0, 1.5, 0);
                    cut(s, e, 10, 1.3, 12);
                    if (two) {
                        Vec3 m = s.add(e).scale(.5), n = flat(e.subtract(s)).yRot(1.05F).scale(9);
                        cut(m.subtract(n), m.add(n), 15, 1.3, 12);
                        n = flat(e.subtract(s)).yRot(-1.05F).scale(9);
                        cut(m.subtract(n), m.add(n), 20, 1.3, 12);
                    }
                }
                if (t == 30 && two && target != null && random.nextFloat() < .55F) begin("dash");
            }
            case "crescent" -> {
                if (t < 48) face(tp, 14);
                halt();
                if (t == 12 || t == 28 || t == 46) swing(t == 46 ? .8F : 1.15F);
                if (t == 15) moons(tp, two ? 3 : 1, 0, 6.2);
                if (t == 31) moons(tp, two ? 3 : 2, 70, 6.2);
                if (t == 49) {
                    moons(tp, two ? 5 : 3, 90, 8);
                    shake(.4, 30, 8);
                }
            }
            case "leap" -> {
                if (t < 12) {
                    face(tp, 16);
                    halt();
                }
                if (t == 12) {
                    aim = onGround(tp.add(target == null ? Vec3.ZERO : flat2(target.getDeltaMovement()).scale(9)));
                    if (aim.distanceTo(position()) > 26) aim = onGround(position().add(flat(aim.subtract(position())).scale(26)));
                    fx(Fx.Kind.WARN_CIRCLE, aim.add(0, .08, 0), Vec3.ZERO, 6.2, 0, WARN, 21);
                    swing(.6F);
                    fx(Fx.Kind.DUST, position(), Vec3.ZERO, 3, 24, 0x8a86a0, 30);
                    setNoGravity(true);
                }
                if (t >= 12 && t < 33) {
                    double k = (t + 1 - 12) / 21.0, y = Math.sin(Math.PI * Math.pow(k, 1.25)) * 10;
                    Vec3 step = aim.subtract(position()).scale(1.0 / (33 - t));
                    double base = position().y + (aim.y - position().y) * k;
                    setDeltaMovement(Vec3.ZERO);
                    setPos(getX() + step.x, Math.max(aim.y, aim.y + y), getZ() + step.z);
                    face(aim, 20);
                }
                if (t == 33) {
                    setNoGravity(false);
                    setPos(aim.x, aim.y, aim.z);
                    arc(9, 0, 90, 200, 13);
                    slam(aim, 6.4, 18, two ? 30 : 20);
                    if (two) after(9, () -> shock(aim, 30, .95, 10, PALE));
                }
                if (t > 33) halt();
            }
            case "gravity" -> {
                halt();
                Vec3 h = position().add(0, 3.2, 0);
                if (t < 14) face(tp, 12);
                if (t == 17) {
                    fx(Fx.Kind.BLACK_HOLE, position().add(0, 6.4, 0), Vec3.ZERO, two ? 7.5 : 6, 0, VIOLET, 68);
                    fx(Fx.Kind.SEAL, onGround(position()).add(0, .07, 0), new Vec3(0, 1, 0), 12, 0, VIOLET, 68);
                    fx(Fx.Kind.CRACK, onGround(position()).add(0, .05, 0), Vec3.ZERO, 6, 0, VIOLET, 60);
                    sound(ZenithSounds.BLACK_HOLE.get(), 5, 1);
                    shake(.5, 40, 60);
                }
                if (t >= 18 && t < 82) pull(h, two ? 30 : 24, two ? .115 : .095);
                if (t == 56) fx(Fx.Kind.WARN_CIRCLE, onGround(position()).add(0, .1, 0), Vec3.ZERO, 11.5, 0, WARN, 29);
                if (t == 80) swing(.7F);
                if (t == 85) {
                    circle(position(), 11.5, 9, 20, 1.6, .7);
                    fx(Fx.Kind.NOVA, position().add(0, 4, 0), Vec3.ZERO, 12, 0, VIOLET, 16);
                    for (int i = 0; i < 3; i++) arc(9 + i * 2, 0, i * 60, 360, 14 + i * 3);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1, 0, 0, 16);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .45, 0, PALE, 9);
                    burst(1.6, 120);
                    shake(1.5, 60, 20);
                    sound(ZenithSounds.IMPLODE.get(), 6, 1);
                    if (two) shock(onGround(position()), 34, 1.1, 10, VIOLET);
                }
            }
            case "stars" -> {
                halt();
                if (t < 20) face(tp, 10);
                if (t == 6) {
                    fx(Fx.Kind.SEAL, position().add(0, 11, 0), new Vec3(0, 1, 0), 11, 0, VIOLET, 76);
                    sound(ZenithSounds.CHARGE.get(), 4, 1);
                }
                int every = two ? 2 : 3;
                if (t >= 16 && t <= 72 && t % every == 0) {
                    for (LivingEntity p : prey(48)) {
                        double r = random.nextInt(4) == 0 ? 0 : 2 + random.nextDouble() * 9, an = random.nextDouble() * Math.TAU;
                        lance(p.position().add(flat2(p.getDeltaMovement()).scale(8)).add(Math.cos(an) * r, 0, Math.sin(an) * r), 22, 2.3, 9);
                    }
                }
            }
            case "cuts" -> cuts(t, tp, target);
            case "moonfall" -> moonfall(t);
            case "ascend" -> {
                halt();
                if (t == 14) {
                    fx(Fx.Kind.SEAL, onGround(position()).add(0, .07, 0), new Vec3(0, 1, 0), 15, 0, VIOLET, 112);
                    fx(Fx.Kind.BLACK_HOLE, position().add(0, 9, 0), Vec3.ZERO, 6, 0, VIOLET, 54);
                    sound(ZenithSounds.CHARGE.get(), 6, .6F);
                    shake(.5, 60, 50);
                }
                if (t >= 20 && t < 62) pull(position().add(0, 3, 0), 30, .05);
                if (t == 64) {
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, 1, 0, 0xffffff, 26);
                    fx(Fx.Kind.NOVA, position().add(0, 5, 0), Vec3.ZERO, 26, 0, VIOLET, 26);
                    fx(Fx.Kind.PILLAR, position(), Vec3.ZERO, 4, 0, VIOLET, 60);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.6, 0, 0, 24);
                    circle(position(), 9, 8, 8, 2.4, .8);
                    burst(2.2, 200);
                    shake(2, 90, 34);
                    sound(ZenithSounds.IMPLODE.get(), 8, .8F);
                    sound(ZenithSounds.VESPER_VOICE.get(), 8, .75F);
                }
            }
            case "stagger", "death" -> {
                halt();
                setNoGravity(false);
                if (a.equals("death") && t % 5 == 0) fx(Fx.Kind.BURST, center(), Vec3.ZERO, 14, .7, t % 10 == 0 ? VIOLET : PALE, 40);
                if (a.equals("death") && t == 90) fx(Fx.Kind.BLACK_HOLE, position().add(0, 3, 0), Vec3.ZERO, 5, 0, VIOLET, 50);
            }
            default -> halt();
        }
    }

    /** Eight teleporting flurries, then a held blow that shatters the ground with crossing cuts. */
    private void cuts(int t, Vec3 tp, LivingEntity target) {
        halt();
        if (t < 14) face(tp, 16);
        if (t == 2) {
            sound(ZenithSounds.CHARGE.get(), 4, 1.4F);
            fx(Fx.Kind.SEAL, onGround(tp).add(0, .07, 0), new Vec3(0, 1, 0), 10, 0, WARN, 16);
        }
        if (t >= 16 && t < 58 && (t - 16) % 5 == 0) {
            int i = (t - 16) / 5;
            fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, VIOLET, 18);
            double an = i * 2.4 + tickCount * .1;
            Vec3 n = onGround(tp.add(Math.cos(an) * 4.4, 0, Math.sin(an) * 4.4));
            if (Math.abs(n.y - tp.y) < 6) teleportTo(n.x, n.y, n.z);
            setYRot(yawTo(tp));
            arc(6.6, random.nextInt(50) - 25, random.nextInt(360), 230, 11);
            swing(1.2F + i * .04F);
            Vec3 c = tp.add(0, 1.2, 0), d = new Vec3(Math.cos(an + 1.1), (random.nextDouble() - .5) * .5, Math.sin(an + 1.1)).scale(8);
            cut(c.subtract(d), c.add(d), 9, 1, 8);
            cone(position(), getYRot(), 5.2, 80, 1, 4, 7, .35, .12);
        }
        if (t == 62) {
            Vec3 b = onGround(tp);
            aim = b;
            fx(Fx.Kind.WARN_CIRCLE, b.add(0, .09, 0), Vec3.ZERO, 7, 0, WARN, 15);
            teleportTo(b.x + dir(getYRot()).x * -3.5, b.y, b.z + dir(getYRot()).z * -3.5);
            for (int i = 0; i < 6; i++) {
                double an = i * Math.PI / 6 + random.nextDouble() * .3;
                Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an)).scale(22);
                cut(b.add(0, .9, 0).subtract(d), b.add(0, .9, 0).add(d), 18 + i, 1.5, 11);
            }
        }
        if (t == 77) {
            arc(10, 0, 90, 200, 14);
            slam(aim, 7, 18, 26);
        }
    }

    private void moonfall(int t) {
        halt();
        setNoGravity(t < 126);
        if (t == 4) {
            shelters.clear();
            aim = onGround(position());
            sound(ZenithSounds.MOON.get(), 8, 1);
            double base = random.nextDouble() * Math.TAU;
            for (int i = 0; i < 3; i++) {
                double an = base + i * Math.TAU / 3;
                Vec3 s = onGround(aim.add(Math.cos(an) * 15, 0, Math.sin(an) * 15));
                shelters.add(s);
                fx(Fx.Kind.DOME, s, Vec3.ZERO, 3.8, 0, 0x7fe8ff, 132);
                fx(Fx.Kind.PILLAR, s, Vec3.ZERO, .5, 0, 0x7fe8ff, 126);
            }
            fx(Fx.Kind.MOON, aim.add(0, 78, 0), aim.add(0, 9, 0), 15, 0, VIOLET, 126);
            fx(Fx.Kind.WARN_CIRCLE, aim.add(0, .1, 0), Vec3.ZERO, 42, 0, WARN, 126);
        }
        if (t > 20 && t < 126 && t % 12 == 0) shake(.2 + t * .006, 90, 12);
        if (t == 130) {
            for (LivingEntity p : prey(42)) {
                boolean safe = false;
                for (Vec3 s : shelters) if (flat2(p.position().subtract(s)).lengthSqr() < 3.9 * 3.9) safe = true;
                if (!safe) strike(p, 34, flat(p.position().subtract(aim)).scale(2).add(0, 1, 0));
            }
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, 1.2, 0, 0xffffff, 30);
            fx(Fx.Kind.NOVA, aim.add(0, 6, 0), Vec3.ZERO, 44, 0, VIOLET, 34);
            fx(Fx.Kind.SHOCK, aim, Vec3.ZERO, 46, 1.6, PALE, 29);
            fx(Fx.Kind.CRACK, aim.add(0, .06, 0), Vec3.ZERO, 26, 0, VIOLET, 130);
            fx(Fx.Kind.ROCKS, aim, Vec3.ZERO, 12, 60, 0xc9c2dd, 60);
            fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 2, 0, 0, 30);
            shake(3, 120, 46);
            sound(ZenithSounds.IMPACT.get(), 10, .6F);
            sound(ZenithSounds.IMPLODE.get(), 8, .7F);
        }
    }

    // ---- building blocks ----
    private void slam(Vec3 c, double r, float dmg, double wave) {
        circle(c, r, 3.5, dmg, 1, .5);
        shock(c, wave, .85, 9, VIOLET);
        fx(Fx.Kind.CRACK, c.add(0, .05, 0), Vec3.ZERO, r * 1.35, 0, VIOLET, 70);
        fx(Fx.Kind.ROCKS, c, Vec3.ZERO, r * .6, 22, 0x5b5570, 40);
        fx(Fx.Kind.BURST, c.add(0, .4, 0), Vec3.ZERO, 46, .9, VIOLET, 30);
        fx(Fx.Kind.RIPPLE, c, Vec3.ZERO, .5, 0, 0, 12);
        shake(1.1, 40, 14);
        soundAt(c, ZenithSounds.IMPACT.get(), 4, 1);
    }

    /** A thin line that opens into a tear after the delay. */
    private void cut(Vec3 a, Vec3 b, int delay, double w, float dmg) {
        fx(Fx.Kind.CUT, a, b, w, delay, VIOLET, delay + 14);
        after(delay, () -> {
            beam(a, b, w * .55, dmg);
            soundAt(a.add(b).scale(.5), ZenithSounds.CUT.get(), 2, 1.1F);
        });
    }

    private void moons(Vec3 tp, int n, double roll, double width) {
        Vec3 from = position().add(0, 1.9, 0).add(dir(getYRot()).scale(2));
        double dy = Math.clamp((tp.y + .9 - from.y) / Math.max(4, Math.sqrt(horizontal(tp))), -.35, .35);
        for (int i = 0; i < n; i++) {
            Vec3 v = dir(getYRot() + (i - (n - 1) / 2F) * 24).add(0, dy, 0).normalize().scale(1.15);
            int life = 34;
            fx(Fx.Kind.CRESCENT, from, v, width, roll, i % 2 == 0 ? VIOLET : PALE, life);
            double hw = width * .5, vert = roll > 45 ? 1 : 0;
            run(t -> {
                Vec3 p = from.add(v.scale(t)), q = from.add(v.scale(t + 1)), side = new Vec3(-v.z, 0, v.x).normalize();
                hitIf(new net.minecraft.world.phys.AABB(p, q).inflate(hw + 1), e -> {
                    Vec3 d = e.position().add(0, e.getBbHeight() / 2, 0).subtract(p);
                    double along = d.dot(v.normalize()), lat = Math.abs(d.dot(side)), up = Math.abs(d.y);
                    return along > -1 && along < 1.9 && (vert > 0 ? lat < 1 && up < hw + .8 : lat < hw && up < 1.35);
                }, 10, e -> flat(v).scale(.7).add(0, .25, 0));
                return t < life;
            });
        }
    }

    private void lance(Vec3 at, int delay, double r, float dmg) {
        Vec3 g = onGround(at);
        fx(Fx.Kind.WARN_CIRCLE, g.add(0, .08, 0), Vec3.ZERO, r, 0, WARN, delay);
        fx(Fx.Kind.METEOR, g.add(random.nextDouble() * 14 - 7, 38, random.nextDouble() * 14 - 7), g, .55, 0, VIOLET, delay);
        after(delay, () -> {
            circle(g, r, 3, dmg, .5, .35);
            fx(Fx.Kind.BURST, g.add(0, .3, 0), Vec3.ZERO, 16, .6, VIOLET, 22);
            fx(Fx.Kind.CRACK, g.add(0, .05, 0), Vec3.ZERO, r * 1.2, 0, VIOLET, 40);
            soundAt(g, ZenithSounds.CUT.get(), 1.6F, .8F);
        });
    }

    private void pull(Vec3 to, double range, double force) {
        for (LivingEntity p : prey(range)) {
            Vec3 d = to.subtract(p.position());
            double k = force * (1.25 - Math.min(1, d.length() / range));
            Vec3 v = p.getDeltaMovement().add(flat(d).scale(k));
            p.setDeltaMovement(v.x, v.y, v.z);
            if (p instanceof Player) p.hurtMarked = true;
        }
    }

    private List<LivingEntity> prey(double range) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 40, range), e -> foe(e) && e instanceof Player || e == getTarget());
    }

    private void burst(double speed, int n) {
        fx(Fx.Kind.BURST, center(), Vec3.ZERO, n, speed, VIOLET, 40);
    }

    private static Vec3 flat2(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    @Override
    protected void endAttack() {
        setNoGravity(false);
        super.endAttack();
    }

    @Override
    protected void onPhase(int phase) {
        flag(1, true);
    }

    @Override
    protected void onReset() {
        flag(1, false);
    }
}
