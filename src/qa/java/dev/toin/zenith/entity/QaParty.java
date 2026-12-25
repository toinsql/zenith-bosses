package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.shrine.ShrineEntity;
import dev.toin.zenith.shrine.Sites;
import dev.toin.zenith.trial.Trial;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Development only: a dedicated server where two real clients fight together, from the shrine to the way home. */
@EventBusSubscriber(modid = Zenith.ID)
final class QaParty {
    private static final boolean ON = "server".equals(System.getProperty("zenith.qa.party"));
    /** Only the goddess, and in a hurry. */
    private static final boolean SHORT = Boolean.getBoolean("zenith.qa.party.short");
    private static String was = "";
    private static final List<Step> STEPS = new ArrayList<>();
    private static int at = -1, age, turn;
    private static MinecraftServer s;

    private QaParty() {}

    private record Step(String name, Runnable start, BooleanSupplier done, int limit) {}

    private static void step(String n, Runnable r, BooleanSupplier d, int limit) {
        STEPS.add(new Step(n, r, d, limit));
    }

    private static void check(String n, boolean ok, String more) {
        Zenith.LOGGER.info("[QA] {} {}: {}", ok ? "PASS" : "FAIL", n, more);
    }

    private static final java.util.Set<String> SEEN = new java.util.LinkedHashSet<>();

    private static List<ServerPlayer> all() {
        return s.getPlayerList().getPlayers();
    }

    private static ZBoss boss() {
        for (ServerLevel w : s.getAllLevels()) for (Entity e : w.getAllEntities()) if (e instanceof ZBoss b && !b.isCopy() && !b.dormant()) return b;
        return null;
    }

    private static Vec3 spot(int k) {
        return new Vec3(k * 300 + .5, -60, .5);
    }

    private static void gather(Vec3 m, double r) {
        int i = 0;
        for (ServerPlayer p : all()) p.teleportTo(s.overworld(), m.x + (i++ == 0 ? -3 : 3), m.y + .1, m.z + r, 180, 0);
    }

    /** Both strike in turns, so that each one counts as a fighter. */
    private static void strike(float amount) {
        ZBoss b = boss();
        if (b == null || age % 8 != 0) return;
        ServerPlayer p = all().get(turn++ % all().size());
        for (Entity e : b.level().getEntitiesOfClass(Entity.class, b.getBoundingBox().inflate(70), x -> x instanceof ZProp || x instanceof Minion || Host.of(x))) {
            e.invulnerableTime = 0;
            e.hurt(b.damageSources().playerAttack(p), 22);
        }
        if ("silence".equals(b.attack)) {
            // One of them alone is not enough; then both.
            int n = age % 400 < 100 ? 1 : 2;
            for (int i = 0; i < n; i++) all().get(i).teleportTo((ServerLevel) b.level(), b.getX() + i * 2 - 1, b.home().y + .1, b.getZ() + 1, 180, 0);
        }
        SEEN.add(b.phase() + ":" + b.attack);
        b.invulnerableTime = 0;
        if (b.getParts() == null) b.hurt(b.damageSources().playerAttack(p), amount);
        else for (var x : b.getParts()) {
            b.invulnerableTime = 0;
            x.hurt(b.damageSources().playerAttack(p), amount);
        }
    }

    private static int count(ServerPlayer p, String item) {
        return p.getInventory().countItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Zenith.id(item)));
    }

    private static void fight(int k, String name, String relic) {
        int who = Sites.NAMES.indexOf(name);
        Vec3 m = spot(k);
        step(name + " place", () -> {
            gather(m, 14);
            dev.toin.zenith.ZenithCommands.place(s.overworld(), BlockPos.containing(m).below(), who);
        }, () -> age > 60, 80);
        step(name + " wake", () -> {
            gather(m, 14);
            ShrineEntity e = ShrineEntity.near(s.overworld(), BlockPos.containing(m), 60, who);
            if (e == null) check(name, false, "no shrine");
            else e.force(all().getFirst());
        }, () -> boss() != null, 100);
        step(name + " size", () -> {
            float one = ZenithRegistry.boss(name).create(s.overworld()).getMaxHealth();
            check(name + " grows with the party", boss().getMaxHealth() > one * 1.4F, "alone " + one + ", for two " + boss().getMaxHealth());
        }, () -> true, 5);
        step(name + " fight", () -> {}, () -> age > 500, 520);
        step(name + " end", () -> {}, () -> {
            strike(80);
            ZBoss b = boss();
            return b == null || b.dying;
        }, 2400);
        step(name + " spoils", () -> {}, () -> boss() == null && age > 80, 600);
        step(name + " pick up", () -> {}, () -> age > 60, 80);
        step(name + " share", () -> {
            for (ServerPlayer p : all()) check(name + " gives " + p.getScoreboardName() + " a share", count(p, relic) > 0, count(p, relic) + " of " + relic);
        }, () -> true, 5);
    }

    /** The bots do not dodge: only the damage is spared, so that both see the end. */
    private static void spare() {
        for (ServerPlayer p : all()) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false));
    }

    private static void plan() {
        step("ready", () -> {
            s.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, s);
            s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
            for (ServerPlayer p : all()) {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 2, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, -1, 3, false, false));
                p.setItemSlot(EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.HEAD, (p == all().getFirst() ? Items.GOLDEN_HELMET : Items.DIAMOND_HELMET).getDefaultInstance());
            }
        }, () -> age > 100, 120);
        if (!SHORT) {
            fight(1, "mordrake", "captain_lantern");
            fight(2, "noctavar", "mirror_rapier");
        }
        Vec3 m = spot(4);
        step("island", () -> {
            gather(m, 14);
            dev.toin.zenith.ZenithCommands.place(s.overworld(), BlockPos.containing(m).below(), Sites.ISMARE);
        }, () -> age > 80, 100);
        step("she wakes", () -> {
            gather(m, 14);
            dev.toin.zenith.api.ZenithApi.setGoddessPlace(s.overworld(), m, 40);
            check("she answers the call", dev.toin.zenith.api.ZenithApi.awakenGoddess(s) != null, "");
        }, () -> boss() != null, 100);
        for (int k = 1; k < 4; k++) {
            int ph = k;
            step("phase " + ph, () -> {}, () -> {
                if (ph >= 3) spare();
                if (age > (SHORT ? 60 : 450)) strike(SHORT ? 400 : 80);
                ZBoss b = boss();
                return b != null && b.phase() > ph;
            }, 5000);
            if (ph >= 2) step("crossing " + ph, () -> {}, () -> {
                spare();
                return age > 100;
            }, 120);
            if (ph >= 2) step("together " + ph, () -> {
                var want = ph == 2 ? Trial.VEIL : Trial.COSMOS;
                for (ServerPlayer p : all()) check(p.getScoreboardName() + " crossed to phase " + (ph + 1), p.level().dimension() == want, p.level().dimension().location() + " " + p.position());
            }, () -> true, 5);
            if (ph == 2 && !SHORT) {
                step("one falls", () -> all().get(1).kill(), () -> all().size() > 1 && all().get(1).isAlive() && all().get(1).level().dimension() == Level.OVERWORLD, 800);
                step("the rift", () -> all().get(1).teleportTo(s.overworld(), m.x, m.y + .5, m.z, 0, 0), () -> all().get(1).level().dimension() == Trial.VEIL || age > 300, 320);
                step("back in", () -> check("the rift takes the fallen back", all().get(1).level().dimension() == Trial.VEIL, all().get(1).level().dimension().location() + ""), () -> true, 5);
                step("both fall", () -> all().forEach(ServerPlayer::kill), () -> age > 320 && all().size() > 1 && all().stream().allMatch(p -> p.isAlive() && p.level().dimension() == Level.OVERWORLD), 900);
                step("both return", () -> all().forEach(p -> p.teleportTo(s.overworld(), m.x, m.y + .5, m.z, 0, 0)), () -> {
                    spare();
                    return age > 160;
                }, 200);
                step("one goddess", () -> {
                    int n = 0;
                    for (var e : s.getLevel(Trial.VEIL).getAllEntities()) if (e instanceof ZBoss) n++;
                    check("after everyone fell there is still one goddess", n == 1 && all().stream().allMatch(p -> p.level().dimension() == Trial.VEIL), n + " of her, " + all().stream().map(p -> p.level().dimension().location() + " " + p.position()).toList());
                }, () -> true, 5);
            }
        }
        step("phase 4", () -> {}, () -> {
            spare();
            if (age > (SHORT ? 60 : 700)) strike(80);
            ZBoss b = boss();
            return b == null || b.dying;
        }, 8000);
        step("scenes", () -> {
            for (String x : List.of("1:wings", "1:enough", "2:seals", "2:fury", "3:chains", "4:ember", "4:bare", "4:silence")) check("the fight had " + x, SEEN.contains(x), "");
            Zenith.LOGGER.info("[QA] saw {}", SEEN);
        }, () -> true, 5);
        step("home", () -> {}, () -> all().stream().allMatch(p -> p.level().dimension() == Level.OVERWORLD), 2400);
        step("spoils", () -> {
            for (ServerPlayer p : all()) check("the goddess gives " + p.getScoreboardName() + " a share", count(p, "flood_scepter") > 0, count(p, "flood_scepter") + " at " + p.position());
        }, () -> true, 5);
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (!ON) return;
        s = e.getServer();
        if (at < 0) {
            if (all().size() < 2 || ++age < 60) return;
            plan();
            Zenith.LOGGER.info("[QA] both are here");
            next();
            return;
        }
        if (at >= STEPS.size()) return;
        age++;
        ZBoss watch = boss();
        String now = watch == null ? "none" : watch.phase() + ":" + watch.attack;
        if (watch != null && ("silence".equals(watch.attack) && age % 40 == 0 || !now.equals(was) && watch.phase() == 4))
            Zenith.LOGGER.info("[QA] {} t={} at step tick {}, health {} of {}, clip {}, target {}, party {}", now, watch.attackTick, age, watch.getHealth(), watch.getMaxHealth(), watch.animator.clip(), watch.getTarget(), watch.party().stream().map(p -> p.getScoreboardName() + p.position()).toList());
        was = now;
        Step x = STEPS.get(at);
        boolean done;
        try {
            if (all().size() < 2) return;
            done = x.done.getAsBoolean();
        } catch (RuntimeException q) {
            Zenith.LOGGER.error("[QA] FAIL " + x.name, q);
            done = true;
        }
        if (!done && age > x.limit) {
            ZBoss b = boss();
            check(x.name, false, "ran out of ticks, boss " + (b == null ? "none" : b + " phase " + b.phase() + " clip " + b.animator.clip()));
            done = true;
        }
        if (done) next();
    }

    private static void next() {
        age = 0;
        if (++at >= STEPS.size()) {
            Zenith.LOGGER.info("[QA] DONE party");
            s.halt(false);
            return;
        }
        Zenith.LOGGER.info("[QA] step {} at tick {}", STEPS.get(at).name, s.getTickCount());
        try {
            STEPS.get(at).start.run();
        } catch (RuntimeException q) {
            Zenith.LOGGER.error("[QA] FAIL " + STEPS.get(at).name, q);
        }
    }
}
