package dev.toin.zenith.client;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.ZBoss;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.joml.Vector3f;

/** Development only: opens a world, plays every attack, takes pictures and checks the walkable colossus. */
@EventBusSubscriber(modid = Zenith.ID, value = Dist.CLIENT)
final class Qa {
    private static final boolean ON = Boolean.getBoolean("zenith.qa");
    private static final Set<String> WANT = new TreeSet<>(Arrays.asList(System.getProperty("zenith.qa.scenes", "all").split(",")));
    private static double Y = -60;
    private static final boolean WILD = WANT.contains("wild");
    private static final List<Step> STEPS = new ArrayList<>();
    private static int at = -1, age, wait, frames;
    private static boolean opened, spoken;
    private static long began;
    private static ArmorStand eye;
    private static String shot;
    private static boolean taken;
    private static final Set<String> SEEN = new TreeSet<>();

    private Qa() {}

    /** A step starts once and ends when its test returns true. */
    private record Step(String name, Runnable start, BooleanSupplier done, int limit) {}

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void log(String s) {
        Zenith.LOGGER.info("[QA] {}", s);
    }

    private static void server(Consumer<ServerLevel> c) {
        MinecraftServer s = mc().getSingleplayerServer();
        s.execute(() -> {
            try {
                var l = s.getPlayerList().getPlayers();
                c.accept(l.isEmpty() ? s.overworld() : l.getFirst().serverLevel());
            } catch (RuntimeException x) {
                Zenith.LOGGER.error("[QA] FAIL server step", x);
            }
        });
    }

    private static void cmd(String c, double x, double y, double z) {
        server(w -> w.getServer().getCommands().performPrefixedCommand(w.getServer().createCommandSourceStack().withLevel(w).withPosition(new Vec3(x, y, z)).withRotation(new Vec2(0, 180)), c));
    }

    private static ZBoss boss() {
        for (Entity e : mc().level.entitiesForRendering()) if (e instanceof ZBoss b && !b.isCopy() && (only == null || only.equals(b.animator.rig.name))) return b;
        return null;
    }

    private static void onBoss(Consumer<ZBoss> c) {
        server(w -> {
            for (Entity e : w.getAllEntities()) if (e instanceof ZBoss b && !b.isCopy() && (only == null || only.equals(b.animator.rig.name))) {
                c.accept(b);
                return;
            }
        });
    }

    private static void me(Consumer<ServerPlayer> c) {
        server(w -> c.accept(w.getServer().getPlayerList().getPlayers().getFirst()));
    }

    // ---- script ----
    private static void step(String n, Runnable r, BooleanSupplier d, int limit) {
        STEPS.add(new Step(n, r, d, limit));
    }

    private static void pause(int ticks) {
        step("wait", () -> wait = ticks, () -> --wait <= 0, ticks + 5);
    }

    private static boolean want(String group, String name) {
        return free || WANT.contains("all") || WANT.contains(group) || WANT.contains(group + "_" + name);
    }

    private static void rate(int r) {
        cmd("tick rate " + r, 0, Y, 0);
    }

    private static void look(Vec3 from, Vec3 to) {
        eye = new ArmorStand(mc().level, from.x, from.y - 1.775, from.z);
        Vec3 d = to.subtract(from);
        eye.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        eye.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
        eye.yRotO = eye.getYRot();
        eye.xRotO = eye.getXRot();
        eye.xo = eye.xOld = eye.getX();
        eye.yo = eye.yOld = eye.getY();
        eye.zo = eye.zOld = eye.getZ();
        eye.yHeadRot = eye.yHeadRotO = eye.getYRot();
        mc().setCameraEntity(eye);
    }

    private static void bossIn(String name, double ahead) {
        placeIn(name, -60);
        wakeIn(name);
    }

    /** Runs one clip with fixed camera and takes pictures at the given ticks. */
    private static void clip(String boss, String clip, double dist, Vec3 cam, Vec3 to, boolean hud, int... ticks) {
        clip(boss, clip, clip, dist, cam, to, hud, ticks);
    }

    /** clip may be written attack=clip when an attack borrows its pose. */
    private static void clip(String boss, String both, String name, double dist, Vec3 cam, Vec3 to, boolean hud, int... ticks) {
        String clip = both.substring(both.indexOf('=') + 1), attack = both.contains("=") ? both.substring(0, both.indexOf('=')) : both;
        if (!want(boss, attack)) return;
        for (int i = 0; i < ticks.length; i++) {
            int t = ticks[i], n = i;
            step(boss + " " + name + " " + t, () -> {
                if (n > 0) return;
                FxWorld.clear();
                rate(8);
                me(p -> {
                    p.setHealth(p.getMaxHealth());
                    p.setDeltaMovement(Vec3.ZERO);
                    p.connection.teleport(0, Y, dist, 180, 0);
                });
                onBoss(b -> {
                    if (clip.equals("spawn") || clip.equals("wake") || clip.equals("sleep")) return;
                    b.setNoAi(false);
                    b.setYRot(0);
                    b.teleportTo(0, Y, 0);
                    if (clip.equals("death")) {
                        b.setHealth(1);
                        b.die(b.damageSources().genericKill());
                    } else if (b instanceof dev.toin.zenith.entity.Ismare && (clip.equals("ascend") || clip.equals("leave"))) {
                        b.die(b.damageSources().genericKill());
                    } else if (clip.equals("leave")) {
                        b.setHealth(b.getMaxHealth() * .05F);
                        b.forceAttack("idle");
                    } else if (clip.equals("ascend")) {
                        b.forceAttack("idle");
                        b.setHealth(b.getMaxHealth() * .4F);
                    } else b.forceAttack(attack.replaceAll("\\d$", ""));
                });
                look(cam.add(0, Y, 0), to.add(0, Y, 0));
                mc().options.hideGui = !hud;
            }, () -> {
                ZBoss b = boss();
                if (b == null) return true;
                if (taken) return shot == null;
                if (!b.animator.clip().equals(clip) || b.animator.time(b.tickCount) < t || shot != null) return false;
                if (b.animator.time(b.tickCount) > t + 4) log("late by " + (b.animator.time(b.tickCount) - t));
                shot = boss + "_" + name + "_" + (t < 100 ? "0" : "") + t;
                taken = true;
                return false;
            }, 500);
        }
    }

    private static void script() {
        boolean all = WANT.contains("all");
        for (String q : WANT) if (q.startsWith("on_")) pack(q.substring(3));
        if (all || WANT.stream().anyMatch(s -> s.startsWith("vesper"))) vesper();
        if (all || WANT.stream().anyMatch(s -> s.startsWith("heliarch"))) heliarch();
        if (all || WANT.stream().anyMatch(s -> s.startsWith("orogath"))) orogath();
        for (String n : List.of("maravel", "ignaroth", "zephyra", "sylvaris", "noctavar", "kronvael", "mordrake")) if (all || WANT.stream().anyMatch(q -> q.startsWith(n))) seven(n);
        if (all || WANT.stream().anyMatch(q -> q.startsWith("ismare"))) ismare();
        if (all || WANT.stream().anyMatch(q -> q.startsWith("veil"))) veil();
        if (all || WANT.stream().anyMatch(q -> q.startsWith("titan"))) titan();
        if (all || WANT.contains("relics")) relics();
        if (WILD) wild();
        if (all || WANT.contains("ride")) ride();
        if (all || WANT.contains("items")) items();
        if (all || WANT.contains("soak")) for (String b : dev.toin.zenith.shrine.Sites.NAMES) if (!b.equals("ismare")) soak(b);
        for (String b : dev.toin.zenith.shrine.Sites.NAMES) if (WANT.contains("soak_" + b)) soak(b);
        if (WANT.contains("echoes")) echoes();
        for (String q : WANT) if (q.startsWith("shade_") || q.startsWith("packs_") || q.startsWith("more_")) {
            free = true;
            if (q.startsWith("shade_")) shade(q.substring(6));
            else if (q.startsWith("more_")) more(q.substring(5));
            else packs(q.substring(6));
            free = false;
        }
        if (WANT.contains("trial")) trial();
    }

    // ---- shader packs ----
    private static final List<String> PACKS = List.of("none", "photon", "vanilletix", "sdv", "aurora", "bloop", "mello", "mellow", "mellowedited", "noobie", "elite", "kappa", "unbound", "complementary", "bsl");
    /** Every picture is wanted, and its name starts with the pack. */
    private static boolean free;
    private static String prefix = "";
    /** The one boss that counts, when an earlier one may still sleep nearby. */
    private static String only;

    private static void pack(String p) {
        step("pack " + p, () -> {
            prefix = p + "_";
            QaIris.use(p);
        }, () -> ++wait > 12, 40);
    }

    /** Wakes a boss and holds it still. */
    private static void hold(String n) {
        step("only " + n, () -> only = n, () -> true, 5);
        if (n.equals("ismare")) {
            placeIn(n, 40);
            step("goddess", () -> {
                rate(40);
                cmd("zenith goddess here 40", 0, Y, 0);
                cmd("zenith goddess awaken", 0, Y, 0);
            }, () -> boss() != null, 200);
        } else {
            placeIn(n, n.equals("maravel") || n.equals("mordrake") ? 20 : -60);
            wakeIn(n);
        }
        step(n + " settles", () -> {
            rate(40);
            me(p -> p.teleportTo(0, Y, n.equals("orogath") ? 34 : 16));
        }, () -> boss() != null && !boss().dormant() && !boss().animator.clip().equals("spawn") && !boss().animator.clip().equals("wake"), 700);
        step(n + " stands", () -> {
            onBoss(b -> {
                b.setYRot(0);
                b.teleportTo(0, Y, 0);
                b.forceAttack("idle");
                b.setNoAi(true);
            });
            rate(8);
        }, () -> ++wait > 20, 40);
    }

    private static void portrait(String n) {
        Vec3 c = switch (n) {
            case "vesper", "noctavar" -> new Vec3(4, 2.6, 7.5);
            case "heliarch" -> new Vec3(6, 5, 20);
            case "orogath" -> new Vec3(8, 7, 52);
            case "maravel" -> new Vec3(14, 8, 24);
            case "sylvaris" -> new Vec3(9, 8, 14);
            case "mordrake" -> new Vec3(4.5, 3, 8);
            case "ismare" -> new Vec3(4.5, 4, 13);
            default -> new Vec3(8, 5, 13);
        }, t = new Vec3(0, switch (n) {
            case "vesper", "noctavar", "mordrake" -> 2.4;
            case "heliarch", "maravel" -> 7.5;
            case "orogath" -> 23;
            case "ismare" -> 5;
            default -> 4.6;
        }, 0);
        still(n, "portrait", c, t, false, 14);
    }

    private static void art(String n) {
        switch (n) {
            case "vesper" -> clip(n, "gravity", 13, new Vec3(9, 3.5, 20), new Vec3(0, 6, 0), false, 60);
            case "heliarch" -> clip(n, "pillars", 16, new Vec3(-14, 9, 30), new Vec3(0, 6, 6), false, 68);
            case "orogath" -> clip(n, "gaze", 34, new Vec3(-17, 6, 64), new Vec3(0, 20, 12), false, 60);
            case "maravel" -> clip(n, "beam", 20, new Vec3(20, 9, 30), new Vec3(0, 8, 4), false, 95);
            case "ignaroth" -> clip(n, "breath", 12, new Vec3(-13, 7, 16), new Vec3(0, 3, 5), false, 80);
            case "zephyra" -> clip(n, "lightning", 13, new Vec3(13, 6, 18), new Vec3(0, 7, 2), false, 64);
            case "sylvaris" -> clip(n, "petals", 15, new Vec3(17, 11, 24), new Vec3(0, 5, 0), false, 60);
            case "noctavar" -> clip(n, "split", 9, new Vec3(10, 6, 15), new Vec3(0, 2, 0), false, 64);
            case "kronvael" -> clip(n, "hands", 12, new Vec3(14, 15, 21), new Vec3(0, 1, 0), false, 50);
            case "mordrake" -> clip(n, "crew", 11, new Vec3(10, 6, 16), new Vec3(0, 2, 0), false, 60);
            default -> clip(n, "wings=lift", "echoes", 17, new Vec3(17, 3, 21), new Vec3(11, 2.4, 11), false, 110);
        }
    }

    /** All bosses under one pack: held still, then in one attack each. */
    private static void shade(String p) {
        pack(p);
        for (String n : dev.toin.zenith.shrine.Sites.NAMES) {
            hold(n);
            portrait(n);
            art(n);
        }
        step("any", () -> only = null, () -> true, 5);
        sky(3, "ismare");
        still("veil", "sky", new Vec3(4, 3, 26), new Vec3(0, 12, -20), false, 60);
        sky(4, "titan");
        still("titan", "portrait", new Vec3(5, 4, 27), new Vec3(0, 20, -20), false, 230);
    }

    /** What is not a boss: relics, the dragon and her second sky, ships, crystals, and a boss still asleep. */
    private static void more(String p) {
        pack(p);
        step("only ignaroth", () -> only = "ignaroth", () -> true, 5);
        placeIn("ignaroth", -60);
        still("ignaroth", "asleep", new Vec3(-7, 3.2, 20), new Vec3(0, 3.5, 0), false, 40);
        step("any", () -> only = null, () -> true, 5);
        relics();
        hold("mordrake");
        clip("mordrake", "barrage", 14, new Vec3(12, 8, 22), new Vec3(0, 4, 2), false, 40, 70);
        clip("mordrake", "keelhaul", 14, new Vec3(14, 10, 22), new Vec3(0, 4, 0), false, 122);
        step("any", () -> only = null, () -> true, 5);
        veil();
        sky(4, "titan");
        still("titan", "portrait", new Vec3(5, 4, 27), new Vec3(0, 20, -20), false, 230);
        clip("titan", "planets", 10, new Vec3(-24, 12, 34), new Vec3(0, 22, -16), false, 60, 120);
        clip("titan", "ember", 14, new Vec3(16, 5, 27), new Vec3(0, 14, -12), false, 60);
    }

    /** One boss under every pack, with a creature of the plain game beside it to compare. */
    private static void packs(String n) {
        pack("none");
        if (n.equals("titan")) {
            sky(4, "titan");
            for (String p : PACKS) {
                pack(p);
                still("titan", "portrait", new Vec3(5, 4, 27), new Vec3(0, 20, -20), false, p.equals("none") ? 230 : 14);
            }
            return;
        }
        hold(n);
        step("golem", () -> cmd("summon iron_golem 4 " + (Y + .1) + " 2 {NoAI:1b}", 0, Y, 0), () -> ++wait > 5, 20);
        for (String p : PACKS) {
            pack(p);
            portrait(n);
        }
    }

    // ---- round two ----
    /** Builds the place, shows it asleep, then does the rite. */
    private static void placeIn(String name, double base) {
        step(name + " place", () -> {
            Y = base;
            rate(20);
            cmd("zenith clear", 0, Y, 0);
            cmd("zenith arena " + name, 0, Y, 0);
            cmd(name.equals("vesper") || name.equals("noctavar") || name.equals("mordrake") ? "time set 18000" : "time set 3000", 0, Y, 0);
            me(p -> p.teleportTo(0, Y, 14));
        }, () -> ++wait > 90, 120);
    }

    private static void wakeIn(String name) {
        step(name + " wake", () -> {
            rate(8);
            FxWorld.clear();
            cmd("zenith awaken", 0, Y, 5);
        }, () -> boss() != null && !boss().dormant(), 200);
    }

    /** One picture without waiting for a clip. */
    private static void still(String group, String name, Vec3 cam, Vec3 to, boolean hud, int after) {
        if (!want(group, name)) return;
        step(group + " " + name, () -> {
            look(cam.add(0, Y, 0), to.add(0, Y, 0));
            mc().options.hideGui = !hud;
        }, () -> {
            if (taken) return shot == null && ++wait > 3;
            if (++wait >= after && (mc().levelRenderer.hasRenderedAllSections() || wait > after + 200)) {
                shot = group + "_" + name;
                taken = true;
                wait = 0;
            }
            return false;
        }, after + 260);
    }

    private static void seven(String n) {
        boolean sea = n.equals("maravel") || n.equals("mordrake");
        placeIn(n, sea ? 20 : -60);
        still(n, "place", new Vec3(38, 27, 44), new Vec3(0, 1, 0), false, 60);
        still(n, "door", n.equals("noctavar") ? new Vec3(-9, 4, 16) : new Vec3(-7, 3.2, 25), new Vec3(0, 3.5, 0), false, 50);
        wakeIn(n);
        Vec3 a, b;
        switch (n) {
            case "maravel" -> {
                a = new Vec3(20, 9, 30);
                b = new Vec3(-26, 14, 27);
                clip(n, "spawn", 21, a, new Vec3(0, 9, 0), true, 50, 84, 130);
                clip(n, "bite", 14, b, new Vec3(0, 6, 5), false, 28, 42);
                clip(n, "beam", 20, a, new Vec3(0, 8, 4), false, 40, 95, 140);
                clip(n, "tail", 18, b, new Vec3(0, 5, 4), false, 32, 54);
                clip(n, "tide", 21, a, new Vec3(0, 6, 4), false, 36, 60);
                clip(n, "orbs", 19, b, new Vec3(0, 8, 4), false, 50, 80);
                clip(n, "breach", 17, a, new Vec3(0, 9, 3), false, 26, 40, 62);
                clip(n, "whirl", 19, b, new Vec3(0, 3, 0), false, 60, 130);
                clip(n, "stagger", 14, a, new Vec3(0, 4, 5), true, 60);
                clip(n, "ascend", 19, b, new Vec3(0, 9, 0), true, 50, 100);
                clip(n, "death", 19, a, new Vec3(0, 7, 0), true, 60, 130);
            }
            case "ignaroth" -> {
                a = new Vec3(11, 5, 17);
                b = new Vec3(-13, 7, 16);
                clip(n, "spawn", 13, a, new Vec3(0, 4.5, 0), true, 40, 84);
                clip(n, "slam", 8, b, new Vec3(0, 3, 3), false, 28, 34);
                clip(n, "sweep", 8, a, new Vec3(0, 3, 3), false, 33, 56);
                clip(n, "triple", 9, b, new Vec3(0, 3, 4), false, 32, 90);
                clip(n, "stomp", 9, a, new Vec3(0, 3, 3), false, 34);
                clip(n, "breath", 12, b, new Vec3(0, 3, 5), false, 45, 80);
                clip(n, "slagball", 14, a, new Vec3(0, 6, 4), false, 40, 62);
                clip(n, "charge", 16, b, new Vec3(0, 3, 6), false, 40, 58);
                clip(n, "eruption", 13, new Vec3(17, 13, 22), new Vec3(0, 2, 0), false, 50, 82, 122);
                clip(n, "stagger", 9, a, new Vec3(0, 3, 0), true, 60);
                clip(n, "ascend", 12, b, new Vec3(0, 5, 0), true, 40, 76);
                clip(n, "death", 11, a, new Vec3(0, 3, 0), true, 60, 134);
            }
            case "zephyra" -> {
                a = new Vec3(13, 6, 18);
                b = new Vec3(-14, 4, 17);
                clip(n, "spawn", 14, a, new Vec3(0, 7, 0), true, 40, 66);
                clip(n, "orb", 14, b, new Vec3(0, 6, 5), false, 36, 48);
                clip(n, "dive", 15, a, new Vec3(0, 5, 6), false, 34, 53);
                clip(n, "javelin", 16, b, new Vec3(0, 7, 4), false, 22, 46);
                clip(n, "lightning", 13, a, new Vec3(0, 7, 2), false, 40, 64, 102);
                clip(n, "cyclone", 13, b, new Vec3(0, 6, 0), false, 50, 100);
                clip(n, "gust", 11, a, new Vec3(0, 5, 4), false, 40);
                clip(n, "eye", 16, new Vec3(18, 13, 27), new Vec3(0, 7, 0), false, 70, 140, 200);
                clip(n, "stagger", 9, b, new Vec3(0, 2, 0), true, 60);
                clip(n, "ascend", 14, a, new Vec3(0, 8, 0), true, 30, 66);
                clip(n, "death", 13, b, new Vec3(0, 5, 0), true, 60, 104);
            }
            case "sylvaris" -> {
                a = new Vec3(14, 7, 20);
                b = new Vec3(-16, 6, 18);
                clip(n, "spawn", 14, a, new Vec3(0, 7, 0), true, 60, 102);
                clip(n, "whip", 12, b, new Vec3(0, 4, 4), false, 32, 58);
                clip(n, "spin", 12, a, new Vec3(0, 4, 0), false, 50);
                clip(n, "thorns", 15, b, new Vec3(0, 4, 5), false, 36, 70);
                clip(n, "pollen", 13, a, new Vec3(0, 6, 0), false, 60, 114);
                clip(n, "petals", 15, new Vec3(17, 11, 24), new Vec3(0, 5, 0), false, 60, 124);
                clip(n, "swallow", 9, b, new Vec3(0, 6, 3), false, 30, 50);
                clip(n, "stagger", 11, a, new Vec3(0, 6, 0), true, 80);
                clip(n, "ascend", 14, b, new Vec3(0, 7, 0), true, 40, 80);
                clip(n, "death", 13, a, new Vec3(0, 6, 0), true, 60, 140);
            }
            case "noctavar" -> {
                a = new Vec3(6.5, 3, 10);
                b = new Vec3(-7, 3.4, 10);
                clip(n, "spawn", 9, a, new Vec3(0, 2.6, 0), true, 30, 54);
                clip(n, "thrusts", 6, b, new Vec3(0, 2, 2), false, 30, 55);
                clip(n, "slash", 7, a, new Vec3(0, 2, 3), false, 23, 37);
                clip(n, "shards", 10, b, new Vec3(0, 3, 3), false, 30, 48);
                clip(n, "split", 9, new Vec3(10, 6, 15), new Vec3(0, 2, 0), false, 30, 64);
                clip(n, "laser", 12, new Vec3(-12, 8, 17), new Vec3(0, 2, 0), false, 30, 60, 100);
                clip(n, "waltz", 10, new Vec3(11, 7, 16), new Vec3(0, 2, 0), false, 60, 141);
                clip(n, "stagger", 7, a, new Vec3(0, 1.6, 0), true, 50);
                clip(n, "ascend", 9, b, new Vec3(0, 3, 0), true, 30, 60);
                clip(n, "death", 8, a, new Vec3(0, 2.4, 0), true, 50, 100);
            }
            case "kronvael" -> {
                a = new Vec3(10, 6, 15);
                b = new Vec3(-12, 5, 14);
                clip(n, "spawn", 13, a, new Vec3(0, 5, 0), true, 50, 80);
                clip(n, "tick", 9, b, new Vec3(0, 4, 3), false, 28, 48);
                clip(n, "hands", 12, new Vec3(14, 15, 21), new Vec3(0, 1, 0), false, 50, 110);
                clip(n, "freeze", 13, a, new Vec3(0, 4, 4), false, 40, 109);
                clip(n, "gears", 14, b, new Vec3(0, 4, 4), false, 32, 64);
                clip(n, "sand", 13, a, new Vec3(0, 5, 3), false, 50, 90);
                clip(n, "rewind", 13, b, new Vec3(0, 5, 0), true, 80, 180);
                clip(n, "stagger", 9, a, new Vec3(0, 3, 0), true, 60);
                clip(n, "ascend", 12, b, new Vec3(0, 6, 0), true, 40, 70);
                clip(n, "death", 12, a, new Vec3(0, 5, 0), true, 60, 150);
            }
            default -> {
                a = new Vec3(7.5, 3.6, 11);
                b = new Vec3(-8, 4, 12);
                clip(n, "spawn", 10, a, new Vec3(0, 3, 0), true, 40, 64);
                clip(n, "combo", 6, b, new Vec3(0, 2.4, 2), false, 24, 40, 63);
                clip(n, "anchor", 9, a, new Vec3(0, 3, 3), false, 30, 48);
                clip(n, "barrage", 14, new Vec3(12, 8, 22), new Vec3(0, 4, 2), false, 40, 70, 96);
                clip(n, "dash", 13, b, new Vec3(0, 2, 5), false, 22, 32);
                clip(n, "crew", 11, new Vec3(10, 6, 16), new Vec3(0, 2, 0), false, 60);
                clip(n, "tentacles", 13, new Vec3(-13, 9, 19), new Vec3(0, 3, 2), false, 45, 90);
                clip(n, "keelhaul", 14, new Vec3(14, 10, 22), new Vec3(0, 4, 0), false, 50, 122, 158);
                clip(n, "stagger", 7, a, new Vec3(0, 2, 0), true, 50);
                clip(n, "ascend", 10, b, new Vec3(0, 3.4, 0), true, 40, 70);
                clip(n, "death", 9, a, new Vec3(0, 2.6, 0), true, 60, 120);
            }
        }
    }

    private static void ismare() {
        String n = "ismare";
        placeIn(n, 40);
        still(n, "place", new Vec3(58, 34, 66), new Vec3(0, 2, 0), false, 80);
        still(n, "door", new Vec3(-9, 3.4, 38), new Vec3(0, 8, 0), false, 50);
        step("goddess", () -> {
            rate(8);
            cmd("zenith goddess here 40", 0, Y, 0);
            cmd("zenith goddess awaken", 0, Y, 0);
        }, () -> boss() != null, 200);
        Vec3 a = new Vec3(11, 5, 19), b = new Vec3(-12, 7, 18);
        clip(n, "spawn", 18, a, new Vec3(0, 6, 0), true, 50, 124, 180);
        clip(n, "idle", "portrait", 18, new Vec3(3.4, 3, 12), new Vec3(0, 5, 0), false, 50);
        clip(n, "trident", 9, b, new Vec3(0, 4, 3), false, 26, 40, 50);
        clip(n, "wave", 16, a, new Vec3(0, 5, 5), false, 46, 74);
        clip(n, "rain", 14, b, new Vec3(0, 7, 3), false, 40, 90);
        clip(n, "bubble", 13, a, new Vec3(0, 5, 3), false, 50, 90);
        clip(n, "beam", 16, b, new Vec3(0, 6, 4), false, 40, 60, 110);
        clip(n, "tide", 13, a, new Vec3(0, 5, 3), false, 32);
        clip(n, "hand", 9, b, new Vec3(0, 4, 4), false, 14, 21);
        clip(n, "geyser", 17, new Vec3(14, 8, 20), new Vec3(0, 4, 7), false, 38);
        clip(n, "charge", 16, new Vec3(16, 6, 14), new Vec3(0, 4, 8), false, 19, 27);
        clip(n, "scream", 14, a, new Vec3(0, 6, 3), false, 40);
        clip(n, "plunge", 14, b, new Vec3(0, 5, 9), false, 10, 37);
        clip(n, "eruption", 14, new Vec3(16, 13, 24), new Vec3(0, 3, 2), false, 48);
        clip(n, "fan", 11, a, new Vec3(0, 4, 5), false, 29);
        clip(n, "whirl", 17, new Vec3(17, 11, 26), new Vec3(0, 5, 0), true, 90, 160);
        clip(n, "wings=lift", "wings", 17, new Vec3(16, 9, 30), new Vec3(0, 8, 0), true, 90);
        clip(n, "wings=lift", "echoes", 17, new Vec3(17, 3, 21), new Vec3(11, 2.4, 11), false, 110);
        clip(n, "stagger", 9, a, new Vec3(0, 3, 0), true, 60);
        clip(n, "ascend", 17, new Vec3(9, 5, 24), new Vec3(0, 9, 0), true, 60, 104, 150);
        clip(n, "idle2", "portrait2", 18, new Vec3(-4, 3, 13), new Vec3(0, 6, 0), false, 50);
        clip(n, "feathers", 16, a, new Vec3(0, 7, 3), false, 50, 98);
        clip(n, "dive", 17, b, new Vec3(0, 7, 5), false, 34, 58);
        clip(n, "flood", 15, new Vec3(18, 13, 31), new Vec3(0, 5, 0), false, 60, 120, 180);
        clip(n, "trident2", 9, a, new Vec3(0, 5, 3), false, 26, 50);
        clip(n, "stare", 17, new Vec3(16, 11, 28), new Vec3(0, 4, 0), true, 80);
        clip(n, "ships", 17, new Vec3(20, 9, 30), new Vec3(0, 7, 8), false, 62, 84);
        clip(n, "seals=sealed", "seals", 17, new Vec3(14, 6, 26), new Vec3(0, 6, 0), true, 100);
        clip(n, "fury", 15, a, new Vec3(0, 6, 0), true, 70, 94, 116);
        clip(n, "leave", 17, b, new Vec3(0, 8, 0), true, 60, 104, 118);
    }

    private static void sky(int stage, String rig) {
        step("phase " + stage, () -> {
            rate(8);
            mc().setCameraEntity(mc().player);
            cmd("zenith clear", 0, Y, 0);
            me(p -> p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "zenith goddess phase " + stage));
            Y = dev.toin.zenith.trial.Trial.FLOOR + 1;
        }, () -> boss() != null && boss().animator.rig.name.equals(rig), 400);
        step("slow", () -> {
            rate(8);
            FxWorld.clear();
        }, () -> true, 5);
    }

    private static void veil() {
        String n = "veil";
        sky(3, "ismare");
        still(n, "sky", new Vec3(4, 3, 26), new Vec3(0, 12, -20), true, 40);
        still(n, "place", new Vec3(46, 34, 58), new Vec3(0, 2, 0), false, 30);
        for (int i = 0; i < 3; i++) {
            int k = i;
            if (want(n, "dragon")) step("dragon " + i, () -> {
                rate(10);
                mc().options.hideGui = k > 0;
            }, () -> {
                if (taken) return shot == null && ++wait > 60;
                for (Entity e : mc().level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon d && d.position().distanceTo(new Vec3(0, Y, 0)) < (k == 0 ? 48 : 26)) {
                    Vec3 at = d.position();
                    look(at.add(at.x > 0 ? -17 : 17, 3 + Math.max(0, Y + 4 - at.y), 17), at.add(0, 2, 0));
                    if (++wait > 2) {
                        shot = n + "_dragon" + k;
                        taken = true;
                    }
                }
                return false;
            }, 1500);
        }
        Vec3 a = new Vec3(11, 5, 19), b = new Vec3(-12, 7, 18);
        clip(n, "idle2", 17, new Vec3(6, 3, 17), new Vec3(0, 7, 0), true, 40);
        clip(n, "pact", 17, new Vec3(15, 5, 32), new Vec3(0, 12, 0), true, 60, 130);
        clip(n, "lances", 15, b, new Vec3(0, 6, 3), false, 50, 102);
        clip(n, "beam2", 16, a, new Vec3(0, 6, 4), false, 60, 110);
        clip(n, "wave2", 16, b, new Vec3(0, 5, 4), false, 60);
        clip(n, "rain2", 14, a, new Vec3(0, 8, 3), false, 90);
        clip(n, "rifts=cast2", "rifts", 15, new Vec3(16, 11, 26), new Vec3(0, 3, 3), false, 44);
        clip(n, "weight=cast2", "weight", 13, a, new Vec3(0, 4, 5), true, 44);
        clip(n, "chains=lift2", "chains", 17, new Vec3(20, 10, 34), new Vec3(0, 12, 2), true, 100, 119);
        clip(n, "leave", 17, b, new Vec3(0, 8, 0), true, 80, 116);
    }

    private static void titan() {
        String n = "titan";
        sky(4, "titan");
        Vec3 a = new Vec3(5, 4, 27), b = new Vec3(-24, 12, 34), t = new Vec3(0, 20, -20);
        clip(n, "spawn", 12, a, t, true, 60, 140, 200);
        still(n, "place", new Vec3(60, 46, 74), new Vec3(0, 12, -14), false, 30);
        clip(n, "idle", "portrait", 12, new Vec3(2, 3, 20), new Vec3(0, 26, -26), true, 60);
        clip(n, "slam_r", 8, b, new Vec3(0, 14, -10), false, 50, 60, 100);
        clip(n, "sweep_l", 8, a, new Vec3(0, 12, -14), false, 48, 62);
        clip(n, "clap", 8, b, new Vec3(0, 14, -10), false, 44, 56);
        clip(n, "gaze", 10, a, t, false, 40, 70, 104);
        clip(n, "planets", 10, b, new Vec3(0, 22, -16), false, 60, 120);
        clip(n, "stars", 10, a, new Vec3(0, 26, -16), false, 60, 130);
        clip(n, "host", 10, new Vec3(12, 8, 22), new Vec3(0, 8, -6), true, 80);
        clip(n, "nova", 10, a, new Vec3(0, 24, -18), false, 80, 170, 250);
        clip(n, "stagger", 8, b, new Vec3(0, 12, -8), true, 120);
        clip(n, "rays", 10, b, new Vec3(0, 14, -10), false, 42);
        clip(n, "judge", 10, a, t, true, 70);
        clip(n, "ember", 14, new Vec3(16, 5, 27), new Vec3(0, 14, -12), true, 60, 130);
        clip(n, "bare", 9, new Vec3(9, 5, 14), new Vec3(0, 12, -18), true, 60);
        clip(n, "silence", 9, new Vec3(-10, 5, 15), new Vec3(0, 12, -18), true, 60);
        clip(n, "death", 10, a, new Vec3(0, 22, -18), true, 130, 254, 330);
    }

    private static void relics() {
        step("relics arena", () -> {
            Y = -60;
            cmd("zenith clear", 0, Y, 0);
            cmd("zenith arena zephyra", 0, Y, 0);
            cmd("time set 18000", 0, Y, 0);
            rate(20);
        }, () -> ++wait > 80, 100);
        String[] names = {"tide_horn", "ember_hammer", "storm_plume", "bloom_heart", "mirror_rapier", "last_hour", "captain_lantern", "flood_scepter"};
        for (String n : names) step("relic " + n, () -> {
            rate(8);
            FxWorld.clear();
            cmd("kill @e[type=zombie]", 0, Y, 0);
            cmd("summon zombie 0 " + (Y + .1) + " 6 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b}", 0, Y, 0);
            me(p -> {
                p.setHealth(10);
                p.connection.teleport(0, Y, 13, 180, 0);
                p.getInventory().setItem(0, net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Zenith.id(n)).getDefaultInstance());
            });
            mc().player.getInventory().selected = 0;
            mc().options.hideGui = false;
            look(new Vec3(6.5, Y + 3, 18), new Vec3(-.5, Y + 1.6, 9));
        }, () -> {
            if (++wait < 40) return false;
            if (wait == 40) mc().options.keyUse.setDown(true);
            if (wait == 46) shot = "relic_" + n + "0";
            if (wait == 48) mc().options.keyUse.setDown(false);
            if (wait == 58) shot = "relic_" + n + "1";
            return wait > 90;
        }, 200);
        step("day", () -> cmd("time set 1000", 0, Y, 0), () -> true, 5);
    }

    // ---- a real world: places, rites and fights as a player finds them ----
    private static final List<net.minecraft.core.BlockPos> FOUND = new ArrayList<>();

    private static void touch(ServerPlayer p, net.minecraft.core.BlockPos b) {
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(b), net.minecraft.core.Direction.UP, b, false);
        p.setPos(b.getX() + .5, b.getY() + 1.2, b.getZ() + 2.4);
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }

    /** One act of the rite, as a real player would do it. Called every few ticks with a counter. */
    private static void act(int who, ServerPlayer p, net.minecraft.core.BlockPos m, int n) {
        ServerLevel w = p.serverLevel();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        ZBoss b = null;
        for (Entity e : w.getAllEntities()) if (e instanceof ZBoss z && z.distanceToSqr(Vec3.atCenterOf(m)) < 60 * 60) b = z;
        p.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
        switch (who) {
            case 0 -> {
                if (b != null) b.interact(p, hand);
            }
            case 1 -> {
                for (int i = 0; i < 4; i++) {
                    var q = m.offset(i == 0 || i == 3 ? 15 : -15, 1, i < 2 ? 15 : -15);
                    var s = w.getBlockState(q);
                    if (s.getBlock() instanceof dev.toin.zenith.shrine.SunMirrorBlock && s.getValue(dev.toin.zenith.shrine.SunMirrorBlock.TURN) != dev.toin.zenith.shrine.SunMirrorBlock.towards(q, m.below())) {
                        touch(p, q);
                        return;
                    }
                }
            }
            case 2 -> {
                if (b != null && b.getParts() != null) for (var x : b.getParts()) if (x.isPickable()) {
                    p.attack(x);
                    return;
                }
            }
            case 3 -> {
                if (n % 6 == 0) for (var q : net.minecraft.core.BlockPos.betweenClosed(m.offset(-30, -4, -30), m.offset(30, 14, 30))) if (w.getBlockState(q).getBlock() instanceof dev.toin.zenith.shrine.DrownedBellBlock) {
                    touch(p, q.immutable());
                    return;
                }
            }
            case 4 -> {
                p.setItemInHand(hand, Items.FLINT_AND_STEEL.getDefaultInstance());
                for (int i = 0; i < 4; i++) {
                    var q = m.offset(i == 0 ? 8 : i == 2 ? -8 : 0, 0, i == 1 ? 8 : i == 3 ? -8 : 0);
                    var s = w.getBlockState(q);
                    if (s.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) && !s.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) {
                        touch(p, q);
                        return;
                    }
                }
                if (b != null) p.attack(b);
            }
            case 5 -> {
                if (n == 0) touch(p, m.below());
                else if (n >= 12) {
                    var x = dev.toin.zenith.shrine.ShrineEntity.near(w, m, 8, 5);
                    int k = x == null ? -1 : x.nextNote();
                    if (k >= 0) touch(p, m.offset(k == 0 ? 11 : k == 2 ? -11 : 0, 2, k == 1 ? 11 : k == 3 ? -11 : 0));
                }
            }
            case 6 -> {
                p.setItemInHand(hand, new net.minecraft.world.item.ItemStack(Items.BONE_MEAL, 16));
                if (b != null) b.interact(p, hand);
            }
            case 7 -> {}
            case 8 -> touch(p, m.below());
            default -> {
                p.setItemInHand(hand, Items.IRON_SHOVEL.getDefaultInstance());
                touch(p, m);
            }
        }
    }

    private static void wild() {
        step("scatter", () -> {
            rate(20);
            me(p -> p.setGameMode(GameType.CREATIVE));
            server(w -> {
                var o = w.getSharedSpawnPos();
                w.getServer().getCommands().performPrefixedCommand(w.getServer().createCommandSourceStack().withPosition(Vec3.atBottomCenterOf(o)), "zenith scatter 1500");
            });
        }, () -> {
            if (++wait % 40 == 0) server(w -> {
                FOUND.clear();
                for (int i = 0; i < 10; i++) FOUND.add(dev.toin.zenith.shrine.SiteBook.of(w).nearest(i, w.getSharedSpawnPos()));
            });
            return FOUND.size() == 10 && !FOUND.contains(null);
        }, 6000);
        step("places", () -> {
            for (int i = 0; i < FOUND.size(); i++) check("site of " + dev.toin.zenith.shrine.Sites.NAMES.get(i), FOUND.get(i) != null, "at " + FOUND.get(i));
            server(w -> {
                for (int i = 0; i < 10; i++) {
                    long t = System.currentTimeMillis();
                    var h = w.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(Zenith.id(dev.toin.zenith.shrine.Sites.NAMES.get(i)));
                    if (h.isEmpty()) {
                        check("structure", false, "no structure named " + dev.toin.zenith.shrine.Sites.NAMES.get(i));
                        continue;
                    }
                    var f = w.getChunkSource().getGenerator().findNearestMapStructure(w, net.minecraft.core.HolderSet.direct(h.get()), w.getSharedSpawnPos(), 100, false);
                    check("structure " + dev.toin.zenith.shrine.Sites.NAMES.get(i), f != null, f == null ? "not found" : "at " + f.getFirst() + " in " + (System.currentTimeMillis() - t) + " ms");
                }
            });
        }, () -> ++wait > 40, 60);
        for (int i = 0; i < 10; i++) {
            int who = i;
            String n = dev.toin.zenith.shrine.Sites.NAMES.get(i);
            if (WANT.stream().anyMatch(q -> q.startsWith("wild_")) && !WANT.contains("wild_" + n)) continue;
            step("go " + n, () -> {
                rate(20);
                mc().setCameraEntity(mc().player);
                var c = dev.toin.zenith.shrine.Sites.core(who);
                var f = FOUND.get(who);
                spot = f == null ? Vec3.ZERO : new Vec3(f.getX() - c.getX() + .5, f.getY() - c.getY() + 1, f.getZ() - c.getZ() + .5);
                Y = spot.y;
                boolean night = who == 0 || who == 9 || who == 7;
                cmd("time set " + (night ? 18000 : 3000), 0, Y, 0);
                me(p -> {
                    p.setGameMode(GameType.CREATIVE);
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), spot.x, spot.y + 2, spot.z + 14, 180, 10);
                });
            }, () -> ++wait > 160, 200);
            double r = dev.toin.zenith.shrine.Sites.radius(i);
            step("look " + n, () -> {
                look(spot.add(r * .8, r * .62, r * 1.0), spot.add(0, 1, 0));
                mc().options.hideGui = true;
            }, () -> {
                if (++wait < 60) return false;
                if (shot != null || wait < 400 && !mc().levelRenderer.hasRenderedAllSections()) return false;
                if (!taken) {
                    shot = "wild_" + n + "_0";
                    taken = true;
                    return false;
                }
                if (mc().options.fov().get() == 71) {
                    mc().options.fov().set(70);
                    shot = "wild_" + n + "_1";
                    return false;
                }
                if (spoken) {
                    spoken = false;
                    mc().options.fov().set(71);
                    look(spot.add(-r * .28, 3.4, r * .8), spot.add(0, 4, 0));
                    wait = 40;
                    return false;
                }
                spoken = true;
                return true;
            }, 900);
            step("rite " + n, () -> {
                me(p -> {
                    p.setGameMode(GameType.SURVIVAL);
                    p.setHealth(p.getMaxHealth());
                    p.teleportTo(p.serverLevel(), spot.x, spot.y + .2, spot.z + (who == 7 ? -11 : 9), who == 7 ? 180 : 180, 0);
                });
                mc().setCameraEntity(mc().player);
                mc().options.setCameraType(CameraType.FIRST_PERSON);
                mc().options.hideGui = false;
            }, () -> {
                ZBoss b = boss();
                if (b != null && !b.dormant() && b.distanceToSqr(spot) < 90 * 90) {
                    check("rite of " + n, true, "after " + wait + " ticks: " + b.animator.clip());
                    return true;
                }
                if (++wait % 12 == 0) {
                    int k = wait / 12 - 1;
                    var m = net.minecraft.core.BlockPos.containing(spot);
                    me(p -> act(who, p, m, k));
                }
                if (wait == 30) shot = "wild_" + n + "_2";
                if (wait == 780) check("rite of " + n, false, "nothing woke");
                return wait > 780;
            }, 800);
            step("wake " + n, () -> {
                look(spot.add(r * .3, 5, r * (who == 2 ? 1.1 : .62)), spot.add(0, who == 2 ? 20 : 6, 0));
            }, () -> {
                if (++wait == 70) shot = "wild_" + n + "_3";
                if (wait == 130) shot = "wild_" + n + "_4";
                return wait > 134;
            }, 200);
            step("end " + n, () -> onBoss(b -> {
                b.forceAttack("idle");
                b.setHealth(1);
                b.die(b.damageSources().genericKill());
            }), () -> ++wait > 30 && boss() == null, 600);
            step("rest " + n, () -> server(w -> {
                var x = dev.toin.zenith.shrine.ShrineEntity.near(w, net.minecraft.core.BlockPos.containing(spot), 40, who);
                check("shrine of " + n + " rests", x != null, "");
            }), () -> ++wait > 10, 20);
        }
    }

    /** The four guards of the wings, whoever they are, struck as a player strikes. */
    private static void echoes() {
        for (int mode = 0; mode < 2; mode++) {
            boolean sword = mode == 1;
            step("echoes", () -> {
                Y = -60;
                rate(60);
                cmd("zenith clear", 0, Y, 0);
                cmd("zenith arena ismare", 0, Y, 0);
                me(p -> p.teleportTo(0, Y, 14));
            }, () -> ++wait > 80, 120);
            step("echoes wake", () -> {
                cmd("zenith goddess here 40", 0, Y, 0);
                cmd("zenith goddess awaken", 0, Y, 0);
            }, () -> boss() != null, 100);
            step("echoes call " + sword, SEEN::clear, () -> {
                if (age > 200 && age % 10 == 5 && !SEEN.contains("lift")) onBoss(z -> {
                    z.invulnerableTime = 0;
                    z.hurt(z.damageSources().playerAttack(z.getServer().getPlayerList().getPlayers().getFirst()), 60);
                });
                if (age % 60 == 0) me(p -> p.setHealth(p.getMaxHealth()));
                if (age > 300 && age % 10 == 0) onBoss(z -> {
                    var p = z.getServer().getPlayerList().getPlayers().getFirst();
                    for (var x : z.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, z.getBoundingBox().inflate(70), q -> q.getTags().contains(dev.toin.zenith.entity.Host.ECHO) || q instanceof dev.toin.zenith.entity.Minion)) {
                        float h = x.getHealth();
                        x.invulnerableTime = 0;
                        boolean r;
                        if (sword) {
                            p.attack(x);
                            r = x.getHealth() < h;
                        } else r = x.hurt(z.damageSources().playerAttack(p), 16);
                        if (age % 100 == 0) Zenith.LOGGER.info("[QA] {} at {}: {} of {}, was {}, hit {}, alive {}", x.getType().toShortString(), x.blockPosition(), x.getHealth(), x.getMaxHealth(), h, r, x.isAlive());
                    }
                });
                ZBoss b = boss();
                if (b != null) SEEN.add(b.animator.clip());
                return age > 400 && SEEN.contains("lift") && b != null && !b.animator.clip().equals("lift");
            }, 3600);
            step("echoes result", () -> check("the echoes fall, sword " + sword, SEEN.contains("lift") && boss() != null && !boss().animator.clip().equals("lift"), SEEN + ""), () -> true, 5);
            step("echoes clear", () -> {
                SEEN.clear();
                cmd("zenith clear", 0, Y, 0);
            }, () -> ++wait > 60, 100);
        }
    }

    /** The whole trial from her first breath to the way home, with every change of place. */
    private static void trial() {
        step("trial", () -> {
            Y = -60;
            rate(60);
            cmd("zenith clear", 0, Y, 0);
            cmd("zenith arena ismare", 0, Y, 0);
            me(p -> p.teleportTo(0, Y, 14));
            mc().setCameraEntity(mc().player);
            mc().options.setCameraType(CameraType.FIRST_PERSON);
        }, () -> ++wait > 80, 120);
        step("trial wake", () -> {
            cmd("zenith goddess here 40", 0, Y, 0);
            cmd("zenith goddess awaken", 0, Y, 0);
        }, () -> boss() != null, 100);
        for (int k = 1; k <= 4; k++) {
            int ph = k;
            step("trial phase " + k, SEEN::clear, () -> {
                ZBoss b = boss();
                if (b != null) SEEN.add(b.phase() + ":" + b.animator.clip());
                if (age % 60 == 0) me(p -> p.setHealth(p.getMaxHealth()));
                if (age == 500) shot = "trial_" + ph;
                // Wear her down the way a party would, never at once.
                if (age > 700 && age % 10 == 0) onBoss(z -> {
                    var p = z.getServer().getPlayerList().getPlayers().getFirst();
                    z.invulnerableTime = 0;
                    var hit = z.damageSources().playerAttack(p);
                    for (var x : z.level().getEntitiesOfClass(Entity.class, z.getBoundingBox().inflate(70), q -> q instanceof dev.toin.zenith.entity.ZProp || q instanceof dev.toin.zenith.entity.Minion || dev.toin.zenith.entity.Host.of(q))) {
                        x.invulnerableTime = 0;
                        x.hurt(hit, 16);
                        // The creatures of other mods only answer to someone who stands close.
                        if (x.getTags().contains(dev.toin.zenith.entity.Host.ECHO)) {
                            p.teleportTo(x.getX() + 2, x.getY(), x.getZ());
                            p.attack(x);
                        }
                        // The last blow is a touch.
                        if (x instanceof dev.toin.zenith.entity.ZProp h && h.kind() == dev.toin.zenith.entity.ZProp.HEART && z.animator.clip().equals("silence")) p.teleportTo(h.getX() + 1, h.getY(), h.getZ() + 1);
                    }
                    if (z.getParts() != null) for (var x : z.getParts()) {
                        z.invulnerableTime = 0;
                        x.hurt(z.damageSources().playerAttack(p), 60);
                    }
                    else z.hurt(z.damageSources().playerAttack(p), 40);
                });
                if (ph < 4) return b != null && b.phase() > ph;
                return b != null && b.animator.clip().equals("death");
            }, 9000);
            step("trial phase " + k + " result", () -> check("phase " + ph + " ends", ph == 4 ? boss() != null && boss().animator.clip().equals("death") : boss() != null && boss().phase() == ph + 1, SEEN + " in " + mc().level.dimension().location()), () -> true, 5);
        }
        step("trial home", () -> {}, () -> mc().level.dimension() == net.minecraft.world.level.Level.OVERWORLD, 2000);
        step("trial result", () -> check("back home", mc().level.dimension() == net.minecraft.world.level.Level.OVERWORLD, "at " + mc().player.position()), () -> true, 5);
    }

    private static void vesper() {
        String v = "vesper";
        bossIn(v, 9);
        clip(v, "spawn", 9, new Vec3(3.5, 2.2, 10), new Vec3(0, 3, 0), true, 30, 70, 96);
        clip(v, "combo", 6, new Vec3(-6.5, 3, 7), new Vec3(0, 2.4, 1.5), true, 17, 32, 61, 65);
        clip(v, "dash", 14, new Vec3(-9, 3, 9), new Vec3(0, 2, 6), false, 14, 20, 24);
        clip(v, "crescent", 17, new Vec3(8, 4, 21), new Vec3(-1, 2.6, 4), false, 18, 36, 54);
        clip(v, "leap", 13, new Vec3(-13, 5, 15), new Vec3(0, 3.5, 7), false, 24, 35, 40);
        clip(v, "gravity", 13, new Vec3(9, 3.5, 20), new Vec3(0, 6, 0), false, 30, 60, 87);
        clip(v, "stars", 15, new Vec3(10, 6, 24), new Vec3(0, 7, 5), false, 40, 60);
        clip(v, "cuts", 13, new Vec3(-10, 6, 21), new Vec3(0, 3, 4), false, 50, 63, 80);
        clip(v, "ascend", 13, new Vec3(5, 3, 17), new Vec3(0, 5, 0), true, 40, 66, 74);
        clip(v, "moonfall", 15, new Vec3(12, 4, 33), new Vec3(0, 14, 0), false, 60, 110, 133, 142);
        clip(v, "gravity", "gravity2", 13, new Vec3(-7, 2.2, 14), new Vec3(0, 5, 0), false, 50);
        clip(v, "death", 9, new Vec3(6, 3, 12), new Vec3(0, 3, 0), true, 60, 112, 132);
    }

    private static void items() {
        step("items arena", () -> {
            cmd("zenith clear", 0, Y, 0);
            cmd("zenith arena vesper", 0, Y, 0);
            cmd("time set 18000", 0, Y, 0);
            rate(20);
        }, () -> ++wait > 60, 80);
        String[] names = {"blade", "staff", "fist"};
        int[] when = {4, 4, 3};
        for (int i = 0; i < 3; i++) {
            int n = i;
            for (int view = 0; view < 2; view++) {
                int v = view;
                step("item " + names[i] + v, () -> {
                    rate(8);
                    me(p -> p.connection.teleport(0, Y, 12, 180, 0));
                    mc().player.getInventory().selected = n;
                    mc().options.hideGui = false;
                    mc().options.setCameraType(CameraType.FIRST_PERSON);
                    if (v == 0) look(new Vec3(4.5, Y + 2.6, 15), new Vec3(-1, Y + 1.4, 7));
                    else mc().setCameraEntity(mc().player);
                }, () -> {
                    if (++wait < 40) return false;
                    if (wait == 40) mc().options.keyUse.setDown(true);
                    if (wait == 40 + when[n]) shot = "item_" + names[n] + v;
                    if (wait == 42 + when[n]) mc().options.keyUse.setDown(false);
                    return wait > 80 + when[n];
                }, 200);
            }
        }
        step("day", () -> cmd("time set 1000", 0, Y, 0), () -> true, 5);
    }

    private static void heliarch() {
        String h = "heliarch";
        bossIn(h, 14);
        clip(h, "spawn", 14, new Vec3(6, 3, 22), new Vec3(0, 9, 0), true, 40, 88, 110);
        clip(h, "lance", 20, new Vec3(15, 7, 26), new Vec3(0, 7, 6), true, 32, 50, 80);
        clip(h, "pillars", 16, new Vec3(-14, 9, 30), new Vec3(0, 6, 6), false, 45, 68);
        clip(h, "cross", 15, new Vec3(18, 17, 30), new Vec3(0, 3, 2), false, 24, 60, 110);
        clip(h, "halo", 17, new Vec3(-12, 9, 30), new Vec3(0, 5, 4), false, 28, 56);
        clip(h, "feathers", 20, new Vec3(9, 4, 30), new Vec3(0, 8, 2), false, 40, 58);
        clip(h, "dive", 18, new Vec3(-19, 7, 31), new Vec3(0, 5, 9), false, 26, 44, 52);
        clip(h, "ascend", 16, new Vec3(7, 3, 26), new Vec3(0, 9, 0), true, 50, 72, 100);
        clip(h, "supernova", 24, new Vec3(12, 5, 44), new Vec3(0, 14, 0), false, 60, 140, 176, 182, 190);
        clip(h, "death", 14, new Vec3(-7, 4, 24), new Vec3(0, 9, 0), true, 80, 140);
    }

    private static void orogath() {
        String o = "orogath";
        bossIn(o, 34);
        clip(o, "wake", 34, new Vec3(3.8, 4, 64), new Vec3(0, 24, 0), true, 60, 130, 186);
        clip(o, "idle", "portrait", 34, new Vec3(24, 5, 61), new Vec3(0, 25, 0), false, 60);
        clip(o, "stomp", 14, new Vec3(26, 8, 34), new Vec3(0, 12, 4), false, 34, 42);
        clip(o, "slam", 29, new Vec3(24, 9, 61), new Vec3(0, 15, 12), false, 40, 50, 100);
        clip(o, "sweep", 24, new Vec3(-17, 10, 60), new Vec3(0, 12, 10), false, 38, 50);
        clip(o, "boulder", 42, new Vec3(3.8, 5, 66), new Vec3(0, 24, 6), false, 60, 88);
        clip(o, "gaze", 34, new Vec3(-17, 6, 64), new Vec3(0, 20, 12), false, 38, 60, 108);
        clip(o, "roar", 34, new Vec3(3.8, 5, 62), new Vec3(0, 28, 0), false, 40);
        clip(o, "kneel", 30, new Vec3(26, 10, 46), new Vec3(0, 14, 0), true, 60);
        step("break pads", () -> {
            for (int i = 0; i < 4; i++) cmd("zenith break " + i, 0, Y, 0);
        }, () -> ++wait > 30, 40);
        clip(o, "roar", "roar2", 34, new Vec3(-17, 5, 62), new Vec3(0, 28, 0), true, 44);
        clip(o, "death", 40, new Vec3(24, 8, 62), new Vec3(0, 18, 6), true, 60, 140, 200, 240);
    }

    // ---- the colossus under the feet ----
    private static Vec3 spot;
    private static int kept, total;
    private static double drift, y0;

    private static Orogath oro() {
        return boss() instanceof Orogath o ? o : null;
    }

    private static void placeOn(String bone, double off) {
        Orogath o = oro();
        Vector3f v = o.shape.world[o.animator.rig.bone(bone)].getTranslation(new Vector3f());
        double x = o.getX() + v.x, z = o.getZ() + v.z + off;
        double top = o.shape.top(new AABB(x - .3, 0, z - .3, x + .3, 1, z + .3), -1e6, 1e6, null);
        spot = new Vec3(x, top, z);
        me(p -> {
            p.setHealth(p.getMaxHealth());
            p.connection.teleport(spot.x, spot.y + .3, spot.z, 0, 20);
        });
    }

    private static void check(String name, boolean ok, String more) {
        log((ok ? "PASS " : "FAIL ") + name + ": " + more);
    }

    private static void riding(String name, String clip, String bone, double off, boolean grip, boolean stay, int from, int until, int pic) {
        step(name + " place", () -> {
            rate(20);
            mc().setCameraEntity(mc().player);
            mc().options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc().options.hideGui = false;
            mc().options.keyShift.setDown(false);
            onBoss(b -> {
                b.teleportTo(0, Y, 0);
                b.setYRot(0);
                b.forceAttack("idle");
            });
        }, () -> ++wait > 25, 40);
        step(name + " stand", () -> placeOn(bone, off), () -> ++wait > 12, 30);
        step(name, () -> {
            kept = total = 0;
            drift = 0;
            log(name + " starts at " + mc().player.position() + " on bone " + ClientPlay.bone);
            onBoss(b -> b.forceAttack(clip));
            if (grip) mc().options.keyShift.setDown(true);
            if (name.contains("strut")) mc().options.keyUp.setDown(true);
        }, () -> {
            Orogath o = oro();
            double t = o.animator.time(o.tickCount);
            if (!o.animator.clip().equals(clip)) return age > 60;
            if (t >= from) {
                total++;
                if (total % 8 == 0) log(name + " t" + (int) t + " bone " + ClientPlay.bone + " at " + mc().player.position());
                if (ClientPlay.bone >= 0) kept++;
                AABB b = mc().player.getBoundingBox();
                double top = o.shape.top(b, b.minY - 3, b.minY + 1.5, null);
                drift = Math.max(drift, top < -1e8 ? 9 : Math.abs(top - b.minY));
            }
            if (Math.abs(t - pic) < 1.01 && shot == null) shot = "ride_" + name;
            return t >= until;
        }, 500);
        step(name + " result", () -> {
            mc().options.keyShift.setDown(false);
            mc().options.keyUp.setDown(false);
            double part = kept / Math.max(1.0, total);
            check(name, stay ? part > .9 && drift < 10 : part < .85, "on the body " + (int) (part * 100) + "% of " + total + " ticks, largest gap " + String.format("%.2f", drift) + ", stamina " + String.format("%.2f", ClientPlay.stamina) + ", now at " + mc().player.position());
        }, () -> true, 5);
    }

    private static void ride() {
        bossIn("orogath", 34);
        step("wake", () -> onBoss(b -> b.forceAttack("idle")), () -> ++wait > 10, 30);
        riding("shoulder_walk", "walk", "pad_r", 0, false, true, 4, 90, 40);
        riding("strut", "idle", "chest", 5, false, true, 4, 26, 20);
        riding("shoulder_slam", "slam", "pad_l", 0, false, true, 4, 196, 190);
        riding("slam_grip", "slam", "pad_l", 0, true, true, 4, 120, 80);
        riding("back_grip", "shake", "pad_r", 0, true, true, 4, 88, 50);
        riding("back_loose", "shake", "pad_r", 0, false, false, 24, 110, 60);
        step("climb place", () -> {
            onBoss(b -> {
                b.teleportTo(0, Y, 0);
                b.setYRot(0);
                b.forceAttack("idle");
                b.setNoAi(true);
            });
        }, () -> ++wait > 25, 40);
        step("climb find", () -> {
            Orogath o = oro();
            Vec3 best = null;
            for (double z = -14; z < 14 && best == null; z += .25) {
                int run = 0;
                for (double x = -14; x < 14; x += .25) {
                    AABB q = new AABB(x - .3, Y, z - .3, x + .3, Y + 1.8, z + .3);
                    if (o.shape.solid(q.inflate(.05)) < 0 && o.shape.fur(q.expandTowards(0, 0, .3)) >= 0) run++;
                    else if (run > 6) {
                        best = new Vec3(x - run * .125 - .125, Y, z);
                        break;
                    } else run = 0;
                }
            }
            check("fur within reach of the ground", best != null, "at " + best);
            spot = best == null ? new Vec3(0, Y, 0) : best;
            me(p -> p.connection.teleport(spot.x, spot.y, spot.z, 0, -20));
            y0 = Y;
        }, () -> ++wait > 10, 30);
        step("climb", () -> {
            mc().options.keyUp.setDown(true);
            mc().options.keyJump.setDown(true);
        }, () -> {
            y0 = Math.max(y0, mc().player.getY());
            if (age == 70 || age == 170) shot = "ride_climb" + age;
            if (age % 20 == 0) log("climb " + age + " at " + mc().player.position() + " bone " + ClientPlay.bone + " stamina " + ClientPlay.stamina);
            return age > 420;
        }, 450);
        step("climb result", () -> {
            mc().options.keyUp.setDown(false);
            mc().options.keyJump.setDown(false);
            check("climbing the fur", y0 - Y > 25, "gained " + String.format("%.1f", y0 - Y) + " blocks, stamina " + String.format("%.2f", ClientPlay.stamina));
        }, () -> true, 5);
        step("sigil", () -> {
            onBoss(b -> {
                b.setNoAi(false);
                Orogath o = (Orogath) b;
                ServerPlayer p = o.getServer().getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 4; i++) for (int k = 0; k < 60 && !o.broken(i); k++) {
                    o.invulnerableTime = 0;
                    o.getParts()[i].hurt(o.damageSources().playerAttack(p), 40);
                }
                check("sigils break", o.broken(0) && o.broken(1) && o.broken(2) && o.broken(3) && !o.sealed(), "bar " + o.barProgress());
                for (int k = 0; k < 90 && o.isAlive() && !o.broken(4); k++) {
                    o.invulnerableTime = 0;
                    o.getParts()[4].hurt(o.damageSources().playerAttack(p), 40);
                }
                check("crown kills", o.broken(4), "bar " + o.barProgress());
            });
        }, () -> ++wait > 20, 40);
        step("vanish", () -> rate(60), () -> boss() == null, 500);
    }

    /** Lets the boss fight on its own for a while, to catch errors and see which attacks it picks. */
    private static void soak(String name) {
        double ahead = name.equals("orogath") ? 34 : 12;
        placeIn(name, name.equals("maravel") || name.equals("mordrake") ? 20 : -60);
        wakeIn(name);
        step(name + " soak", () -> {
            SEEN.clear();
            rate(60);
            mc().setCameraEntity(mc().player);
            mc().options.setCameraType(CameraType.FIRST_PERSON);
        }, () -> {
            ZBoss b = boss();
            if (b != null) SEEN.add(b.phase() + ":" + b.animator.clip());
            if (age % 80 == 0) me(p -> {
                p.setHealth(p.getMaxHealth());
                double a = p.getRandom().nextDouble() * 6.28, r = ahead * (.4 + p.getRandom().nextDouble());
                if (p.position().horizontalDistance() > 45 || p.getY() < Y - 2 || p.getRandom().nextInt(3) == 0) p.connection.teleport(Math.cos(a) * r, Y, Math.sin(a) * r, 0, 0);
            });
            if (age == 1100) onBoss(z -> {
                if (z instanceof Orogath o) for (int i = 0; i < 4; i++) o.debugBreak(i);
                else z.setHealth(z.getMaxHealth() * .4F);
            });
            return age > 2600;
        }, 2700);
        step(name + " soak result", () -> check(name + " soak", SEEN.size() > 6, SEEN.toString()), () -> true, 5);
    }

    // ---- engine ----
    @SubscribeEvent
    static void hand(net.neoforged.neoforge.client.event.RenderHandEvent e) {
        if (ON && mc().getCameraEntity() != mc().player) e.setCanceled(true);
    }

    @SubscribeEvent
    static void frame(RenderFrameEvent.Post e) {
        frames++;
        if (shot == null || mc().level == null) return;
        String n = prefix + shot;
        shot = null;
        Screenshot.grab(mc().gameDirectory, n + ".png", mc().getMainRenderTarget(), c -> {});
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        if (!ON) return;
        Minecraft mc = mc();
        if (!opened) {
            if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
            if (!spoken) {
                spoken = true;
                mc.getLanguageManager().setSelected("pt_br");
                mc.options.languageCode = "pt_br";
                mc.reloadResourcePacks();
                return;
            }
            opened = true;
            began = System.currentTimeMillis();
            var o = mc.options;
            o.onboardAccessibility = false;
            o.pauseOnLostFocus = false;
            o.renderDistance().set(WILD ? 8 : 9);
            o.simulationDistance().set(8);
            o.framerateLimit().set(260);
            o.enableVsync().set(false);
            o.cloudStatus().set(CloudStatus.OFF);
            o.guiScale().set(2);
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            script();
            GameRules r = new GameRules();
            r.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            r.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            r.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            r.getRule(GameRules.RULE_SENDCOMMANDFEEDBACK).set(false, null);
            r.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
            r.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
            mc.createWorldOpenFlows().createFreshLevel("qa" + System.currentTimeMillis(), new LevelSettings("qa", GameType.SURVIVAL, false, Difficulty.NORMAL, true, r, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(7, WILD, false), a -> a.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WILD ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
            return;
        }
        if (System.currentTimeMillis() - began > 1000L * 60 * 31) {
            log("FAIL out of time at " + (at < 0 || at >= STEPS.size() ? "start" : STEPS.get(at).name));
            mc.stop();
            opened = false;
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (mc.screen != null) mc.setScreen(null);
        if (at < 0) {
            if (++age < 40) return;
            cmd("time set 1000", 0, Y, 0);
            me(p -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 4, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
                p.setItemSlot(EquipmentSlot.HEAD, Items.NETHERITE_HELMET.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.FEET, Items.NETHERITE_BOOTS.getDefaultInstance());
                p.getInventory().setItem(0, ZenithRegistry.ECLIPSE_BLADE.toStack());
                p.getInventory().setItem(1, ZenithRegistry.HELIO_STAFF.toStack());
                p.getInventory().setItem(2, ZenithRegistry.TITAN_FIST.toStack());
                p.getInventory().setItem(3, ZenithRegistry.SIGILS.get("vesper").toStack());
                p.getInventory().setItem(4, ZenithRegistry.SIGILS.get("heliarch").toStack());
                p.getInventory().setItem(5, ZenithRegistry.SIGILS.get("orogath").toStack());
            });
            log("world open, " + STEPS.size() + " steps");
            next();
            return;
        }
        if (at >= STEPS.size()) return;
        Step s = STEPS.get(at);
        age++;
        boolean done;
        try {
            done = s.done.getAsBoolean();
        } catch (RuntimeException x) {
            Zenith.LOGGER.error("[QA] FAIL " + s.name, x);
            done = true;
        }
        if (!done && age > s.limit) {
            log("FAIL step ran out of ticks: " + s.name + (boss() == null ? " (no boss)" : " (" + boss().animator.clip() + ")"));
            done = true;
        }
        if (done) next();
    }

    private static void next() {
        at++;
        age = wait = 0;
        taken = false;
        if (at >= STEPS.size()) {
            log("DONE in " + (System.currentTimeMillis() - began) / 1000 + " s, " + frames + " frames");
            mc().stop();
            return;
        }
        Step s = STEPS.get(at);
        log("step " + s.name + " at " + (System.currentTimeMillis() - began) / 1000 + " s, frame " + frames);
        try {
            s.start.run();
        } catch (RuntimeException x) {
            Zenith.LOGGER.error("[QA] FAIL " + s.name, x);
        }
    }
}
