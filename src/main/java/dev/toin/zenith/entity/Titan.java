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
    private static final int RIGHT = 1, LEFT = 2, SCENE = 4, DAWN = 8, OPEN = 16;
    private static final float[] GATES = {.80F, .55F, .28F};
    public static final double FLOOR = 26;
    private final float[] hand = new float[2];
    private final List<Minion> host = new ArrayList<>();
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private float bow;
    private int fallen, step, combo, help = 380, beats, openFor = 140;
    private float might = 1;
    private boolean beyond, over;
    private ZProp star, heart;
    private final Host guests = new Host(this);
    private final java.util.Set<java.util.UUID> touched = new java.util.HashSet<>();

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

    /** Untouchable while a scene lasts. */
    public boolean untouchable() {
        return (flags() & SCENE) != 0;
    }

    /** The morning after. */
    public boolean dawn() {
        return (flags() & DAWN) != 0;
    }

    /** Her heart lies open. */
    public boolean open() {
        return (flags() & OPEN) != 0;
    }

    private float gate() {
        return step < GATES.length ? GATES[step] : 0;
    }

    /** Nothing takes her past a turning point, only the command that kills. */
    @Override
    public void setHealth(float h) {
        if (guests != null && !level().isClientSide && !beyond && !dying && gate() > 0) h = Math.max(h, getMaxHealth() * gate());
        // Whatever still reaches her at the end must not stop her heart: only the touch does.
        if (!beyond && !dying && "silence".equals(attack)) h = Math.max(h, 1);
        super.setHealth(h);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        beyond = s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!beyond && untouchable()) return false;
        boolean r = super.hurt(s, amount);
        beyond = false;
        return r;
    }

    @Override
    protected float might() {
        return might;
    }

    @Override
    protected void begin(String a) {
        super.begin(a);
        flag(SCENE, a.equals("ember") || a.equals("silence"));
        flag(OPEN, a.equals("bare") || a.equals("silence"));
    }

    @Override
    protected int lengthOf(String a) {
        return a.equals("ember") || a.equals("silence") ? 1000000 : super.lengthOf(a);
    }

    /** At the end she does not die: she stops. The last blow is a touch, and it takes everyone. */
    @Override
    public void die(DamageSource src) {
        if (level().isClientSide || dying) return;
        if (over || src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(src);
            return;
        }
        if ("silence".equals(attack)) return;
        super.setHealth(1);
        killer = src;
        clearLoose();
        sweepUp();
        begin("silence");
    }

    private void sweepUp() {
        guests.dismiss();
        for (Minion m : host) if (!m.isRemoved()) m.discard();
        host.clear();
        if (star != null) star.discard();
        if (heart != null) heart.discard();
        star = heart = null;
    }

    /** A blow on the open heart. */
    void pierced(ZProp p, DamageSource s, float amount) {
        if (p != heart) return;
        if ("silence".equals(attack)) {
            if (s.getEntity() instanceof net.minecraft.world.entity.player.Player q) touched.add(q.getUUID());
            return;
        }
        if (!"bare".equals(attack) || bow >= getMaxHealth() * .16F) return;
        float before = getHealth();
        hurt(s, amount * 1.3F);
        bow += Math.max(0, before - getHealth());
        fx(Fx.Kind.BURST, p.position().add(0, 2.6, 0), Vec3.ZERO, 26, .8, 0x8fe6ff, 24);
    }

    @Override
    protected void propBroken(ZProp p) {
        if (p != star) return;
        star = null;
        step++;
        Vec3 c = p.position().add(0, 4, 0);
        fx(Fx.Kind.NOVA, c, Vec3.ZERO, 34, 0, 0xffb04a, 30);
        fx(Fx.Kind.BURST, c, Vec3.ZERO, 220, 2.4, 0xffb04a, 60);
        fx(Fx.Kind.ROCKS, c, Vec3.ZERO, 6, 50, 0x6a2a1c, 60);
        fx(Fx.Kind.FLASH, c, Vec3.ZERO, .6, 0, 0xffe0a8, 18);
        sound(ZenithSounds.THUNDER.get(), 16, .7F);
        shake(1.6, 160, 26);
        dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.STAR_BROKEN);
        openFor = 140;
        begin("bare");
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
        // A hand that rests on the rock can be cut deeper.
        return down ? .1F : attack != null && attack.startsWith("slam") && attackTick > 47 ? .24F : .12F;
    }

    @Override
    public boolean hurtPart(BossPart part, DamageSource s, float amount) {
        if (level().isClientSide) return true;
        if (untouchable()) {
            glance(part.position().add(0, part.getBbHeight() / 2, 0));
            return false;
        }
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
        return rage() ? 6 + random.nextInt(5) : 13 + random.nextInt(6);
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        host.removeIf(m -> m.isRemoved() || !m.isAlive());
        if (gate() > 0 && getHealth() <= getMaxHealth() * gate() + .5F) {
            begin("ember");
            return null;
        }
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
        add(bag, "rays", 4);
        add(bag, "judge", 4);
        combo = rage() ? 1 + random.nextInt(2) : random.nextInt(2);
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
            case "ember" -> ember(t);
            case "bare" -> bare(t);
            case "silence" -> silence(t);
            case "rays" -> rays(t);
            case "judge" -> judge(t);
            case "spawn" -> {
                if (t == 40) say("titan.look", 90);
                if (t == 150) chapter("silence", GOLD);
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
                boolean right = a.equals("slam_r");
                if (t == (two ? 74 : 92) && combo > 0 && !broken(right ? 1 : 0)) {
                    combo--;
                    begin(right ? "slam_l" : "slam_r");
                    return;
                }
                double x = right ? -9 : 9;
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
                    chunks(g, 11, 44);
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
                // And back from the other side.
                if (t == 82 && combo > 0 && !broken(s > 0 ? 1 : 0)) {
                    combo = 0;
                    begin(s > 0 ? "sweep_l" : "sweep_r");
                    return;
                }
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
                ending(t);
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

    // ---- the longer fight ----
    /** Straight beams, one after another, at up to three people. */
    private void rays(int t) {
        if (t == 4) sound(ZenithSounds.CHARGE.get(), 10, 1.1F);
        int gap = rage() ? 12 : 16;
        if (t < 24 || t > 100 || (t - 24) % gap != 0) return;
        List<LivingEntity> l = new ArrayList<>(prey(60));
        java.util.Collections.shuffle(l, new java.util.Random(random.nextLong()));
        Vec3 eye = bone((t - 24) / gap % 2 == 0 ? "iris_r" : "iris_l");
        for (LivingEntity p : l.subList(0, Math.min(3, l.size()))) {
            Vec3 g = lead(p, 8), d = flat(g.subtract(new Vec3(eye.x, 0, eye.z)));
            Vec3 a = new Vec3(g.x, home().y, g.z).subtract(d.scale(26)), z = new Vec3(g.x, home().y, g.z).add(d.scale(26));
            warnLine(a, z, 1.7, 15);
            after(15, () -> {
                beam(a.add(0, 1, 0), z.add(0, 1, 0), 1.7, 17);
                fx(Fx.Kind.BEAM, eye, z, 1.1, 0, STAR, 12);
                fx(Fx.Kind.BEAM, a.add(0, .8, 0), z.add(0, .8, 0), 1.5, 0, STAR, 14);
                sound(ZenithSounds.BEAM.get(), 9, 1.3F);
                shake(.4, 90, 8);
                chunks(g, 3, 6);
            });
        }
    }

    /** Circles that must not stay empty. */
    private void judge(int t) {
        if (t == 4) {
            say("titan.kneel", 60);
            sound(ZenithSounds.BELL.get(), 14, .5F);
        }
        if (t == 14) {
            spots.clear();
            int n = Math.min(3, Math.max(1, party().size()));
            float off = random.nextFloat() * 360;
            for (int i = 0; i < n; i++) {
                Vec3 g = floor(0, 0).add(dir(off + i * 360F / n).scale(8 + random.nextInt(9)));
                spots.add(g);
                fx(Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, 3.8, 5, 0x58b4ff, 112);
                fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1, 0, 0x58b4ff, 112);
            }
        }
        if (t < 16 || t > 126) return;
        java.util.Set<LivingEntity> in = new java.util.HashSet<>();
        int lit = 0;
        for (Vec3 g : spots) {
            boolean on = false;
            for (LivingEntity p : prey(60)) if (p.position().subtract(g).horizontalDistance() < 4 && p.getY() < g.y + 6) {
                on = true;
                in.add(p);
            }
            if (on) lit++;
        }
        if (t % 5 == 0) goal("judge", 126 - t, lit, spots.size());
        if (t % 20 == 0) sound(ZenithSounds.TICK.get(), 8, .7F);
        if (t != 126) return;
        goal("", 0, 0, 0);
        int empty = spots.size() - lit;
        for (LivingEntity p : prey(60)) if (!in.contains(p) || empty > 0) strike(p, (in.contains(p) ? 0 : 20) + 8 * empty, new Vec3(0, .7, 0));
        for (Vec3 g : spots) {
            fx(Fx.Kind.BEAM, g.add(0, 70, 0), g, 3, 0, 0x58b4ff, 20);
            crush(g, 4, 0, 0, 0x5a5478);
            chunks(g, 4, 14);
        }
        sound(ZenithSounds.THUNDER.get(), 14, .6F);
        if (empty == 0) {
            openFor = 90;
            begin("bare");
        }
    }

    /** She lets a star fall on them. Whoever breaks it opens her heart. */
    private void ember(int t) {
        if (t == 2) {
            clearLoose();
            guests.dismiss();
            say("titan.star", 90);
            sound(ZenithSounds.ISMARE_VOICE.get(), 18, .6F);
            dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.STAR);
        }
        int n = Math.max(1, party().size()), k = t - 30;
        if (k == 0) {
            star = prop(ZProp.STAR, floor(0, 0).add(0, 74, 0), (60 + 95 * n) * dev.toin.zenith.ZenithConfig.health());
            sound(ZenithSounds.FIRE.get(), 14, .5F);
            warn(floor(0, 0), 21, 340);
        }
        if (k < 0 || star == null) return;
        double f = Math.min(1, k / 64.0), y = k < 64 ? 74 - 67 * (1 - (1 - f) * (1 - f)) : 7 - 5.6 * (k - 64) / 276.0;
        star.sail(floor(0, 0).add(0, y, 0), 0);
        if (k % 10 == 0) {
            goal("star", 340 - k, 0, 0);
            Vec3 c = star.position().add(0, 4, 0);
            fx(Fx.Kind.FLAMES, c, new Vec3(0, .8, 0), 2.6, 0, 0xff8a35, 30);
        }
        if (k % 20 == 0) shake(.15 + k * .001, 120, 20);
        if (k > 40 && k % 13 == 0) for (LivingEntity p : prey(60)) meteor(p.position().add(random.nextGaussian() * 4, 0, random.nextGaussian() * 4), 24, 2.5, 10, .7);
        if (k < 340) return;
        star.discard();
        star = null;
        step++;
        Vec3 g = floor(0, 0);
        for (LivingEntity p : prey(70)) strike(p, 32, new Vec3(0, 1.5, 0));
        crush(g, 14, 0, 0, 0x6a2a1c);
        chunks(g, 20, 90);
        fx(Fx.Kind.NOVA, g, Vec3.ZERO, 44, 0, 0xffa040, 32);
        fx(Fx.Kind.FLASH, g, Vec3.ZERO, .9, 0, 0xffd9a0, 26);
        sound(ZenithSounds.THUNDER.get(), 18, .4F);
        shake(2, 200, 40);
        goal("", 0, 0, 0);
        dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.STAR_LOST);
        endAttack();
    }

    /** The heart comes down to the rock, and for a while there is nothing between it and them. */
    private void bare(int t) {
        if (t == 0) {
            bow = 0;
            sound(ZenithSounds.ISMARE_VOICE.get(), 18, .8F);
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .4, 0, 0xdff6ff, 14);
        }
        if (t == 14) {
            heart = prop(ZProp.HEART, floor(0, -7).add(0, .4, 0), 1);
            fx(Fx.Kind.PILLAR, heart.position(), Vec3.ZERO, 2, 0, 0x8fe6ff, 40);
            goal("heart", openFor, 0, 0);
            dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.HEART);
        }
        if (heart != null && t % 12 == 0) fx(Fx.Kind.BEAM, bone("core"), heart.position().add(0, 2.6, 0), .35, 0, 0x8fe6ff, 14);
        if (t == 14 + openFor) {
            say("titan.mine", 60);
            Vec3 g = heart == null ? floor(0, -7) : heart.position();
            if (heart != null) heart.discard();
            heart = null;
            fx(Fx.Kind.NOVA, g.add(0, 2, 0), Vec3.ZERO, 14, 0, STAR, 18);
            circle(g, 11, 8, 6, 1.7, .6);
            sound(ZenithSounds.ISMARE_VOICE.get(), 18, .65F);
            goal("", 0, 0, 0);
            endAttack();
        }
    }

    /** Only the heart can be heard. */
    private void silence(int t) {
        if (t == 0) {
            touched.clear();
            say("titan.stop", 100);
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .6, 0, 0xffffff, 30);
            heart = prop(ZProp.HEART, floor(0, 0).add(0, .4, 0), 1);
            dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.LAST_TOUCH);
        }
        if (t % 40 == 0) {
            sound(ZenithSounds.HEART.get(), 16, .8F);
            fx(Fx.Kind.RIPPLE, floor(0, 0), Vec3.ZERO, .5, 0, 0, 18);
            fx(Fx.Kind.SHOCK, floor(0, 0).add(0, .08, 0), Vec3.ZERO, 20, .7, 0x8fe6ff, 28);
        }
        var all = party();
        if (heart == null || t < 30) return;
        for (var p : all) if (p.position().subtract(heart.position()).horizontalDistance() < 3.2 && p.getY() < heart.getY() + 7) touched.add(p.getUUID());
        int have = 0;
        for (var p : all) if (touched.contains(p.getUUID())) {
            have++;
            if (t % 10 == 0) fx(Fx.Kind.BEAM, p.position().add(0, 1.1, 0), heart.position().add(0, 2.6, 0), .16, 0, GOLD, 12);
        }
        if (t % 5 == 0) goal("touch", Math.max(1, 310 - t), have, Math.max(1, all.size()));
        if (!all.isEmpty() && have == all.size() && t > 40) {
            over = true;
            goal("", 0, 0, 0);
            fx(Fx.Kind.NOVA, heart.position(), Vec3.ZERO, 30, 0, GOLD, 30);
            die(killer == null ? damageSources().generic() : killer);
            return;
        }
        if (t < 310) return;
        // Somebody was missing.
        heart.discard();
        heart = null;
        super.setHealth(getMaxHealth() * .08F);
        say("titan.again", 60);
        fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 60, 0, STAR, 30);
        circle(floor(0, 0), 14, 9, 8, 1.8, .8);
        goal("", 0, 0, 0);
        dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.LAST_TOUCH_LOST);
        endAttack();
    }

    /** What is left is the sea, the sun and their names. */
    private void ending(int t) {
        if (t == 10) say("titan.noise", 80);
        if (t == 110) say("titan.yours", 90);
        if (heart != null) {
            if (t < 240) heart.setPos(heart.position().add(0, .012 + t * .0011, 0));
            if (t % 14 == 0) fx(Fx.Kind.BURST, heart.position().add(0, 2.6, 0), Vec3.ZERO, 30, .7 + t * .004, 0x8fe6ff, 30);
            if (t % 30 == 0) sound(ZenithSounds.HEART.get(), 12, .8F + t * .002F);
            if (t == 250) {
                heart.discard();
                heart = null;
            }
        }
        if (t == 252) flag(DAWN, true);
        if (t == 268) era();
    }

    private void era() {
        if (!(level() instanceof ServerLevel w)) return;
        net.minecraft.network.chat.MutableComponent names = net.minecraft.network.chat.Component.empty();
        List<String> l = new ArrayList<>();
        for (java.util.UUID id : fighters) {
            var p = w.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;
            if (!l.isEmpty()) names.append(", ");
            names.append(p.getDisplayName());
            l.add(p.getScoreboardName());
        }
        dev.toin.zenith.net.Caption.send(w, position(), new dev.toin.zenith.net.Caption(dev.toin.zenith.net.Caption.Kind.ERA, net.minecraft.network.chat.Component.translatable("chapter.zenith.era"), names, GOLD, 200, 0, 0));
        w.getServer().getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.translatable(l.isEmpty() ? "trial.zenith.era.quiet" : "trial.zenith.era", names).withStyle(net.minecraft.ChatFormatting.GOLD), false);
        Trial.of(w.getServer()).victory(l);
        dev.toin.zenith.api.BossEvent.post(this, dev.toin.zenith.api.BossEvent.Moment.NEW_ERA);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isRemoved() || isNoAi() || dying) return;
        guests.tick();
        if (!"silence".equals(attack) && beats-- <= 0) {
            beats = (int) (13 + 26 * getHealth() / getMaxHealth());
            soundAt(home(), ZenithSounds.HEART.get(), 2.6F, .75F);
        }
        if (rising() || getTarget() == null || attack != null && (untouchable() || open() || "stagger".equals(attack))) return;
        if (help-- <= 0) {
            help = 380;
            int cap = Math.min(7, 1 + party().size());
            for (int i = 0; i < 2 && guests.size() < cap; i++) {
                double q = random.nextDouble() * Math.TAU;
                boolean sky = random.nextBoolean();
                guests.call(floor(Math.cos(q) * 15, Math.sin(q) * 15).add(0, sky ? 12 : 0, 0), sky ? "minecraft:phantom" : "cataclysm:endermaptera");
            }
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
        step = combo = 0;
        help = 380;
        over = false;
        sweepUp();
        attack = null;
        flag(SCENE | OPEN, false);
        goal("", 0, 0, 0);
        play("idle");
        mend();
    }

    @Override
    protected void onParty(int n) {
        might = 1 + .06F * Math.min(8, n - 1);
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
