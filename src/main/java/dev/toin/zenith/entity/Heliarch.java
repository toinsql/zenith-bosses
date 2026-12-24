package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithRegistry;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;

/** Heliarch, Seraph of the Broken Sun: beams, falling light and a star that dies over the arena. */
public class Heliarch extends ZBoss implements BossPart.Parted {
    public static final int GOLD = 0xffa62b, WHITE = 0xfff0c4, WARN = 0xff5a26;
    private final BossPart[] parts = {new BossPart(this, 0, "waist", 1.8F, 6.2F), new BossPart(this, 1, "chest", 3.2F, 3.4F), new BossPart(this, 2, "head", 1.9F, 2.2F)};
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO, to = Vec3.ZERO;
    private double spin, angle;

    public Heliarch(EntityType<? extends Heliarch> type, Level level) {
        super(type, level, Rig.HELIARCH);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        setNoGravity(true);
        noPhysics = true;
        if (!level.isClientSide) scaleHealth(520);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 520).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 110);
    }

    // ---- parts ----
    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void placeParts() {
        var m = pose();
        parts[0].place(toWorld(m[animator.rig.bone("waist")].transformPosition(new Vector3f(0, -3.1F, 0))));
        parts[1].place(toWorld(m[animator.rig.bone("chest")].transformPosition(new Vector3f(0, 1.2F, 0))));
        parts[2].place(toWorld(m[animator.rig.bone("head")].transformPosition(new Vector3f(0, .9F, .1F))));
    }

    @Override
    public boolean hurtPart(BossPart part, DamageSource s, float amount) {
        if (level().isClientSide) return true;
        return hurt(s, part.index == 2 ? amount * 1.4F : amount);
    }

    @Override
    public Vec3 center() {
        return position().add(0, attack != null && (attack.equals("stagger") || attack.equals("dive") && attackTick > 48) ? 4 : 9.4, 0);
    }

    /** The burning core on the chest. */
    public Vec3 core() {
        return toWorld(pose()[animator.rig.bone("chest")].transformPosition(new Vector3f(0, 1.5F, 1.6F)));
    }

    // ---- traits ----
    @Override
    protected String damageType() {
        return "solar";
    }

    @Override
    protected float maxPosture() {
        return 115;
    }

    @Override
    public int color() {
        return GOLD;
    }

    @Override
    public void travel(Vec3 v) {}

    @Override
    protected String choose(LivingEntity target, double dist) {
        List<String> bag = new ArrayList<>();
        boolean two = phase() >= 2;
        add(bag, "lance", 3);
        add(bag, "pillars", 3);
        add(bag, "cross", dist < 22 ? 3 : 1);
        add(bag, "halo", dist < 20 ? 3 : 1);
        add(bag, "feathers", 3);
        add(bag, "dive", 3);
        if (two) add(bag, "supernova", 2);
        return bag.isEmpty() ? null : bag.get(random.nextInt(bag.size()));
    }

    private void add(List<String> bag, String a, int w) {
        if (a.equals(last)) return;
        if (a.equals(last2)) w = 1;
        for (int i = 0; i < w; i++) bag.add(a);
    }

    private void hover(Vec3 want, double speed) {
        Vec3 d = want.subtract(position());
        double y = Math.clamp(ground(getX(), getZ(), getY() + 8) - getY(), -.35, .35);
        Vec3 h = new Vec3(d.x, 0, d.z);
        if (h.length() > speed) h = h.normalize().scale(speed);
        setPos(getX() + h.x, getY() + y, getZ() + h.z);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 5);
        Vec3 off = flat(position().subtract(target.position())).yRot((float) (.35 * Math.sin(tickCount * .01)));
        hover(target.position().add(off.scale(10)), .34);
        String want = dist > 15 ? "walk" : "idle";
        if (!animator.clip().equals(want) && animator.time(tickCount) > 20) play(want);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(12)) : target.position();
        boolean two = phase() >= 2;
        switch (a) {
            case "spawn" -> {
                if (t == 0) {
                    Vec3 g = onGround(position());
                    fx(Fx.Kind.SEAL, g.add(0, .07, 0), new Vec3(0, 1, 0), 14, 0, GOLD, 112);
                    fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 5, 0, GOLD, 84);
                    sound(ZenithSounds.CHARGE.get(), 6, .6F);
                }
                if (t == 84) {
                    sound(ZenithSounds.HELIARCH_VOICE.get(), 8, 1);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 20, 0, GOLD, 22);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .7, 0, WHITE, 22);
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 180, 1.8, GOLD, 50);
                    fx(Fx.Kind.SHOCK, onGround(position()), Vec3.ZERO, 30, 1.2, GOLD, 25);
                    shake(1.2, 80, 26);
                }
            }
            case "lance" -> {
                if (t < 34) {
                    face(tp, 6);
                    hover(tp.add(flat(position().subtract(tp)).scale(16)), .3);
                }
                if (t == 6) {
                    sound(ZenithSounds.CHARGE.get(), 6, 1);
                    fx(Fx.Kind.SUN, core().add(dir(getYRot()).scale(1.6)), Vec3.ZERO, 2.6, 0, GOLD, 32);
                    fx(Fx.Kind.SEAL, core().add(dir(getYRot()).scale(2.4)), dir(getYRot()), 5, 0, GOLD, 96);
                }
                if (t == 30) {
                    Vec3 side = dir(getYRot() + 90), f = flat(tp.subtract(position()));
                    int s = random.nextBoolean() ? 1 : -1;
                    from = onGround(tp.add(side.scale(13 * s)).subtract(f.scale(2)));
                    to = onGround(tp.add(side.scale(-13 * s)).add(f.scale(1)));
                    fx(Fx.Kind.WARN_LINE, from.add(0, .1, 0), to.add(0, .1, 0), 1.7, 0, WARN, 12);
                }
                if (t == 38) {
                    fx(Fx.Kind.BEAM_SWEEP, core(), from, to, 1.5, animator.rig.bone("chest"), GOLD, 60);
                    sound(ZenithSounds.BEAM.get(), 8, 1);
                    shake(.5, 70, 60);
                }
                if (t >= 38 && t < 98) {
                    int k = t - 38;
                    // Two passes: out in 30 ticks, back in 30, the second one on the target.
                    if (k == 30) {
                        from = to;
                        to = onGround(tp.add(flat(tp.subtract(from)).scale(7)));
                        fx(Fx.Kind.BEAM_SWEEP, core(), from, to, 1.5, animator.rig.bone("chest"), GOLD, 30);
                    }
                    Vec3 tip = sweep(from, to, (k % 30) / 30.0);
                    face(tip, 10);
                    beam(core(), tip, 1.1, 14);
                    if (t % 3 == 0) {
                        Vec3 g = onGround(tip.add(0, 1, 0));
                        fx(Fx.Kind.CRACK, g.add(0, .06, 0), Vec3.ZERO, 2.6, 0, GOLD, 46);
                        fx(Fx.Kind.BURST, g.add(0, .3, 0), Vec3.ZERO, 8, .7, GOLD, 22);
                        if (two) after(22, () -> column(g, 2, 9));
                    }
                }
            }
            case "pillars" -> {
                face(tp, 4);
                if (t == 10) {
                    sound(ZenithSounds.CHARGE.get(), 5, 1.3F);
                    fx(Fx.Kind.SEAL, position().add(0, 24, 0), new Vec3(0, 1, 0), 18, 0, GOLD, 74);
                }
                if (t >= 16 && t < 70 && t % (two ? 5 : 7) == 0) for (LivingEntity p : prey(60)) {
                    Vec3 v = new Vec3(p.getDeltaMovement().x, 0, p.getDeltaMovement().z).scale(random.nextInt(3) * 7);
                    judgement(p.position().add(v).add(random.nextGaussian() * 1.4, 0, random.nextGaussian() * 1.4), 24, 3.1, 13);
                }
                if (two && t == 40) {
                    double an = random.nextDouble() * Math.TAU;
                    for (int i = 0; i < 12; i++) {
                        double q = an + i * Math.TAU / 12;
                        judgement(tp.add(Math.cos(q) * 9, 0, Math.sin(q) * 9), 26 + i, 2.6, 13);
                    }
                }
            }
            case "cross" -> {
                if (t < 24) hover(tp.add(flat(position().subtract(tp)).scale(6)), .4);
                int n = two ? 6 : 4;
                if (t == 4) {
                    angle = getYRot();
                    sound(ZenithSounds.CHARGE.get(), 6, .9F);
                }
                if (t == 12) {
                    aim = onGround(position()).add(0, .55, 0);
                    spin = (random.nextBoolean() ? 1 : -1) * (two ? 1.35 : 1.15);
                    for (int i = 0; i < n; i++) fx(Fx.Kind.WARN_LINE, aim.add(0, -.42, 0), aim.add(dir((float) angle + i * 360F / n).scale(34)).add(0, -.42, 0), .7, 0, WARN, 13);
                }
                if (t == 25) {
                    fx(Fx.Kind.BEAM_CROSS, aim, new Vec3(angle, spin, 34), n, .62, GOLD, 62);
                    sound(ZenithSounds.BEAM.get(), 7, 1.2F);
                }
                if (t == 87) {
                    angle += spin * 62;
                    spin *= -1.25;
                    fx(Fx.Kind.BEAM_CROSS, aim, new Vec3(angle, spin, 34), n, .62, GOLD, 62);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .2, 0, GOLD, 8);
                    sound(ZenithSounds.BEAM.get(), 7, 1.35F);
                }
                if (t >= 28 && t < 149) {
                    double q = t < 87 ? angle + spin * (t - 25) : angle + spin * (t - 87);
                    for (int i = 0; i < n; i++) beam(aim.add(dir((float) q + i * 360F / n).scale(1.5)), aim.add(dir((float) q + i * 360F / n).scale(34)), .42, 11);
                    if (two && t % 26 == 0) judgement(tp, 24, 3, 12);
                }
            }
            case "halo" -> {
                if (t < 12) hover(tp.add(flat(position().subtract(tp)).scale(7)), .4);
                if (t == 14 || t == 30 || t == 46) sound(ZenithSounds.SLASH.get(), 4, .7F);
                if (t == 18 || t == 34 || t == 50) {
                    Vec3 g = onGround(position());
                    shock(g, 36, t == 50 ? 1.35 : 1.0, 12, GOLD);
                    fx(Fx.Kind.NOVA, g.add(0, 1, 0), Vec3.ZERO, 5, 0, GOLD, 10);
                    fx(Fx.Kind.BURST, g.add(0, 1, 0), Vec3.ZERO, 40, 1.2, GOLD, 26);
                    shake(.7, 50, 10);
                    soundAt(g, ZenithSounds.IMPACT.get(), 4, 1.3F);
                    if (two && t != 50) after(6, () -> shock(g, 36, 1.0, 10, WHITE));
                }
            }
            case "feathers" -> {
                face(tp, 6);
                if (t == 6) sound(ZenithSounds.CHARGE.get(), 4, 1.6F);
                if (t >= 24 && t < 62 && t % (two ? 2 : 3) == 0) {
                    int s = t % 2 == 0 ? 1 : -1;
                    Vec3 p = position().add(0, 8 + random.nextDouble() * 6, 0).add(dir(getYRot() + 90).scale(s * (4 + random.nextDouble() * 8)));
                    ZBolt b = new ZBolt(ZenithRegistry.BOLT.get(), level());
                    b.setup(this, ZBolt.FEATHER, target, 8);
                    b.setPos(p);
                    b.setDeltaMovement(dir(getYRot() + s * 60).scale(.5).add(0, .35, 0));
                    level().addFreshEntity(b);
                    if (t % 6 == 0) soundAt(p, ZenithSounds.CUT.get(), 1.4F, 1.6F);
                }
            }
            case "dive" -> {
                if (t < 30) face(tp, 8);
                if (t == 8) sound(ZenithSounds.HELIARCH_VOICE.get(), 5, 1.25F);
                if (t == 28) {
                    aim = onGround(tp.add(new Vec3(target == null ? 0 : target.getDeltaMovement().x, 0, target == null ? 0 : target.getDeltaMovement().z).scale(8)));
                    fx(Fx.Kind.WARN_CIRCLE, aim.add(0, .1, 0), Vec3.ZERO, 8, 0, WARN, 20);
                    fx(Fx.Kind.METEOR, position().add(0, 17, 0), aim, 2.6, 0, GOLD, 20);
                }
                if (t >= 30 && t < 48) {
                    Vec3 s = aim.subtract(position()).scale(1.0 / (48 - t));
                    setPos(getX() + s.x, getY() + s.y, getZ() + s.z);
                }
                if (t == 48) {
                    setPos(aim.x, aim.y, aim.z);
                    circle(aim, 8, 6, 22, 1.8, .8);
                    shock(aim, 32, 1, 11, GOLD);
                    fx(Fx.Kind.NOVA, aim.add(0, 2, 0), Vec3.ZERO, 13, 0, GOLD, 18);
                    fx(Fx.Kind.CRACK, aim.add(0, .06, 0), Vec3.ZERO, 13, 0, GOLD, 110);
                    fx(Fx.Kind.ROCKS, aim, Vec3.ZERO, 5, 40, 0xb08a52, 46);
                    fx(Fx.Kind.BURST, aim.add(0, 1, 0), Vec3.ZERO, 140, 1.7, GOLD, 40);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, WHITE, 12);
                    fx(Fx.Kind.RIPPLE, aim, Vec3.ZERO, 1.2, 0, 0, 16);
                    shake(1.9, 70, 24);
                    soundAt(aim, ZenithSounds.IMPACT.get(), 8, .8F);
                    if (two) for (int i = 0; i < 8; i++) {
                        double q = i * Math.TAU / 8;
                        judgement(aim.add(Math.cos(q) * 12, 0, Math.sin(q) * 12), 16 + i * 2, 2.8, 12);
                    }
                }
            }
            case "supernova" -> supernova(t);
            case "ascend" -> {
                if (t == 10) {
                    fx(Fx.Kind.SUN, center().add(0, 1, 0), Vec3.ZERO, 9, 0, GOLD, 58);
                    sound(ZenithSounds.CHARGE.get(), 8, .5F);
                    shake(.5, 80, 56);
                }
                if (t == 68) {
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 32, 0, GOLD, 28);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, 1.1, 0, WHITE, 30);
                    fx(Fx.Kind.BURST, center(), Vec3.ZERO, 220, 2.3, GOLD, 60);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.6, 0, 0, 24);
                    shake(2, 90, 34);
                    circle(onGround(position()), 11, 12, 8, 2.4, .8);
                    sound(ZenithSounds.HELIARCH_VOICE.get(), 10, .8F);
                    sound(ZenithSounds.IMPLODE.get(), 8, 1);
                }
            }
            case "death" -> {
                if (t % 6 == 0) fx(Fx.Kind.BURST, center().add(0, t * .05, 0), Vec3.ZERO, 26, 1.1, t % 12 == 0 ? GOLD : WHITE, 40);
                if (t == 30) fx(Fx.Kind.SUN, center().add(0, 5, 0), Vec3.ZERO, 7, 0, GOLD, 128);
                if (t > 20 && t % 14 == 0) shake(.4 + t * .006, 90, 14);
            }
            default -> {}
        }
    }

    private void supernova(int t) {
        if (t == 2) {
            aim = onGround(position());
            sound(ZenithSounds.CHARGE.get(), 10, .45F);
            flag(2, true);
            angle = random.nextDouble() * 360;
            spin = random.nextBoolean() ? .55 : -.55;
        }
        if (t == 24) {
            fx(Fx.Kind.SUN, aim.add(0, 26, 0), Vec3.ZERO, 15, 1, GOLD, 152);
            for (int i = 0; i < 2; i++) fx(Fx.Kind.DOME, orbit(i, 0), aim, new Vec3(angle + i * 180, spin, 14), 4.2, 0, 0x74dcff, 154);
        }
        if (t > 30 && t < 176 && t % 10 == 0) shake(.15 + t * .006, 100, 10);
        if (t > 40 && t < 160 && t % 24 == 0) for (LivingEntity p : prey(70)) judgement(p.position(), 24, 2.8, 10);
        if (t == 178) {
            flag(2, false);
            for (LivingEntity p : prey(80)) {
                boolean safe = false;
                for (int i = 0; i < 2; i++) {
                    Vec3 d = p.position().subtract(orbit(i, t - 24));
                    if (d.x * d.x + d.z * d.z < 4.4 * 4.4) safe = true;
                }
                if (!safe) strike(p, 40, flat(p.position().subtract(aim)).scale(2.4).add(0, .9, 0));
            }
            fx(Fx.Kind.FLASH, aim, Vec3.ZERO, 1.5, 0, 0xffffff, 46);
            fx(Fx.Kind.NOVA, aim.add(0, 24, 0), Vec3.ZERO, 78, 0, GOLD, 44);
            fx(Fx.Kind.SHOCK, aim, Vec3.ZERO, 60, 1.8, WHITE, 34);
            fx(Fx.Kind.CRACK, aim.add(0, .06, 0), Vec3.ZERO, 30, 0, GOLD, 140);
            fx(Fx.Kind.RIPPLE, aim, Vec3.ZERO, 2.4, 0, 0, 34);
            shake(3.4, 140, 56);
            sound(ZenithSounds.IMPLODE.get(), 12, .55F);
            sound(ZenithSounds.IMPACT.get(), 12, .5F);
        }
    }

    private Vec3 orbit(int i, int t) {
        double q = Math.toRadians(angle + i * 180 + spin * t);
        return aim.add(Math.cos(q) * 14, 0, Math.sin(q) * 14);
    }

    /** Same easing as the client uses for the tip of a sweeping beam. */
    public static Vec3 sweep(Vec3 a, Vec3 b, double k) {
        k = Math.clamp(k, 0, 1);
        return a.lerp(b, k * k * (3 - 2 * k));
    }

    private void judgement(Vec3 at, int delay, double r, float dmg) {
        Vec3 g = onGround(at);
        fx(Fx.Kind.WARN_CIRCLE, g.add(0, .08, 0), Vec3.ZERO, r, 0, WARN, delay);
        after(delay, () -> column(g, r, dmg));
    }

    private void column(Vec3 g, double r, float dmg) {
        circle(g, r, 30, dmg, .3, .55);
        fx(Fx.Kind.PILLAR, g, Vec3.ZERO, r * .8, 0, GOLD, 16);
        fx(Fx.Kind.BURST, g.add(0, .4, 0), Vec3.ZERO, 18, .8, GOLD, 24);
        fx(Fx.Kind.CRACK, g.add(0, .05, 0), Vec3.ZERO, r * 1.2, 0, GOLD, 40);
        soundAt(g, ZenithSounds.PILLAR.get(), 2.6F, 1);
    }

    private List<LivingEntity> prey(double range) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 60, range), e -> foe(e) && e instanceof Player || e == getTarget());
    }

    @Override
    protected void onPhase(int phase) {
        flag(1, true);
    }

    @Override
    protected void onReset() {
        flag(3, false);
    }

    @Override
    protected void onDying() {
        flag(2, false);
    }
}
