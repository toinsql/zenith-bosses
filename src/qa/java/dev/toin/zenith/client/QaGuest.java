package dev.toin.zenith.client;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.entity.ZBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Development only: one of the two players of the party test. Circles the boss, strikes and takes pictures. */
@EventBusSubscriber(modid = Zenith.ID, value = Dist.CLIENT)
final class QaGuest {
    private static final String NAME = System.getProperty("zenith.qa.party", "server");
    private static int t, seen;

    private QaGuest() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        if (NAME.equals("server")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DeathScreen && mc.player != null) {
            mc.player.respawn();
            mc.setScreen(null);
            return;
        }
        if (seen > 0 && (mc.screen instanceof DisconnectedScreen || mc.screen instanceof TitleScreen)) {
            Zenith.LOGGER.info("[QA] {} left after {} ticks", NAME, seen);
            mc.stop();
            return;
        }
        if (mc.level == null || mc.player == null) return;
        if (mc.screen != null) mc.setScreen(null);
        seen++;
        ZBoss b = null;
        for (Entity x : mc.level.entitiesForRendering()) if (x instanceof ZBoss z && !z.isCopy()) b = z;
        var o = mc.options;
        if (b == null) {
            o.keyUp.setDown(false);
            o.keyLeft.setDown(false);
            o.keyRight.setDown(false);
            o.keyDown.setDown(false);
            return;
        }
        t++;
        Vec3 c = b.getBoundingBox().getCenter(), eye = mc.player.getEyePosition(), d = c.subtract(eye);
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        mc.player.setXRot((float) Math.clamp(-Math.toDegrees(Math.atan2(d.y, flat)), -35, 35));
        o.keyUp.setDown(flat > 7);
        o.keyDown.setDown(flat < 4);
        (NAME.equals("Ana") ? o.keyLeft : o.keyRight).setDown(t / 40 % 2 == 0);
        if (t % 120 == 60) Screenshot.grab(mc.gameDirectory, String.format("%05d_%s_p%d_%s.png", t, b.animator.rig.name, b.phase(), b.animator.clip()), mc.getMainRenderTarget(), m -> {});
    }
}
