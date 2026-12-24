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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Kronvael, Keeper of the Last Hour: at every quarter he turns time back and takes his wounds away, unless the hourglasses are broken first. */
public class Kronvael extends ZBoss {
    public static final int BRASS = 0xffc24a, HOUR = 0x6fd8ff;
    /** Next quarter that brings a rewind, in quarters of the health. */
    private int quarter = 3;
    private final List<ZProp> glasses = new ArrayList<>();
    private Vec3 aim = Vec3.ZERO;
    private float a0, rate;

    public Kronvael(EntityType<? extends Kronvael> type, Level level) {
        super(type, level, Rig.of("kronvael"));
        if (!level.isClientSide) scaleHealth(520);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 520).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 2).add(Attributes.FOLLOW_RANGE, 96).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    @Override
    protected String damageType() {
        return "time";
    }

    @Override
    protected float maxPosture() {
        return 150;
    }

    @Override
    public int color() {
        return BRASS;
    }

    @Override
    public Vec3 center() {
        return position().add(0, 7, 0);
    }

    @Override
    protected boolean interruptible() {
        return !"rewind".equals(attack) || glasses.isEmpty();
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        return super.hurt(s, "rewind".equals(attack) ? amount * .25F : amount);
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        if (getHealth() / getMaxHealth() <= quarter / 4F && quarter > 0) return "rewind";
        List<String> bag = new ArrayList<>();
        if (dist < 12) add(bag, "tick", 4);
        if (dist < 20) add(bag, "hands", 3);
        add(bag, "freeze", 3);
        add(bag, "gears", 3);
        add(bag, "sand", 2);
        add(bag, "blink", dist > 11 ? 5 : two ? 2 : 1);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 6);
        double v = dist > 8 ? phase() >= 2 ? .24 : .18 : 0;
        Vec3 d = dir(getYRot()).scale(v);
        setDeltaMovement(d.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .5 : 0), d.z);
        String want = v > 0 ? "walk" : "idle";
        if (!animator.clip().equals(want)) play(want);
        if (tickCount % 20 == 0) sound(ZenithSounds.TICK.get(), 1.4F, tickCount % 40 == 0 ? .9F : 1.1F);
    }

    private void cut(float reach, double half, float dmg, float roll) {
        cone(position(), getYRot(), reach, half, 2, 6, dmg, 1.1, .4);
        fx(Fx.Kind.ARC, position().add(0, 3, 0), new Vec3(getYRot(), 4, roll), reach, half * 2.4, BRASS, 12);
        sound(ZenithSounds.SLASH.get(), 3, .8F);
        sound(ZenithSounds.BELL.get(), 2, 1.6F);
        shake(.6, 40, 9);
    }

    /** The same blow comes back a moment later, like an echo in time. */
    private void echo(int delay, float reach, double half, float dmg, float roll) {
        Vec3 p = position();
        float y = getYRot();
        fx(Fx.Kind.AFTERIMAGE, p, new Vec3(y, 0, 0), 0, 0, HOUR, delay + 8);
        fx(Fx.Kind.WARN_CONE, onGround(p).add(0, .1, 0), dir(y), reach, half, 0xff3b4b, delay);
        after(delay, () -> {
            cone(p, y, reach, half, 2, 6, dmg, .8, .3);
            fx(Fx.Kind.ARC, p.add(0, 3, 0), new Vec3(y, 4, roll), reach, half * 2.4, HOUR, 12);
            soundAt(p, ZenithSounds.SLASH.get(), 3, 1.2F);
        });
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(8)) : target.position();
        boolean two = phase() >= 2;
        setDeltaMovement(getDeltaMovement().multiply(.4, 1, .4));
        switch (a) {
            case "spawn" -> {
                if (t == 2) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, new Vec3(0, 3, 36), 14, 2, BRASS, 136);
                    sound(ZenithSounds.RUMBLE.get(), 5, 1);
                }
                if (t < 74 && t % 6 == 0) sound(ZenithSounds.TICK.get(), 3, .8F + t * .008F);
                if (t == 76) {
                    sound(ZenithSounds.BELL.get(), 10, .6F);
                    sound(ZenithSounds.KRONVAEL_VOICE.get(), 9, 1);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 20, 0, BRASS, 22);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.4, 0, 0, 24);
                    fx(Fx.Kind.SHOCK, onGround(position()), Vec3.ZERO, 34, 1.3, BRASS, 26);
                    shake(1.2, 80, 28);
                }
            }
            case "tick" -> {
                if (t < 22 || t > 30 && t < 42 || t > 48 && t < 68) face(tp, 7);
                if (t == 23 || t == 41 || t == 69) {
                    Vec3 d = dir(getYRot()).scale(Math.min(1.3, Math.max(0, Math.sqrt(horizontal(tp)) - 6) * .3));
                    setDeltaMovement(d.x, getDeltaMovement().y, d.z);
                }
                if (t == 28) {
                    cut(10, 70, 17, 0);
                    echo(26, 10, 70, 12, 0);
                }
                if (t == 46) {
                    cut(9.5F, 70, 16, 180);
                    if (two) echo(26, 9.5F, 70, 12, 180);
                }
                if (t == 60) warn(onGround(position().add(dir(getYRot()).scale(6.5))), 5.4, 15);
                if (t == 75) {
                    Vec3 g = onGround(position().add(dir(getYRot()).scale(6.5)));
                    crush(g, 5.4, 21, 24, 0x7a6a4a);
                    if (two) after(20, () -> shock(g, 24, .85, 10, HOUR));
                }
            }
            case "hands" -> {
                if (t == 4) {
                    aim = onGround(position());
                    a0 = yawTo(tp) + 70;
                    rate = random.nextBoolean() ? 1 : -1;
                    if (rate < 0) a0 -= 140;
                    fx(Fx.Kind.GROUND, aim.add(0, .08, 0), Vec3.ZERO, new Vec3(a0, 0, 0), 24, 2, BRASS, 26);
                    for (int i = 0; i < 2; i++) fx(Fx.Kind.WARN_LINE, aim.add(0, .1, 0), aim.add(dir(a0 + i * 120).scale(24)).add(0, .1, 0), .9, 0, 0xff3b4b, 24);
                }
                int from = 28, len = 98;
                float m = rate * (two ? 3.1F : 2.5F), h = rate * .9F;
                if (t == from) {
                    fx(Fx.Kind.GROUND, aim.add(0, .08, 0), Vec3.ZERO, new Vec3(a0, h, m), 24, 2, BRASS, len);
                    fx(Fx.Kind.BEAM_CROSS, aim.add(0, .8, 0), new Vec3(a0, m, 24), 1, .5, HOUR, len);
                    fx(Fx.Kind.BEAM_CROSS, aim.add(0, .8, 0), new Vec3(a0 + 120, h, 16), 1, .8, BRASS, len);
                    if (two) fx(Fx.Kind.BEAM_CROSS, aim.add(0, .8, 0), new Vec3(a0 + 180, m, 24), 1, .5, HOUR, len);
                    sound(ZenithSounds.BEAM.get(), 7, .8F);
                    sound(ZenithSounds.BELL.get(), 7, .8F);
                }
                if (t >= from && t < from + len) {
                    int q = t - from;
                    ray(a0 + m * q, 24, .5, 12);
                    if (two) ray(a0 + 180 + m * q, 24, .5, 12);
                    ray(a0 + 120 + h * q, 16, .8, 15);
                    if (q % 12 == 0) sound(ZenithSounds.TICK.get(), 4, 1);
                    if (q % 40 == 20) shock(aim, 26, .8, 9, BRASS);
                }
            }
            case "freeze" -> {
                if (t < 30) face(tp, 6);
                if (t == 18) sound(ZenithSounds.CHARGE.get(), 6, 1.2F);
                if (t == 32) {
                    sound(ZenithSounds.BELL.get(), 8, 1.2F);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, .9, 0, 0, 14);
                    fx(Fx.Kind.TINT, center(), Vec3.ZERO, .35, 0, HOUR, 86);
                }
                // Clock hands gather in the air; all of them fly at once when time goes on.
                if (t >= 32 && t < 108 && t % (two ? 2 : 3) == 0) for (LivingEntity p : prey(50)) {
                    double q = random.nextDouble() * Math.TAU, r = 7 + random.nextDouble() * 5;
                    Vec3 s = p.position().add(Math.cos(q) * r, 2 + random.nextDouble() * 5, Math.sin(q) * r), v = p.position().add(random.nextGaussian() * 1.4, .9, random.nextGaussian() * 1.4).subtract(s).normalize();
                    bolt(ZBolt.HAND, s, v.scale(.0001), null, 8).hold(118 - t + random.nextInt(two ? 22 : 8), v.scale(1.5));
                }
                if (t == 118) {
                    sound(ZenithSounds.BELL.get(), 8, .8F);
                    crush(onGround(position().add(dir(getYRot()).scale(6))), 4.5, 15, 0, 0x7a6a4a);
                }
            }
            case "gears" -> {
                if (t < 30 || t > 34 && t < 58) face(tp, 7);
                if (t == 33 || t == 61) {
                    crush(onGround(position().add(dir(getYRot()).scale(6))), 4, 14, 0, 0x7a6a4a);
                    int n = two ? 5 : 3;
                    for (int i = 0; i < n; i++) {
                        Vec3 d = dir(getYRot() + (i - (n - 1) / 2F) * (t == 33 ? 24 : 34));
                        bolt(ZBolt.GEAR, onGround(position().add(d.scale(6))), d.scale(t == 33 ? .75 : .95), null, 14);
                    }
                    sound(ZenithSounds.CLANG.get(), 4, .6F);
                }
            }
            case "sand" -> {
                if (t == 10) warn(onGround(position()), 6, 26);
                if (t == 38) {
                    fx(Fx.Kind.RING_WALL, onGround(position()), Vec3.ZERO, new Vec3(3, 30, 0), 6, 7, 0xffd98a, 66);
                    sound(ZenithSounds.GUST.get(), 7, .8F);
                    circle(position(), 6, 8, 12, 1.8, .5);
                }
                if (t >= 38 && t < 106) {
                    // Quicksand: marks that pull down for a moment, then burst.
                    if (t % (two ? 9 : 13) == 0) for (LivingEntity p : prey(50)) {
                        Vec3 g = onGround(lead(p, 8));
                        fx(Fx.Kind.GROUND, g.add(0, .08, 0), Vec3.ZERO, new Vec3(0, 6, -30), 3.4, 2, BRASS, 26);
                        fx(Fx.Kind.DUST, g, Vec3.ZERO, 3, 10, 0xd9b878, 26);
                        run(q -> {
                            for (LivingEntity e : prey(60)) if (flat(e.position().subtract(g), false).length() < 3.6) {
                                e.setDeltaMovement(e.getDeltaMovement().multiply(.72, 1, .72));
                                e.hurtMarked = true;
                            }
                            return q < 22;
                        });
                        after(24, () -> {
                            circle(g, 3.2, 5, 14, .2, .8);
                            fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 1.6, 7, 0xffd98a, 20);
                            soundAt(g, ZenithSounds.IMPACT.get(), 1.6F, 1.5F);
                        });
                    }
                }
            }
            case "blink" -> {
                if (t == 10) {
                    fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, HOUR, 20);
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 50, 1, HOUR, 26);
                    Vec3 s = target == null ? position() : tp.add(dir(target.getYRot() + 180 + (random.nextInt(3) - 1) * 60).scale(6)), g = onGround(s);
                    if (Math.abs(g.y - getY()) < 6) teleportTo(g.x, g.y, g.z);
                    setYRot(yawTo(tp));
                    yRotO = getYRot();
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 50, 1, HOUR, 26);
                    sound(ZenithSounds.TICK.get(), 5, .6F);
                    fx(Fx.Kind.WARN_CONE, onGround(position()).add(0, .1, 0), dir(getYRot()), 10, 75, 0xff3b4b, 18);
                }
                if (t > 10 && t < 20) face(tp, 6);
                if (t == 28) cut(10, 75, 18, 0);
                if (t == 40 && two && random.nextInt(3) > 0) begin("blink");
            }
            case "rewind" -> rewind(t);
            case "ascend" -> {
                if (t == 22) {
                    sound(ZenithSounds.CHARGE.get(), 8, .7F);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, new Vec3(0, -8, -96), 26, 2, HOUR, 100);
                }
                if (t < 66 && t % 4 == 0) sound(ZenithSounds.TICK.get(), 4, 1 + t * .01F);
                if (t == 68) {
                    sound(ZenithSounds.BELL.get(), 12, .5F);
                    sound(ZenithSounds.KRONVAEL_VOICE.get(), 12, .8F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 30, 0, BRASS, 26);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xffe8b8, 16);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.6, 0, 0, 24);
                    circle(position(), 11, 9, 9, 2.2, .7);
                    shake(1.7, 90, 32);
                }
            }
            case "stagger" -> {
                if (t == 0) {
                    dropGlasses();
                    sound(ZenithSounds.KRONVAEL_VOICE.get(), 7, 1.3F);
                    sound(ZenithSounds.BELL.get(), 7, .5F);
                }
            }
            case "death" -> {
                if (t == 2) {
                    dropGlasses();
                    sound(ZenithSounds.KRONVAEL_VOICE.get(), 10, .7F);
                }
                if (t % Math.max(4, 16 - t / 12) == 0) sound(ZenithSounds.TICK.get(), 4, Math.max(.5F, 1.2F - t * .004F));
                if (t % 12 == 0) fx(Fx.Kind.BURST, center().add(random.nextGaussian(), random.nextGaussian() * 2, random.nextGaussian()), Vec3.ZERO, 24, .9, BRASS, 34);
                if (t == 160) sound(ZenithSounds.BELL.get(), 12, .4F);
            }
            default -> {}
        }
    }

    private void ray(float yaw, double len, double r, float dmg) {
        Vec3 d = dir(yaw), o = aim.add(0, .8, 0);
        beam(o.add(d.scale(1.5)), o.add(d.scale(len)), r * .7, dmg);
    }

    private void rewind(int t) {
        if (t == 0) {
            quarter = Math.min(quarter - 1, (int) Math.ceil(getHealth() / getMaxHealth() * 4) - 1);
            glasses.clear();
        }
        if (t == 14) {
            sound(ZenithSounds.KRONVAEL_VOICE.get(), 9, .7F);
            sound(ZenithSounds.BELL.get(), 9, .7F);
            Vec3 c = onGround(home());
            float off = random.nextFloat() * 360;
            for (int i = 0; i < 3; i++) {
                Vec3 g = onGround(c.add(dir(off + i * 120).scale(13)));
                glasses.add(prop(ZProp.HOURGLASS, g, 16 + 9 * Math.min(8, fighters.size())));
                fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1, 0, BRASS, 40);
                fx(Fx.Kind.CRACK, g.add(0, .06, 0), Vec3.ZERO, 4, 0, BRASS, 80);
            }
        }
        if (t == 24) {
            fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, new Vec3(0, -4, -48), 22, 2, HOUR, 176);
            fx(Fx.Kind.TINT, center(), Vec3.ZERO, .3, 0, BRASS, 176);
        }
        if (t > 14 && t < 196) {
            if (t % 20 == 0) {
                sound(ZenithSounds.TICK.get(), 5, .8F + t * .003F);
                for (ZProp g : glasses) if (!g.isRemoved()) fx(Fx.Kind.LINK, center(), g.position().add(0, 2.4, 0), .26, g.getId(), BRASS, 21);
            }
            // He is not idle while the sand runs.
            if (t % (phase() >= 2 ? 26 : 36) == 0) for (LivingEntity p : prey(50)) for (int i = 0; i < 3; i++) {
                Vec3 s = p.position().add(random.nextGaussian() * 6, 7, random.nextGaussian() * 6), v = p.position().add(0, .9, 0).subtract(s).normalize();
                bolt(ZBolt.HAND, s, v.scale(.0001), null, 8).hold(24 + i * 5, v.scale(1.4));
            }
            if (t % 60 == 30) shock(onGround(position()), 30, .8, 9, BRASS);
        }
        if (t == 206) {
            glasses.removeIf(net.minecraft.world.entity.Entity::isRemoved);
            if (glasses.isEmpty()) return;
            float back = .09F * glasses.size();
            heal(getMaxHealth() * back);
            dropGlasses();
            sound(ZenithSounds.BELL.get(), 12, .5F);
            sound(ZenithSounds.SHATTER.get(), 6, .6F);
            fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 34, 0, HOUR, 26);
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xc8f0ff, 16);
            fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.6, 0, 0, 26);
            shock(onGround(position()), 40, 1.2, 14, HOUR);
        }
    }

    private void dropGlasses() {
        for (ZProp g : glasses) if (!g.isRemoved()) g.discard();
        glasses.clear();
    }

    @Override
    protected void propBroken(ZProp p) {
        glasses.remove(p);
        if (glasses.isEmpty() && "rewind".equals(attack)) {
            fx(Fx.Kind.BURST, center(), Vec3.ZERO, 100, 1.6, BRASS, 44);
            addPosture(1);
        }
    }

    @Override
    protected void onReset() {
        quarter = 3;
        dropGlasses();
    }

    @Override
    protected void onPhase(int phase) {}
}
