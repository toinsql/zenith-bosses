package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Development only: checks on the dedicated server that every boss falls to its own trick, and not to plain blows. */
final class QaRules {
    private static final List<Rule> LEFT = new ArrayList<>();
    private static Rule now;
    private static ZBoss boss;
    private static IronGolem golem;
    private static int t;
    private static float before;

    private QaRules() {}

    /** The boss, how to act on it at each tick and how it must end up. */
    private record Rule(String boss, String what, IntConsumer act, java.util.function.BooleanSupplier won, int limit) {}

    private static Player hero() {
        Player p = FakePlayerFactory.getMinecraft((ServerLevel) boss.level());
        p.setPos(boss.position().add(0, 0, 8));
        return p;
    }

    private static boolean down() {
        return "stagger".equals(boss.attack);
    }

    private static void force(String clip, int from) {
        if (t == from) boss.forceAttack(clip);
    }

    private static <T extends Entity> List<T> all(Class<T> c) {
        return boss.level().getEntitiesOfClass(c, boss.getBoundingBox().inflate(70), Entity::isAlive);
    }

    static {
        LEFT.add(new Rule("maravel", "a harpoon in the bright throat brings her down", i -> {
            force("beam", 170);
            Maravel m = (Maravel) boss;
            if (i > 180 && i % 5 == 0) {
                ZBolt b = new ZBolt(ZenithRegistry.BOLT.get(), boss.level());
                b.setup(hero(), ZBolt.HARPOON, null, 14);
                m.getParts()[1].hurt(b.damageSources().thrown(b, hero()), 14);
            }
        }, QaRules::down, 420));
        LEFT.add(new Rule("ignaroth", "cold water cracks the iron", i -> {
            if (i > 150) {
                Vec3 v = boss.home().add(Math.cos(Math.PI / 4) * 12, 0, Math.sin(Math.PI / 4) * 12);
                golem.setPos(v);
                if (!down()) boss.setPos(v.x, boss.getY(), v.z);
            }
        }, QaRules::down, 2400));
        LEFT.add(new Rule("zephyra", "her own orb, struck back, brings her down", i -> {
            if (i > 140 && i % 90 == 0 && all(ZBolt.class).isEmpty() && !down()) boss.forceAttack("orb");
            for (ZBolt b : all(ZBolt.class)) if (b.kind() == ZBolt.STORM && b.rally % 2 == 0 && b.tickCount > 6) b.hurt(boss.damageSources().playerAttack(hero()), 5);
        }, QaRules::down, 2400));
        LEFT.add(new Rule("sylvaris", "four cut roots open the flower", i -> {
            if (i > 160 && i % 4 == 0) for (int k = 5; k < 9; k++) ((Sylvaris) boss).getParts()[k].hurt(boss.damageSources().playerAttack(hero()), 8);
        }, QaRules::down, 900));
        LEFT.add(new Rule("noctavar", "the true one, found among the reflections, breaks them all", i -> {
            force("split", 110);
            if (i > 180 && i % 12 == 0 && all(Noctavar.class).size() > 1) {
                boss.invulnerableTime = 0;
                boss.hurt(boss.damageSources().playerAttack(hero()), 4);
            }
        }, () -> t > 185 && all(Noctavar.class).size() == 1, 400));
        LEFT.add(new Rule("kronvael", "broken hourglasses stop the rewind", i -> {
            if (i == 150) {
                boss.setHealth(boss.getMaxHealth() * .7F);
                boss.forceAttack("rewind");
            }
            if (i > 180 && i % 6 == 0) for (ZProp p : all(ZProp.class)) p.hurt(boss.damageSources().playerAttack(hero()), 12);
        }, QaRules::down, 420));
        LEFT.add(new Rule("kronvael", "left alone, the rewind heals him", i -> {
            if (i == 150) {
                boss.setHealth(boss.getMaxHealth() * .7F);
                boss.forceAttack("rewind");
            }
        }, () -> t > 200 && boss.getHealth() > boss.getMaxHealth() * .75F, 520));
        LEFT.add(new Rule("mordrake", "the lantern of a fallen sailor gives him flesh", i -> {
            force("crew", 140);
            if (i > 200 && i % 10 == 0) for (Minion m : all(Minion.class)) {
                m.setPos(boss.position());
                m.hurt(boss.damageSources().playerAttack(hero()), 100);
            }
        }, () -> ((Mordrake) boss).solid(), 700));
        LEFT.add(new Rule("titan", "both broken hands make her bow", i -> {
            if (i > 260 && i % 3 == 0 && !down()) {
                var p = ((Titan) boss).getParts();
                for (int k = 2; k < p.length; k++) {
                    boss.invulnerableTime = 0;
                    p[k].hurt(boss.damageSources().playerAttack(hero()), 25);
                }
            }
        }, QaRules::down, 1600));
    }

    /** One server tick; true when everything was checked. */
    static boolean run(ServerLevel w, Vec3 o) {
        if (now == null) {
            if (LEFT.isEmpty()) return true;
            now = LEFT.removeFirst();
            boss = dev.toin.zenith.ZenithCommands.summon(w, ZenithRegistry.boss(now.boss), o, 0, 0);
            golem = EntityType.IRON_GOLEM.create(w);
            golem.setPos(o.add(0, 1, now.boss.equals("titan") ? 6 : 12));
            golem.setInvulnerable(true);
            golem.setNoAi(true);
            w.addFreshEntity(golem);
            t = 0;
            before = boss.getHealth();
        }
        t++;
        boolean ok = false, over = t > now.limit || boss.isRemoved();
        try {
            if (!boss.isRemoved()) {
                boss.setTarget(golem);
                now.act.accept(t);
                ok = now.won.getAsBoolean();
            }
        } catch (RuntimeException x) {
            Zenith.LOGGER.error("[QA] FAIL " + now.boss, x);
            over = true;
        }
        if (!ok && !over) return false;
        Zenith.LOGGER.info("[QA] {} {}: {} (tick {}, clip {}, health {} of {})", ok ? "PASS" : "FAIL", now.boss, now.what, t, boss.attack, boss.getHealth(), before);
        List<Entity> gone = new ArrayList<>();
        for (Entity e : w.getAllEntities()) if (e instanceof ZBoss || e instanceof ZBolt || e instanceof ZProp || e instanceof Minion || e == golem) gone.add(e);
        gone.forEach(Entity::discard);
        now = null;
        return false;
    }
}
