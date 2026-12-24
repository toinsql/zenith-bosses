package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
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
import org.joml.Matrix4f;

/** Sylvaris, the Hungry Bloom: she never leaves her place, and four roots feed her. Cut all of them and the flower hangs open. */
public class Sylvaris extends PartedBoss {
    public static final int BLOOM = 0xff5c86, SAP = 0x9dff6a;
    private static final int ROOTS = 5;
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(Sylvaris.class, EntityDataSerializers.FLOAT);
    private final float[] sap = new float[4];
    /** How far each root has sunk, 0 to 1, now and one tick ago. */
    private final float[] sunk = new float[4], sunkO = new float[4];
    private float turn, turnO;
    private Vec3 aim = Vec3.ZERO;

    public Sylvaris(EntityType<? extends Sylvaris> type, Level level) {
        super(type, level, Rig.of("sylvaris"), new Spec("chest", 0, .4F, 0, 2, 2.6F), new Spec("head", 0, .5F, 0, 1.3F, 1.5F), new Spec("cup", 0, .4F, 0, 3.6F, 2.6F), new Spec("stem1", 0, 1.2F, 0, 2, 3), new Spec("stem0", 0, 1.3F, 0, 2.4F, 2.8F),
                new Spec("bulb0", 0, .2F, 0, 2.6F, 2.8F), new Spec("bulb1", 0, .2F, 0, 2.6F, 2.8F), new Spec("bulb2", 0, .2F, 0, 2.6F, 2.8F), new Spec("bulb3", 0, .2F, 0, 2.6F, 2.8F));
        if (!level.isClientSide) scaleHealth(460);
        animator.shaper = this::shape;
        fill();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 460).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.FOLLOW_RANGE, 96);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TURN, 0F);
    }

    private void fill() {
        for (int i = 0; i < 4; i++) sap[i] = getMaxHealth() * .055F;
    }

    private boolean cut(int i) {
        return (flags() & 1 << i) != 0;
    }

    private int cuts() {
        return Integer.bitCount(flags() & 15);
    }

    /** The flower turns on its stem while the roots stay in the ground. */
    private void shape(String clip, float t, Matrix4f[] m) {
        float part = t - (float) Math.floor(t);
        Matrix4f r = new Matrix4f().rotateY((float) Math.toRadians(-Mth.rotLerp(part, turnO, turn)));
        int first = animator.rig.bone("ro00");
        for (int i = 1; i < first; i++) r.mul(m[i], m[i]);
        for (int i = 0; i < 4; i++) {
            float s = Mth.lerp(part, sunkO[i], sunk[i]);
            if (s > 0) for (int k = 0; k <= ROOTS; k++) m[first + i * 6 + k].translateLocal(0, -10 * s * s, 0);
        }
    }

    @Override
    public void tick() {
        turnO = turn;
        turn = level().isClientSide ? Mth.approachDegrees(turn, entityData.get(TURN), Math.max(1, Math.abs(Mth.wrapDegrees(entityData.get(TURN) - turn)) * .4F)) : entityData.get(TURN);
        for (int i = 0; i < 4; i++) {
            sunkO[i] = sunk[i];
            sunk[i] = Math.clamp(sunk[i] + (cut(i) ? .05F : -.05F), 0, 1);
            parts[5 + i].active = !cut(i) && !"stagger".equals(animator.clip()) && !dormant();
        }
        super.tick();
        setYRot(0);
        yBodyRot = yHeadRot = 0;
    }

    @Override
    protected void face(Vec3 p, float max) {
        entityData.set(TURN, Mth.approachDegrees(turn, yawTo(p), max));
        turn = entityData.get(TURN);
    }

    @Override
    protected float factor(BossPart p, DamageSource s) {
        boolean down = "stagger".equals(attack);
        if (p.index >= 5) {
            int i = p.index - 5;
            return cut(i) ? 0 : .12F;
        }
        if (down) return p.index < 2 ? 1.35F : 1;
        return .1F + .08F * cuts();
    }

    @Override
    public boolean hurtPart(BossPart part, DamageSource s, float amount) {
        if (!level().isClientSide && !dormant() && part.index >= 5 && !cut(part.index - 5) && !rising() && !dying && !"ascend".equals(attack)) {
            int i = part.index - 5;
            sap[i] -= amount;
            Vec3 c = part.position().add(0, 1.2, 0);
            fx(Fx.Kind.BURST, c, Vec3.ZERO, 14, .7, SAP, 20);
            soundAt(c, ZenithSounds.VINE.get(), 1.6F, 1.2F);
            if (sap[i] <= 0) {
                flag(1 << i, true);
                fx(Fx.Kind.BURST, c, Vec3.ZERO, 70, 1.3, SAP, 36);
                fx(Fx.Kind.PETALS, c, Vec3.ZERO, 3, 40, BLOOM, 70);
                fx(Fx.Kind.NOVA, c, Vec3.ZERO, 5, 0, SAP, 12);
                fx(Fx.Kind.SHAKE, c, Vec3.ZERO, .8, 50, 0, 14);
                soundAt(c, ZenithSounds.SYLVARIS_VOICE.get(), 5, 1.4F);
                if (cuts() == 4) addPosture(1);
            }
        }
        return super.hurtPart(part, s, amount);
    }

    @Override
    public float posture() {
        return cuts() / 4F;
    }

    @Override
    protected String damageType() {
        return "bloom";
    }

    @Override
    protected float maxPosture() {
        return 0;
    }

    @Override
    public int color() {
        return BLOOM;
    }

    @Override
    public int postureColor() {
        return SAP;
    }

    @Override
    public Vec3 center() {
        return position().add(0, 8.4, 0);
    }

    @Override
    protected boolean turnsOnSpawn() {
        return false;
    }

    @Override
    public void travel(Vec3 v) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected String choose(LivingEntity target, double dist) {
        boolean two = phase() >= 2;
        List<String> bag = new ArrayList<>();
        if (dist < 16) add(bag, "whip", 4);
        if (dist < 9) add(bag, "spin", 4);
        if (dist < 9) add(bag, "swallow", 4);
        add(bag, "thorns", 4);
        add(bag, "pollen", 2);
        add(bag, "petals", dist > 12 ? 4 : 2);
        if (two) add(bag, "thorns", 1);
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 4);
        if (!animator.clip().equals("idle")) play("idle");
        feed();
        if (tickCount % 70 == 0) snare(target);
    }

    /** Light runs from each living root to the flower and heals it. */
    private void feed() {
        if (tickCount % 80 != 0 || getHealth() >= getMaxHealth()) return;
        for (int i = 0; i < 4; i++) if (!cut(i)) {
            fx(Fx.Kind.CHAIN, center(), center(), .16, animator.rig.bone("bulb" + i), SAP, 24);
            heal(getMaxHealth() * .0022F);
        }
    }

    /** A rose opens under the feet; whoever stays is held. */
    private void snare(LivingEntity t) {
        if (t == null) return;
        Vec3 g = onGround(lead(t, 12));
        fx(Fx.Kind.GROUND, g.add(0, .08, 0), Vec3.ZERO, 3, 3, BLOOM, 44);
        after(34, () -> {
            for (LivingEntity p : prey(60)) if (flat(p.position().subtract(g), false).lengthSqr() < 2.4 * 2.4 && Math.abs(p.getY() - g.y) < 2 && strike(p, 5, null)) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4, false, false));
                fx(Fx.Kind.SPIKES, g, Vec3.ZERO, 1.4, 2, BLOOM, 26 | 6 << 16);
            }
        });
    }

    private void lash(float yaw, float dmg) {
        Vec3 d = dir(yaw), a = onGround(position().add(d.scale(2))), b = onGround(position().add(d.scale(15)));
        Vec3 l = a.add(0, .8, 0), l2 = b.add(0, .8, 0);
        hitIf(new net.minecraft.world.phys.AABB(l, l2).inflate(3), e -> e.getBoundingBox().inflate(1.5).clip(l, l2).isPresent() || e.getBoundingBox().inflate(1.5).contains(l), dmg, e -> d.scale(.6).add(0, .5, 0));
        for (int i = 1; i <= 4; i++) {
            Vec3 g = onGround(a.lerp(b, i / 4.0));
            fx(Fx.Kind.CRACK, g.add(0, .06, 0), Vec3.ZERO, 2.6, 0, BLOOM, 44);
            fx(Fx.Kind.ROCKS, g, Vec3.ZERO, 1.2, 8, 0x6a5a3c, 30);
        }
        fx(Fx.Kind.PETALS, b, Vec3.ZERO, 3, 20, BLOOM, 50);
        shake(.7, 50, 10);
        soundAt(b, ZenithSounds.IMPACT.get(), 3, 1.3F);
        if (phase() >= 2) for (int i = -1; i <= 1; i += 2) for (int k = 1; k < 4; k++) spikes(position().add(dir(yaw + i * 16).scale(4.4 * k)), 12 + k * 3, 1.6, 3, 9, 6);
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(turn).scale(8)) : target.position();
        boolean two = phase() >= 2;
        switch (a) {
            case "spawn" -> {
                if (t == 2) sound(ZenithSounds.VINE.get(), 6, .7F);
                if (t < 76 && t % 12 == 0) {
                    shake(.4, 60, 8);
                    fx(Fx.Kind.DUST, onGround(position()), Vec3.ZERO, 5, 10, 0x6a5a3c, 34);
                }
                if (t == 78) {
                    sound(ZenithSounds.SYLVARIS_VOICE.get(), 10, 1);
                    fx(Fx.Kind.PETALS, center(), Vec3.ZERO, 14, 160, BLOOM, 150);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 16, 0, BLOOM, 20);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 13, 3, BLOOM, 90);
                    shake(1.1, 80, 26);
                }
                if (t == 100) for (int i = 0; i < 4; i++) {
                    Vec3 g = onGround(new Vec3(getX() + (i == 0 || i == 3 ? 9.9 : -9.9), getY(), getZ() + (i < 2 ? 9.9 : -9.9)));
                    fx(Fx.Kind.ROCKS, g, Vec3.ZERO, 2.4, 20, 0x6a5a3c, 40);
                    fx(Fx.Kind.CRACK, g.add(0, .06, 0), Vec3.ZERO, 5, 0, SAP, 90);
                    soundAt(g, ZenithSounds.IMPACT.get(), 4, 1);
                }
            }
            case "whip" -> {
                if (t < 24 || t > 36 && t < 58) face(tp, 5);
                if (t == 22 || t == 57) {
                    aim = dir(turn);
                    warnLine(onGround(position().add(aim.scale(2))), onGround(position().add(aim.scale(15))), 1.7, 10);
                }
                if (t == 32 || t == 67) lash(turn, 17);
            }
            case "spin" -> {
                if (t == 6) warn(onGround(position()), 10, 24);
                if (t >= 28 && t < 82) {
                    if (t % 9 == 1) {
                        circle(position(), 10, 4, 10, 1.4, .5);
                        fx(Fx.Kind.ARC, position().add(0, 2.4, 0), new Vec3(t * 40, 0, 0), 10, 300, BLOOM, 11);
                        sound(ZenithSounds.SLASH.get(), 4, .8F);
                    }
                    if (t % 18 == 4) shock(onGround(position()), two ? 26 : 18, .7, 8, BLOOM);
                }
            }
            case "swallow" -> {
                if (t < 34) face(tp, 6);
                if (t == 24) sound(ZenithSounds.SYLVARIS_VOICE.get(), 5, .7F);
                if (t == 34) {
                    aim = onGround(position().add(dir(turn).scale(6)));
                    warn(aim, 5, 13);
                }
                if (t == 47) {
                    crush(aim, 5, 24, 0, 0x6a5a3c);
                    for (LivingEntity p : prey(20)) if (flat(p.position().subtract(aim), false).length() < 5.2) {
                        p.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
                        heal(getMaxHealth() * .01F);
                    }
                }
            }
            case "thorns" -> {
                if (t < 30) face(tp, 5);
                if (t == 26) sound(ZenithSounds.VINE.get(), 6, .8F);
                if (t == 34) {
                    crush(onGround(position().add(dir(turn).scale(5))), 3.6, 14, 0, 0x6a5a3c);
                    int rays = two ? 10 : 7;
                    for (int i = 0; i < rays; i++) for (int k = 1; k <= 6; k++) spikes(position().add(dir(turn + i * 360F / rays).scale(2.2 + k * 3.2)), k * 4 + 8, 1.7, 4, 12, 6);
                }
                if (t == 66) for (LivingEntity p : prey(50)) for (int k = 0; k < 5; k++) {
                    Vec3 q = flat(p.position().subtract(position()));
                    spikes(position().add(q.scale(5 + k * 4)), 8 + k * 5, 2, 4.5, 12, 6);
                }
                if (two && t == 92) for (int i = 0; i < 20; i++) spikes(position().add(dir(i * 18).scale(11)), 16, 1.9, 4, 12, 6);
            }
            case "pollen" -> {
                if (t == 20) warn(onGround(position()), 9, 24);
                if (t == 42) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 14, 3, BLOOM, 80);
                    sound(ZenithSounds.GUST.get(), 5, 1);
                }
                if (t >= 42 && t < 114) {
                    double r = 9 + (t - 42) * (two ? .11 : .07);
                    if (t % 3 == 0) fx(Fx.Kind.PETALS, position().add(0, 3, 0), Vec3.ZERO, r, 14, 0xffd86a, 40);
                    if (t % 12 == 0) for (LivingEntity p : prey(40)) if (Math.sqrt(horizontal(p.position())) < r && strike(p, 4, null)) {
                        p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 90, 0));
                    }
                    if (t % 16 == 0) snare(target);
                }
            }
            case "petals" -> {
                face(tp, 3);
                if (t >= 24 && t < 122 && t % (two ? 3 : 5) == 0) {
                    float y = turn + t * 23;
                    ZBolt b = bolt(ZBolt.PETAL, center().add(dir(y).scale(1.8)).add(0, .4, 0), dir(y).scale(.4).add(0, .16, 0), target, 7);
                    if (t % 15 == 0) soundAt(b.position(), ZenithSounds.CUT.get(), 1.4F, 1.7F);
                }
                if (t == 70 && two) for (LivingEntity p : prey(60)) for (int i = 0; i < 8; i++) spikes(p.position().add(dir(i * 45).scale(4.6)), 20, 1.6, 4.5, 9, 6);
            }
            case "ascend" -> {
                if (t == 24) {
                    sound(ZenithSounds.CHARGE.get(), 8, .7F);
                    fx(Fx.Kind.SUN, center(), Vec3.ZERO, 3.4, 0, BLOOM, 42);
                    for (int i = 0; i < 4; i++) if (cut(i)) flag(1 << i, false);
                    fill();
                }
                if (t == 68) {
                    sound(ZenithSounds.SYLVARIS_VOICE.get(), 12, .8F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 28, 0, BLOOM, 24);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xffd8e4, 16);
                    fx(Fx.Kind.PETALS, center(), Vec3.ZERO, 24, 260, BLOOM, 200);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 22, 3, BLOOM, 100);
                    circle(position(), 12, 8, 9, 2.2, .7);
                    shake(1.6, 90, 30);
                }
            }
            case "stagger" -> {
                if (t == 0) sound(ZenithSounds.SYLVARIS_VOICE.get(), 9, 1.5F);
                if (t == 22) crush(onGround(bone("head")), 3.4, 0, 0, 0x6a5a3c);
                if (t > 24 && t < 220 && t % 20 == 0) fx(Fx.Kind.SEAL, bone("heart"), new Vec3(0, 1, 0), 2.6, 0, 0xffffff, 22);
                if (t == 236) {
                    flag(15, false);
                    fill();
                }
            }
            case "death" -> {
                if (t == 2) {
                    flag(15, true);
                    sound(ZenithSounds.SYLVARIS_VOICE.get(), 12, .6F);
                }
                if (t % 5 == 0) fx(Fx.Kind.PETALS, center(), Vec3.ZERO, 8, 24, BLOOM, 90);
            }
            default -> {}
        }
    }

    @Override
    protected void onReset() {
        flag(15, false);
        fill();
    }

    @Override
    protected void onParty(int n) {
        fill();
    }

    @Override
    protected void onPhase(int phase) {}
}
