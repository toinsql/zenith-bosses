package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.rig.Rig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A boss that is hit through boxes on its bones. */
public abstract class PartedBoss extends ZBoss implements BossPart.Parted {
    protected final BossPart[] parts;

    protected record Spec(String bone, float x, float y, float z, float w, float h) {}

    protected PartedBoss(EntityType<? extends ZBoss> type, Level level, Rig rig, Spec... specs) {
        super(type, level, rig);
        parts = new BossPart[specs.length];
        for (int i = 0; i < specs.length; i++) {
            parts[i] = new BossPart(this, i, specs[i].bone, specs[i].w, specs[i].h);
            parts[i].off.set(specs[i].x, specs[i].y, specs[i].z);
        }
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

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

    /** The body box stays out of the way of the parts. */
    @Override
    public boolean isPickable() {
        return dormant();
    }

    @Override
    protected void placeParts() {
        Matrix4f[] m = pose();
        for (BossPart p : parts) p.place(toWorld(m[animator.rig.bone(p.bone)].transformPosition(new Vector3f(p.off))));
    }

    /** Share of the damage that this part lets through. */
    protected abstract float factor(BossPart part, DamageSource s);

    @Override
    public boolean hurtPart(BossPart part, DamageSource s, float amount) {
        if (level().isClientSide) return true;
        if (dormant()) return hurt(s, amount);
        float f = factor(part, s);
        if (f < .3F && amount * f < 4) glance(part.position().add(0, part.getBbHeight() / 2, 0));
        return f > 0 && hurt(s, amount * f);
    }

    /** The blow slides off: a spark and a dull ring. */
    protected void glance(Vec3 p) {
        soundAt(p, ZenithSounds.CLANG.get(), 1.4F, .8F);
        fx(Fx.Kind.BURST, p, Vec3.ZERO, 6, .4, color(), 12);
    }

    protected Vec3 at(String bone, double x, double y, double z) {
        return toWorld(pose()[animator.rig.bone(bone)].transformPosition(new Vector3f((float) x, (float) y, (float) z)));
    }
}
