package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.api.BossEvent;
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
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ismaré, Mother of the Flood. The phase is her form: 1 on her island, 2 with six wings, 3 beyond the veil with the dragon
 * and four crystals that shield her. The fourth is Titan.
 */
public class Ismare extends ZBoss {
    public static final int GOLD = 0xffd98a, TIDE = 0x4fd8ff, VEIL = 0xc86bff;
    public static final String ALLY = "zenith_ally";
    private static final int SHIELD = 4;
    private final List<ZProp> crystals = new ArrayList<>();
    private EnderDragon dragon;
    private int dragonBack = -1, open, sweep = 1;
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO, to = Vec3.ZERO;
    private boolean leaving;
    /** Radius of the open ground around her place. */
    private double reach = 40;

    public Ismare(EntityType<? extends Ismare> type, Level level) {
        super(type, level, Rig.of("ismare"));
        if (!level.isClientSide) scaleHealth(620);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 620).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 3).add(Attributes.FOLLOW_RANGE, 120).add(Attributes.SAFE_FALL_DISTANCE, 1000);
    }

    public void setReach(double r) {
        reach = Math.clamp(r, 14, 90);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putDouble("Reach", reach);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("Reach")) setReach(t.getDouble("Reach"));
    }

    @Override
    public void play(String clip) {
        super.play(form(clip));
    }

    private String form(String clip) {
        return phase() >= 2 && hasClip(clip + "2") ? clip + "2" : clip;
    }

    @Override
    protected boolean playing(String clip) {
        return animator.clip().equals(form(clip));
    }

    public boolean shielded() {
        return (flags() & SHIELD) != 0;
    }

    @Override
    protected String damageType() {
        return "flood";
    }

    @Override
    protected float maxPosture() {
        return 170;
    }

    @Override
    protected int firstPhase() {
        return phase() == 3 ? 3 : 1;
    }

    @Override
    protected float phaseThreshold() {
        return -1;
    }

    @Override
    public int color() {
        return phase() == 1 ? TIDE : phase() == 2 ? GOLD : VEIL;
    }

    @Override
    public int postureColor() {
        return 0xfff2c8;
    }

    @Override
    public Vec3 center() {
        return position().add(0, 6.4, 0);
    }

    @Override
    protected int restTime() {
        return phase() == 1 ? 18 + random.nextInt(16) : 8 + random.nextInt(12);
    }

    // ---- between the forms ----
    /** Called by the trial when she arrives beyond the veil. */
    public void arrive() {
        setPhase(3);
        scaleHealth(760);
        setHealth(getMaxHealth());
        awaken();
        clearFire();
        begin("ascend");
        for (EnderDragon d : level().getEntitiesOfClass(EnderDragon.class, getBoundingBox().inflate(400))) if (d.getTags().contains(ALLY)) d.discard();
        raise();
        flag(SHIELD, true);
    }

    @Override
    public void die(DamageSource src) {
        if (level().isClientSide || leaving || dying) return;
        setHealth(1);
        killer = src;
        clearLoose();
        if (phase() == 1) {
            setPhase(2);
            var a = getAttribute(Attributes.MAX_HEALTH);
            if (a != null) a.setBaseValue(a.getBaseValue() * 1.12);
            begin("ascend");
            BossEvent.post(this, BossEvent.Moment.PHASE);
            fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xffffff, 14);
            return;
        }
        // She does not die here: she goes on to the next sky.
        leaving = true;
        begin("leave");
        BossEvent.post(this, BossEvent.Moment.LEAVE);
        fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .5, 0, 0xffffff, 16);
        dropCrystals();
        if (dragon != null) dragon.kill();
        if (level() instanceof ServerLevel w) Trial.prepare(w, phase() + 1);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (leaving && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (shielded() && !"stagger".equals(attack)) {
            if (!level().isClientSide && s.getEntity() instanceof LivingEntity) {
                fx(Fx.Kind.SEAL, center(), s.getEntity().position().subtract(position()).normalize(), 3.4, 0, VEIL, 12);
                sound(ZenithSounds.CLANG.get(), 2, 1.3F);
            }
            amount *= .12F;
        }
        return super.hurt(s, amount);
    }

    @Override
    public boolean rising() {
        return super.rising() || leaving;
    }

    // ---- crystals and dragon ----
    private void raise() {
        dropCrystals();
        for (int i = 0; i < 4; i++) {
            Vec3 g = onGround(home().add(dir(45 + i * 90).scale(27)));
            crystals.add(prop(ZProp.OBELISK, g, 26 + 14 * Math.min(8, fighters.size())));
            fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1.4, 0, VEIL, 50);
        }
        flag(SHIELD, true);
    }

    private void dropCrystals() {
        for (ZProp p : crystals) if (!p.isRemoved()) p.discard();
        crystals.clear();
        flag(SHIELD, false);
    }

    @Override
    protected void propBroken(ZProp p) {
        crystals.remove(p);
        if (!crystals.isEmpty() || phase() != 3 || leaving) return;
        flag(SHIELD, false);
        open = 900;
        addPosture(1);
    }

    private void callDragon() {
        if (!(level() instanceof ServerLevel w)) return;
        dragon = EntityType.ENDER_DRAGON.create(w);
        if (dragon == null) return;
        dragon.addTag(ALLY);
        dragon.setPersistenceRequired();
        dragon.moveTo(home().x, home().y + 60, home().z + 70, 180, 0);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        w.addFreshEntity(dragon);
        fx(Fx.Kind.GROUND, home().add(0, .2, 0), Vec3.ZERO, 12, 6, VEIL, 70);
        soundAt(home(), net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, 16, 1);
    }

    /** Blows on the dragon wound her too. */
    public void share(float amount) {
        if (leaving || phase() != 3) return;
        setHealth(Math.max(1, getHealth() - amount * .25F));
    }

    private void companions() {
        if (phase() != 3 || leaving) return;
        if (dragon != null && dragon.isRemoved() && dragon.getRemovalReason() != RemovalReason.KILLED) callDragon();
        if (dragon != null && (dragon.isRemoved() || dragon.isDeadOrDying())) {
            dragon = null;
            dragonBack = 1500;
            if (!"stagger".equals(attack)) {
                fx(Fx.Kind.BURST, center(), Vec3.ZERO, 90, 1.4, VEIL, 40);
                addPosture(1);
            }
        }
        if (dragon == null && dragonBack >= 0 && dragonBack-- == 0) callDragon();
        if (dragon != null && tickCount % 40 == 0) {
            fx(Fx.Kind.LINK, center(), dragon.position(), .3, dragon.getId(), VEIL, 41);
            command();
        }
        if (tickCount % 20 == 0) for (ZProp c : crystals) fx(Fx.Kind.LINK, center(), c.position().add(0, 4.6, 0), .34, c.getId(), VEIL, 21);
    }

    /** The dragon does not circle on its own: she sends it through the arena again and again. */
    private void command() {
        var m = dragon.getPhaseManager();
        var now = m.getCurrentPhase().getPhase();
        if (now == EnderDragonPhase.HOVERING || now == EnderDragonPhase.LANDING_APPROACH || now == EnderDragonPhase.LANDING || now == EnderDragonPhase.TAKEOFF) m.setPhase(EnderDragonPhase.HOLDING_PATTERN);
        else if (now != EnderDragonPhase.HOLDING_PATTERN) return;
        if (sweep-- > 0) return;
        LivingEntity p = getTarget();
        if (p == null) return;
        sweep = 2 + random.nextInt(3);
        soundAt(dragon.position(), net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, 12, .9F);
        if (random.nextInt(3) == 0) {
            m.setPhase(EnderDragonPhase.STRAFE_PLAYER);
            m.getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(p);
            return;
        }
        Vec3 to = onGround(p.position()), d = flat(to.subtract(dragon.position()), true);
        fx(Fx.Kind.WARN_LINE, to.subtract(d.scale(26)).add(0, .12, 0), to.add(d.scale(20)).add(0, .12, 0), 3.4, 0, 0xff3b6b, 38);
        after(12, () -> {
            if (dragon == null || dragon.isRemoved()) return;
            m.setPhase(EnderDragonPhase.CHARGING_PLAYER);
            m.getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(to.add(0, 3, 0));
        });
    }

    @Override
    protected void customServerAiStep() {
        companions();
        if (open > 0) open--;
        super.customServerAiStep();
    }

    // ---- brain ----
    @Override
    protected String choose(LivingEntity target, double dist) {
        int n = phase();
        if (n == 3 && crystals.isEmpty() && open <= 0 && !last.equals("pact")) return "pact";
        List<String> bag = new ArrayList<>();
        if (dist < 12) add(bag, "trident", 5);
        add(bag, "wave", 3);
        add(bag, "rain", 3);
        add(bag, "bubble", 2);
        add(bag, "beam", dist > 10 ? 4 : 2);
        if (n >= 2) {
            add(bag, "feathers", 3);
            add(bag, "dive", dist > 9 ? 5 : 2);
            add(bag, "lances", 3);
            if (getHealth() < getMaxHealth() * .72F) add(bag, "flood", 3);
        }
        return draw(bag);
    }

    @Override
    protected void roam(LivingEntity target, double dist) {
        face(target.position(), 7);
        double v = dist > 9 ? phase() >= 2 ? .3 : .22 : dist < 5 ? -.1 : 0;
        Vec3 d = dir(getYRot()), m = d.scale(v).add(new Vec3(-d.z, 0, d.x).scale(.07 * Math.sin(tickCount * .02)));
        setDeltaMovement(m.x, getDeltaMovement().y + (horizontalCollision && onGround() ? .5 : 0), m.z);
        String want = v > 0 ? "walk" : "idle";
        if (!playing(want)) play(want);
    }

    private void lunge(Vec3 tp, double most, double gap) {
        Vec3 d = dir(getYRot()).scale(Math.min(most, Math.max(0, Math.sqrt(horizontal(tp)) - gap) * .4));
        setDeltaMovement(d.x, getDeltaMovement().y, d.z);
    }

    private void crescent(float roll, float dmg) {
        Vec3 d = dir(getYRot()).scale(1.05), s = position().add(0, 2, 0);
        fx(Fx.Kind.CRESCENT, s, d, 8, roll, color(), 26);
        java.util.Set<Integer> hit = new java.util.HashSet<>();
        runKeep(t -> {
            Vec3 p = s.add(d.scale(t));
            for (LivingEntity e : prey(50)) if (e.position().add(0, 1, 0).distanceTo(p) < 3.6 && !hit.contains(e.getId()) && strike(e, dmg, d.scale(.6).add(0, .3, 0))) hit.add(e.getId());
            return t < 26;
        });
    }

    @Override
    protected void attackTick(String a, int t, LivingEntity target) {
        Vec3 tp = target == null ? position().add(dir(getYRot()).scale(10)) : target.position();
        int n = phase();
        boolean two = n >= 2;
        setDeltaMovement(getDeltaMovement().multiply(.5, 1, .5));
        switch (a) {
            case "spawn" -> {
                if (t == 2) {
                    fx(Fx.Kind.PILLAR, onGround(position()), Vec3.ZERO, 3, 0, GOLD, 120);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 14, 0, TIDE, 190);
                    sound(ZenithSounds.CHIME.get(), 8, .6F);
                }
                if (t == 60) sound(ZenithSounds.WAVE.get(), 8, .7F);
                if (t == 120) {
                    sound(ZenithSounds.ISMARE_VOICE.get(), 14, 1);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 30, 0, GOLD, 28);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.6, 0, 0, 26);
                    fx(Fx.Kind.RING_WALL, onGround(position()), Vec3.ZERO, new Vec3(0, 44, 0), 6, 12, TIDE, 46);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .4, 0, 0xfff2d0, 16);
                    shake(1.4, 120, 44);
                }
            }
            case "trident" -> {
                if (t < 20 || t > 26 && t < 36 || t > 40 && t < 48) face(tp, 10);
                if (t == 20 || t == 48) lunge(tp, 1.5, 6);
                if (t == 23 || t == 38) {
                    cone(position(), getYRot(), 10, 75, 2, 6, 17, 1, .35);
                    fx(Fx.Kind.ARC, position().add(0, 3, 0), new Vec3(getYRot(), 5, t == 23 ? 6 : 174), 10, 210, color(), 13);
                    sound(ZenithSounds.SLASH.get(), 3, .9F);
                    if (two) crescent(t == 23 ? 10 : -10, 12);
                }
                if (t == 50) {
                    Vec3 s = position().add(0, 2.4, 0), e = s.add(dir(getYRot()).scale(13));
                    beam(s, e, 1.3, 21);
                    fx(Fx.Kind.CUT, s, e.add(dir(getYRot()).scale(8)), 1, 0, 0xffffff, 14);
                    crush(onGround(e), 3, 12, two ? 22 : 0, 0x8fb7c4);
                    sound(ZenithSounds.CUT.get(), 5, .8F);
                }
            }
            case "wave" -> {
                if (t < 40) face(tp, 6);
                if (t == 26) sound(ZenithSounds.ISMARE_VOICE.get(), 7, 1.2F);
                if (t == 48 || t == 92 || two && t == 70) {
                    int k = two ? 2 : 1;
                    for (int i = 0; i < k; i++) {
                        float y = yawTo(tp) + (i == 0 ? 0 : 90);
                        Vec3 f = dir(y);
                        wave(new Vec3(home().x, home().y, home().z).add(f.scale(-reach + 2)), f, reach, 8, (random.nextDouble() - .5) * reach * .75, two ? 3.4 : 4, 1, (int) (reach * 2) - 2, 17);
                    }
                    sound(ZenithSounds.WAVE.get(), 10, .9F);
                    shake(.6, 100, 30);
                }
            }
            case "rain" -> {
                if (t == 16) fx(Fx.Kind.SEAL, position().add(0, 20, 0), new Vec3(0, 1, 0), 18, 0, color(), 108);
                if (t >= 26 && t < 120) {
                    if (t % (two ? 3 : 5) == 0) for (LivingEntity p : prey(70)) meteor((random.nextInt(4) == 0 ? lead(p, 14) : p.position().add(random.nextGaussian() * 7, 0, random.nextGaussian() * 7)), 22, 2.4, 11, .55);
                    // A ring that closes and opens leaves room to stand between its lances.
                    if (t == 50 || t == 84) {
                        double off = random.nextDouble() * 60;
                        for (int r = 1; r <= Math.min(5, (int) (reach / 9)); r++) for (int i = 0; i < 6 * r; i++) meteor(home().add(dir((float) (off + i * 60F / r)).scale(r * 6.2)), 24 + r * 4, 2.5, 12, .6);
                    }
                }
            }
            case "bubble" -> {
                if (t == 44) {
                    sound(ZenithSounds.SPLASH.get(), 7, 1.2F);
                    int k = two ? 16 : 11;
                    for (int i = 0; i < k; i++) bolt(ZBolt.WATER, center(), dir(i * 360F / k).add(0, .35, 0).scale(.6), target, 9);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 7, 0, TIDE, 14);
                }
                if (two && t == 66) for (LivingEntity p : prey(60)) bolt(ZBolt.WATER, center().add(0, 3, 0), new Vec3(0, .4, 0), p, 9);
            }
            case "beam" -> {
                if (t < 46) face(tp, 5);
                if (t == 12) sound(ZenithSounds.CHARGE.get(), 8, .9F);
                if (t == 38) {
                    Vec3 s = dir(getYRot() + 90);
                    from = onGround(tp.add(s.scale(18)));
                    to = onGround(tp.add(s.scale(-18)));
                    warnLine(from, to, 2.2, 13);
                }
                if (t == 52) {
                    fx(Fx.Kind.BEAM_SWEEP, bone("blade_b"), from, to, 1.8, animator.rig.bone("blade_b"), color(), 70);
                    sound(ZenithSounds.BEAM.get(), 9, 1);
                    shake(.5, 90, 66);
                }
                if (t >= 52 && t < 122) {
                    Vec3 tip = Heliarch.sweep(from, to, (t - 52) / 70.0);
                    beam(bone("blade_b"), tip, 1.3, 16);
                    if (two && t % 4 == 0) {
                        Vec3 g = onGround(tip.add(0, 1, 0));
                        after(18, () -> {
                            circle(g, 2.6, 6, 11, .3, .7);
                            fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 1.8, 9, color(), 22);
                        });
                        warn(g, 2.6, 18);
                    }
                }
            }
            case "ascend" -> {
                if (t == 2) sound(ZenithSounds.ISMARE_VOICE.get(), 9, .7F);
                if (t == 30) {
                    heal(getMaxHealth());
                    fx(Fx.Kind.SUN, center(), Vec3.ZERO, 5, 0, color(), 68);
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .08, 0), Vec3.ZERO, 24, 0, color(), 150);
                }
                if (t > 30 && t < 96 && t % 8 == 0) drag(position(), 30, .12);
                if (t == 100) {
                    if (phase() == 3) callDragon();
                    sound(ZenithSounds.ISMARE_VOICE.get(), 16, .85F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 44, 0, color(), 32);
                    fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .8, 0, 0xfff6de, 24);
                    fx(Fx.Kind.RIPPLE, center(), Vec3.ZERO, 1.9, 0, 0, 30);
                    fx(Fx.Kind.PETALS, center(), Vec3.ZERO, 26, 200, 0xfff2d0, 160);
                    circle(position(), 12, 9, 8, 2.4, .8);
                    shake(1.9, 140, 40);
                }
            }
            case "feathers" -> {
                face(tp, 6);
                if (t >= 26 && t < 98 && t % 2 == 0) {
                    float y = getYRot() + (t % 4 == 0 ? 70 : -70) + random.nextInt(50) - 25;
                    bolt(ZBolt.FEATHER, center().add(dir(y).scale(3)).add(0, 1 + random.nextInt(3), 0), dir(y).scale(.7).add(0, .35, 0), pick(target), 7);
                    if (t % 12 == 0) sound(ZenithSounds.CUT.get(), 2, 1.5F);
                }
            }
            case "dive" -> {
                if (t < 34) face(tp, 9);
                if (t == 30) {
                    aim = onGround(position().add(dir(getYRot()).scale(Math.min(34, Math.sqrt(horizontal(tp)) + 6))));
                    from = position();
                    warnLine(onGround(from), aim, 2.6, 13);
                    warn(aim, 6, 27);
                    sound(ZenithSounds.ISMARE_VOICE.get(), 7, 1.3F);
                }
                if (t >= 42 && t < 56) {
                    Vec3 p = from.lerp(aim, Math.min(1, (t - 41) / 14.0));
                    setPos(p.x, onGround(p.add(0, 2, 0)).y + .2, p.z);
                    circle(position(), 3.6, 6, 18, 1.3, .7);
                    if (t % 2 == 0) fx(Fx.Kind.AFTERIMAGE, position(), new Vec3(getYRot(), 0, 0), 0, 0, color(), 16);
                }
                if (t == 57) {
                    crush(aim, 6, 20, 28, 0x8fb7c4);
                    if (n == 3) for (int i = 0; i < 8; i++) spikes(aim.add(dir(i * 45).scale(9)), 14, 2.2, 6, 12, 9);
                }
            }
            case "lances" -> {
                if (t < 100) face(tp, 7);
                if (t == 26 || t == 62) for (LivingEntity p : prey(70)) {
                    // Lines of light that cross where each player stands.
                    float q = random.nextFloat() * 180;
                    for (int i = 0; i < (two ? 4 : 3); i++) {
                        Vec3 c = p.position().add(random.nextGaussian() * 2, 1, random.nextGaussian() * 2), d = dir(q + i * 47);
                        Vec3 s = c.add(d.scale(-34)), e = c.add(d.scale(34));
                        fx(Fx.Kind.CUT, s, e, .8, 18, color(), 30);
                        after(18, () -> beam(s, e, .8, 14));
                    }
                }
                if (t == 44 || t == 80) sound(ZenithSounds.CUT.get(), 7, .9F);
                if (t == 90) warn(onGround(position().add(dir(getYRot()).scale(8))), 6, 16);
                if (t == 106) crush(onGround(position().add(dir(getYRot()).scale(8))), 6, 20, 30, 0x8fb7c4);
            }
            case "flood" -> flood(t);
            case "pact" -> {
                if (t == 24) {
                    sound(ZenithSounds.CHARGE.get(), 8, .6F);
                    raise();
                }
                if (t >= 40 && t < 140 && t % 7 == 0) for (LivingEntity p : prey(70)) meteor(lead(p, 12), 22, 2.8, 12, .7);
                if (t == 140) {
                    sound(ZenithSounds.ISMARE_VOICE.get(), 9, .9F);
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 26, 0, VEIL, 24);
                }
            }
            case "stagger" -> {
                if (t == 0) sound(ZenithSounds.ISMARE_VOICE.get(), 9, 1.35F);
            }
            case "leave" -> {
                if (t == 4) sound(ZenithSounds.ISMARE_VOICE.get(), 12, .8F);
                if (t == 60) {
                    fx(Fx.Kind.GROUND, onGround(position()).add(0, .1, 0), Vec3.ZERO, 34, 6, phase() == 2 ? VEIL : 0x8fa8ff, 76);
                    sound(ZenithSounds.RIFT.get(), 14, .8F);
                }
                if (t > 64 && t % 4 == 0) drag(position(), 60, .18);
                if (t == 100) {
                    fx(Fx.Kind.NOVA, center(), Vec3.ZERO, 40, 0, color(), 26);
                    shake(1.6, 140, 30);
                }
                if (t == 114) fx(Fx.Kind.FLASH, center(), Vec3.ZERO, .95, 0, phase() == 2 ? 0xc79bff : 0x8ea6ff, 36);
                if (t == 126 && level() instanceof ServerLevel w) {
                    Trial.cross(w, this, phase() + 1);
                    discard();
                }
            }
            default -> {}
        }
    }

    /** The sea rises over everything. Only the lit circles stay dry, and they move. */
    private void flood(int t) {
        Vec3 c = onGround(home());
        if (t == 20) {
            sound(ZenithSounds.ISMARE_VOICE.get(), 12, .8F);
            fx(Fx.Kind.RING_WALL, c, Vec3.ZERO, new Vec3(0, reach, 0), reach + 4, 16, TIDE, 170);
            sound(ZenithSounds.WAVE.get(), 12, .5F);
        }
        int[] beats = {44, 88, 132};
        for (int i = 0; i < 3; i++) if (t == beats[i]) {
            int k = Math.max(2, Math.min(5, 1 + (int) level().players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).count()) + 1);
            float off = random.nextFloat() * 360;
            List<Vec3> dry = new ArrayList<>();
            for (int j = 0; j < k; j++) {
                Vec3 g = onGround(c.add(dir(off + j * 360F / k).scale(reach * (.2 + random.nextDouble() * .25))));
                dry.add(g);
                fx(Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, 4.2, 5, GOLD, 44);
                fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1.2, 0, GOLD, 44);
            }
            sound(ZenithSounds.CHIME.get(), 9, 1 + i * .12F);
            after(36, () -> {
                for (LivingEntity p : prey(reach + 14)) {
                    boolean safe = false;
                    for (Vec3 g : dry) if (p.position().subtract(g).horizontalDistance() < 4.4) safe = true;
                    if (!safe) strike(p, 24, new Vec3(0, .9, 0));
                }
                for (int j = 0; j < 26; j++) {
                    double q = random.nextDouble() * Math.TAU, r = 4 + (reach - 8) * Math.sqrt(random.nextDouble());
                    Vec3 g = onGround(c.add(Math.cos(q) * r, 0, Math.sin(q) * r));
                    boolean far = true;
                    for (Vec3 s : dry) if (s.distanceTo(g) < 6) far = false;
                    if (far) fx(Fx.Kind.GEYSER, g, Vec3.ZERO, 2.6, 13, TIDE, 26);
                }
                fx(Fx.Kind.GROUND, c.add(0, .07, 0), Vec3.ZERO, reach, 0, TIDE, 22);
                shake(1.2, 120, 16);
                sound(ZenithSounds.SPLASH.get(), 12, .6F);
            });
        }
        if (t == 186) {
            crush(onGround(position().add(dir(getYRot()).scale(6))), 7, 20, 40, 0x8fb7c4);
            wave(home(), dir(getYRot()), reach, 8, 0, 5, 1, (int) reach, 16);
        }
    }

    private LivingEntity pick(LivingEntity t) {
        List<LivingEntity> l = prey(80);
        return l.isEmpty() ? t : l.get(random.nextInt(l.size()));
    }

    @Override
    protected void onReset() {
        open = 0;
    }

    @Override
    protected void onPhase(int phase) {}

    @Override
    public void remove(RemovalReason r) {
        if (!level().isClientSide && r.shouldDestroy()) {
            dropCrystals();
            if (dragon != null && !dragon.isRemoved() && !dragon.isDeadOrDying()) dragon.discard();
        }
        super.remove(r);
    }
}
