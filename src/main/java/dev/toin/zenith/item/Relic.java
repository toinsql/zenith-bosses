package dev.toin.zenith.item;

import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.ZBolt;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What a fallen boss leaves behind. Each relic keeps one of its powers. */
public class Relic extends Item {
    public enum Power {
        TIDE(0x35dfe8, 90), EMBER(0xff7a1e, 70), STORM(0x7fd4ff, 50), BLOOM(0xff5c86, 160), MIRROR(0xbcd8ff, 36), HOUR(0xffc24a, 400), BROADSIDE(0x3dffb4, 120), FLOOD(0xffd98a, 100);

        final int color, cooldown;

        Power(int color, int cooldown) {
            this.color = color;
            this.cooldown = cooldown;
        }
    }

    private record Moment(Vec3 at, net.minecraft.resources.ResourceKey<Level> level, float health) {}

    private static final Map<UUID, ArrayDeque<Moment>> PAST = new HashMap<>();
    private final Power power;

    public Relic(Power power, Properties p) {
        super(p);
        this.power = power;
    }

    /** Keeps five seconds of the past of whoever carries the watch. */
    public static void remember(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 5 != 0) return;
        if (!p.getInventory().contains(s -> s.getItem() instanceof Relic r && r.power == Power.HOUR)) {
            PAST.remove(p.getUUID());
            return;
        }
        var q = PAST.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        q.addLast(new Moment(p.position(), p.level().dimension(), p.getHealth()));
        while (q.size() > 20) q.removeFirst();
    }

    private void fx(ServerLevel w, Player p, Fx.Kind k, Vec3 a, Vec3 b, Vec3 c, double x, double y, int life) {
        Fx.send(w, k, p.getId(), a, b, c, x, y, power.color, life);
    }

    private static void sound(ServerLevel w, Player p, SoundEvent s, float vol, float pitch) {
        w.playSound(null, p.getX(), p.getY(), p.getZ(), s, p.getSoundSource(), vol, pitch);
    }

    private static List<LivingEntity> foes(ServerLevel w, Player p, Vec3 c, double r) {
        return w.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e != p && e.isAlive() && !(e instanceof Player) && (e instanceof Enemy || e == p.getLastHurtMob()) && e.distanceToSqr(c) < r * r);
    }

    private static Vec3 ground(ServerLevel w, Player p, Vec3 a) {
        return w.clip(new ClipContext(a.add(0, 3, 0), a.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
    }

    private static ZBolt bolt(ServerLevel w, Player p, int kind, Vec3 from, Vec3 v, LivingEntity prey, float dmg) {
        ZBolt b = new ZBolt(ZenithRegistry.BOLT.get(), w);
        b.setup(p, kind, prey, dmg);
        b.setPos(from);
        b.setDeltaMovement(v);
        w.addFreshEntity(b);
        return b;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (level instanceof ServerLevel w) {
            if (!release(w, p)) return InteractionResultHolder.fail(s);
            if (s.isDamageableItem()) s.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        }
        p.getCooldowns().addCooldown(this, power.cooldown);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    private boolean release(ServerLevel w, Player p) {
        Vec3 look = p.getLookAngle(), f = ZBoss.flat(look), g = p.position();
        switch (power) {
            case TIDE -> {
                Vec3 o = g.add(f.scale(2)), side = new Vec3(-f.z, 0, f.x);
                fx(w, p, Fx.Kind.WAVE, o, f.scale(.9), new Vec3(0, 0, 3.6), 5, 0, 26);
                sound(w, p, ZenithSounds.WAVE.get(), 2, 1.2F);
                for (LivingEntity e : foes(w, p, o.add(f.scale(12)), 14)) {
                    Vec3 d = e.position().subtract(o);
                    if (d.dot(f) < -1 || Math.abs(d.dot(side)) > 5.5) continue;
                    e.hurt(p.damageSources().indirectMagic(p, p), 14);
                    e.setDeltaMovement(f.scale(1.6).add(0, .5, 0));
                    e.clearFire();
                }
            }
            case EMBER -> {
                fx(w, p, Fx.Kind.SHAKE, g, Vec3.ZERO, Vec3.ZERO, .5, 16, 10);
                sound(w, p, ZenithSounds.IMPACT.get(), 2, 1.1F);
                for (int i = 1; i <= 6; i++) {
                    Vec3 a = ground(w, p, g.add(f.scale(i * 2.3)));
                    fx(w, p, Fx.Kind.FLAMES, a, new Vec3(0, 1, 0), Vec3.ZERO, 1.4, 0, 16 + i * 2);
                    fx(w, p, Fx.Kind.CRACK, a.add(0, .06, 0), Vec3.ZERO, Vec3.ZERO, 2.6, 0, 50);
                    for (LivingEntity e : foes(w, p, a, 2.6)) {
                        e.hurt(p.damageSources().indirectMagic(p, p), 12);
                        e.igniteForSeconds(5);
                        e.setDeltaMovement(e.getDeltaMovement().add(0, .5, 0));
                    }
                }
            }
            case STORM -> {
                p.setDeltaMovement(look.scale(1.9).add(0, .35, 0));
                p.hurtMarked = true;
                p.fallDistance = 0;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
                fx(w, p, Fx.Kind.NOVA, g.add(0, 1, 0), Vec3.ZERO, Vec3.ZERO, 3, 0, 10);
                fx(w, p, Fx.Kind.AFTERIMAGE, g, new Vec3(p.getYRot(), 0, 0), Vec3.ZERO, 0, 0, 14);
                sound(w, p, ZenithSounds.GUST.get(), 1.6F, 1.3F);
                for (LivingEntity e : foes(w, p, g, 6)) {
                    fx(w, p, Fx.Kind.BOLT, e.position().add(0, 24, 0), e.position(), Vec3.ZERO, .4, 3, 9);
                    e.hurt(p.damageSources().indirectMagic(p, p), 9);
                }
            }
            case BLOOM -> {
                p.heal(8);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
                fx(w, p, Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, Vec3.ZERO, 6, 3, 60);
                fx(w, p, Fx.Kind.PETALS, g.add(0, 1, 0), Vec3.ZERO, Vec3.ZERO, 5, 50, 90);
                sound(w, p, ZenithSounds.VINE.get(), 1.6F, 1.2F);
                for (Player q : w.players()) if (q != p && q.distanceToSqr(p) < 64) q.heal(6);
                for (LivingEntity e : foes(w, p, g, 7)) {
                    fx(w, p, Fx.Kind.SPIKES, ground(w, p, e.position()), Vec3.ZERO, Vec3.ZERO, 1.4, 3, 26 | 6 << 16);
                    e.hurt(p.damageSources().indirectMagic(p, p), 9);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3));
                }
            }
            case MIRROR -> {
                Vec3 a = p.getEyePosition(), b = w.clip(new ClipContext(a, a.add(look.scale(9)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().subtract(look.scale(.8)).add(0, -p.getEyeHeight(), 0);
                if (!w.noCollision(p, p.getBoundingBox().move(b.subtract(g)))) b = b.add(0, .6, 0);
                if (!w.noCollision(p, p.getBoundingBox().move(b.subtract(g)))) return false;
                fx(w, p, Fx.Kind.AFTERIMAGE, g, new Vec3(p.getYRot(), 0, 0), Vec3.ZERO, 0, 0, 16);
                fx(w, p, Fx.Kind.CUT, g.add(0, 1.1, 0), b.add(0, 1.1, 0), Vec3.ZERO, .5, 0, 14);
                Vec3 end = b;
                for (LivingEntity e : foes(w, p, g.lerp(b, .5), 8)) if (e.getBoundingBox().inflate(1).clip(g.add(0, 1, 0), end.add(0, 1, 0)).isPresent()) e.hurt(p.damageSources().indirectMagic(p, p), 13);
                p.teleportTo(b.x, b.y, b.z);
                p.fallDistance = 0;
                sound(w, p, ZenithSounds.GLASS.get(), 1.4F, 1.4F);
            }
            case HOUR -> {
                var q = PAST.get(p.getUUID());
                Moment m = q == null ? null : q.peekFirst();
                if (m == null || !m.level.equals(w.dimension())) return false;
                fx(w, p, Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, new Vec3(0, -12, -60), 3, 2, 40);
                fx(w, p, Fx.Kind.AFTERIMAGE, g, new Vec3(p.getYRot(), 0, 0), Vec3.ZERO, 0, 0, 20);
                p.teleportTo(m.at.x, m.at.y, m.at.z);
                p.setHealth(Math.max(p.getHealth(), Math.min(p.getMaxHealth(), m.health)));
                p.clearFire();
                p.fallDistance = 0;
                fx(w, p, Fx.Kind.GROUND, m.at.add(0, .1, 0), Vec3.ZERO, new Vec3(0, -12, -60), 3, 2, 40);
                fx(w, p, Fx.Kind.RIPPLE, m.at.add(0, 1, 0), Vec3.ZERO, Vec3.ZERO, .7, 0, 14);
                sound(w, p, ZenithSounds.BELL.get(), 1.6F, 1.5F);
                q.clear();
            }
            case BROADSIDE -> {
                Vec3 a = p.getEyePosition(), t = w.clip(new ClipContext(a, a.add(look.scale(56)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                sound(w, p, ZenithSounds.CANNON.get(), 3, 1);
                for (int i = 0; i < 6; i++) {
                    Vec3 to = t.add(p.getRandom().nextGaussian() * 2.2, 0, p.getRandom().nextGaussian() * 2.2), from = to.add(f.scale(-14)).add(0, 26 + i * 4, 0);
                    bolt(w, p, ZBolt.CANNON, from, to.subtract(from).normalize().scale(1.3), null, 11);
                }
            }
            case FLOOD -> {
                sound(w, p, ZenithSounds.ISMARE_VOICE.get(), 1.4F, 1.4F);
                fx(w, p, Fx.Kind.SEAL, g.add(0, 1.4, 0).subtract(f), f, Vec3.ZERO, 2.4, 0, 30);
                List<LivingEntity> l = foes(w, p, g, 36);
                l.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
                for (int i = 0; i < 12; i++) {
                    LivingEntity e = l.isEmpty() ? null : l.get(i % Math.min(l.size(), 6));
                    Vec3 d = ZBoss.dir(p.getYRot() + (i % 2 == 0 ? 60 : -60) + i * 5).add(0, .5 + i * .06, 0).add(look);
                    bolt(w, p, ZBolt.FEATHER, g.add(0, 1.6, 0).add(d.scale(.6)), d.normalize().scale(.8), e, 8);
                }
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
