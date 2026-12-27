package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithCommands;
import dev.toin.zenith.ZenithRegistry;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.glfw.GLFW;

/** Development only: one player with the keys of Fighting Arts against every boss, and what each blow really did. */
@EventBusSubscriber(modid = Zenith.ID, value = Dist.CLIENT)
final class QaCompat {
    private static final String STYLE = System.getProperty("zenith.qa.compat", "");
    private static final int LEN = Integer.getInteger("zenith.qa.ticks", 300);
    private static final double Y = -60;
    private static final List<String> BOSSES = new ArrayList<>(Arrays.asList(System.getProperty("zenith.qa.bosses", "").split(",")));
    private static final String[] STAGES = STYLE.equals("none") ? new String[]{"still", "sword", "alt"} : new String[]{"still", "fight", "awake", "alt"};
    private static boolean opened, spoken, over;
    // Written by the server, read by the client.
    private static volatile String stage = "";
    private static volatile Vec3 aim;
    private static volatile String shot;
    private static int at = -1, step, t;
    private static ZBoss boss;
    private static float taken, lost, before;
    private static int hits, denied, held, beat;
    private static double strayed;
    private static Vec3 spot = Vec3.ZERO;

    private QaCompat() {}

    private static boolean on() {
        return !STYLE.isEmpty();
    }

    private static void log(String s) {
        Zenith.LOGGER.info("[COMPAT] {}", s);
    }

    // ---- Fighting Arts, seen from outside ----
    private static Object call(String type, String name, Object... args) {
        try {
            for (Method m : Class.forName("fightingarts." + type).getDeclaredMethods()) {
                if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
                boolean fits = true;
                for (int i = 0; i < args.length; i++) fits &= m.getParameterTypes()[i].isInstance(args[i]) || m.getParameterTypes()[i].isPrimitive();
                if (!fits) continue;
                m.setAccessible(true);
                return m.invoke(null, args);
            }
            log("FAIL no " + type + "." + name);
        } catch (ReflectiveOperationException x) {
            log("FAIL " + type + "." + name + " " + x + " " + x.getCause());
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object mode(String name) {
        try {
            return Enum.valueOf((Class) Class.forName("fightingarts.StyleMode"), name);
        } catch (ClassNotFoundException x) {
            return null;
        }
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("fightingarts", id)));
    }

    private static void kit(ServerPlayer p) {
        p.getInventory().clearContent();
        p.getInventory().selected = 8;
        if (STYLE.equals("none")) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            return;
        }
        var kit = (SimpleContainer) call("StyleWeapons", "of", p);
        kit.clearContent();
        switch (STYLE) {
            case "santoryu" -> {
                for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(Items.IRON_SWORD));
            }
            case "enxada" -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
            case "materia" -> {
                kit.setItem(0, item("matter_blade"));
                kit.setItem(1, item("matter_blade"));
            }
            case "esgrima" -> kit.setItem(0, item("cane_sword"));
            case "kungfu" -> kit.setItem(0, item("kungfu_scroll"));
            case "highwood" -> {
                kit.setItem(0, new ItemStack(Items.BOW));
                var bag = item("highwood_quiver");
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.ARROW, 64), new ItemStack(Items.ARROW, 64), new ItemStack(Items.ARROW, 64))));
                kit.setItem(1, bag);
            }
            default -> log("FAIL unknown style");
        }
    }

    private static boolean attacking(ServerPlayer p) {
        return !STYLE.equals("none") && Boolean.TRUE.equals(call("StyleService", "inAttackMode", p));
    }

    private static String state(ServerPlayer p) {
        Object s = STYLE.equals("none") ? null : call("StyleService", "current", p);
        return s == null ? "OFF" : s.toString();
    }

    private static void fresh(ServerPlayer p) {
        if (STYLE.equals("none")) return;
        call("SantoryuSkills", "debugReset", p);
        switch (STYLE) {
            case "enxada" -> call("EnxadaSkills", "debugReset", p);
            case "materia" -> call("MatterSkills", "debugReset", p);
            default -> {}
        }
    }

    // ---- the fight, on the server ----
    private static void next(ServerPlayer p) {
        if (boss != null) boss.discard();
        for (var e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(150), e -> !(e instanceof ServerPlayer))) e.discard();
        boss = null;
        t = 0;
        step = -1;
        if (++at >= BOSSES.size()) {
            log("DONE");
            stage = "end";
        }
    }

    @SubscribeEvent
    static void server(ServerTickEvent.Post e) {
        if (!on() || over || stage.equals("end") || e.getServer().getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer p = e.getServer().getPlayerList().getPlayers().getFirst();
        ServerLevel w = p.serverLevel();
        t++;
        if (at < 0) {
            if (t < 60) return;
            if (BOSSES.getFirst().isEmpty()) {
                BOSSES.clear();
                BOSSES.addAll(ZenithRegistry.BOSSES.keySet());
            }
            e.getServer().tickRateManager().setTickRate(80);
            w.setDayTime(18000);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            kit(p);
            next(p);
            return;
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        if (p.position().subtract(spot).horizontalDistance() > 30 || p.getY() < Y - 1 || p.getY() > Y + 40) p.connection.teleport(spot.x, Y, spot.z, p.getYRot(), 0);
        String name = BOSSES.get(at);
        if (step < 0) {
            if (t == 1) {
                stage = "rest";
                spot = new Vec3(0, Y, 0);
                p.connection.teleport(0, Y, 0, 0, 0);
                p.removeAllEffects();
            }
            if (t == 20) {
                double ahead = switch (name) {
                    case "orogath" -> 22;
                    case "maravel" -> 14;
                    case "titan" -> 0;
                    default -> 8;
                };
                boss = ZenithCommands.summon(w, ZenithRegistry.boss(name), new Vec3(0, Y, 0), 0, ahead);
                aim = null;
            }
            // Style before the first blow, then the boss finishes its entrance.
            if (t == 25 && !STYLE.equals("none") && !attacking(p)) call("StyleService", "toggle", p, mode("COMMON"));
            if (t >= 170 || t > 60 && boss != null && boss.getTarget() == p && boss.attack != null) begin(p, 0);
            return;
        }
        if (boss == null || boss.isRemoved() || !boss.isAlive()) {
            log(name + " " + STAGES[step] + " boss gone after " + t);
            next(p);
            return;
        }
        measure(p);
        if (t % 100 == 0) fresh(p);
        if (t == LEN / 2 && !stage.equals("still")) shot = STYLE + "_" + name + "_" + stage;
        if (t >= LEN) {
            log(String.format(Locale.ROOT, "%s %s %s: player lost %.1f in %d hits, %d hits denied, boss held %d ticks, boss lost %.1f, strayed %.1f, state %s", STYLE, name, stage, taken, hits, denied, held, lost, strayed, state(p)));
            if (step + 1 < STAGES.length) begin(p, step + 1);
            else next(p);
        }
    }

    private static void begin(ServerPlayer p, int n) {
        step = n;
        t = 0;
        taken = lost = 0;
        hits = denied = held = 0;
        strayed = 0;
        before = boss.getHealth();
        last = boss.position();
        fresh(p);
        if (!STYLE.equals("none")) {
            if (!attacking(p)) call("StyleService", "toggle", p, mode("COMMON"));
            if (STAGES[n].equals("awake")) {
                call("SantoryuSkills", "debugFillAwakening", p);
                call("StyleService", "toggle", p, mode("AWAKENED"));
            }
        }
        stage = STAGES[n];
    }

    private static Vec3 last = Vec3.ZERO;

    private static void measure(ServerPlayer p) {
        float now = boss.getHealth();
        lost += Math.max(0, before - now);
        if (now < boss.getMaxHealth() * .6F) boss.setHealth(now = boss.getMaxHealth());
        before = now;
        // Further in one tick than any boss walks by itself.
        strayed = Math.max(strayed, boss.position().distanceTo(last));
        last = boss.position();
        if (!STYLE.equals("none") && (Boolean.TRUE.equals(call("SantoryuSkills", "stunned", boss)) || Boolean.TRUE.equals(call("CombatRestrictions", "movementRestrained", boss))
                || Boolean.TRUE.equals(call("StyleDefense", "disarmed", boss)))) held++;
        // Aims at the nearest box that can be struck.
        Vec3 eye = p.getEyePosition(), best = boss.getBoundingBox().getCenter();
        if (boss.isMultipartEntity()) {
            double d = 1e9;
            for (var part : boss.getParts()) if (part.isPickable() && part.getBoundingBox().getCenter().distanceToSqr(eye) < d) {
                best = part.getBoundingBox().getCenter();
                d = best.distanceToSqr(eye);
            }
        }
        aim = best;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    static void incoming(LivingIncomingDamageEvent e) {
        if (on() && e.getEntity() instanceof ServerPlayer && e.getSource().getEntity() instanceof ZBoss && e.isCanceled()) denied++;
    }

    @SubscribeEvent
    static void hurt(LivingDamageEvent.Post e) {
        if (!on() || !(e.getEntity() instanceof ServerPlayer) || !(e.getSource().getEntity() instanceof ZBoss)) return;
        taken += e.getNewDamage();
        hits++;
    }

    // ---- the hands, on the client ----
    private static void tap(KeyMapping k) {
        k.setDown(true);
        KeyMapping.click(k.getKey());
    }

    @SubscribeEvent
    static void client(ClientTickEvent.Pre e) {
        if (!on()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!opened) {
            open(mc);
            return;
        }
        if (mc.level == null || mc.player == null) return;
        if (stage.equals("end")) {
            if (!over) mc.stop();
            over = true;
            return;
        }
        if (mc.screen != null) mc.setScreen(null);
        beat++;
        for (KeyMapping k : mc.options.keyMappings) if (k.isDown()) k.setDown(false);
        if (shot != null) {
            Screenshot.grab(mc.gameDirectory, shot + ".png", mc.getMainRenderTarget(), c -> {});
            shot = null;
        }
        Vec3 to = aim;
        if (to == null || stage.isEmpty() || stage.equals("rest")) return;
        Vec3 d = to.subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        if (stage.equals("still")) return;
        if (d.horizontalDistance() > 2.5) mc.options.keyUp.setDown(true);
        if (stage.equals("alt")) {
            if (beat % 5 == 0) for (KeyMapping k : mc.options.keyMappings) if (k.getKey().getValue() == GLFW.GLFW_KEY_LEFT_ALT) tap(k);
            return;
        }
        if (STYLE.equals("highwood")) {
            // Draws for a second and lets go.
            mc.options.keyAttack.setDown(beat % 26 < 22);
        } else if (beat % 4 == 0) tap(mc.options.keyAttack);
        if (!STYLE.equals("none") && beat % 24 == 0) tap(mc.options.keyHotbarSlots[beat / 24 % 7]);
    }

    private static void open(Minecraft mc) {
        if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
        if (!spoken) {
            spoken = true;
            mc.getLanguageManager().setSelected("pt_br");
            mc.options.languageCode = "pt_br";
            mc.reloadResourcePacks();
            return;
        }
        opened = true;
        var o = mc.options;
        o.onboardAccessibility = false;
        o.pauseOnLostFocus = false;
        o.renderDistance().set(5);
        o.simulationDistance().set(5);
        o.framerateLimit().set(20);
        o.enableVsync().set(false);
        o.cloudStatus().set(CloudStatus.OFF);
        mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
        GameRules r = new GameRules();
        r.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        r.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        r.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        r.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
        mc.createWorldOpenFlows().createFreshLevel("compat" + System.currentTimeMillis(),
                new LevelSettings("compat", GameType.SURVIVAL, false, Difficulty.NORMAL, true, r, WorldDataConfiguration.DEFAULT), new WorldOptions(7, false, false),
                a -> a.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
    }
}
