package dev.toin.zenith.entity;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The crew of the captain and the fallen of the sky. They live only as long as the one who called them. */
public class Minion extends Monster {
    public static final String[] NAMES = {"crew", "fallen"};
    private static final EntityDataAccessor<Integer> CLIP = SynchedEntityData.defineId(Minion.class, EntityDataSerializers.INT);
    public final int kind;
    public final Animator animator;
    private ZBoss owner;
    private int serial, orphan;

    public Minion(EntityType<? extends Minion> type, Level level, int kind) {
        super(type, level);
        this.kind = kind;
        animator = new Animator(Rig.of(NAMES[kind]), "spawn");
        xpReward = 0;
        noCulling = true;
        if (kind == 1) getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(.6);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, .29).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    public void serve(ZBoss b) {
        owner = b;
    }

    public int color() {
        return kind == 0 ? 0x3dffb4 : 0xff8fc0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 24));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CLIP, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == CLIP && level().isClientSide && animator != null && entityData.get(CLIP) > 0) animator.play(entityData.get(CLIP) & 255, tickCount, 0);
    }

    private void play(String clip) {
        serial = serial % 200 + 1;
        int i = animator.rig.clip(clip);
        animator.play(i, tickCount, 0);
        entityData.set(CLIP, serial << 8 | i);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (owner == null || owner.isRemoved() || owner.dying) {
            if (++orphan > 4) {
                puff(20);
                discard();
            }
            return;
        }
        String c = animator.clip();
        float t = animator.time(tickCount);
        if ((c.equals("spawn") || c.equals("attack")) && t < animator.rig.clips[animator.rig.clip(c)].length) {
            if (c.equals("spawn")) getNavigation().stop();
            return;
        }
        String want = getDeltaMovement().horizontalDistanceSqr() > .0012 ? "walk" : "idle";
        if (!c.equals(want)) play(want);
    }

    private void puff(int n) {
        if (level() instanceof ServerLevel w) Fx.send(w, Fx.Kind.BURST, getId(), position().add(0, 1, 0), Vec3.ZERO, Vec3.ZERO, n, .5, color(), 24);
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        play("attack");
        return e instanceof LivingEntity && e.hurt(owner == null ? damageSources().mobAttack(this) : owner.source(owner.damageType()), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * dev.toin.zenith.ZenithConfig.damage());
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (s.getEntity() instanceof ZBoss || s.getEntity() instanceof Minion) return false;
        return super.hurt(s, amount);
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (level().isClientSide) return;
        play("death");
        puff(26);
        if (owner != null && !owner.isRemoved()) owner.minionFell(this, s);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 28 && !level().isClientSide && !isRemoved()) remove(RemovalReason.KILLED);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
    }
}
