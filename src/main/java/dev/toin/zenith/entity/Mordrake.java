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

/** Captain Mordrake: blades pass through a ghost. The lanterns of his fallen crew make him flesh again. */
public class Mordrake extends ZBoss {
    public static final int GHOST = 0x3dffb4;
    private static final int SOLID = 1;
    private static final double LIGHT = 6.2;
    private ZProp ship;
    private double course;
    private final List<Lamp> lamps = new ArrayList<>();
    private final List<Minion> crew = new ArrayList<>();
    private Vec3 aim = Vec3.ZERO;
    private int broadside = 200;

    private record Lamp(Vec3 at, int until) {}

    public Mordrake(EntityType<? extends Mordrake> type, Level level) {
        super(type, level, Rig.of("mordrake"));
        if (!level.isClientSide) scaleHealth(420);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.2).add(Attributes.FOLLOW_RANGE, 96).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    public boolean solid() {
        return (flags() & SOLID) != 0;
    }

    @Override
    protected String damageType() {
        return "ghost";
    }

    @Override
    protected float maxPosture() {
        return 95;
    }

    @Override
    public int color() {
        return GHOST;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (dormant() || solid() || "stagger".equals(attack)) return super.hurt(s, amount * 1.25F);
        if (!level().isClientSide && s.getEntity() instanceof LivingEntity && !rising() && !dying) {
            fx(Fx.Kind.BURST, center(), Vec3.ZERO, 8, .5, GHOST, 16);
            sound(ZenithSounds.GUST.get(), 1, 1.7F);
        }
        return super.hurt(s, amount * .1F);
    }

    @Override
    protected void addPosture(float v) {
        if (solid()) super.addPosture(v);
    }

    @Override
    protected void minionFell(Minion m, DamageSource s) {
        lantern(m.position());
    }

    private void lantern(Vec3 at) {
        Vec3 g = onGround(at);
        lamps.add(new Lamp(g, tickCount + 320));
        fx(Fx.Kind.GROUND, g.add(0, .08, 0), Vec3.ZERO, LIGHT, 5, 0xffd27a, 320);
        fx(Fx.Kind.PILLAR, g, Vec3.ZERO, .5, 0, 0xffd27a, 40);
        fx(Fx.Kind.BURST, g.add(0, 1, 0), Vec3.ZERO, 40, .9, 0xffd27a, 34);
        soundAt(g, ZenithSounds.BELL.get(), 3, 1.7F);
    }

    @Override
    protected void customServerAiStep() {
        if (!dormant() && !isNoAi()) {
            lamps.removeIf(l -> tickCount > l.until);
            crew.removeIf(m -> m.isRemoved() || !m.isAlive());
            boolean lit = false;
            for (Lamp l : lamps) if (horizontal(l.at) < LIGHT * LIGHT && Math.abs(getY() - l.at.y) < 4) lit = true;
            if (lit != solid()) {
                flag(SOLID, lit);
                fx(Fx.Kind.BURST, center(), Vec3.ZERO, 40, .9, lit ? 0xffd27a : GHOST, 26);
                sound(lit ? ZenithSounds.CLANG.get() : ZenithSounds.GUST.get(), 3, 1.2F);
            }
            sail();
        }
        super.customServerAiStep();
    }

    // ---- the ship ----
    private void sail() {
        if (dying) return;
        if (ship == null || ship.isRemoved()) {
            if (attack != null && rising() && attackTick < 30) return;
            ship = prop(ZProp.SHIP, home().add(48, 0, 0), 100);
            fx(Fx.Kind.BURST, ship.position().add(0, 8, 0), Vec3.ZERO, 120, 2, GHOST, 60);
        }
        course += .0042;
        double c = Math.cos(course), s = Math.sin(course);
        // Always the starboard side towards the arena.
        ship.sail(new Vec3(home().x + c * 46, home().y + 2.5 + Math.sin(tickCount * .04) * .7, home().z + s * 46), (float) Math.toDegrees(course));
        if (!rising() && --broadside <= 0) {
            broadside = phase() >= 2 ? 170 : 260;
            for (LivingEntity p : prey(60)) volley(lead(p, 12), 3, 5);
        }
    }

    /** Cannonballs from the ship around a point. */
    private void volley(Vec3 at, int n, double spread) {
        if (ship == null) return;
        ship.play("fire");
        soundAt(ship.position(), ZenithSounds.CANNON.get(), 9, 1);
        for (int i = 0; i < n; i++) {
            Vec3 g = onGround(at.add(random.nextGaussian() * spread * .5, 0, random.nextGaussian() * spread * .5));
            Vec3 s = ship.position().add(dir(ship.getYRot()).scale((i - n / 2.0) * 3)).add(0, 4, 0);
            double T = 34 + i * 4;
            bolt(ZBolt.CANNON, s, lob(s, g, T, .04), null, 13);
            warn(g, 3.2, (int) T);
            fx(Fx.Kind.BURST, s, Vec3.ZERO, 16, .9, GHOST, 24);
        }
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        if (lamps.isEmpty() && crew.isEmpty() && !last.equals("crew")) return "crew";
        List<String> bag = new ArrayList<>();
        if (dist < 7) add(bag, "combo", 5);
        if (dist > 5 && dist < 18) add(bag, "anchor", 4);
        if (dist > 6) add(bag, "dash", 4);
        add(bag, "barrage", 2);
        add(bag, "tentacles", 3);
        if (two) add(bag, "keelhaul", 3);
        if (crew.size() < 2) add(bag, "crew", 1);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 10);
        double v = dist > 4 ? phase() >= 2 ? .27 : .22 : 0;
        Vec3 d = dir(getYRot()).scale(v);
        setDeltaMovement(d.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .42 : 0), d.z);
        String want = v > 0 ? "walk" : "idle";
        if (!animator.clip().equals(want)) play(want);
    }

    private void lunge(Vec3 tp, double most, double gap) {
        Vec3 d = dir(getYRot()).scale(Math.min(most, Math.max(.1, (Math.sqrt(horizontal(tp)) - gap) * .42)));
        setDeltaMovement(d.x, getDeltaMovement().y, d.z);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(5)) : target.position();
        boolean two = phase() >= 2;
        setDeltaMovement(getDeltaMovement().multiply(.55, 1, .55));
        switch (a) {
            case "spawn" -> {
                if (t == 2) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 8, 7, GHOST, 126);
                    sound(ZenithSounds.BELL.get(), 6, .5F);
                }
                if (t < 60 && t % 10 == 0) {
                    fx(Fx.Kind.DUST, onGround(position()), Vec3.ZERO, 4, 10, 0x4a5a50, 36);
                    shake(.3, 50, 8);
                }
                if (t == 84) {
                    sound(ZenithSounds.MORDRAKE_VOICE.get(), 10, 1);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 18, 0, GHOST, 20);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1, 0, 0, 20);
                    shake(1, 70, 24);
                    volley(home().add(dir(getYRot()).scale(-14)), 4, 6);
                }
            }
            case "combo" -> {
                if (t < 20 || t > 24 && t < 35 || t > 40 && t < 60) face(tp, 12);
                if (t == 20 || t == 35 || t == 61) lunge(tp, 1.4, 3);
                if (t == 22 || t == 37) {
                    cone(position(), getYRot(), 6, 75, 1.5, 4, 14, .7, .25);
                    fx(Fx.Kind.ARC, position().add(0, 2.3, 0), new Vec3(getYRot(), 6, t == 22 ? 6 : 174), 6, 200, GHOST, 11);
                    sound(ZenithSounds.SLASH.get(), 2.4F, .9F);
                }
                if (t == 64) {
                    crush(onGround(position().add(dir(getYRot()).scale(3.6))), 3.6, 19, two ? 16 : 0, 0x4a5a50);
                    if (two) {
                        Vec3 d = dir(getYRot());
                        for (int i = 1; i < 6; i++) spikes(position().add(d.scale(4 + i * 3)), 4 + i * 3, 1.9, 6, 11, 3);
                    }
                }
            }
            case "anchor" -> {
                if (t < 46) face(tp, 8);
                if (t > 16 && t < 46 && t % 8 == 0) {
                    sound(ZenithSounds.SLASH.get(), 2.4F, .6F);
                    fx(Fx.Kind.ARC, position().add(0, 5.4, 0), new Vec3(t * 24, 0, 0), 3.4, 330, GHOST, 9);
                }
                if (t == 40) {
                    aim = onGround(position().add(dir(getYRot()).scale(Math.min(17, Math.sqrt(horizontal(tp)) + 1.5))));
                    warnLine(onGround(position()), aim, 1.3, 10);
                    warn(aim, 3, 11);
                }
                if (t == 50) {
                    fx(Fx.Kind.CHAIN, center(), aim.add(0, .6, 0), .22, animator.rig.bone("hand_l"), GHOST, 32);
                    crush(aim, 3, 16, 0, 0x4a5a50);
                    sound(ZenithSounds.CLANG.get(), 4, .6F);
                }
                if (t == 58) {
                    // Whoever is close to the anchor is hauled in.
                    for (LivingEntity p : prey(30)) {
                        Vec3 d = aim.subtract(position());
                        double k = Math.clamp(p.position().subtract(position()).dot(d) / d.lengthSqr(), 0, 1);
                        if (p.position().subtract(position().add(d.scale(k))).horizontalDistance() < 3.4) {
                            Vec3 q = position().subtract(p.position());
                            p.setDeltaMovement(flat(q).scale(Math.min(2.6, q.length() * .2)).add(0, .35, 0));
                            p.hurtMarked = true;
                        }
                    }
                    sound(ZenithSounds.CLANG.get(), 3, 1);
                }
                if (t == 72) {
                    cone(position(), getYRot(), 6.4, 100, 1.5, 4, 16, 1.2, .4);
                    fx(Fx.Kind.ARC, position().add(0, 2.2, 0), new Vec3(getYRot(), 4, 0), 6.4, 260, GHOST, 12);
                    sound(ZenithSounds.SLASH.get(), 3, .7F);
                }
            }
            case "barrage" -> {
                if (t == 18) sound(ZenithSounds.MORDRAKE_VOICE.get(), 7, 1.1F);
                if (t >= 26 && t < 92 && t % (two ? 11 : 16) == 0) for (LivingEntity p : prey(60)) volley(lead(p, 16), two ? 4 : 3, 7);
                if (t == 96) lunge(tp, 1.5, 3);
                if (t == 98) {
                    cone(position(), getYRot(), 6, 80, 1.5, 4, 14, .7, .25);
                    fx(Fx.Kind.ARC, position().add(0, 2.3, 0), new Vec3(getYRot(), 6, 6), 6, 200, GHOST, 11);
                }
            }
            case "dash" -> {
                if (t < 18) face(tp, 12);
                if (t == 12) warnLine(onGround(position()), onGround(position().add(dir(getYRot()).scale(17))), 1.7, 12);
                if (t >= 21 && t < 30) {
                    Vec3 d = dir(getYRot()).scale(1.7);
                    setDeltaMovement(d.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .5 : 0), d.z);
                    fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, GHOST, 14);
                    circle(position(), 3, 4, 16, .6, .4);
                }
                if (t == 24) {
                    fx(Fx.Kind.ARC, position().add(0, 2.2, 0), new Vec3(getYRot(), 4, 0), 6, 240, GHOST, 12);
                    sound(ZenithSounds.SLASH.get(), 3, 1.1F);
                }
                if (t == 44 && two && !last.equals("dash") && random.nextInt(2) == 0) {
                    last = "dash";
                    begin("dash");
                }
            }
            case "crew" -> {
                if (t == 18) fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 11, 7, GHOST, 60);
                if (t == 30) {
                    sound(ZenithSounds.MORDRAKE_VOICE.get(), 8, .9F);
                    int n = Math.min(8, 3 + Math.max(0, fighters.size() - 1) + (two ? 1 : 0));
                    float off = random.nextFloat() * 360;
                    for (int i = 0; i < n; i++) {
                        Minion m = minion(0, onGround(home().add(dir(off + i * 360F / n).scale(9))));
                        if (m != null) crew.add(m);
                    }
                }
            }
            case "tentacles" -> {
                if (t == 29) {
                    crush(onGround(position().add(dir(getYRot()).scale(3))), 3, 12, 0, 0x4a5a50);
                    sound(ZenithSounds.SPLASH.get(), 6, .6F);
                }
                if (t >= 32 && t < 112 && t % (two ? 8 : 12) == 0) for (LivingEntity p : prey(50)) {
                    Vec3 c = lead(p, 10);
                    float q = random.nextFloat() * 360;
                    spikes(c, 20, 2.4, 9, 14, 3);
                    for (int i = -1; i <= 1; i += 2) spikes(c.add(dir(q).scale(i * 5.2)), 24, 2, 7, 12, 3);
                }
            }
            case "keelhaul" -> {
                // The ship itself crosses the arena.
                if (t == 24) sound(ZenithSounds.MORDRAKE_VOICE.get(), 10, .7F);
                if (t >= 30 && t < 150 && t % 14 == 0) for (LivingEntity p : prey(60)) volley(lead(p, 16), 3, 8);
                if (t == 40 || t == 80 || t == 120) {
                    float y = random.nextFloat() * 360;
                    Vec3 f = dir(y);
                    wave(new Vec3(home().x, home().y, home().z).add(f.scale(-32)), f, 30, 6, random.nextInt(24) - 12, 3.8, .95, 68, 14);
                    sound(ZenithSounds.WAVE.get(), 8, .8F);
                }
                if (t == 146) {
                    aim = onGround(tp);
                    warn(aim, 6, 14);
                }
                if (t == 156) {
                    teleportTo(aim.x, aim.y, aim.z);
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 40, 1, GHOST, 26);
                }
                if (t == 160) crush(aim, 6, 22, 28, 0x4a5a50);
            }
            case "ascend" -> {
                if (t == 22) {
                    sound(ZenithSounds.CHARGE.get(), 7, .7F);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 20, 7, GHOST, 96);
                }
                if (t == 64) {
                    sound(ZenithSounds.MORDRAKE_VOICE.get(), 12, .8F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 26, 0, GHOST, 24);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .45, 0, 0xc8ffe8, 16);
                    circle(position(), 9, 6, 9, 2, .6);
                    shake(1.5, 80, 28);
                    volley(home(), 8, 22);
                    volley(home(), 8, 22);
                }
            }
            case "stagger" -> {
                if (t == 0) sound(ZenithSounds.MORDRAKE_VOICE.get(), 7, 1.3F);
            }
            case "death" -> {
                if (t == 2) sound(ZenithSounds.MORDRAKE_VOICE.get(), 10, .7F);
                if (t % 9 == 0) fx(Fx.Kind.BURST, center().add(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()), Vec3.ZERO, 26, .9, GHOST, 40);
            }
            default -> {}
        }
    }

    @Override
    protected void onReset() {
        lamps.clear();
    }

    @Override
    protected void onPhase(int phase) {}
}
