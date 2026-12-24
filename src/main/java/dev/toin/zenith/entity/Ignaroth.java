package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ignaroth, the Living Forge: red-hot iron cannot be cut. Cool it on the vents, with snow or water, and the furnace doors fall open. */
public class Ignaroth extends ZBoss {
    public static final int EMBER = 0xff7a1e, STEAM = 0xe8f6ff;
    private Vec3 aim = Vec3.ZERO;
    private int nextVent = 120, vent = -1, ventAge;

    public Ignaroth(EntityType<? extends Ignaroth> type, Level level) {
        super(type, level, Rig.of("ignaroth"));
        if (!level.isClientSide) scaleHealth(480);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 480).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 2).add(Attributes.FOLLOW_RANGE, 96).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    @Override
    protected String damageType() {
        return "forge";
    }

    @Override
    protected float maxPosture() {
        return 0;
    }

    @Override
    public int color() {
        return EMBER;
    }

    @Override
    public int postureColor() {
        return 0x9fe4ff;
    }

    @Override
    public Vec3 center() {
        return position().add(0, 6, 0);
    }

    // ---- heat ----
    @Override
    public boolean isSensitiveToWater() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (dormant() || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        if (!level().isClientSide && !rising()) {
            if (src.is(DamageTypeTags.IS_DROWNING)) quench(.012F, false);
            else if (src.getDirectEntity() instanceof Snowball) quench(.05F, true);
            else if (src.getDirectEntity() instanceof ThrownPotion) quench(.14F, true);
        }
        if (src.is(DamageTypeTags.IS_FIRE)) return false;
        boolean open = "stagger".equals(attack);
        if (!open && !dying && amount > 1 && !level().isClientSide) {
            soundAt(center(), ZenithSounds.CLANG.get(), 1.4F, .7F);
            fx(Fx.Kind.BURST, center(), Vec3.ZERO, 6, .5, EMBER, 12);
        }
        return super.hurt(src, open ? amount : amount * .16F);
    }

    private void quench(float v, boolean show) {
        if ("stagger".equals(attack) || "ascend".equals(attack) || dying) return;
        if (show) {
            fx(Fx.Kind.DUST, center(), Vec3.ZERO, 3, 18, STEAM, 36);
            sound(ZenithSounds.HISS.get(), 3, 1.2F);
        }
        addPosture(v);
    }

    private Vec3 ventAt(int i) {
        double q = Math.PI / 4 + i * Math.PI / 2;
        return onGround(home().add(Math.cos(q) * 12, 1, Math.sin(q) * 12));
    }

    /** Vents of cold water open one after the other around the arena. */
    private void vents() {
        if (dying || rising()) return;
        if (vent < 0) {
            if (--nextVent > 0) return;
            LivingEntity t = getTarget();
            // The vent closest to the prey: he follows them anyway.
            int best = 0;
            for (int i = 1; i < 4; i++) if (t != null && ventAt(i).distanceToSqr(t.position()) < ventAt(best).distanceToSqr(t.position())) best = i;
            vent = random.nextInt(3) == 0 ? random.nextInt(4) : best;
            ventAge = 0;
        }
        Vec3 g = ventAt(vent);
        if (ventAge == 0) {
            fx(Fx.Kind.GROUND, g.add(0, .09, 0), Vec3.ZERO, 4.4, 0, 0x7fe0ff, 96);
            soundAt(g, ZenithSounds.HISS.get(), 4, .8F);
        }
        if (ventAge < 66 && ventAge % 6 == 0) fx(Fx.Kind.DUST, g, Vec3.ZERO, 2.4, 6, STEAM, 30);
        if (ventAge == 66) {
            fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 3.4, 16, 0x9fe8ff, 34);
            fx(Fx.Kind.DUST, g, Vec3.ZERO, 6, 50, STEAM, 50);
            fx(Fx.Kind.SHAKE, g, Vec3.ZERO, .8, 40, 0, 16);
            soundAt(g, ZenithSounds.SPLASH.get(), 6, .9F);
            soundAt(g, ZenithSounds.HISS.get(), 5, 1);
        }
        if (ventAge >= 66 && ventAge < 94) {
            for (LivingEntity p : prey(60)) if (flat(p.position().subtract(g), false).lengthSqr() < 3.4 * 3.4 && p.getY() < g.y + 12) {
                p.setDeltaMovement(p.getDeltaMovement().x, .95, p.getDeltaMovement().z);
                p.hurtMarked = true;
                p.clearFire();
                p.fallDistance = 0;
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 40, 0, false, false));
            }
            if (Math.sqrt(horizontal(g)) < 6) quench(.034F, ventAge % 7 == 0);
        }
        if (++ventAge > 96) {
            vent = -1;
            nextVent = phase() >= 2 ? 70 : 100;
        }
    }

    /** A pool of slag that keeps burning. */
    void pool(Vec3 p, double r, int life) {
        Vec3 g = onGround(p.add(0, 1, 0));
        fx(Fx.Kind.GROUND, g.add(0, .08, 0), Vec3.ZERO, r, 1, EMBER, life);
        runKeep(t -> {
            if (t % 10 == 0) for (LivingEntity e : prey(80)) if (flat(e.position().subtract(g), false).lengthSqr() < r * r * .8 && Math.abs(e.getY() - g.y) < 1 && strike(e, 5, null)) e.igniteForSeconds(3);
            return t < life - 12;
        });
    }

    @Override
    protected void customServerAiStep() {
        if (!dormant() && !isNoAi()) vents();
        super.customServerAiStep();
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        List<String> bag = new ArrayList<>();
        if (dist < 9.5) add(bag, "slam", 4);
        if (dist < 9) add(bag, "sweep", 4);
        if (dist < 10) add(bag, "stomp", 2);
        if (dist < 11) add(bag, "triple", two ? 4 : 2);
        if (dist < 16) add(bag, "breath", 3);
        if (dist > 9) add(bag, "slagball", 4);
        if (dist > 12) add(bag, "charge", 5);
        if (two) add(bag, "eruption", 3);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 5);
        double v = dist > 6 ? phase() >= 2 ? .21 : .16 : 0;
        Vec3 d = dir(getYRot()).scale(v);
        setDeltaMovement(d.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .5 : 0), d.z);
        String want = v > 0 ? "walk" : "idle";
        if (!animator.clip().equals(want)) play(want);
        if (v > 0) {
            int t = (int) animator.time(tickCount) % 44;
            if (t == 1 || t == 22) {
                fx(Fx.Kind.SHAKE, position(), Vec3.ZERO, .35, 34, 0, 8);
                fx(Fx.Kind.DUST, onGround(bone(t == 1 ? "foot_r" : "foot_l")), Vec3.ZERO, 2, 8, 0x5c4a40, 26);
                sound(ZenithSounds.FOOTSTEP.get(), 2.4F, 1.5F);
            }
        }
    }

    private void halt() {
        setDeltaMovement(getDeltaMovement().multiply(.3, 1, .3));
    }

    private void hammer(double r, float dmg, double wave) {
        Vec3 g = onGround(position().add(dir(getYRot()).scale(8.6)));
        crush(g, r, dmg, wave, 0x4a3a34);
        pool(g, r * .62, phase() >= 2 ? 130 : 90);
        for (LivingEntity e : prey(30)) if (e.position().distanceTo(g) < r + 1) e.igniteForSeconds(3);
        fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1.2, 1, EMBER, 12);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(8)) : target.position();
        boolean two = phase() >= 2;
        halt();
        switch (a) {
            case "spawn" -> {
                if (t == 4) sound(ZenithSounds.HISS.get(), 6, .6F);
                if (t < 80 && t % 10 == 0) fx(Fx.Kind.DUST, position(), Vec3.ZERO, 5, 14, 0x3a302c, 40);
                if (t == 34) fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 9, 1, EMBER, 90);
                if (t == 84) {
                    sound(ZenithSounds.IGNAROTH_VOICE.get(), 10, 1);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 18, 0, EMBER, 20);
                    fx(Fx.Kind.RING_WALL, onGround(position()), Vec3.ZERO, new Vec3(2, 20, 0), 4, 4, EMBER, 26);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.2, 0, 0, 20);
                    shake(1.4, 80, 36);
                }
            }
            case "slam" -> {
                if (t < 28) face(tp, 6);
                if (t == 12) warn(onGround(position().add(dir(getYRot()).scale(8.6))), 5.4, 24);
                if (t == 30) sound(ZenithSounds.SLASH.get(), 4, .5F);
                if (t == 36) hammer(5.6, 21, two ? 26 : 0);
            }
            case "sweep" -> {
                if (t < 24) face(tp, 6);
                if (t == 6) fx(Fx.Kind.WARN_CONE, onGround(position()).add(0, .1, 0), dir(getYRot()), 10.5, 80, 0xff3b4b, 24);
                if (t == 29 || t == 53) {
                    sound(ZenithSounds.SLASH.get(), 4, .55F);
                    fx(Fx.Kind.ARC, position().add(0, 2.4, 0), new Vec3(getYRot(), 4, t == 29 ? 0 : 180), 11, 220, EMBER, 14);
                }
                if (t == 32 || t == 55) {
                    cone(position(), getYRot(), 10.5, 90, 2, 5, 17, 1.7, .5);
                    shake(.7, 40, 10);
                }
                if (t > 36 && t < 46) face(tp, 5);
            }
            case "triple" -> {
                if (t < 22 || t > 32 && t < 46 || t > 58 && t < 82) face(tp, 7);
                if (t == 8 || t == 38 || t == 70) warn(onGround(position().add(dir(getYRot()).scale(8.6))), 5, t == 8 ? 21 : t == 38 ? 15 : 19);
                if (t == 29) hammer(5, 17, 0);
                if (t == 53) hammer(5, 17, 0);
                if (t == 89) hammer(6.4, 24, 30);
            }
            case "stomp" -> {
                if (t == 6) warn(onGround(position()), 7.5, 23);
                if (t == 29) {
                    crush(onGround(position()), 7.5, 15, 28, 0x4a3a34);
                    if (two) after(10, () -> shock(onGround(position()), 28, .85, 9, EMBER));
                }
            }
            case "breath" -> {
                if (t < 34) face(tp, 5);
                if (t == 10) sound(ZenithSounds.CHARGE.get(), 5, .8F);
                if (t == 22) fx(Fx.Kind.WARN_CONE, onGround(position()).add(0, .1, 0), dir(getYRot()), 17, 48, 0xff3b4b, 18);
                if (t == 40) {
                    sound(ZenithSounds.FIRE.get(), 8, .7F);
                    aim = dir(getYRot());
                }
                if (t >= 40 && t < 104) {
                    float y = getYRot() - 34 + 68 * (t - 40) / 64F;
                    Vec3 d = dir(y), m = bone("core");
                    fx(Fx.Kind.FLAMES, m.add(d.scale(1.4)), d.add(0, -.13, 0), 1.35, 0, t % 3 == 0 ? 0xffb347 : EMBER, 22);
                    if (t % 4 == 0) fx(Fx.Kind.CRACK, onGround(position().add(d.scale(6 + random.nextInt(8)))).add(0, .06, 0), Vec3.ZERO, 2.4, 0, EMBER, 40);
                    if (t % 5 == 0) for (LivingEntity e : prey(20)) {
                        Vec3 r = flat(e.position().subtract(position()), false);
                        if (r.length() < 16 && r.normalize().dot(d) > .93 && strike(e, 8, d.scale(.3))) e.igniteForSeconds(4);
                    }
                    if (two && t % 14 == 0) pool(position().add(d.scale(11)), 2.4, 90);
                }
            }
            case "slagball" -> {
                face(tp, 6);
                if (t == 34 || t == 52 || t == 70) {
                    Vec3 s = bone("hand_l").add(0, 1, 0);
                    int n = two ? 3 : 1;
                    for (int i = 0; i < n; i++) {
                        Vec3 g = onGround((target == null ? tp : lead(target, 14)).add(dir(getYRot() + 90).scale((i - (n - 1) / 2.0) * 6)));
                        double T = Math.max(18, s.distanceTo(g) / 1.15);
                        bolt(ZBolt.SLAG, s, lob(s, g, T, .04), null, 13);
                        warn(g, 3, (int) T);
                    }
                    sound(ZenithSounds.SLASH.get(), 4, .7F);
                }
            }
            case "charge" -> {
                if (t < 22) face(tp, 7);
                if (t == 8) {
                    sound(ZenithSounds.IGNAROTH_VOICE.get(), 6, 1.3F);
                    warnLine(onGround(position()), onGround(position().add(dir(getYRot()).scale(26))), 3, 18);
                }
                if (t >= 28 && t < 54) {
                    Vec3 d = dir(getYRot()).scale(.95);
                    setDeltaMovement(d.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .6 : 0), d.z);
                    face(tp, 1.2F);
                    cone(position(), getYRot(), 4.6, 180, 2, 6, 17, 1.8, .7);
                    if (t % 4 == 0) {
                        fx(Fx.Kind.DUST, onGround(position()), Vec3.ZERO, 4, 12, 0x5c4a40, 30);
                        shake(.5, 40, 6);
                        if (two) pool(position(), 2.2, 80);
                    }
                    if (Math.sqrt(horizontal(tp)) < 7 && t < 52) attackTick = Math.max(attackTick, 50);
                }
                if (t == 56) hammer(6, 21, 24);
            }
            case "eruption" -> {
                if (t == 14) warn(onGround(position().add(dir(getYRot()).scale(8.6))), 5, 21);
                if (t == 35) {
                    hammer(5, 20, 0);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .07, 0), Vec3.ZERO, 22, 1, EMBER, 20);
                    sound(ZenithSounds.RUMBLE.get(), 8, 1.1F);
                }
                // Fissures run outwards, first straight, then between the first ones.
                for (int ring = 1; ring <= 7; ring++) if (t == 40 + ring * 6 || t == 78 + ring * 5) {
                    int n = 8;
                    double off = t < 80 ? 0 : Math.PI / n;
                    for (int i = 0; i < n; i++) {
                        double q = off + i * Math.TAU / n;
                        Vec3 g = position().add(Math.cos(q) * ring * 3.4, 0, Math.sin(q) * ring * 3.4);
                        fissure(g, 16);
                    }
                }
                if (t > 40 && t < 112 && t % 9 == 0) shake(.6, 70, 9);
                if (t == 120) {
                    sound(ZenithSounds.IGNAROTH_VOICE.get(), 9, .9F);
                    shock(onGround(position()), 34, 1.1, 12, EMBER);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 16, 0, EMBER, 18);
                    for (LivingEntity p : prey(50)) for (int i = 0; i < 3; i++) meteor(p.position().add(random.nextGaussian() * 5, 0, random.nextGaussian() * 5), 24 + i * 5, 3, 12, .9);
                }
            }
            case "stagger" -> {
                if (t == 2) {
                    sound(ZenithSounds.HISS.get(), 8, .7F);
                    for (int i = 0; i < 3; i++) fx(Fx.Kind.DUST, center().add(0, -2 + i * 2, 0), Vec3.ZERO, 6, 40, STEAM, 60);
                }
                if (t > 16 && t % 12 == 0) fx(Fx.Kind.DUST, center(), Vec3.ZERO, 3, 8, STEAM, 40);
            }
            case "ascend" -> {
                if (t == 22) {
                    fx(Fx.Kind.SUN, center(), Vec3.ZERO, 5, 0, EMBER, 46);
                    sound(ZenithSounds.CHARGE.get(), 8, .6F);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .07, 0), Vec3.ZERO, 16, 1, EMBER, 90);
                }
                if (t == 68) {
                    sound(ZenithSounds.IGNAROTH_VOICE.get(), 12, .75F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 26, 0, EMBER, 24);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xffe0b0, 18);
                    fx(Fx.Kind.RING_WALL, onGround(position()), Vec3.ZERO, new Vec3(2, 30, 0), 5, 6, EMBER, 30);
                    circle(position(), 10, 8, 9, 2.2, .8);
                    shake(1.9, 90, 34);
                    for (int i = 0; i < 6; i++) pool(position().add(Math.cos(i * Math.TAU / 6) * 13, 0, Math.sin(i * Math.TAU / 6) * 13), 3, 160);
                }
            }
            case "death" -> {
                if (t == 4) sound(ZenithSounds.IGNAROTH_VOICE.get(), 10, .6F);
                if (t % 7 == 0) fx(Fx.Kind.BURST, center().add(random.nextGaussian() * 2, random.nextGaussian() * 2, random.nextGaussian() * 2), Vec3.ZERO, 26, 1.1, EMBER, 36);
                if (t % 10 == 0) fx(Fx.Kind.DUST, center(), Vec3.ZERO, 5, 14, STEAM, 50);
                if (t == 130) crush(onGround(position().add(dir(getYRot()).scale(3))), 5, 0, 0, 0x4a3a34);
            }
            default -> {}
        }
    }

    private void fissure(Vec3 at, int delay) {
        Vec3 g = onGround(at.add(0, 1, 0));
        warn(g, 1.8, delay);
        after(delay, () -> {
            for (LivingEntity e : prey(50)) if (flat(e.position().subtract(g), false).lengthSqr() < 1.9 * 1.9 && Math.abs(e.getY() - g.y) < 5 && strike(e, 13, new Vec3(0, .7, 0))) e.igniteForSeconds(4);
            fx(Fx.Kind.FLAMES, g, new Vec3(0, 1, 0), 1.6, 0, EMBER, 22);
            fx(Fx.Kind.CRACK, g.add(0, .06, 0), Vec3.ZERO, 3, 0, EMBER, 60);
            if (random.nextInt(3) == 0) soundAt(g, ZenithSounds.FIRE.get(), 2, 1.2F);
        });
    }

    @Override
    protected void onPhase(int phase) {}
}
