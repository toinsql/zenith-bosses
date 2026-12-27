package dev.toin.zenith.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Zenith.ID, value = Dist.CLIENT)
public final class ZenithClient {
    static final KeyMapping DODGE = new KeyMapping("key.zenith.dodge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.zenith");
    private static ClientLevel level;

    private ZenithClient() {}

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            Fx.handler = FxWorld::receive;
            dev.toin.zenith.net.Caption.handler = BossHud::caption;
        });
    }

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        FxShaders.register(e);
    }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent e) {
        if (ZenithConfig.hasDodge()) e.register(DODGE);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        ZenithRegistry.BOSSES.forEach((n, t) -> boss(e, t.get(), n));
        e.registerEntityRenderer(ZenithRegistry.PROP.get(), c -> new PropRenderer<>(c, dev.toin.zenith.entity.ZProp.NAMES));
        e.registerEntityRenderer(ZenithRegistry.CREW.get(), c -> new PropRenderer<>(c, "crew"));
        e.registerEntityRenderer(ZenithRegistry.FALLEN.get(), c -> new PropRenderer<>(c, "fallen"));
        e.registerEntityRenderer(ZenithRegistry.ECHO.get(), c -> new PropRenderer<>(c, "echo0", "echo1", "echo2", "echo3"));
        e.registerEntityRenderer(ZenithRegistry.BOLT.get(), BoltRenderer::new);
    }

    private static <T extends ZBoss> void boss(EntityRenderersEvent.RegisterRenderers e, net.minecraft.world.entity.EntityType<T> t, String name) {
        e.registerEntityRenderer(t, c -> new BossRenderer<>(c, name));
    }

    @SubscribeEvent
    static void layers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, Zenith.id("boss"), BossHud::draw);
    }

    private static ZBoss nearest(Minecraft mc) {
        ZBoss best = null;
        double d = 150 * 150;
        for (Entity x : mc.level.entitiesForRendering()) if (x instanceof ZBoss b && !b.dormant() && !b.isCopy()) {
            double q = b.distanceToSqr(mc.player);
            if (q < d) {
                d = q;
                best = b;
            }
        }
        return best;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            Orogath.LOADED.removeIf(o -> o.level().isClientSide && o.level() != level);
            FxWorld.clear();
            Chunk.clear();
            ClientPlay.clear();
            BossHud.clear();
            SkyFx.reset();
            BossMusic.clear();
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (!mc.level.tickRateManager().runsNormally()) return;
        ZBoss b = nearest(mc);
        for (Entity x : mc.level.entitiesForRendering()) {
            if (x instanceof ZBoss z && !z.dormant()) ambient(z);
            else if (x instanceof dev.toin.zenith.entity.ZBolt o) BoltRenderer.trail(o);
            else if (x instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon d && dev.toin.zenith.trial.Trial.sky(mc.level)) wake(d);
        }
        FxWorld.tick();
        SkyFx.tick(b);
        BossHud.tick(b);
        BossMusic.tick(b);
        ClientPlay.tick(mc, b);
    }

    /** Violet light that the dragon of the goddess leaves in the air. */
    private static void wake(net.minecraft.world.entity.boss.enderdragon.EnderDragon d) {
        var r = Sparks.RND;
        for (var p : d.getSubEntities()) {
            Vec3 c = p.getBoundingBox().getCenter().add(Sparks.ball().scale(p.getBbWidth() * .6));
            Sparks.add(r.nextInt(4) == 0 ? Sparks.STAR : Sparks.FLAME, c, new Vec3(0, .02, 0), .35 + r.nextDouble() * .5, r.nextInt(3) == 0 ? 0xffd8ff : 0xb04bff, 34).drag(.98);
        }
    }

    private static void ambient(ZBoss b) {
        var r = Sparks.RND;
        if (b instanceof Vesper v) {
            Trails.tick(v);
            boolean two = v.phase() >= 2;
            for (int i = 0; i < (two ? 4 : 2); i++) {
                Vec3 p = v.position().add((r.nextDouble() - .5) * 2.6, r.nextDouble() * 4.4, (r.nextDouble() - .5) * 2.6);
                Sparks.add(two && i == 0 ? Sparks.FLAME : r.nextInt(4) == 0 ? Sparks.STAR : Sparks.GLOW, p, new Vec3(0, .045 + r.nextDouble() * .05, 0), two && i == 0 ? .38 : .07 + r.nextDouble() * .06, i == 1 ? 0xffffff : Vesper.VIOLET, 26).drag(.99);
            }
        } else if (b instanceof Heliarch h) {
            var m = h.animator.pose(h.tickCount, null);
            int[] tips = {h.animator.rig.bone("wb0_r"), h.animator.rig.bone("wb0_l"), h.animator.rig.bone("wb1_r"), h.animator.rig.bone("wb1_l")};
            for (int i = 0; i < 3; i++) {
                int k = r.nextInt(4);
                Vec3 p = h.toWorld(m[tips[k]].transformPosition(new Vector3f((k % 2 == 0 ? -1 : 1) * r.nextFloat() * 4, -r.nextFloat() * 5, 0)));
                Sparks.add(i == 0 ? Sparks.STAR : Sparks.GLOW, p, new Vec3(0, -.03, 0).add(Sparks.ball().scale(.03)), .1 + r.nextDouble() * .12, i == 0 ? 0xfff0c4 : Heliarch.GOLD, 34).drag(.99);
            }
        } else if (b instanceof Orogath o && o.shape != null) {
            for (int i = 0; i < 2; i++) {
                double q = r.nextDouble() * Math.TAU;
                Vec3 p = o.toWorld(o.pose()[o.animator.rig.bone("ring")].transformPosition(new Vector3f((float) Math.cos(q) * 16, (float) Math.sin(q) * 16, 0)));
                Sparks.add(Sparks.STAR, p, Sparks.ball().scale(.05), .3, Orogath.TEAL, 34).drag(.99);
            }
            if (r.nextInt(3) == 0) Sparks.add(Sparks.ROCK, o.center().add((r.nextDouble() - .5) * 26, r.nextDouble() * 8, (r.nextDouble() - .5) * 12), Vec3.ZERO, .14, 0x55595c, 60).grav(.03).drag(.99).alpha(.99);
        } else ambientMore(b, r);
    }

    private static Vec3 around(ZBoss b, java.util.Random r, double w, double h) {
        return b.position().add((r.nextDouble() - .5) * w, r.nextDouble() * h, (r.nextDouble() - .5) * w);
    }

    private static void ambientMore(ZBoss b, java.util.Random r) {
        String n = b.animator.rig.name;
        int c = b.color();
        if (b.animator.rig.has("blade_a")) Trails.tick(b);
        switch (n) {
            case "maravel" -> {
                for (int i = 0; i < 3; i++) Sparks.add(Sparks.STREAK, b.bone("s" + (6 + r.nextInt(9))).add(Sparks.ball().scale(1.4)), new Vec3(0, -.1, 0), .07, i == 0 ? 0xffffff : c, 16).grav(.03);
                double q = r.nextDouble() * Math.TAU;
                Sparks.add(Sparks.SMOKE, b.position().add(Math.cos(q) * 8, .2, Math.sin(q) * 8), new Vec3(0, .05, 0), .8, 0xd8f2f6, 40).grow(2).alpha(.3);
            }
            case "ignaroth" -> {
                for (int i = 0; i < 3; i++) Sparks.add(i == 0 ? Sparks.FLAME : Sparks.GLOW, around(b, r, 5, 8), new Vec3(0, .08 + r.nextDouble() * .08, 0), i == 0 ? .4 : .12, i == 1 ? 0xffd27a : c, 30).drag(.99);
                if (b.tickCount % 3 == 0) Sparks.add(Sparks.SMOKE, b.position().add((r.nextDouble() - .5) * 3, 8.4, (r.nextDouble() - .5) * 3), new Vec3(0, .12, 0), .8, 0x2a2220, 50).grow(2.6).alpha(.4);
                float cold = b.posture();
                for (int i = 0; i < cold * 5; i++) Sparks.add(Sparks.SMOKE, around(b, r, 5, 8), new Vec3(0, .1, 0), .5, 0xe8f6ff, 30).grow(1.8).alpha(.45);
            }
            case "zephyra" -> {
                for (int i = 0; i < 4; i++) {
                    double q = b.tickCount * .3 + i * Math.PI / 2, R = 1.6 + r.nextDouble() * 1.6;
                    Sparks.add(Sparks.STREAK, b.position().add(Math.cos(q) * R, r.nextDouble() * 5, Math.sin(q) * R), new Vec3(-Math.sin(q), .15, Math.cos(q)).scale(.5), .07, i == 0 ? 0xffffff : c, 12);
                }
            }
            case "sylvaris" -> {
                if (b.tickCount % 2 == 0) Sparks.add(Sparks.SHARD, around(b, r, 9, 11), new Vec3((r.nextDouble() - .5) * .1, -.03, (r.nextDouble() - .5) * .1), .14, r.nextInt(4) == 0 ? 0xffffff : c, 70).drag(.99).grav(.002);
                Sparks.add(Sparks.GLOW, around(b, r, 22, 4), new Vec3(0, .02, 0), .1, 0xffe08a, 50).drag(1);
            }
            case "noctavar" -> {
                if (b.tickCount % 2 == 0) Sparks.add(Sparks.SHARD, around(b, r, 3.4, 5.4), new Vec3(0, .02, 0), .1, r.nextInt(3) == 0 ? 0xffffff : c, 30).drag(1);
            }
            case "kronvael" -> {
                for (int i = 0; i < 2; i++) Sparks.add(i == 0 ? Sparks.STAR : Sparks.GLOW, around(b, r, 6, 10), new Vec3(0, -.04, 0), .12, i == 0 ? 0xfff0c4 : c, 34).drag(1);
            }
            case "mordrake" -> {
                for (int i = 0; i < 2; i++) Sparks.add(i == 0 ? Sparks.SMOKE : Sparks.GLOW, around(b, r, 2.6, 4), new Vec3(0, .05, 0), i == 0 ? .5 : .12, i == 0 ? 0x2c5a4a : c, 34).grow(i == 0 ? 1.4 : 0).alpha(.5);
            }
            case "ismare" -> {
                if (((dev.toin.zenith.entity.Ismare) b).veiled()) return;
                if (b.animator.clip().startsWith("stagger")) {
                    // Stars turn around her head while she is down.
                    Vec3 h = b.bone("head").add(0, 1.6, 0);
                    for (int i = 0; i < 5; i++) {
                        double q = b.tickCount * .22 + i * Math.TAU / 5;
                        Sparks.add(Sparks.STAR, h.add(Math.cos(q) * 1.9, Math.sin(q * 2) * .15, Math.sin(q) * 1.9), Vec3.ZERO, .55, i % 2 == 0 ? 0xffe28a : 0xffffff, 5).drag(1);
                    }
                }
                for (int i = 0; i < 4; i++) Sparks.add(i % 2 == 0 ? Sparks.STAR : Sparks.GLOW, around(b, r, b.phase() > 1 ? 12 : 6, 9), new Vec3(0, i == 0 ? -.05 : .05, 0), .15, i == 0 ? 0xffffff : c, 40).drag(1);
            }
            case "titan" -> {
                if (((dev.toin.zenith.entity.Titan) b).dawn()) return;
                for (int i = 0; i < 5; i++) {
                    Vec3 p = b.position().add((r.nextDouble() - .5) * 130, r.nextDouble() * 70 - 14, -30 - r.nextDouble() * 60);
                    Sparks.add(Sparks.STAR, p, new Vec3(0, .06, 0), .5 + r.nextDouble() * .6, i == 0 ? 0xffdf9a : i == 1 ? 0xffffff : c, 60).drag(1);
                }
            }
            default -> {}
        }
    }

    @SubscribeEvent
    static void stage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) SkyFx.render(e);
        else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) FxWorld.render(e);
    }

    @SubscribeEvent
    static void fog(ViewportEvent.ComputeFogColor e) {
        SkyFx.fog(e);
    }

    @SubscribeEvent
    static void clear(ViewportEvent.RenderFog e) {
        SkyFx.clear(e);
    }

    @SubscribeEvent
    static void camera(ViewportEvent.ComputeCameraAngles e) {
        ClientPlay.camera(e);
    }

    @SubscribeEvent
    static void music(SelectMusicEvent e) {
        if (BossMusic.active()) {
            e.setMusic(null);
            e.setCanceled(true);
        }
    }
}
