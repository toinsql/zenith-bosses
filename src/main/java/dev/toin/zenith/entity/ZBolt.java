package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Everything that flies: feathers, boulders, moons, orbs of storm, cannonballs, slag, bubbles, shards, harpoons, small worlds, gears and petals. */
public class ZBolt extends Projectile {
    public static final int FEATHER = 0, BOULDER = 1, MOON = 2, STORM = 3, CANNON = 4, SLAG = 5, WATER = 6, SHARD = 7, HARPOON = 8, PLANET = 9, GEAR = 10, PETAL = 11, HAND = 12, STAR = 13;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ZBolt.class, EntityDataSerializers.INT);
    /** For the hands of the clock: ticks that they still hang in the air. */
    private static final EntityDataAccessor<Integer> HOLD = SynchedEntityData.defineId(ZBolt.class, EntityDataSerializers.INT);
    private LivingEntity prey;
    private float damage = 6;
    /** How often the orb was struck back. */
    public int rally;
    private Vec3 release;

    public ZBolt(EntityType<? extends ZBolt> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    public void setup(LivingEntity owner, int kind, LivingEntity prey, float damage) {
        setOwner(owner);
        entityData.set(KIND, kind);
        this.prey = prey;
        this.damage = damage;
        refreshDimensions();
    }

    /** Hangs still for some ticks, then leaves with the given speed. */
    public ZBolt hold(int ticks, Vec3 v) {
        entityData.set(HOLD, ticks);
        release = v;
        return this;
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public int hold() {
        return entityData.get(HOLD);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0);
        b.define(HOLD, 0);
    }

    private int life() {
        return switch (kind()) {
            case MOON -> 26;
            case STORM -> 260;
            case GEAR -> 70;
            case HAND -> 40 + hold();
            case SHARD, STAR -> 50;
            default -> 130;
        };
    }

    private double gravity() {
        return switch (kind()) {
            case BOULDER -> .045;
            case CANNON, SLAG -> .04;
            case PLANET -> .03;
            case HARPOON -> .008;
            default -> 0;
        };
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (!level().isClientSide) {
            int k = kind();
            if (tickCount > life()) {
                if (k == WATER || k == STORM) blast(position());
                discard();
                return;
            }
            if (k == HAND && tickCount == hold() && release != null) {
                setDeltaMovement(v = release);
                level().playSound(null, getX(), getY(), getZ(), ZenithSounds.SLASH.get(), getSoundSource(), 1, 1.6F);
            }
            boolean chase = prey != null && prey.isAlive();
            if (chase && k == FEATHER && tickCount > 9 && tickCount < 60) v = steer(v, prey, Math.max(.04, .24 - tickCount * .004), Math.min(1.15, .45 + tickCount * .025));
            if (chase && k == PETAL && tickCount > 14 && tickCount < 70) v = steer(v, prey, Math.max(.02, .14 - tickCount * .002), Math.min(.8, .3 + tickCount * .015));
            if (chase && k == WATER && tickCount < 90) v = steer(v, prey, .07, .34);
            if (k == STORM) {
                if (getOwner() instanceof ZBoss b && rally % 2 == 0) {
                    if (chase) v = steer(v, prey, tickCount < 12 ? .1 : .16, .34 + rally * .10);
                } else if (prey instanceof ZBoss b) {
                    v = steer(v, b, 1, 1 + rally * .10);
                    if (b.center().distanceTo(position()) < 2.6) {
                        b.orbBack(this);
                        return;
                    }
                }
            }
            v = v.add(0, -gravity(), 0);
            setDeltaMovement(v);
            if (k == MOON) {
                for (Entity e : level().getEntities(this, getBoundingBox().expandTowards(v).inflate(1.7, .6, 1.7), this::canHitEntity)) hit(e);
            } else if (k == GEAR) {
                roll(v);
                return;
            } else if (!(k == HAND && tickCount < hold())) {
                HitResult hr = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hr.getType() != HitResult.Type.MISS) {
                    burst(hr);
                    return;
                }
            }
        }
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
    }

    private Vec3 steer(Vec3 v, LivingEntity to, double turn, double speed) {
        Vec3 want = (to instanceof ZBoss b ? b.center() : to.position().add(0, to.getBbHeight() * .5, 0)).subtract(position()).normalize();
        Vec3 d = v.lengthSqr() < 1e-6 ? want : v.normalize().lerp(want, turn);
        return (d.lengthSqr() < 1e-6 ? want : d.normalize()).scale(speed);
    }

    /** Rolls over the ground and cuts whatever stands in the way. */
    private void roll(Vec3 v) {
        double x = getX() + v.x, z = getZ() + v.z, y = getOwner() instanceof ZBoss b ? b.ground(x, z, getY() + 2) : getY();
        if (Math.abs(y - getY()) > 3) {
            discard();
            return;
        }
        setPos(x, y, z);
        for (Entity e : level().getEntities(this, getBoundingBox().inflate(1.1, 1.6, 1.1), this::canHitEntity)) hit(e);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (e == getOwner() || e instanceof ZBolt || !e.isAlive()) return false;
        if (kind() == STORM && rally % 2 == 1) return false;
        if (getOwner() instanceof ZBoss) return !(e instanceof ZBoss) && !(e instanceof BossPart) && !(e instanceof Minion) && e instanceof LivingEntity && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
        return e.isPickable();
    }

    private void hit(Entity e) {
        if (getOwner() instanceof ZBoss b) {
            Vec3 f = ZBoss.flat(getDeltaMovement());
            b.strike(e, damage, switch (kind()) {
                case BOULDER, GEAR -> f.scale(1.2).add(0, .5, 0);
                case CANNON, SLAG, SHARD, HAND -> f.scale(.5).add(0, .2, 0);
                default -> null;
            });
        } else if (getOwner() instanceof Player p) {
            if (kind() == HARPOON) e.hurt(damageSources().thrown(this, p), damage);
            else e.hurt(damageSources().indirectMagic(this, p), damage);
        }
    }

    private void fx(Fx.Kind k, Vec3 a, double p, double q, int color, int life) {
        Fx.send((ServerLevel) level(), k, getId(), a, Vec3.ZERO, Vec3.ZERO, p, q, color, life);
    }

    private void sound(Vec3 p, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        level().playSound(null, p.x, p.y, p.z, s, getSoundSource(), vol, pitch);
    }

    private void burst(HitResult hr) {
        Vec3 p = hr.getLocation();
        if (hr instanceof net.minecraft.world.phys.EntityHitResult er && (kind() == FEATHER || kind() == SHARD || kind() == HARPOON || kind() == PETAL || kind() == HAND || kind() == STAR)) hit(er.getEntity());
        blast(p);
        discard();
    }

    private void blast(Vec3 p) {
        ZBoss b = getOwner() instanceof ZBoss z ? z : null;
        switch (kind()) {
            case BOULDER, PLANET -> {
                boolean world = kind() == PLANET;
                int col = world ? 0xff9a5a : Orogath.TEAL;
                if (b != null) {
                    b.circle(p, world ? 7 : 6, 5, damage, 1.2, .6);
                    b.shock(b.onGround(p), world ? 24 : 14, .8, damage * .5F, col);
                }
                fx(Fx.Kind.ROCKS, p, 3, 46, world ? 0xb4734a : 0x6a6e72, 50);
                fx(Fx.Kind.CRACK, p.add(0, .06, 0), world ? 11 : 8, 0, col, 70);
                fx(Fx.Kind.SHAKE, p, 1.3, 50, 0, 16);
                if (world) {
                    fx(Fx.Kind.NOVA, p.add(0, 1, 0), 9, 0, col, 18);
                    fx(Fx.Kind.DUST, p, 8, 40, 0xc08a62, 44);
                }
                sound(p, ZenithSounds.IMPACT.get(), 5, .9F);
            }
            case CANNON -> {
                if (b != null) b.circle(p, 3.2, 3, damage, .8, .45);
                else for (Entity e : level().getEntities(this, getBoundingBox().move(p.subtract(position())).inflate(3), this::canHitEntity)) hit(e);
                fx(Fx.Kind.BURST, p.add(0, .4, 0), 30, .9, 0x4dffc0, 24);
                fx(Fx.Kind.ROCKS, p, 1.6, 12, 0x565c5a, 32);
                fx(Fx.Kind.DUST, p, 3, 16, 0x5d6f68, 30);
                fx(Fx.Kind.CRACK, p.add(0, .06, 0), 3.6, 0, 0x4dffc0, 44);
                fx(Fx.Kind.SHAKE, p, .5, 26, 0, 8);
                sound(p, ZenithSounds.IMPACT.get(), 2.6F, 1.35F);
            }
            case SLAG -> {
                if (b != null) {
                    b.circle(p, 3, 3, damage, .5, .35);
                    if (b instanceof Ignaroth i) i.pool(p, 2.8, 110);
                }
                fx(Fx.Kind.BURST, p.add(0, .4, 0), 34, 1, 0xff7a1e, 28);
                fx(Fx.Kind.ROCKS, p, 1.4, 10, 0x3a2018, 30);
                sound(p, ZenithSounds.FIRE.get(), 2.4F, 1);
            }
            case WATER -> {
                for (Entity e : level().getEntities(this, getBoundingBox().move(p.subtract(position())).inflate(1.4), this::canHitEntity)) {
                    hit(e);
                    // Caught in a bubble: lifted for a moment.
                    if (b != null && e instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 22, 1, false, false));
                }
                fx(Fx.Kind.BURST, p, 24, .6, 0x5fe6ff, 22);
                sound(p, ZenithSounds.SPLASH.get(), 1.6F, 1.3F);
            }
            case STORM -> {
                if (b != null) b.circle(p, 3.4, 4, damage, .9, .5);
                fx(Fx.Kind.NOVA, p, 4.6, 0, 0x9fdcff, 10);
                fx(Fx.Kind.BURST, p, 40, 1.1, 0x9fdcff, 24);
                sound(p, ZenithSounds.THUNDER.get(), 2, 1.6F);
            }
            case SHARD, HAND -> {
                fx(Fx.Kind.BURST, p, 10, .5, kind() == HAND ? 0xffc24a : 0xbfe0ff, 16);
                sound(p, ZenithSounds.GLASS.get(), .8F, 1.5F);
            }
            case HARPOON -> {
                fx(Fx.Kind.BURST, p, 16, .6, 0xffe0a0, 18);
                sound(p, ZenithSounds.CLANG.get(), 2, 1);
            }
            case PETAL, STAR -> fx(Fx.Kind.BURST, p, 10, .45, kind() == PETAL ? 0xff7d9c : 0xbfd4ff, 18);
            default -> {
                for (Entity e : level().getEntities(this, getBoundingBox().move(p.subtract(position())).inflate(.8), this::canHitEntity)) hit(e);
                fx(Fx.Kind.BURST, p, 14, .55, Heliarch.GOLD, 20);
                sound(p, ZenithSounds.CUT.get(), 1.1F, 1.5F);
            }
        }
    }

    // ---- the orb that can be struck back ----
    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (kind() != STORM || rally % 2 == 1 || !(s.getEntity() instanceof Player p) || !(getOwner() instanceof ZBoss b)) return false;
        if (level().isClientSide) return true;
        rally++;
        prey = b;
        tickCount = 0;
        setDeltaMovement(p.getLookAngle());
        fx(Fx.Kind.NOVA, position(), 2.2, 0, 0xffffff, 8);
        fx(Fx.Kind.BURST, position(), 24, 1, 0x9fdcff, 18);
        sound(position(), ZenithSounds.CLANG.get(), 2.4F, 1.3F + rally * .06F);
        return true;
    }

    /** The boss bats it back at someone. */
    void serve(LivingEntity to) {
        rally++;
        prey = to;
        tickCount = 0;
        setDeltaMovement(to.position().subtract(position()).normalize().scale(.5));
        fx(Fx.Kind.NOVA, position(), 2.6, 0, 0x9fdcff, 8);
        sound(position(), ZenithSounds.CLANG.get(), 2.6F, 1.1F + rally * .06F);
    }

    @Override
    public boolean isPickable() {
        return kind() == STORM && rally % 2 == 0;
    }

    @Override
    public float getPickRadius() {
        return .8F;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 200 * 200;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
}
