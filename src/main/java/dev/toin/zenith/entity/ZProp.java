package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Animator;
import dev.toin.zenith.rig.Rig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Things that belong to a fight and are not alive: crystals, hourglasses, the ghost ship. */
public class ZProp extends Entity {
    public static final int OBELISK = 0, HOURGLASS = 1, SHIP = 2, PILLAR = 3, SEAL = 4, PYLON = 5, WRECK = 6, STAR = 7, HEART = 8, BUBBLE = 9, CRADLE = 10;
    public static final String[] NAMES = {"obelisk", "hourglass", "ship", "pillar", "seal", "pylon", "wreck", "star", "heart", "bubble", "cradle"};
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ZProp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CLIP = SynchedEntityData.defineId(ZProp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LIFE = SynchedEntityData.defineId(ZProp.class, EntityDataSerializers.FLOAT);
    public Animator animator;
    private ZBoss owner;
    private float hp = 20, full = 20;
    private int serial, fading = -1;
    /** Place in its ring, for the ones that turn around her. */
    int slot;

    public ZProp(EntityType<? extends ZProp> type, Level level) {
        super(type, level);
        noCulling = true;
        noPhysics = true;
        animator = new Animator(Rig.of(NAMES[0]), "idle");
    }

    public ZProp setup(ZBoss owner, int kind, float hp) {
        this.owner = owner;
        this.hp = full = hp;
        entityData.set(KIND, kind);
        animator = new Animator(Rig.of(NAMES[kind]), "idle");
        refreshDimensions();
        return this;
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public float life() {
        return entityData.get(LIFE);
    }

    public int color() {
        return switch (kind()) {
            case OBELISK -> 0xc86bff;
            case HOURGLASS -> 0xffc24a;
            case PILLAR, WRECK, CRADLE -> 0x4fd8ff;
            case SEAL, BUBBLE -> 0x58b4ff;
            case PYLON -> 0xc86bff;
            case STAR -> 0xff8a35;
            case HEART -> 0x8fe6ff;
            default -> 0x3dffb4;
        };
    }

    public void play(String clip) {
        serial = serial + 1 & 255;
        entityData.set(CLIP, serial << 8 | animator.rig.clip(clip));
        animator.play(animator.rig.clip(clip), tickCount, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0);
        b.define(CLIP, 0);
        b.define(LIFE, 1F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (animator == null) return;
        if (key == KIND) {
            if (!animator.rig.name.equals(NAMES[kind()])) animator = new Animator(Rig.of(NAMES[kind()]), "idle");
            refreshDimensions();
        }
        if (key == CLIP && level().isClientSide) animator.play(Math.min(entityData.get(CLIP) & 255, animator.rig.clips.length - 1), tickCount, 0);
    }

    @Override
    public EntityDimensions getDimensions(Pose p) {
        return switch (kind()) {
            case HOURGLASS -> EntityDimensions.scalable(2.2F, 4);
            case SHIP, WRECK, CRADLE -> EntityDimensions.scalable(1, 1);
            case PILLAR -> EntityDimensions.scalable(3.4F, 8);
            case SEAL -> EntityDimensions.scalable(2.8F, 4);
            case PYLON -> EntityDimensions.scalable(3.4F, 8);
            case STAR -> EntityDimensions.scalable(8, 8);
            case HEART -> EntityDimensions.scalable(3.4F, 5);
            case BUBBLE -> EntityDimensions.scalable(4.4F, 4.4F);
            default -> EntityDimensions.scalable(2.6F, 6.6F);
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (owner == null || owner.isRemoved() || owner.dying && kind() != HEART) {
            if (kind() == SHIP && owner != null && owner.dying && tickCount < 100000) {
                // The ship goes down with its captain.
                if (!animator.clip().equals("sink")) {
                    play("sink");
                    tickCount = 0;
                }
                if (tickCount > 158) discard();
                return;
            }
            discard();
            return;
        }
        if (fading >= 0 && fading-- == 0) {
            discard();
            return;
        }
        if (fading == (kind() == WRECK ? 48 : 28) && (kind() == WRECK || kind() == PILLAR)) play("sink");
        if (animator.clip().equals("hurt") && animator.time(tickCount) > 12 || animator.clip().equals("fire") && animator.time(tickCount) > 30) play("idle");
    }

    /** Goes away by itself after this many ticks. */
    void fade(int ticks) {
        fading = ticks;
    }

    private boolean breakable() {
        return switch (kind()) {
            case SHIP, PILLAR, WRECK, CRADLE -> false;
            default -> true;
        };
    }

    /** Whoever is inside hangs in the middle of the water. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
        return new Vec3(0, .8, 0);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    public void sail(Vec3 p, float yaw) {
        setPos(p);
        setYRot(yaw);
    }

    @Override
    public boolean isPickable() {
        return breakable();
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (!breakable() || !(s.getEntity() instanceof Player) || isRemoved()) return false;
        if (level().isClientSide) return true;
        if (kind() == HEART) {
            play("hurt");
            if (owner instanceof Titan t) t.pierced(this, s, amount);
            return true;
        }
        hp -= Math.min(amount, full * .4F);
        entityData.set(LIFE, Math.max(0, hp / full));
        play("hurt");
        Vec3 c = position().add(0, getBbHeight() * .7, 0);
        Fx.send((ServerLevel) level(), Fx.Kind.BURST, getId(), c, Vec3.ZERO, Vec3.ZERO, 12, .6, color(), 18);
        level().playSound(null, c.x, c.y, c.z, ZenithSounds.GLASS.get(), getSoundSource(), 1.6F, 1.2F);
        if (hp > 0) return true;
        Fx.send((ServerLevel) level(), Fx.Kind.NOVA, getId(), c, Vec3.ZERO, Vec3.ZERO, 6, 0, color(), 14);
        Fx.send((ServerLevel) level(), Fx.Kind.BURST, getId(), c, Vec3.ZERO, Vec3.ZERO, 80, 1.3, color(), 40);
        level().playSound(null, c.x, c.y, c.z, ZenithSounds.SHATTER.get(), getSoundSource(), 5, 1);
        discard();
        if (owner != null) owner.propBroken(this);
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 400 * 400;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {}
}
