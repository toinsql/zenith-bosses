package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import dev.toin.zenith.trial.Trial;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ismaré among the stars, as large as a mountain. The entity stands in the middle of the platform and she rises in front of it.
 * Her hands come down to crush; break the seal on both and she bows, with the last seal on her brow within reach.
 */
public class Titan extends PartedBoss {
    public static final int STAR = 0x9fb4ff, GOLD = 0xffdf9a;
    private static final int RIGHT = 1, LEFT = 2;
    public static final double FLOOR = 26;
    private final float[] hand = new float[2];
    private final List<Minion> host = new ArrayList<>();
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private float bow;
    private int fallen;

    public Titan(EntityType<? extends Titan> type, Level level) {
        super(type, level, Rig.of("titan"), new Spec("brow", 0, 0, 1, 7, 7), new Spec("head", 0, 8, 6, 20, 14), new Spec("palm_r", 0, 0, 0, 11, 6), new Spec("f10_r", 1.5F, 0, 3, 11, 4), new Spec("slv0_r", 0, 0, 0, 9, 7),
                new Spec("palm_l", 0, 0, 0, 11, 6), new Spec("f10_l", -1.5F, 0, 3, 11, 4), new Spec("slv0_l", 0, 0, 0, 9, 7));
        setNoGravity(true);
        noPhysics = true;
        if (!level.isClientSide) scaleHealth(900);
        mend();
        setPhase(4);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 900).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 160);
    }

    private void mend() {
        hand[0] = hand[1] = getMaxHealth() * .085F;
        if (!level().isClientSide) flag(RIGHT | LEFT, false);
    }

    public boolean broken(int side) {
        return (flags() & (side == 0 ? RIGHT : LEFT)) != 0;
    }

    @Override
    protected float factor(BossPart p, DamageSource s) {
        boolean down = "stagger".equals(attack);
        if (p.index < 2) {
            if (!down) return 0;
            float left = getMaxHealth() * .36F - bow;
            return left <= 0 ? .02F : p.index == 0 ? 1 : .45F;
        }
        return down ? .1F : .12F;
    }

    @Override
    public boolean hurtPart(BossPart part, DamageSource s, float amount) {
        if (level().isClientSide) return true;
        int side = part.index < 5 ? 0 : 1;
        if (part.index >= 2 && !broken(side) && !rising() && !dying && !"stagger".equals(attack)) {
            hand[side] -= Math.min(amount, getMaxHealth() * .03F);
            Vec3 c = part.position().add(0, 3, 0);
            fx(Fx.Kind.BURST, c, Vec3.ZERO, 12, .8, GOLD, 20);
            if (hand[side] <= 0) shatter(side);
        }
        float before = getHealth();
        boolean r = super.hurtPart(part, s, amount);
        if ("stagger".equals(attack)) bow += Math.max(0, before - getHealth());
        return r;
    }

    private void shatter(int side) {
        flag(side == 0 ? RIGHT : LEFT, true);
        Vec3 c = bone(side == 0 ? "seal_r" : "seal_l");
        fx(Fx.Kind.BURST, c, Vec3.ZERO, 150, 2, GOLD, 50);
        fx(Fx.Kind.NOVA, c, Vec3.ZERO, 14, 0, GOLD, 20);
        fx(Fx.Kind.FLASH, c, Vec3.ZERO, .3, 0, GOLD, 10);
        soundAt(c, ZenithSounds.SHATTER.get(), 12, .8F);
        clearLoose();
        begin(side == 0 ? "hurt_r" : "hurt_l");
    }

    @Override
    protected float hitCap() {
        return .035F;
    }

    @Override
    public float posture() {
        return Integer.bitCount(flags() & (RIGHT | LEFT)) / 2F;
    }

    @Override
    protected String damageType() {
        return "cosmos";
    }

    @Override
    protected float maxPosture() {
        return 0;
    }

    @Override
    protected int firstPhase() {
        return 4;
    }

    @Override
    protected float phaseThreshold() {
        return -1;
    }

    @Override
    public int color() {
        return STAR;
    }

    @Override
    public int postureColor() {
        return GOLD;
    }

    @Override
    public Vec3 center() {
        return position().add(0, 34, -50);
    }

    @Override
    public void travel(Vec3 v) {}

    @Override
    protected void face(Vec3 p, float max) {}

    @Override
    protected boolean turnsOnSpawn() {
        return false;
    }

    @Override
    public void tick() {
        setYRot(0);
        super.tick();
        setYRot(0);
        yBodyRot = yHeadRot = 0;
    }

    private boolean rage() {
        return getHealth() < getMaxHealth() * .5F;
    }

    @Override
    protected int restTime() {
        return rage() ? 6 + random.nextInt(10) : 16 + random.nextInt(14);
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        host.removeIf(m -> m.isRemoved() || !m.isAlive());
        if (broken(0) && broken(1)) {
            begin("stagger");
            return null;
        }
        List<String> bag = new ArrayList<>();
        // A hand that still has its seal comes down more often than not.
        if (!broken(0)) add(bag, "slam_r", 5);
        if (!broken(1)) add(bag, "slam_l", 5);
        if (!broken(0)) add(bag, "sweep_r", 2);
        if (!broken(1)) add(bag, "sweep_l", 2);
        if (!broken(0) && !broken(1)) add(bag, "clap", 2);
        add(bag, "gaze", 3);
        add(bag, "planets", 3);
        add(bag, "stars", 3);
        if (host.size() < 3) add(bag, "host", 2);
        if (rage()) add(bag, "nova", 3);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        if (!playing("idle")) play("idle");
    }

    private Vec3 floor(double x, double z) {
        return new Vec3(getX() + x, home().y, getZ() + z);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? floor(0, 0) : target.position();
        boolean two = rage();
        switch (a) {
            case "spawn" -> {
                if (t == 4) sound(ZenithSounds.RUMBLE.get(), 14, .6F);
                if (t > 20 && t < 130 && t % 14 == 0) shake(.4 + t * .004, 200, 14);
                if (t == 130) sound(ZenithSounds.CHIME.get(), 12, .5F);
                if (t == 150) {
                    sound(ZenithSounds.ISMARE_VOICE.get(), 20, .55F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 90, 0, STAR, 44);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 2.2, 0, 0, 40);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xdfe6ff, 20);
                    shake(1.8, 200, 60);
                }
            }
            case "slam_r", "slam_l" -> {
                double x = a.equals("slam_r") ? -9 : 9;
                Vec3 g = floor(x, 3);
                if (t == 18) {
                    warn(g, 10, 30);
                    sound(ZenithSounds.CHARGE.get(), 9, .6F);
                }
                if (t == 47) {
                    crush(g, 10, 27, 0, 0x5a5478);
                    shock(g, 40, 1, 14, GOLD);
                    fx(Fx.Kind.CRACK, g.add(0, .08, 0), Vec3.ZERO, 18, 0, STAR, 110);
                    fx(Fx.Kind.SHAKE, g, Vec3.ZERO, 2, 120, 0, 26);
                    sound(ZenithSounds.IMPACT.get(), 14, .6F);
                }
                if (two && t == 62) shock(g, 40, 1, 12, STAR);
                if (t > 56 && t < 132 && t % 22 == 0) {
                    fx(Fx.Kind.SEAL, bone(a.equals("slam_r") ? "seal_r" : "seal_l").add(0, .6, 0), new Vec3(0, 1, 0), 3.6, 0, GOLD, 24);
                    for (LivingEntity p : prey(60)) meteor(lead(p, 8), 24, 2.6, 11, .7);
                }
            }
            case "sweep_r", "sweep_l" -> {
                int s = a.equals("sweep_r") ? 1 : -1;
                if (t == 20) {
                    warnLine(floor(-26 * s, 7), floor(26 * s, 7), 8, 26);
                    sound(ZenithSounds.CHARGE.get(), 8, .8F);
                }
                if (t >= 45 && t < 70) {
                    Vec3 c = bone(s > 0 ? "palm_r" : "palm_l");
                    if (t == 50) sound(ZenithSounds.GUST.get(), 12, .5F);
                    hitIf(new net.minecraft.world.phys.AABB(c.x - 7, home().y - 1, home().z - 2, c.x + 7, home().y + 9, home().z + 15.5), e -> true, 21, e -> new Vec3(s * 1.7, .7, 0));
                    if (t % 2 == 0) fx(Fx.Kind.DUST, new Vec3(c.x, home().y, home().z + 6), Vec3.ZERO, 6, 10, 0x8f88c0, 24);
                }
                if (t == 70 && two) for (int i = 0; i < 9; i++) meteor(floor(-22 + i * 5.5, 6 + (i % 2) * 4), 20 + i * 2, 3.2, 12, .8);
            }
            case "clap" -> {
                Vec3 g = floor(0, -2);
                if (t == 26) {
                    warn(g, 8, 26);
                    sound(ZenithSounds.CHARGE.get(), 9, .7F);
                }
                if (t == 52) {
                    Vec3 c = position().add(0, 12, -2);
                    fx(Fx.Kind.NOVA, c, Vec3.ZERO, 30, 0, STAR, 26);
                    fx(Fx.Kind.RIPPLE, c, Vec3.ZERO, 1.7, 0, 0, 22);
                    fx(Fx.Kind.FLASH, c, Vec3.ZERO, .4, 0, 0xdfe6ff, 12);
                    circle(g, 8, 14, 24, 1.8, .9);
                    sound(ZenithSounds.THUNDER.get(), 16, .5F);
                    shake(1.8, 160, 26);
                    for (int i = 0; i < (two ? 3 : 2); i++) after(i * 13, () -> shock(g, 44, 1.15, 13, STAR));
                }
            }
            case "gaze" -> {
                if (t == 6) sound(ZenithSounds.CHARGE.get(), 10, .8F);
                if (t == 42 || t == 98) {
                    boolean back = t == 98;
                    double z = Math.clamp(tp.z - getZ(), -18, 18);
                    from = floor(back ? 24 : -24, z);
                    to = floor(back ? -24 : 24, back ? Math.clamp(z + 6, -20, 20) : z);
                    warnLine(from, to, 2.6, 14);
                }
                if (t == 56 || t == 112) {
                    int life = t == 56 ? 38 : 28;
                    fx(Fx.Kind.BEAM_SWEEP, bone("iris_r"), from, to, 2, animator.rig.bone("iris_r"), STAR, life);
                    fx(Fx.Kind.BEAM_SWEEP, bone("iris_l"), from, to, 2, animator.rig.bone("iris_l"), GOLD, life);
                    sound(ZenithSounds.BEAM.get(), 14, .6F);
                    shake(.8, 160, life);
                }
                if (t >= 56 && t < 94 || t >= 112 && t < 140) {
                    double k = t < 94 ? (t - 56) / 38.0 : (t - 112) / 28.0;
                    Vec3 tip = Heliarch.sweep(from, to, k);
                    circle(tip, 2.6, 7, 17, .8, .5);
                    if (t % 3 == 0) {
                        after(12, () -> {
                            circle(tip, 2.4, 4, 10, .2, .7);
                            fx(Fx.Kind.BURST, tip.add(0, .4, 0), Vec3.ZERO, 24, 1, STAR, 24);
                        });
                        fx(Fx.Kind.CRACK, tip.add(0, .06, 0), Vec3.ZERO, 4, 0, STAR, 44);
                    }
                }
            }
            case "planets" -> {
                for (int i = 0; i < 3; i++) if (t == 48 + i * 38) {
                    Vec3 s = bone("palm_r").add(0, 4, 2);
                    List<LivingEntity> l = prey(80);
                    Vec3 g = l.isEmpty() ? floor(0, 0) : lead(l.get(random.nextInt(l.size())), 10);
                    g = new Vec3(Math.clamp(g.x - getX(), -20, 20) + getX(), home().y, Math.clamp(g.z - getZ(), -20, 20) + getZ());
                    double T = 40;
                    bolt(ZBolt.PLANET, s, lob(s, g, T, .03), null, 23);
                    warn(g, 7, (int) T);
                    sound(ZenithSounds.GUST.get(), 12, .5F);
                    if (two) for (int j = 0; j < 4; j++) meteor(g.add(dir(j * 90 + 45).scale(11)), (int) T + 8, 3, 12, .9);
                }
            }
            case "stars" -> {
                if (t == 20) fx(Fx.Kind.SEAL, position().add(0, 34, 0), new Vec3(0, 1, 0), 26, 0, STAR, 150);
                if (t >= 30 && t < 166) {
                    if (t % (two ? 3 : 4) == 0) for (LivingEntity p : prey(60)) meteor(random.nextInt(4) == 0 ? lead(p, 12) : p.position().add(random.nextGaussian() * 8, 0, random.nextGaussian() * 8), 24, 2.6, 11, .7);
                    // A spiral that winds through the whole floor.
                    if (t % 2 == 0) {
                        double k = (t - 30) / 136.0, q = k * Math.TAU * 3, r = 3 + 21 * k;
                        meteor(floor(Math.cos(q) * r, Math.sin(q) * r), 22, 2.8, 12, .8);
                        if (two) meteor(floor(-Math.cos(q) * r, -Math.sin(q) * r), 22, 2.8, 12, .8);
                    }
                }
            }
            case "host" -> {
                if (t == 30) {
                    sound(ZenithSounds.ISMARE_VOICE.get(), 14, .7F);
                    int n = Math.min(9, 3 + Math.max(0, fighters.size() - 1) + (two ? 1 : 0));
                    for (int i = 0; i < n; i++) {
                        double q = i * Math.TAU / n + .4;
                        Vec3 g = floor(Math.cos(q) * 16, Math.sin(q) * 16);
                        fx(Fx.Kind.PILLAR, g, Vec3.ZERO, .8, 0, 0xff8fc0, 34);
                        Minion m = minion(1, g);
                        if (m != null) host.add(m);
                    }
                }
            }
            case "nova" -> nova(t);
            case "stagger" -> {
                if (t == 0) {
                    bow = 0;
                    sound(ZenithSounds.ISMARE_VOICE.get(), 16, .75F);
                }
                if (t == 30) {
                    Vec3 g = floor(0, -20);
                    crush(g, 6, 0, 0, 0x5a5478);
                    fx(Fx.Kind.SHAKE, g, Vec3.ZERO, 1.8, 120, 0, 24);
                }
                if (t > 34 && t < 280 && t % 20 == 0) fx(Fx.Kind.SEAL, bone("brow").add(0, 1.4, 1.6), new Vec3(0, .7, .7), 4.4, 0, GOLD, 22);
                if (t == 284) mend();
            }
            case "death" -> {
                if (t == 2) sound(ZenithSounds.ISMARE_VOICE.get(), 18, .5F);
                if (t % 12 == 0) fx(Fx.Kind.BURST, center().add(random.nextGaussian() * 18, random.nextGaussian() * 16, random.nextGaussian() * 6), Vec3.ZERO, 90, 2.4, t % 24 == 0 ? GOLD : STAR, 60);
                if (t == 120) sound(ZenithSounds.CHIME.get(), 14, .5F);
                if (t == 250) {
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 120, 0, GOLD, 60);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 2.2, 0, 0, 50);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, 1, 0, 0xfff4d8, 50);
                }
                if (t > 250 && t % 6 == 0) fx(Fx.Kind.PETALS, position().add(random.nextGaussian() * 10, 14, random.nextGaussian() * 10), Vec3.ZERO, 16, 40, 0xfff0c8, 140);
            }
            default -> {}
        }
    }

    /** The end of a small universe. A constellation shields whoever completes it. */
    private void nova(int t) {
        int stars = Math.min(5, Math.max(1, (int) prey(60).stream().filter(e -> e instanceof net.minecraft.world.entity.player.Player).count()) + 1);
        if (t == 30) {
            sound(ZenithSounds.CHARGE.get(), 16, .5F);
            fx(Fx.Kind.SUN, position().add(0, 26, -30), Vec3.ZERO, 11, 0, STAR, 216);
            fx(Fx.Kind.TINT, center(), Vec3.ZERO, .4, 0, 0x5a6cff, 210);
            spots.clear();
            float off = random.nextFloat() * 360;
            for (int i = 0; i < stars; i++) {
                Vec3 g = floor(0, 0).add(dir(off + i * 360F / stars).scale(12 + random.nextInt(9)));
                spots.add(g);
                fx(Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, 3.4, 5, GOLD, 216);
                fx(Fx.Kind.PILLAR, g, Vec3.ZERO, .9, 0, GOLD, 216);
            }
        }
        if (t > 30 && t < 240) {
            if (t % 30 == 0) sound(ZenithSounds.CHIME.get(), 8, .6F + t * .003F);
            if (t % 26 == 0) for (LivingEntity p : prey(60)) meteor(p.position(), 22, 2.6, 9, .7);
            if (t % 18 == 0) for (int i = 0; i < spots.size(); i++) fx(Fx.Kind.CUT, spots.get(i).add(0, 1, 0), spots.get((i + 1) % spots.size()).add(0, 1, 0), .14, 0, GOLD, 20);
        }
        if (t == 246) {
            int lit = 0;
            java.util.Set<LivingEntity> safe = new java.util.HashSet<>();
            for (Vec3 g : spots) {
                boolean on = false;
                for (LivingEntity p : prey(60)) if (p.position().subtract(g).horizontalDistance() < 3.6 && p.getY() < g.y + 6) {
                    on = true;
                    safe.add(p);
                }
                if (on) lit++;
            }
            // With enough points lit the shield covers everyone.
            boolean all = lit >= Math.max(1, spots.size() - 1);
            for (LivingEntity p : prey(60)) if (!all && !safe.contains(p)) strike(p, 34, new Vec3(0, .9, .6));
            Vec3 c = position().add(0, 26, -30);
            fx(Fx.Kind.NOVA, c, Vec3.ZERO, 80, 0, STAR, 34);
            fx(Fx.Kind.FLASH, c, Vec3.ZERO, 1.1, 0, 0xffffff, 26);
            fx(Fx.Kind.RIPPLE, c, Vec3.ZERO, 2.2, 0, 0, 34);
            fx(Fx.Kind.DOME, floor(0, 0), Vec3.ZERO, all ? 25 : .1, 0, GOLD, 34);
            sound(ZenithSounds.THUNDER.get(), 18, .4F);
            shake(2, 200, 34);
        }
    }

    private final List<Vec3> spots = new ArrayList<>();

    @Override
    protected void minionFell(Minion m, DamageSource s) {
        // Every third angel that falls leaves its light behind.
        if (++fallen % 3 == 0) for (LivingEntity p : prey(60)) p.heal(4);
    }

    @Override
    protected void onReset() {
        mend();
    }

    @Override
    protected void onParty(int n) {
        mend();
    }

    @Override
    protected void onPhase(int phase) {}

    @Override
    protected void vanish() {
        super.vanish();
        if (level() instanceof ServerLevel w) Trial.won(w);
    }
}
