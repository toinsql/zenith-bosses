package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The blows of the long fight, in her first three forms. Every one is drawn on the ground before it lands. */
final class FloodArts {
    private static final int DUST = 0x8fb7c4;
    private final Ismare b;
    private final RandomSource r;
    /** How many more times the running blow comes back. */
    int combo;
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO;
    private final List<ZProp> cover = new ArrayList<>();
    private float spin, start;
    ZProp bubble;
    Player captive;

    FloodArts(Ismare b) {
        this.b = b;
        r = b.getRandom();
    }

    // ---- sequences ----
    /** Longer rows as she gets worse. */
    void count(String a) {
        int n = b.phase(), f = b.fury() ? 1 : 0, two = n >= 2 ? 1 : 0;
        combo = switch (a) {
            case "hand" -> 1 + r.nextInt(2) + f;
            case "charge" -> 1 + r.nextInt(1 + two) + f;
            case "plunge" -> two + r.nextInt(2);
            case "vanish" -> 1 + r.nextInt(1 + two) + f;
            default -> 0;
        };
    }

    private boolean again(String a) {
        if (combo <= 0) return false;
        combo--;
        b.begin(a);
        return true;
    }

    // ---- places ----
    /** The nearest standing ground to p that is inside her arena. */
    Vec3 within(Vec3 p) {
        Vec3 h = b.home(), d = new Vec3(p.x - h.x, 0, p.z - h.z);
        double m = b.reach() - 3, q = d.length();
        if (q > m) p = new Vec3(h.x + d.x / q * m, p.y, h.z + d.z / q * m);
        Vec3 g = b.onGround(new Vec3(p.x, Math.max(p.y, h.y), p.z));
        return Math.abs(g.y - h.y) > 12 ? new Vec3(p.x, h.y, p.z) : g;
    }

    LivingEntity any(LivingEntity t) {
        List<LivingEntity> l = b.prey(80);
        return l.isEmpty() ? t : l.get(r.nextInt(l.size()));
    }

    // ---- pieces ----
    void jet(Vec3 at, int delay, double rad, float dmg) {
        Vec3 g = within(at);
        b.warn(g, rad, delay);
        b.after(delay, () -> {
            b.circle(g, rad, 6, dmg, .25, .85);
            b.fx(Fx.Kind.GEYSER, g, Vec3.ZERO, rad * .9, 10, b.color(), 24);
            if (r.nextInt(3) == 0) b.soundAt(g, ZenithSounds.SPLASH.get(), 2, .9F);
        });
    }

    /** A row of jets that runs from her to someone and past them. */
    private void row(Vec3 to, float turn) {
        Vec3 o = b.position(), d = ZBoss.flat(to.subtract(o)).yRot(turn);
        int n = (int) Math.min(12, Math.max(6, to.subtract(o).horizontalDistance() / 3 + 3));
        for (int i = 1; i <= n; i++) {
            Vec3 p = o.add(d.scale(1.5 + i * 3));
            if (p.subtract(b.home()).horizontalDistance() < b.reach()) jet(new Vec3(p.x, o.y, p.z), 15 + i * 2, 1.9, 13);
        }
    }

    /** A low wave in a circle. Jump over it. */
    void tide(float dmg) {
        Vec3 g = b.onGround(b.position());
        double far = b.reach() + 4;
        b.shock(g, far, .8, dmg, b.color());
        b.fx(Fx.Kind.RING_WALL, g, Vec3.ZERO, new Vec3(0, far, 0), 2, 2.2, Ismare.TIDE, (int) Math.ceil(far / .8));
        b.fx(Fx.Kind.RIPPLE, g, Vec3.ZERO, .5, 0, 0, 14);
        b.sound(ZenithSounds.WAVE.get(), 8, 1.1F);
        b.shake(.5, 80, 16);
        b.chunks(g, 5, 10);
    }

    /** Crossing lines of light, or falling lances: the same volley that she uses while she cannot be touched. */
    void lances(int around) {
        for (LivingEntity p : b.prey(80)) {
            b.meteor(within(ZBoss.lead(p, 14)), 22, 2.6, 13, .7);
            for (int i = 0; i < around; i++) b.meteor(within(p.position().add(r.nextGaussian() * 6, 0, r.nextGaussian() * 6)), 22 + r.nextInt(8), 2.3, 11, .55);
        }
        b.sound(ZenithSounds.CUT.get(), 6, 1.2F);
    }

    private void slam(Vec3 g, double rad, float dmg, double wave) {
        b.crush(g, rad, dmg, wave, DUST);
        b.chunks(g, rad * 1.1, 14 + (int) rad * 3);
    }

    // ---- the blows ----
    /** True when the attack is one of these. */
    boolean tick(String a, int t, LivingEntity target, Vec3 tp) {
        boolean two = b.phase() >= 2, fury = b.fury();
        switch (a) {
            case "tide" -> {
                if (t < 20) b.face(tp, 10);
                if (t == 4) b.sound(ZenithSounds.CHARGE.get(), 5, 1.4F);
                if (t == 8) b.fx(Fx.Kind.GROUND, b.onGround(b.position()).add(0, .08, 0), Vec3.ZERO, 6, 0, Ismare.TIDE, 24);
                if (t == 24 || fury && t == 37) tide(15);
                if (t == 46) b.endAttack();
            }
            case "hand" -> {
                if (t < 11) b.face(tp, 14);
                if (t == 2) {
                    aim = target == null ? within(tp) : within(ZBoss.lead(target, 9));
                    if (aim.distanceTo(b.position()) > 16) aim = within(b.position().add(ZBoss.flat(aim.subtract(b.position())).scale(16)));
                    b.warn(aim, 4.4, 13);
                }
                if (t >= 4 && t < 13) b.glide(aim.subtract(ZBoss.flat(aim.subtract(b.position())).scale(4.5)), .28);
                if (t == 15) slam(aim, 4.4, 17, 0);
                if (t == 22) again("hand");
            }
            case "geyser" -> {
                b.face(tp, 8);
                if (t == 17 || t == 39 || fury && t == 59) {
                    b.sound(ZenithSounds.IMPACT.get(), 4, 1.2F);
                    for (LivingEntity p : b.prey(80)) {
                        row(p.position(), 0);
                        if (fury) {
                            row(p.position(), .42F);
                            row(p.position(), -.42F);
                        }
                    }
                }
                if (!fury && t == 58) b.endAttack();
            }
            case "charge" -> {
                if (t < 8) b.face(tp, 24);
                if (t == 8) {
                    from = b.position();
                    aim = within(from.add(ZBoss.flat(tp.subtract(from)).scale(Math.clamp(tp.subtract(from).horizontalDistance() + 11, 16, 40))));
                    b.setYRot(b.yawTo(aim));
                    b.warnLine(b.onGround(from), aim, 2.7, 14);
                    b.sound(ZenithSounds.ISMARE_VOICE.get(), 6, 1.5F);
                }
                if (t >= 10 && t < 20) b.setPos(b.position().subtract(ZBoss.flat(aim.subtract(from)).scale(.09)));
                if (t >= 22 && t <= 33) {
                    double k = (t - 21) / 12.0;
                    Vec3 p = from.lerp(aim, k);
                    b.setPos(p.x, b.onGround(p.add(0, 2, 0)).y + .1, p.z);
                    Vec3 d = ZBoss.flat(aim.subtract(from)), side = new Vec3(-d.z, 0, d.x);
                    b.hitIf(b.getBoundingBox().inflate(2.6, 1, 2.6), e -> true, 18, e -> side.scale(e.position().subtract(b.position()).dot(side) < 0 ? -1.3 : 1.3).add(0, .6, 0));
                    if (t % 2 == 0) b.fx(Fx.Kind.AFTERIMAGE, b.position(), new Vec3(b.getYRot(), 0, 0), 0, 0, b.color(), 16);
                    if (t % 3 == 0) {
                        b.chunks(b.onGround(p), 2.6, 7);
                        b.fx(Fx.Kind.GEYSER, b.onGround(p), Vec3.ZERO, 1.4, 6, b.color(), 20);
                    }
                    if (t == 22) b.sound(ZenithSounds.GUST.get(), 8, .8F);
                }
                if (t == 37) again("charge");
            }
            case "scream" -> {
                if (t < 20) b.face(tp, 8);
                if (t == 6) b.sound(ZenithSounds.CHARGE.get(), 6, 1.2F);
                int n = (t - 24) / 12;
                if (t >= 24 && (t - 24) % 12 == 0 && n < (fury ? 4 : 3)) {
                    b.shock(b.onGround(b.position()), b.reach() + 4, .9, 14, b.color());
                    b.fx(Fx.Kind.NOVA, b.center(), Vec3.ZERO, 12, 0, b.color(), 14);
                    b.fx(Fx.Kind.RIPPLE, b.center(), Vec3.ZERO, 1.2, 0, 0, 18);
                    b.sound(ZenithSounds.ISMARE_VOICE.get(), 9, 1.25F + n * .08F);
                    b.shake(.7, 90, 12);
                }
            }
            case "plunge" -> plunge(t, target, tp);
            case "vanish" -> {
                if (t < 8) b.face(tp, 10);
                if (t == 2) b.sound(ZenithSounds.SPLASH.get(), 5, .8F);
                if (t == 6 || t == 12) b.fx(Fx.Kind.BURST, b.center().add(0, t == 6 ? 1 : -3, 0), Vec3.ZERO, 60, 1, Ismare.TIDE, 28);
                if (t == 13) {
                    b.veiled(true);
                    LivingEntity v = any(target);
                    Vec3 w = v == null ? tp : v.position(), back = v == null ? new Vec3(0, 0, 1) : ZBoss.flat(v.getLookAngle());
                    aim = within(w.subtract(back.scale(6)));
                    from = w;
                    b.fx(Fx.Kind.GROUND, aim.add(0, .08, 0), Vec3.ZERO, 4, 0, Ismare.TIDE, 24);
                    b.soundAt(aim, ZenithSounds.CHIME.get(), 5, 1.5F);
                }
                if (t == 15) {
                    b.setPos(aim);
                    b.setYRot(b.yawTo(from));
                }
            }
            case "fan" -> {
                if (t == 0) {
                    b.setYRot(b.yawTo(tp));
                    b.veiled(false);
                    b.fx(Fx.Kind.GEYSER, b.onGround(b.position()), Vec3.ZERO, 3, 9, Ismare.TIDE, 24);
                    b.sound(ZenithSounds.SPLASH.get(), 6, 1.1F);
                    b.fx(Fx.Kind.WARN_CONE, b.position().add(0, .1, 0), ZBoss.dir(b.getYRot()), 12, 62, 0xff3b4b, 12);
                }
                if (t < 7 || t > 11 && t < 16) b.face(tp, 6);
                if (t == 9 || t == 18 || t == 27) {
                    b.cone(b.position(), b.getYRot(), 10, 62, 2, 6, 13, .7, .25);
                    b.fx(Fx.Kind.ARC, b.position().add(0, 2.6, 0), new Vec3(b.getYRot(), 4, t == 18 ? 172 : 8), 10.5, 200, b.color(), 12);
                    b.sound(ZenithSounds.SLASH.get(), 3, 1.1F);
                }
                if (t == 18) for (int i = -2; i <= 2; i++) {
                    Vec3 d = ZBoss.dir(b.getYRot() + i * 26), s = b.position().add(0, 1.2, 0);
                    b.fx(Fx.Kind.CUT, s.add(d.scale(3)), s.add(d.scale(26)), .8, 9, b.color(), 20);
                    b.after(9, () -> b.beam(s.add(d.scale(3)), s.add(d.scale(26)), .9, 13));
                }
                if (t == 24) {
                    aim = b.onGround(b.position().add(ZBoss.dir(b.getYRot()).scale(6)));
                    b.warn(aim, 4.6, 11);
                }
                if (t == 35) slam(aim, 4.6, 17, two ? 18 : 0);
                if (t == 39) again("vanish");
            }
            case "eruption" -> {
                if (t < 16) b.face(tp, 6);
                if (t == 6) b.sound(ZenithSounds.RUMBLE.get(), 6, .9F);
                if (t == 12) {
                    aim = b.onGround(b.position());
                    b.fx(Fx.Kind.CRACK, aim.add(0, .06, 0), Vec3.ZERO, 9, 0, b.color(), 90);
                }
                int k = (t - 14) / 9;
                if (t >= 14 && (t - 14) % 9 == 0 && k < 6) ring(4.5 + k * 5, 14);
                // In fury the ground answers: the rings run back to her.
                if (fury && t >= 40 && (t - 40) % 9 == 0 && (t - 40) / 9 < 4) ring(20 - (t - 40) / 9 * 5, 18);
            }
            case "whirl" -> whirl(t);
            case "stare" -> stare(t, tp);
            case "ships" -> {
                if (t < 40) b.face(tp, 5);
                if (t == 10) b.sound(ZenithSounds.BELL.get(), 9, .6F);
                if (t == 18 || t == 60) {
                    List<Vec3> at = new ArrayList<>();
                    for (LivingEntity p : b.prey(80)) if (at.size() < 5) at.add(ZBoss.lead(p, 10));
                    while (at.size() < 3) at.add(b.home().add(ZBoss.dir(r.nextInt(360)).scale(r.nextDouble() * b.reach() * .7)));
                    for (int i = 0; i < at.size(); i++) wreck(within(at.get(i)), 58 + i * 5);
                }
                if (t == 126) b.endAttack();
            }
            case "rifts" -> {
                if (t < 20) b.face(tp, 6);
                if (t == 14) {
                    b.sound(ZenithSounds.RIFT.get(), 10, 1.1F);
                    for (LivingEntity p : b.prey(80)) rift(p.position());
                    for (int i = 0; i < 4; i++) rift(b.home().add(ZBoss.dir(r.nextInt(360)).scale(6 + r.nextDouble() * b.reach() * .6)));
                }
            }
            case "weight" -> {
                b.face(tp, 6);
                if (t == 8) weight(any(target));
            }
            case "prison" -> {
                b.face(tp, 6);
                if (t == 14) prison();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void plunge(int t, LivingEntity target, Vec3 tp) {
        if (t < 10) b.face(tp, 12);
        if (t == 7) {
            Vec3 g = b.onGround(b.position());
            b.chunks(g, 3, 14);
            b.fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 2.6, 14, b.color(), 26);
            b.fx(Fx.Kind.RIPPLE, g, Vec3.ZERO, .6, 0, 0, 12);
            b.sound(ZenithSounds.GUST.get(), 7, 1.1F);
        }
        if (t == 14) {
            LivingEntity v = any(target);
            aim = within(v == null ? tp : ZBoss.lead(v, 7));
            b.warn(aim, 6, 20);
            b.fx(Fx.Kind.PILLAR, aim, Vec3.ZERO, .7, 0, b.color(), 20);
        }
        // She is out of sight in the sky: only the mark on the ground is real.
        if (t == 14) b.veiled(true);
        if (t == 24) b.setPos(aim);
        if (t == 30) b.veiled(false);
        if (t == 34) {
            slam(aim, 6, 20, 22);
            b.fx(Fx.Kind.NOVA, aim, Vec3.ZERO, 9, 0, b.color(), 14);
            for (int i = 0; i < 6; i++) b.fx(Fx.Kind.GEYSER, b.onGround(aim.add(ZBoss.dir(i * 60).scale(4.5))), Vec3.ZERO, 1.5, 8, b.color(), 24);
        }
        if (t == 44 && !again("plunge") && b.phase() >= 2) b.endAttack();
    }

    /** Ring of jets around the crack. What just burst is safe. */
    private void ring(double rad, int delay) {
        if (rad > b.reach()) return;
        int n = (int) Math.ceil(rad * Math.TAU / 4.6);
        float off = r.nextFloat() * 360;
        for (int i = 0; i < n; i++) {
            Vec3 p = aim.add(ZBoss.dir(off + i * 360F / n).scale(rad));
            if (p.subtract(b.home()).horizontalDistance() > b.reach()) continue;
            Vec3 g = b.onGround(p);
            if (Math.abs(g.y - aim.y) > 8) continue;
            b.warn(g, 2.3, delay);
            boolean show = n < 20 || i % 2 == 0;
            b.after(delay, () -> {
                b.circle(g, 2.3, 5, 14, .2, .8);
                if (show) b.fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 2.1, 9, b.color(), 20);
            });
        }
        b.after(delay, () -> {
            b.sound(ZenithSounds.IMPACT.get(), 5, .8F + (float) rad * .02F);
            b.shake(.5, 70, 8);
            b.chunks(aim, rad, 10);
        });
    }

    private void whirl(int t) {
        Vec3 g = b.onGround(b.home());
        if (t < 24) b.glide(g, .16);
        if (t == 4) {
            b.say("ismare.whirl", 70);
            b.goal("whirl", 0, 0, 0);
            b.sound(ZenithSounds.WAVE.get(), 9, .6F);
        }
        if (t == 18) {
            b.fx(Fx.Kind.GROUND, g.add(0, .09, 0), Vec3.ZERO, Math.min(28, b.reach()), 0, Ismare.TIDE, 138);
            b.fx(Fx.Kind.TORNADO, g, Vec3.ZERO, 5, 15, Ismare.TIDE, 138);
        }
        if (t >= 24 && t < 112) {
            b.drag(g, b.reach() + 6, .035 + .05 * (t - 24) / 88.0);
            if (t % 10 == 0) b.circle(g, 5, 8, 7, 0, .35);
            if (t % 14 == 0) for (LivingEntity p : b.prey(70)) b.meteor(within(p.position().add(r.nextGaussian() * 4, 0, r.nextGaussian() * 4)), 24, 2.3, 10, .55);
        }
        if (t == 108) {
            b.warn(g, 14, 48);
            b.sound(ZenithSounds.CHARGE.get(), 10, .7F);
        }
        if (t == 157) b.goal("", 0, 0, 0);
        if (t == 156) {
            b.circle(g, 14, 9, 30, 2, 1);
            b.fx(Fx.Kind.NOVA, g.add(0, 2, 0), Vec3.ZERO, 18, 0, Ismare.TIDE, 22);
            b.fx(Fx.Kind.FLASH, g, Vec3.ZERO, .5, 0, 0xdff6ff, 14);
            b.chunks(g, 11, 46);
            for (int i = 0; i < 12; i++) b.fx(Fx.Kind.GEYSER, b.onGround(g.add(ZBoss.dir(i * 30).scale(i % 2 == 0 ? 6 : 11))), Vec3.ZERO, 2.6, 15, Ismare.TIDE, 30);
            b.crush(g, 8, 0, 0, DUST);
            b.sound(ZenithSounds.THUNDER.get(), 12, .7F);
            b.shake(1.7, 120, 26);
        }
    }

    // ---- the stare ----
    private void stare(int t, Vec3 tp) {
        Vec3 o = b.position().add(0, 2, 0);
        if (t < 20) b.glide(b.home(), .16);
        if (t == 2) {
            float q = r.nextInt(90);
            cover.removeIf(net.minecraft.world.entity.Entity::isRemoved);
            for (int i = 0; i < 4; i++) {
                Vec3 g = within(b.home().add(ZBoss.dir(q + i * 90).scale(Math.min(12, b.reach() * .45))));
                b.warn(g, 3, 14);
                b.after(14, () -> {
                    ZProp p = b.prop(ZProp.PILLAR, g, 1);
                    p.play("rise");
                    p.fade(210);
                    cover.add(p);
                    b.circle(g, 2.6, 4, 6, .6, .8);
                    b.chunks(g, 3, 12);
                    b.soundAt(g, ZenithSounds.IMPACT.get(), 2.4F, .8F);
                });
            }
            b.say("ismare.stare", 60);
            b.goal("stare", 184, 0, 0);
        }
        if (t == 8) b.sound(ZenithSounds.CHARGE.get(), 10, .8F);
        if (t == 26) {
            start = b.yawTo(tp) + 70;
            spin = (r.nextBoolean() ? 1 : -1) * 2.3F;
            // Thin lines first: this is where they start.
            for (int i = 0; i < 2; i++) b.fx(Fx.Kind.CUT, o, o.add(ZBoss.dir(start + i * 180).scale(b.reach() + 6)), .3, 14, b.color(), 16);
        }
        if (t == 40) {
            b.fx(Fx.Kind.BEAM_CROSS, o, new Vec3(start, spin, b.reach() + 6), 2, .75, b.color(), 146);
            b.fx(Fx.Kind.BEAM, b.position().add(0, 10.4, 0), o, .8, 0, b.color(), 146);
            b.sound(ZenithSounds.BEAM.get(), 12, .8F);
        }
        if (t >= 40 && t < 184) {
            float q = start + spin * (t - 39);
            if (t % 8 == 0) b.shake(.25, 80, 8);
            for (LivingEntity e : b.prey(b.reach() + 8)) {
                Vec3 d = e.position().subtract(b.position());
                double far = d.horizontalDistance();
                if (d.y > 4.4 || d.y < -4 || far > b.reach() + 6) continue;
                double turn = Math.toRadians(Math.abs(Mth.wrapDegrees(2 * (b.yawTo(e.position()) - q))) / 2);
                if (far > 1.5 && Math.sin(turn) * far > 1.15 || hidden(e, d, far)) continue;
                b.strike(e, 17, ZBoss.flat(d).scale(.4).add(0, .2, 0));
            }
            if (t % 5 == 0) for (int i = 0; i < 2; i++) {
                Vec3 g = b.position().add(ZBoss.dir(q + i * 180).scale(4 + r.nextDouble() * b.reach() * .8));
                b.fx(Fx.Kind.CRACK, b.onGround(g).add(0, .06, 0), Vec3.ZERO, 2.4, 0, b.color(), 36);
            }
        }
    }

    /** Behind one of the stones, or behind anything solid that stands in the arena. */
    private boolean hidden(LivingEntity e, Vec3 d, double far) {
        for (ZProp p : cover) {
            if (p.isRemoved()) continue;
            Vec3 c = p.position().subtract(b.position());
            double q = c.horizontalDistance();
            if (q + .8 > far) continue;
            double side = Math.abs(c.x * d.z - c.z * d.x) / Math.max(.01, far);
            if (side < 2.1 && c.x * d.x + c.z * d.z > 0) return true;
        }
        Vec3 eye = e.position().add(0, e.getBbHeight() * .6, 0);
        return b.level().clip(new ClipContext(b.position().add(0, 2, 0), eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, b)).getType() != HitResult.Type.MISS;
    }

    // ---- falling hulls ----
    private void wreck(Vec3 g, int delay) {
        b.warn(g, 7, delay);
        ZProp s = b.prop(ZProp.WRECK, g.add(0, 80, 0), 1);
        float yaw = r.nextInt(360);
        s.sail(g.add(0, 80, 0), yaw);
        b.runKeep(t -> {
            if (s.isRemoved()) return false;
            double k = Math.min(1, t / (double) delay);
            s.sail(g.add(0, 3.6 + 76 * (1 - k * k * k), 0), yaw + (float) (1 - k) * 60);
            if (t < delay) return true;
            s.play("fire");
            s.fade(110);
            slam(g, 7, 27, 16);
            b.circle(g, 7, 9, 27, 1, .7);
            b.fx(Fx.Kind.ROCKS, g, Vec3.ZERO, 6, 40, 0x6b4a34, 60);
            b.fx(Fx.Kind.DUST, g, Vec3.ZERO, 8, 26, 0x9a8f86, 50);
            for (int i = 0; i < 5; i++) b.fx(Fx.Kind.GEYSER, b.onGround(g.add(ZBoss.dir(i * 72).scale(6))), Vec3.ZERO, 1.8, 9, b.color(), 28);
            b.soundAt(g, ZenithSounds.CANNON.get(), 7, .6F);
            return false;
        });
    }

    // ---- beyond the veil ----
    private void rift(Vec3 at) {
        Vec3 g = within(at);
        b.warn(g, 3.2, 20);
        b.fx(Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, 3.3, 6, Ismare.VEIL, 224);
        b.runKeep(t -> {
            if (t > 20 && t % 6 == 0) for (LivingEntity e : b.prey(90)) if (e.position().subtract(g).horizontalDistance() < 3 && Math.abs(e.getY() - g.y) < 2.4) b.strike(e, 7, null);
            if (t > 30 && t % 70 == 0) b.bolt(ZBolt.WATER, g.add(0, 1, 0), new Vec3(0, .5, 0), any(b.getTarget()), 7);
            return t < 220 && b.phase() == 3;
        });
    }

    /** A weight that one cannot carry alone, and nobody can leave on the ground. */
    private void weight(LivingEntity v) {
        if (v == null) return;
        Vec3 g = within(v.position());
        b.say("ismare.weight", 60);
        b.fx(Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, 4.6, 5, Ismare.GOLD, 72);
        b.fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1.6, 0, Ismare.GOLD, 72);
        b.goal("weight", 70, 0, 0);
        b.soundAt(g, ZenithSounds.BELL.get(), 6, .8F);
        b.runKeep(t -> {
            if (t < 70) {
                if (t % 20 == 0) b.soundAt(g, ZenithSounds.CHIME.get(), 4, .8F + t * .008F);
                return true;
            }
            List<LivingEntity> in = new ArrayList<>(), all = b.prey(90);
            for (LivingEntity e : all) if (e.position().subtract(g).horizontalDistance() < 4.7) in.add(e);
            int n = Math.max(1, b.party().size());
            if (in.isEmpty()) for (LivingEntity e : all) b.strike(e, 16, new Vec3(0, .6, 0));
            else for (LivingEntity e : in) b.strike(e, Math.min(34, 17F * Math.min(4, n) / in.size()), new Vec3(0, .35, 0));
            slam(g, 4.6, 0, 0);
            b.fx(Fx.Kind.NOVA, g, Vec3.ZERO, 8, 0, Ismare.GOLD, 16);
            b.fx(Fx.Kind.BEAM, g.add(0, 60, 0), g, 2.4, 0, Ismare.GOLD, 16);
            return false;
        });
    }

    private void prison() {
        List<Player> l = b.party();
        if (l.size() < 2 || bubble != null && !bubble.isRemoved()) return;
        captive = l.get(r.nextInt(l.size()));
        Player p = captive;
        ZProp q = bubble = b.prop(ZProp.BUBBLE, p.position(), 16 + 10 * l.size());
        p.startRiding(q, true);
        b.say("ismare.prison", 60);
        b.soundAt(p.position(), ZenithSounds.SPLASH.get(), 6, .7F);
        b.runKeep(t -> {
            if (q.isRemoved()) return false;
            if (!p.isAlive() || p.level() != b.level() || t > 260) {
                q.discard();
                return false;
            }
            if (p.getVehicle() != q) p.startRiding(q, true);
            if (t % 20 == 0) {
                b.goal("prison", 260 - t, 0, 0);
                p.hurt(b.damageSources().drown(), 2);
            }
            if (t < 50) q.setPos(q.position().add(0, .045, 0));
            return true;
        });
    }

    void clear() {
        combo = 0;
        for (ZProp p : cover) p.discard();
        cover.clear();
        if (bubble != null) bubble.discard();
        bubble = null;
    }
}
