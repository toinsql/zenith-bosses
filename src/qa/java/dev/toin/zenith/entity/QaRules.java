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
    private static net.minecraft.world.entity.Mob golem;
    private static Vec3 spot = Vec3.ZERO;
    private static int leap = -1;
    private static float still, moved;
    private static int top;
    private static boolean flat;
    /** Height of a player's jump, tick by tick. */
    private static final double[] JUMP = {.42, .75, 1.0, 1.17, 1.25, 1.24, 1.16, 1.0, .76, .44, .04};

    /** The dummy walks no faster than a player who sprints. */
    private static void go(double x, double z) {
        Vec3 to = boss.home().add(x, 0, z), d = new Vec3(to.x - golem.getX(), 0, to.z - golem.getZ());
        double q = d.length();
        if (q < .02) return;
        Vec3 v = d.scale(Math.min(.28, q) / q);
        spot = spot.add(v);
        golem.setDeltaMovement(v);
    }

    private static void stand(double z) {
        spot = boss.onGround(boss.home().add(0, 0, z));
        golem.setPos(spot);
        golem.setDeltaMovement(Vec3.ZERO);
        golem.setHealth(golem.getMaxHealth());
        golem.invulnerableTime = 0;
        leap = -1;
        boss.setPos(boss.home());
        boss.setYRot(0);
        boss.getRandom().setSeed(7);
    }

    /** The same blow twice: whoever stands still is struck, and whoever answers it the right way is not. */
    private static Rule dodge(String attack, int phase, int len, double z, IntConsumer move) {
        return new Rule("ismare", attack + " hits who stands still and misses who answers it", i -> {
            if (i < 40) return;
            int a = 60, b = 100 + len;
            if (i == 40) {
                boss.tasksOff();
                boss.setPhase(phase);
                golem.discard();
                golem = EntityType.ZOMBIE.create(boss.level());
                golem.setNoAi(true);
                golem.setSilent(true);
                golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                golem.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.Items.IRON_HELMET.getDefaultInstance());
                golem.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, -1));
                boss.level().addFreshEntity(golem);
                boss.setTarget(golem);
            }
            // It stands still for a while first, so that nobody takes the way to its place for a run.
            if (i == a - 20 || i == b - 20) {
                boss.setNoAi(true);
                stand(z);
            }
            if (i == a || i == b) {
                boss.setNoAi(false);
                stand(z);
                boss.forceAttack(attack);
            }
            if (i > b && i < b + len) move.accept(i - b - 1);
            double up = 0;
            if (leap >= 0) {
                up = JUMP[leap];
                if (++leap >= JUMP.length) leap = -1;
            }
            golem.setPos(spot.add(0, up, 0));
            golem.setOnGround(up == 0);
            top = Math.max(top, boss.attackTick);
            if (i == a + len || i == b + len) {
                float lost = golem.getMaxHealth() - golem.getHealth();
                if (i == a + len) still = lost;
                else {
                    moved = lost;
                    Zenith.LOGGER.info("[QA] {}: {} lost standing still, {} lost moving; last tick {}, dummy {} {} at {}, she at {}, target {}", attack, still, moved, top, golem.isAlive(), golem.tickCount, golem.position().subtract(boss.home()), boss.position().subtract(boss.home()), boss.getTarget() == golem);
                    top = 0;
                }
                boss.tasksOff();
                boss.setNoAi(true);
            }
        }, () -> t > 100 + 2 * len + 2 && still > 0 && moved == 0, 100 + 2 * len + 10);
    }

    private static void hop(int t, int... at) {
        for (int x : at) if (t == x) leap = 0;
    }

    private static void behindStone(int t) {
        if (t < 18) return;
        ZProp best = null;
        for (ZProp p : all(ZProp.class)) if (p.kind() == ZProp.PILLAR && (best == null || p.distanceToSqr(golem) < best.distanceToSqr(golem))) best = p;
        if (best == null) return;
        Vec3 d = best.position().subtract(boss.home());
        d = d.add(ZBoss.flat(d).scale(3.2));
        go(d.x, d.z);
    }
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

    /** Everything that the boss did since the rule began. */
    private static final java.util.Set<String> SEEN = new java.util.LinkedHashSet<>();
    private static int fromTurn;

    /** Strikes whatever a party would strike now: the echoes, the seals, the chains, the star, the heart or her. */
    private static void play(int i, boolean props) {
        if (i % 4 != 0) return;
        var src = boss.damageSources().playerAttack(hero());
        for (Minion m : all(Minion.class)) {
            m.invulnerableTime = 0;
            m.hurt(src, 14);
        }
        if (props) for (ZProp p : all(ZProp.class)) if (p.kind() != ZProp.OBELISK || i % 8 == 0) p.hurt(src, 9);
        if (boss.attack != null && FloodRites.scene(boss.attack)) return;
        boss.invulnerableTime = 0;
        if (boss instanceof Titan b) for (var x : b.getParts()) {
            boss.invulnerableTime = 0;
            x.hurt(src, 40);
        }
        else boss.hurt(src, 30);
    }

    private static boolean saw(String... a) {
        return SEEN.containsAll(List.of(a));
    }

    static {
        for (int again = 0; again < 2; again++) {
            LEFT.add(dodge("tide", 1, 58, 12, i -> hop(i, 34)));
            LEFT.add(dodge("scream", 1, 78, 12, i -> hop(i, 32, 44, 56)));
            LEFT.add(dodge("hand", 1, 24, 9, i -> {
                if (i > 5) go(-8, 9);
            }));
            LEFT.add(dodge("geyser", 1, 70, 12, i -> {
                if (i > 21) go(i < 43 ? 5 : -2, 12);
            }));
            LEFT.add(dodge("charge", 1, 48, 12, i -> {
                if (i > 11) go(8, 12);
            }));
            LEFT.add(dodge("plunge", 1, 60, 12, i -> {
                if (i > 17) go(12, 12);
                hop(i, 36);
            }));
            LEFT.add(dodge("eruption", 1, 90, 13.3, i -> {
                if (i > 37) go(0, 11.3);
            }));
            LEFT.add(dodge("stare", 2, 205, 6, QaRules::behindStone));
        }
        LEFT.add(new Rule("ismare", "no single blow skips the wings", i -> {
            if (i == 230) for (int k = 0; k < 40; k++) {
                boss.invulnerableTime = 0;
                boss.hurt(boss.damageSources().playerAttack(hero()), 100000);
            }
        }, () -> t > 234 && "wings".equals(boss.attack) && boss.getHealth() >= boss.getMaxHealth() * .54F, 260));
        LEFT.add(new Rule("ismare", "two forms with the wings, the seals and the fury, up to the way out", i -> play(i, true), () -> saw("wings", "enough", "seals", "fury", "leave") && boss.phase() == 2, 5200));
        LEFT.add(new Rule("ismare", "seals left alone give her health back", i -> {
            if (i == 210) {
                boss.setPhase(2);
                boss.setHealth(boss.getMaxHealth() * .5F);
            }
        }, () -> saw("seals") && !"seals".equals(boss.attack) && boss.getHealth() > boss.getMaxHealth() * .75F, 1200));
        LEFT.add(new Rule("ismare", "beyond the veil: the chains, the freed dragon and the way out", i -> {
            if (i == 1) ((Ismare) boss).arrive();
            play(i, true);
        }, () -> saw("chains", "leave") && boss.phase() == 3, 5200));
        LEFT.add(new Rule("titan", "three stars, the open heart, and she comes back when nobody touches it", i -> {
            play(i, true);
            if ("silence".equals(boss.attack)) {
                fromTurn = i;
                // Magic, a splash, anything that finds her and not her hands: the scene must go on.
                boss.invulnerableTime = 0;
                boss.hurt(boss.damageSources().magic(), 900);
            }
        }, () -> saw("ember", "bare", "silence") && fromTurn > 0 && !"silence".equals(boss.attack) && boss.getHealth() > 1, 9000));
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
            w.getServer().tickRateManager().setTickRate(200);
            if (!flat) {
                // The world of the server has hills and holes: the rules want an arena.
                flat = true;
                var m = new net.minecraft.core.BlockPos.MutableBlockPos();
                for (int x = -36; x <= 36; x++) for (int z = -36; z <= 36; z++) for (int y = -2; y < 16; y++)
                    w.setBlock(m.set(o.x + x, o.y + y, o.z + z), (y < 0 ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
            }
            boss = dev.toin.zenith.ZenithCommands.summon(w, ZenithRegistry.boss(now.boss), o, 0, 0);
            still = moved = 0;
            golem = EntityType.IRON_GOLEM.create(w);
            golem.setPos(o.add(0, 1, now.boss.equals("titan") ? 6 : 12));
            golem.setInvulnerable(true);
            golem.setNoAi(true);
            w.addFreshEntity(golem);
            t = fromTurn = 0;
            SEEN.clear();
            before = boss.getHealth();
        }
        t++;
        boolean ok = false, over = t > now.limit || boss.isRemoved();
        try {
            if (!boss.isRemoved()) {
                boss.setTarget(golem);
                if (boss.attack != null) SEEN.add(boss.attack);
                now.act.accept(t);
                ok = now.won.getAsBoolean();
            }
        } catch (RuntimeException x) {
            Zenith.LOGGER.error("[QA] FAIL " + now.boss, x);
            over = true;
        }
        if (!ok && !over) return false;
        Zenith.LOGGER.info("[QA] {} {}: {} (tick {}, clip {}, health {} of {}, saw {})", ok ? "PASS" : "FAIL", now.boss, now.what, t, boss.attack, boss.getHealth(), before, SEEN);
        List<Entity> gone = new ArrayList<>();
        for (Entity e : w.getAllEntities()) if (e instanceof ZBoss || e instanceof ZBolt || e instanceof ZProp || e instanceof Minion || Host.of(e) || e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon || e == golem || e instanceof net.minecraft.world.entity.monster.Zombie) gone.add(e);
        gone.forEach(Entity::discard);
        now = null;
        return false;
    }
}
