package dev.toin.zenith.client;

import dev.toin.zenith.Footing;
import dev.toin.zenith.Styles;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.entity.ColossusShape;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.DodgePayload;
import dev.toin.zenith.net.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the local player feels: dodge, riding the colossus, grip and camera shake. */
public final class ClientPlay {
    private static final List<Shake> SHAKES = new ArrayList<>();
    static int dodgeCooldown;
    /** Bone under the player, or -1. */
    static int bone = -1;
    private static int lost;
    static float stamina = 1;
    static boolean gripping;
    static int showStamina;

    private static final class Shake {
        final Fx f;
        int age;

        Shake(Fx f) {
            this.f = f;
        }
    }

    private ClientPlay() {}

    static void shake(Fx f) {
        if (SHAKES.size() < 24) SHAKES.add(new Shake(f));
    }

    static void camera(ViewportEvent.ComputeCameraAngles e) {
        float power = 0;
        for (Shake s : SHAKES) {
            double d = e.getCamera().getPosition().distanceTo(s.f.a()), k = 1 - (s.age + e.getPartialTick()) / Math.max(1, s.f.life());
            power += (float) (s.f.p() * Math.max(0, k) * Math.clamp(1.25 - d / Math.max(1, s.f.q()), 0, 1));
        }
        power = Math.min(power, 3) * ZenithConfig.shake();
        if (power < .01F) return;
        double t = (Minecraft.getInstance().level.getGameTime() % 10000 + e.getPartialTick()) * 1.9;
        e.setPitch(e.getPitch() + (float) (Math.sin(t * 1.31) + .6 * Math.sin(t * 2.7 + 1)) * power * .85F);
        e.setYaw(e.getYaw() + (float) (Math.sin(t * 1.13 + 2) + .6 * Math.sin(t * 2.3)) * power * .75F);
        e.setRoll(e.getRoll() + (float) Math.sin(t * 1.7 + 4) * power * .9F);
    }

    static void tick(Minecraft mc, ZBoss boss) {
        SHAKES.removeIf(s -> ++s.age > s.f.life());
        LocalPlayer p = mc.player;
        if (dodgeCooldown > 0) dodgeCooldown--;
        boolean pressed = false;
        while (ZenithClient.DODGE.consumeClick()) pressed = true;
        if (pressed && boss != null && dodgeCooldown == 0 && ZenithConfig.dodge() && !Styles.fighting(p) && mc.screen == null && !p.isPassenger() && !p.isSpectator() && p.getFoodData().getFoodLevel() > 0) dodge(p);
        ride(p);
    }

    private static void dodge(LocalPlayer p) {
        double f = p.input.forwardImpulse, l = p.input.leftImpulse;
        if (f == 0 && l == 0) f = -1;
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot()), left = Vec3.directionFromRotation(0, p.getYRot() - 90);
        Vec3 d = look.scale(f).add(left.scale(l)).normalize();
        p.setDeltaMovement(d.x * (p.onGround() ? 1.02 : .8), p.onGround() ? .16 : p.getDeltaMovement().y * .5, d.z * (p.onGround() ? 1.02 : .8));
        dodgeCooldown = Zenith.DODGE_COOLDOWN;
        PacketDistributor.sendToServer(new DodgePayload());
    }

    // ---- the colossus as moving ground ----
    private static void ride(LocalPlayer p) {
        boolean onAny = false;
        gripping = false;
        for (Orogath o : List.copyOf(Orogath.LOADED)) {
            if (o.level() != p.level() || o.shape == null) continue;
            ColossusShape a = o.stand == null ? o.shape : o.stand, b = o.shape;
            if (!onAny && !p.isSpectator() && !p.getAbilities().flying && !p.isPassenger() && b.touches(p.getBoundingBox().inflate(3))) onAny = carry(p, o, a, b);
            o.stand = b;
        }
        if (!onAny) {
            bone = -1;
            lost = 0;
        }
        if (onAny && !gripping || !onAny) stamina = Math.min(1, stamina + (onAny ? .011F : .03F));
        if (stamina < 1 || gripping) showStamina = 30;
        else if (showStamina > 0) showStamina--;
    }

    private static boolean carry(LocalPlayer p, Orogath o, ColossusShape a, ColossusShape b) {
        AABB box = p.getBoundingBox();
        int[] found = {-1};
        double reach = bone >= 0 && lost < 6 && p.getDeltaMovement().y <= .05 ? 1.4 : .12;
        double top = a.top(box.deflate(.03, 0, .03), box.minY - reach, box.minY + .3, found);
        boolean footed = found[0] >= 0 && p.getDeltaMovement().y <= .05;
        int fur = a.fur(box.inflate(.16, 0, .16));
        boolean hanging = !footed && fur >= 0;
        int now = footed ? found[0] : hanging ? fur : -1;
        if (now < 0) {
            // Pushed by a limb without standing on it.
            unstick(p, b, true);
            if (++lost > 4) bone = -1;
            return bone >= 0;
        }
        boolean hold = p.input.shiftKeyDown && stamina > 0, pinned = hold && p.input.forwardImpulse == 0 && p.input.leftImpulse == 0;
        bone = now;
        lost = 0;
        Vec3 pos = p.position(), to = a.carry(b, now, pos), d = to.subtract(pos);
        if (d.lengthSqr() < 300) {
            d = Entity.collideBoundingBox(p, d, box, p.level(), List.of());
            p.setPos(pos.add(d));
            float turn = Mth.clamp(a.turned(b, now), -12, 12);
            p.setYRot(p.getYRot() + turn);
        }
        if (footed) {
            // Snap back to the surface when it drops away faster than gravity pulls.
            double t = b.top(p.getBoundingBox().deflate(.03, 0, .03), p.getY() - 2.6, p.getY() + 1.2, null);
            if (t > -1e8 && Math.abs(t - p.getY()) > 1e-4 && p.level().noCollision(p, p.getBoundingBox().move(0, t - p.getY(), 0))) p.setPos(p.getX(), t, p.getZ());
            p.setOnGround(true);
            p.resetFallDistance();
            if (p.getDeltaMovement().y < 0) p.setDeltaMovement(p.getDeltaMovement().multiply(1, 0, 1));
        } else {
            p.resetFallDistance();
            // Fur is faster to climb than a ladder.
            Vec3 v = p.getDeltaMovement();
            if (v.y > .1 && v.y < .2 && stamina > 0) {
                p.setDeltaMovement(v.x, .235, v.z);
                stamina = Math.max(0, stamina - .0028F);
                showStamina = 30;
            }
        }
        overhang(p, b, fur);
        unstick(p, b, !pinned);
        if (pinned) p.setDeltaMovement(Vec3.ZERO);
        if (o.bucking()) {
            if (hold) {
                gripping = true;
                stamina = Math.max(0, stamina - .0105F);
                p.setDeltaMovement(Vec3.ZERO);
            } else if (o.tickCount % 7 == 0) {
                Vec3 out = p.position().subtract(o.position()).multiply(1, 0, 1).normalize();
                double q = o.getRandom().nextDouble() * Math.TAU;
                p.setDeltaMovement(out.x * .55 + Math.cos(q) * .5, .62, out.z * .55 + Math.sin(q) * .5);
                bone = -1;
                lost = 9;
            }
        } else if (p.input.shiftKeyDown && hanging) {
            gripping = true;
            stamina = Math.max(0, stamina - .0016F);
        }
        return true;
    }

    /** Steps out around a ledge that hangs over someone who climbs the fur. */
    private static void overhang(LocalPlayer p, ColossusShape s, int fur) {
        if (fur < 0 || !p.verticalCollision || p.verticalCollisionBelow || !p.input.jumping && !p.input.up) return;
        Vec3 back = Vec3.directionFromRotation(0, p.getYRot()).scale(-1);
        for (double k = .1; k <= 2.4; k += .1) {
            AABB q = p.getBoundingBox().move(back.x * k, .3, back.z * k);
            if (s.solid(q.deflate(.02)) >= 0) continue;
            if (!p.level().noCollision(p, q) || s.fur(q.inflate(.3, 0, .3)) < 0) return;
            p.setPos(p.getX() + back.x * k, p.getY() + .3, p.getZ() + back.z * k);
            p.setDeltaMovement(0, .2, 0);
            return;
        }
    }

    /** Lifts or pushes the player out of a limb that moved into them. */
    private static void unstick(LocalPlayer p, ColossusShape s, boolean push) {
        AABB in = p.getBoundingBox().deflate(.08, .02, .08);
        if (s.solid(in) < 0) return;
        double top = s.top(in, p.getY(), p.getY() + 1.7, null);
        if (top > -1e8 && p.level().noCollision(p, p.getBoundingBox().move(0, top - p.getY() + .001, 0)) && s.solid(in.move(0, top - p.getY() + .03, 0)) < 0) {
            p.setPos(p.getX(), top + .001, p.getZ());
            return;
        }
        if (!push) return;
        Vec3 best = null;
        double back = Math.toRadians(p.getYRot() - 90);
        for (int r = 1; r <= 6 && best == null; r++) for (int i = 0; i < 12; i++) {
            double q = back + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.TAU / 12;
            Vec3 d = new Vec3(Math.cos(q) * r * .3, 0, Math.sin(q) * r * .3);
            if (s.solid(in.move(d)) < 0 && p.level().noCollision(p, p.getBoundingBox().move(d))) {
                best = d;
                break;
            }
        }
        if (best != null) p.setPos(p.position().add(best));
    }

    static void clear() {
        SHAKES.clear();
        bone = -1;
        stamina = 1;
    }

    static boolean onColossus() {
        return bone >= 0;
    }

    static boolean furNear(LocalPlayer p) {
        return Footing.onFur(p);
    }
}
