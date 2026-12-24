package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Homing feathers, thrown boulders and the crescents of the player's blade. */
public class ZBolt extends Projectile {
    public static final int FEATHER = 0, BOULDER = 1, MOON = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ZBolt.class, EntityDataSerializers.INT);
    private LivingEntity prey;
    private float damage = 6;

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

    public int kind() {
        return entityData.get(KIND);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (!level().isClientSide) {
            if (tickCount > (kind() == MOON ? 26 : 130)) {
                discard();
                return;
            }
            if (kind() == FEATHER && tickCount > 9 && prey != null && prey.isAlive() && tickCount < 60) {
                Vec3 want = prey.position().add(0, prey.getBbHeight() * .5, 0).subtract(position()).normalize();
                double speed = Math.min(1.15, .45 + tickCount * .025);
                // Turning fades with age, so a late sidestep always works.
                double turn = Math.max(.04, .24 - tickCount * .004);
                v = v.normalize().lerp(want, turn).normalize().scale(speed);
            }
            if (kind() == BOULDER) v = v.add(0, -.045, 0);
            setDeltaMovement(v);
            if (kind() == MOON) {
                for (Entity e : level().getEntities(this, getBoundingBox().expandTowards(v).inflate(1.7, .6, 1.7), this::canHitEntity)) hit(e);
            } else {
                HitResult hr = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hr.getType() != HitResult.Type.MISS) {
                    if (kind() == BOULDER) setPos(hr.getLocation());
                    burst(hr);
                    return;
                }
            }
        }
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (e == getOwner() || e instanceof ZBolt || !e.isAlive()) return false;
        if (getOwner() instanceof ZBoss) return !(e instanceof ZBoss) && !(e instanceof BossPart) && e instanceof LivingEntity;
        return e.isPickable();
    }

    private void hit(Entity e) {
        if (getOwner() instanceof ZBoss b) b.strike(e, damage, kind() == BOULDER ? getDeltaMovement().multiply(1, 0, 1).normalize().scale(1.2).add(0, .5, 0) : null);
        else if (getOwner() instanceof Player p) e.hurt(damageSources().indirectMagic(this, p), damage);
    }

    private void burst(HitResult hr) {
        Vec3 p = hr.getLocation();
        ServerLevel s = (ServerLevel) level();
        if (kind() == BOULDER) {
            if (getOwner() instanceof ZBoss b) {
                b.circle(p, 6, 5, damage, 1.2, .6);
                b.shock(b.onGround(p), 14, .8, damage * .5F, Orogath.TEAL);
            }
            Fx.send(s, Fx.Kind.ROCKS, getId(), p, Vec3.ZERO, Vec3.ZERO, 3, 46, 0x6a6e72, 50);
            Fx.send(s, Fx.Kind.CRACK, getId(), p.add(0, .06, 0), Vec3.ZERO, Vec3.ZERO, 8, 0, Orogath.TEAL, 70);
            Fx.send(s, Fx.Kind.SHAKE, getId(), p, Vec3.ZERO, Vec3.ZERO, 1.3, 50, 0, 16);
            level().playSound(null, p.x, p.y, p.z, ZenithSounds.IMPACT.get(), getSoundSource(), 5, .9F);
        } else {
            for (Entity e : level().getEntities(this, getBoundingBox().move(p.subtract(position())).inflate(.8), this::canHitEntity)) hit(e);
            Fx.send(s, Fx.Kind.BURST, getId(), p, Vec3.ZERO, Vec3.ZERO, 14, .55, Heliarch.GOLD, 20);
            level().playSound(null, p.x, p.y, p.z, ZenithSounds.CUT.get(), getSoundSource(), 1.1F, 1.5F);
        }
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 200 * 200;
    }

    @Override
    public boolean isPickable() {
        return false;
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
