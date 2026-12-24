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
    private static final double Y = -60;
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
                c.accept(s.overworld());
            } catch (RuntimeException x) {
                Zenith.LOGGER.error("[QA] FAIL server step", x);
            }
        });
    }

    private static void cmd(String c, double x, double y, double z) {
        server(w -> w.getServer().getCommands().performPrefixedCommand(w.getServer().createCommandSourceStack().withPosition(new Vec3(x, y, z)).withRotation(new Vec2(0, 180)), c));
    }

    private static ZBoss boss() {
        for (Entity e : mc().level.entitiesForRendering()) if (e instanceof ZBoss b) return b;
        return null;
    }

    private static void onBoss(Consumer<ZBoss> c) {
        server(w -> {
            for (Entity e : w.getAllEntities()) if (e instanceof ZBoss b) {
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
        return WANT.contains("all") || WANT.contains(group) || WANT.contains(group + "_" + name);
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
        step(name + " arena", () -> {
            rate(20);
            cmd("zenith clear", 0, Y, 0);
            cmd("zenith arena " + name, 0, Y, 0);
            me(p -> p.teleportTo(0, Y, 14));
        }, () -> ++wait > 60, 80);
        step(name + " spawn", () -> cmd("zenith spawn " + name, 0, Y, ahead), () -> boss() != null && boss().animator.rig.name.equals(name), 200);
    }

    /** Runs one clip with fixed camera and takes pictures at the given ticks. */
    private static void clip(String boss, String clip, double dist, Vec3 cam, Vec3 to, boolean hud, int... ticks) {
        clip(boss, clip, clip, dist, cam, to, hud, ticks);
    }

    private static void clip(String boss, String clip, String name, double dist, Vec3 cam, Vec3 to, boolean hud, int... ticks) {
        if (!want(boss, clip)) return;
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
                    if (clip.equals("spawn")) return;
                    b.setNoAi(false);
                    b.setYRot(0);
                    b.teleportTo(0, Y, 0);
                    if (clip.equals("death")) {
                        b.setHealth(1);
                        b.die(b.damageSources().genericKill());
                    } else if (clip.equals("ascend")) {
                        b.forceAttack("idle");
                        b.setHealth(b.getMaxHealth() * .4F);
                    } else b.forceAttack(clip);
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
        if (all || WANT.stream().anyMatch(s -> s.startsWith("vesper"))) vesper();
        if (all || WANT.stream().anyMatch(s -> s.startsWith("heliarch"))) heliarch();
        if (all || WANT.stream().anyMatch(s -> s.startsWith("orogath"))) orogath();
        if (all || WANT.contains("ride")) ride();
        if (all || WANT.contains("items")) items();
        if (all || WANT.contains("soak")) for (String b : new String[] {"vesper", "heliarch", "orogath"}) soak(b);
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
        int[] when = {4, 26, 3};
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
        clip(o, "spawn", 34, new Vec3(3.8, 4, 64), new Vec3(0, 24, 0), true, 60, 130, 186);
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
            check(name, stay ? part > .9 && drift < 1.3 : part < .85, "on the body " + (int) (part * 100) + "% of " + total + " ticks, largest gap " + String.format("%.2f", drift) + ", stamina " + String.format("%.2f", ClientPlay.stamina) + ", now at " + mc().player.position());
        }, () -> true, 5);
    }

    private static void ride() {
        bossIn("orogath", 34);
        step("wake", () -> onBoss(b -> b.forceAttack("idle")), () -> ++wait > 10, 30);
        riding("shoulder_walk", "walk", "pad_r", 0, false, true, 4, 90, 40);
        riding("strut", "idle", "chest", 5, false, true, 4, 26, 20);
        riding("shoulder_slam", "slam", "pad_l", 0, false, true, 4, 120, 60);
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
        bossIn(name, ahead);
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
                if (p.position().horizontalDistance() > 45 || p.getRandom().nextInt(3) == 0) p.connection.teleport(Math.cos(a) * r, Y, Math.sin(a) * r, 0, 0);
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
        String n = shot;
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
            o.renderDistance().set(9);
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
                    new WorldOptions(7, false, false), a -> a.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
            return;
        }
        if (System.currentTimeMillis() - began > 1000L * 60 * 22) {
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
                p.setItemSlot(EquipmentSlot.HEAD, Items.NETHERITE_HELMET.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS.getDefaultInstance());
                p.setItemSlot(EquipmentSlot.FEET, Items.NETHERITE_BOOTS.getDefaultInstance());
                p.getInventory().setItem(0, ZenithRegistry.ECLIPSE_BLADE.toStack());
                p.getInventory().setItem(1, ZenithRegistry.HELIO_STAFF.toStack());
                p.getInventory().setItem(2, ZenithRegistry.TITAN_FIST.toStack());
                p.getInventory().setItem(3, ZenithRegistry.VESPER_SIGIL.toStack());
                p.getInventory().setItem(4, ZenithRegistry.HELIARCH_SIGIL.toStack());
                p.getInventory().setItem(5, ZenithRegistry.OROGATH_SIGIL.toStack());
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
