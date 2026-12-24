package dev.toin.zenith.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** A box that can be hit, placed on a bone every tick. */
public class BossPart extends PartEntity<ZBoss> {
    public final String bone;
    public final int index;
    private final EntityDimensions size;
    public boolean active = true;
    /** Offset of the middle of the box in the space of its bone. */
    public final org.joml.Vector3f off = new org.joml.Vector3f();

    public BossPart(ZBoss parent, int index, String bone, float w, float h) {
        super(parent);
        this.bone = bone;
        this.index = index;
        size = EntityDimensions.scalable(w, h);
        refreshDimensions();
    }

    void place(Vec3 center) {
        xo = getX();
        yo = getY();
        zo = getZ();
        xOld = xo;
        yOld = yo;
        zOld = zo;
        setPos(center.x, center.y - size.height() / 2, center.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {}

    @Override
    public boolean isPickable() {
        return active;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        return active && !isInvulnerableTo(s) && ((Parted) getParent()).hurtPart(this, s, amount);
    }

    @Override
    public boolean is(Entity e) {
        return this == e || getParent() == e;
    }

    @Override
    public EntityDimensions getDimensions(Pose p) {
        return size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    public interface Parted {
        boolean hurtPart(BossPart part, DamageSource s, float amount);
    }
}
