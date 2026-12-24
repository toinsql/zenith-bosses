package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Zephyra, Empress of the Storm: out of reach, wrapped in wind. Strike her own thunder back at her until she falls. */
public class Zephyra extends PartedBoss {
    public static final int SKY = 0x7fd4ff;
    private static final double HOVER = 5.5;
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO;
    private double lift = HOVER, spin;

    public Zephyra(EntityType<? extends Zephyra> type, Level level) {
        super(type, level, Rig.of("zephyra"), new Spec("chest", 0, .3F, 0, 2, 2.4F), new Spec("head", 0, .5F, 0, 1.3F, 1.5F), new Spec("cyc2", 0, -.6F, 0, 2.2F, 3.4F));
        setNoGravity(true);
        noPhysics = true;
        if (!level.isClientSide) scaleHealth(400);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 110);
    }

    @Override
    protected float factor(BossPart p, DamageSource s) {
        if ("stagger".equals(attack)) return p.index == 1 ? 1.4F : 1;
        // Someone who rode an updraft all the way up earned a real blow.
        return s.getDirectEntity() instanceof net.minecraft.world.entity.player.Player ? .7F : .14F;
    }

    @Override
    protected void orbBack(ZBolt orb) {
        LivingEntity t = getTarget();
        boolean down = "stagger".equals(attack) || "ascend".equals(attack) || dying || rising();
        int most = phase() >= 2 ? 5 : 3;
        if (!down && t != null && orb.rally < most && random.nextFloat() < .62F) {
            fx(Fx.Kind.ARC, center(), new Vec3(getYRot(), 0, random.nextInt(360)), 4, 220, SKY, 10);
            orb.serve(t);
            return;
        }
        Vec3 p = orb.position();
        orb.discard();
        if (down) return;
        fx(Fx.Kind.NOVA, p, Vec3.ZERO, 8, 0, SKY, 14);
        fx(Fx.Kind.BURST, p, Vec3.ZERO, 90, 1.5, 0xffffff, 36);
        fx(Fx.Kind.FLASH, p, Vec3.ZERO, .25, 0, SKY, 9);
        shake(1, 60, 16);
        soundAt(p, ZenithSounds.THUNDER.get(), 7, .9F);
        float hp = getMaxHealth() * .025F;
        setHealth(Math.max(1, getHealth() - hp));
        addPosture(phase() >= 2 ? .27F : .36F);
    }

    @Override
    protected String damageType() {
        return "storm";
    }

    @Override
    protected float maxPosture() {
        return 0;
    }

    @Override
    public int color() {
        return SKY;
    }

    @Override
    public int postureColor() {
        return 0xe8f8ff;
    }

    @Override
    public void travel(Vec3 v) {}

    @Override
    public Vec3 center() {
        return position().add(0, 4.8, 0);
    }

    private void glide(Vec3 want, double speed, double height) {
        Vec3 d = flat(want.subtract(position()), false);
        if (d.length() > speed) d = d.normalize().scale(speed);
        lift += Math.clamp(height - lift, -.34, .22);
        double x = getX() + d.x, z = getZ() + d.z;
        double y = Math.max(ground(x, z, home().y + 6), home().y - 2) + lift;
        setPos(x, getY() + Math.clamp(y - getY(), -1.2, .8), z);
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        List<String> bag = new ArrayList<>();
        add(bag, "orb", 6);
        add(bag, "dive", 3);
        add(bag, "javelin", 3);
        add(bag, "lightning", 2);
        add(bag, "gust", dist < 16 ? 3 : 1);
        add(bag, "cyclone", 2);
        if (two) add(bag, "eye", 2);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 8);
        Vec3 off = flat(position().subtract(target.position())).yRot((float) (.5 * Math.sin(tickCount * .013)));
        glide(target.position().add(off.scale(11)), .36, HOVER);
        String want = dist > 17 ? "walk" : "idle";
        if (!animator.clip().equals(want) && animator.time(tickCount) > 16) play(want);
    }

    private void throwOrb(LivingEntity target, double side) {
        Vec3 s = at("hand_l", 0, -.6, .6);
        bolt(ZBolt.STORM, s, dir(getYRot() + (float) side).scale(.4), target, 14);
        fx(Fx.Kind.BURST, s, Vec3.ZERO, 16, .7, SKY, 16);
        sound(ZenithSounds.GUST.get(), 5, 1.3F);
    }

    /** Whirlwinds that carry players up to her. */
    private void updraft(Vec3 at, int life) {
        Vec3 g = onGround(at);
        fx(Fx.Kind.TORNADO, g, Vec3.ZERO, new Vec3(1, 0, 0), 1.7, 9, 0xdff4ff, life);
        fx(Fx.Kind.GROUND, g.add(0, .08, 0), Vec3.ZERO, 2.2, 5, 0xbfeaff, life);
        runKeep(t -> {
            for (LivingEntity p : prey(60)) if (flat(p.position().subtract(g), false).lengthSqr() < 1.9 * 1.9 && p.getY() < g.y + 7) {
                p.setDeltaMovement(p.getDeltaMovement().x * .8, .85, p.getDeltaMovement().z * .8);
                p.hurtMarked = true;
                p.fallDistance = 0;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, false, false));
            }
            return t < life;
        });
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(12)) : target.position();
        boolean two = phase() >= 2;
        if (!a.equals("dive") && !a.equals("stagger") && !a.equals("death") && !a.equals("eye") && !a.equals("cyclone")) glide(position(), 0, HOVER);
        switch (a) {
            case "spawn" -> {
                lift = HOVER;
                if (t == 2) {
                    fx(Fx.Kind.TORNADO, onGround(position()), Vec3.ZERO, new Vec3(1, 0, 0), 5, 26, 0xdff4ff, 74);
                    sound(ZenithSounds.GUST.get(), 9, .7F);
                }
                if (t > 10 && t < 60 && t % 12 == 0) lightning(home().add(random.nextGaussian() * 12, 0, random.nextGaussian() * 12), 10, 2, 0);
                if (t == 62) {
                    sound(ZenithSounds.ZEPHYRA_VOICE.get(), 9, 1);
                    sound(ZenithSounds.THUNDER.get(), 9, .8F);
                    fx(Fx.Kind.BOLT, center().add(0, 46, 0), center(), 1.2, 6, SKY, 14);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 20, 0, SKY, 20);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xe8f8ff, 12);
                    shake(1.2, 90, 26);
                }
            }
            case "orb" -> {
                face(tp, 9);
                if (t == 6) sound(ZenithSounds.CHARGE.get(), 4, 1.5F);
                if (t == 33) throwOrb(target, 0);
                if (two && t == 44) throwOrb(target, 40);
                if (t == 50 && random.nextInt(2) == 0) updraft(home().add(random.nextGaussian() * 8, 0, random.nextGaussian() * 8), 160);
            }
            case "dive" -> {
                if (t < 30) {
                    face(tp, 9);
                    glide(tp.add(flat(position().subtract(tp)).scale(17)), .7, 8);
                }
                if (t == 22) {
                    from = onGround(position());
                    aim = onGround(position().add(dir(getYRot()).scale(36)));
                    warnLine(from, aim, 3, 15);
                    sound(ZenithSounds.ZEPHYRA_VOICE.get(), 6, 1.3F);
                }
                if (t >= 37 && t < 51) {
                    double k = (t + 1 - 37) / 14.0;
                    Vec3 p = from.lerp(aim, k);
                    lift = Math.max(.4, 8 * Math.pow(Math.abs(k * 2 - 1), 1.6));
                    setPos(p.x, onGround(p.add(0, 2, 0)).y + lift - 1.6, p.z);
                    if (lift < 5) {
                        circle(new Vec3(p.x, getY() + 1, p.z), 4.2, 5, 18, 1.4, .8);
                        fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, SKY, 14);
                        fx(Fx.Kind.DUST, onGround(p), Vec3.ZERO, 4, 10, 0xc8dbe6, 26);
                    }
                }
                if (t == 51) {
                    if (two) for (int i = 1; i < 6; i++) lightning(from.lerp(aim, i / 6.0), 10 + i * 3, 3, 12);
                    sound(ZenithSounds.GUST.get(), 6, 1);
                }
                if (t > 51) glide(position(), 0, HOVER);
                if (t == 74 && two && random.nextInt(2) == 0) begin("dive");
            }
            case "javelin" -> {
                face(tp, 9);
                if (t == 22 || t == 46 || t == 70) {
                    Vec3 g = onGround(target == null ? tp : lead(target, 5)), s = at("spear", 0, 0, 4);
                    int col = SKY;
                    fx(Fx.Kind.BOLT, s, g, .5, 2, SKY, 8);
                    crush(g, 2.8, 14, 0, 0x9fb0ba);
                    soundAt(g, ZenithSounds.THUNDER.get(), 4, 1.2F);
                    // The spear stays in the ground and calls the sky down around it.
                    for (int i = 0; i < (two ? 6 : 4); i++) {
                        double q = i * Math.TAU / (two ? 6 : 4) + t;
                        lightning(g.add(Math.cos(q) * 5, 0, Math.sin(q) * 5), 16 + (two ? i * 2 : 0), 2.4, 11);
                    }
                }
                if (t == 12 || t == 36 || t == 60) {
                    Vec3 g = onGround(target == null ? tp : lead(target, 8));
                    warn(g, 2.8, 10);
                }
            }
            case "lightning" -> {
                if (t == 16) {
                    fx(Fx.Kind.SEAL, position().add(0, 16, 0), new Vec3(0, 1, 0), 16, 0, SKY, 92);
                    sound(ZenithSounds.CHARGE.get(), 6, 1);
                }
                if (t >= 22 && t < 100 && t % (two ? 4 : 6) == 0) for (LivingEntity p : prey(60)) lightning(random.nextInt(3) == 0 ? lead(p, 12) : p.position().add(random.nextGaussian() * 6, 0, random.nextGaussian() * 6), 18, 2.6, 12);
                if (t == 60) {
                    double q0 = random.nextDouble() * Math.TAU;
                    for (int r = 1; r <= 7; r++) for (int i = 0; i < 3; i++) {
                        double q = q0 + i * Math.TAU / 3;
                        lightning(home().add(Math.cos(q) * r * 3.6, 0, Math.sin(q) * r * 3.6), 16 + r * 3, 2.4, 12);
                    }
                }
            }
            case "gust" -> {
                if (t < 30) face(tp, 8);
                if (t == 12) fx(Fx.Kind.WARN_CONE, onGround(position()).add(0, .1, 0), dir(getYRot()), 26, 40, 0xff3b4b, 24);
                if (t == 36) {
                    sound(ZenithSounds.GUST.get(), 9, .8F);
                    cone(new Vec3(getX(), onGround(position()).y, getZ()), getYRot(), 26, 42, 3, 9, 12, 2.6, .8);
                    for (int i = -1; i <= 1; i++) fx(Fx.Kind.TORNADO, onGround(position()), dir(getYRot() + i * 26).scale(.9), new Vec3(1, 0, 0), 2.4, 9, 0xe6f6ff, 30);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1, 0, 0, 16);
                    shake(.8, 60, 14);
                }
                if (t == 60 && two) throwOrb(target, 0);
            }
            case "cyclone" -> {
                if (t == 14) {
                    warn(onGround(position()), 6, 16);
                    sound(ZenithSounds.GUST.get(), 9, .6F);
                }
                if (t == 28) fx(Fx.Kind.TORNADO, onGround(position()), Vec3.ZERO, new Vec3(1, 1, 0), 6, 17, 0xcfe6f2, 102);
                if (t >= 28 && t < 128) {
                    glide(tp, two ? .26 : .20, 2.2);
                    Vec3 g = onGround(position());
                    for (LivingEntity p : prey(24)) {
                        Vec3 f = flat(g.subtract(p.position()));
                        double d = Math.sqrt(horizontal(p.position())), k = .075 * Math.max(0, 1 - d / 24);
                        p.setDeltaMovement(p.getDeltaMovement().add(f.scale(k)).add(new Vec3(-f.z, 0, f.x).scale(k)));
                        p.hurtMarked = true;
                    }
                    if (t % 8 == 0) circle(g, 5.4, 12, 9, 1.5, 1.05);
                    if (t % (two ? 14 : 22) == 0) for (LivingEntity p : prey(40)) lightning(lead(p, 8), 16, 2.4, 10);
                } else glide(position(), 0, HOVER);
            }
            case "eye" -> eye(t, tp, target);
            case "ascend" -> {
                if (t == 6) sound(ZenithSounds.CHARGE.get(), 8, .7F);
                if (t < 60 && t % 10 == 0) fx(Fx.Kind.BOLT, center().add(random.nextGaussian() * 14, 40, random.nextGaussian() * 14), center(), .7, 4, SKY, 8);
                if (t == 62) {
                    sound(ZenithSounds.ZEPHYRA_VOICE.get(), 12, .8F);
                    sound(ZenithSounds.THUNDER.get(), 12, .7F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 32, 0, SKY, 26);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .7, 0, 0xe8f8ff, 18);
                    for (int i = 0; i < 6; i++) lightning(home().add(Math.cos(i * Math.TAU / 6) * 15, 0, Math.sin(i * Math.TAU / 6) * 15), 6 + i * 4, 3, 10);
                    shake(1.8, 100, 34);
                }
            }
            case "stagger" -> {
                if (t == 0) sound(ZenithSounds.ZEPHYRA_VOICE.get(), 8, 1.4F);
                double y = onGround(position().add(0, 2, 0)).y;
                lift = Math.max(t < 190 ? 0 : (t - 190) * .16, lift - .55);
                setPos(getX(), y + lift, getZ());
                if (t == 14) {
                    crush(onGround(position()), 5, 0, 0, 0x9fb0ba);
                }
            }
            case "death" -> {
                if (t < 100) {
                    lift = Math.max(0, lift - .4);
                    setPos(getX(), onGround(position().add(0, 2, 0)).y + lift, getZ());
                }
                if (t == 4) sound(ZenithSounds.ZEPHYRA_VOICE.get(), 10, .7F);
                if (t % 9 == 0) fx(Fx.Kind.BOLT, center().add(random.nextGaussian() * 16, 40, random.nextGaussian() * 16), center(), .5, 4, SKY, 8);
                if (t == 140) fx(Fx.Kind.TORNADO, onGround(position()), Vec3.ZERO, new Vec3(1, 0, 0), 5, 30, 0xdff4ff, 40);
            }
            default -> {}
        }
    }

    /** The eye of the storm: the wall closes in and the calm middle wanders. */
    private void eye(int t, Vec3 tp, LivingEntity target) {
        if (t == 0) {
            aim = onGround(home());
            spin = random.nextDouble() * Math.TAU;
        }
        glide(home(), .5, t < 184 ? 13 : HOVER);
        if (t == 16) {
            fx(Fx.Kind.RING_WALL, aim, Vec3.ZERO, new Vec3(1, 9, 0), 30, 18, 0xcfe6f2, 168);
            sound(ZenithSounds.GUST.get(), 12, .5F);
        }
        if (t > 30 && t < 184) {
            double k = (t - 16) / 168.0, r = 30 - 21 * k;
            if (t % 6 == 0) for (LivingEntity p : prey(60)) {
                Vec3 d = flat(p.position().subtract(aim), false);
                if (d.length() > r - .5) strike(p, 8, d.normalize().scale(-1.1).add(0, .5, 0));
            }
            if (t % 7 == 0) {
                double q = random.nextDouble() * Math.TAU, d = Math.sqrt(random.nextDouble()) * r;
                lightning(aim.add(Math.cos(q) * d, 0, Math.sin(q) * d), 20, 2.6, 12);
            }
            if (t % 20 == 0) for (LivingEntity p : prey(60)) lightning(p.position(), 20, 2.4, 12);
            if (t == 70 || t == 130) throwOrb(target, 0);
        }
        if (t == 172) warn(aim, 7, 22);
        if (t == 196) {
            fx(Fx.Kind.BOLT, center(), aim, 1.4, 8, SKY, 14);
            crush(aim, 7, 26, 32, 0x9fb0ba);
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .6, 0, 0xe8f8ff, 14);
            sound(ZenithSounds.THUNDER.get(), 12, .7F);
        }
    }

    @Override
    protected void onPhase(int phase) {}

    @Override
    protected void endAttack() {
        super.endAttack();
    }
}
