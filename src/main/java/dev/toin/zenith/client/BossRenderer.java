package dev.toin.zenith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.entity.BossPart;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Ignaroth;
import dev.toin.zenith.entity.Maravel;
import dev.toin.zenith.entity.Mordrake;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.Titan;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.rig.Rig;
import java.util.function.IntPredicate;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws any boss from its rig, plus the light that belongs to its body. */
final class BossRenderer<T extends ZBoss> extends EntityRenderer<T> {
    private final RigDraw draw;

    BossRenderer(EntityRendererProvider.Context c, String name) {
        super(c);
        draw = new RigDraw(name);
        shadowRadius = switch (name) {
            case "vesper", "noctavar" -> 1.1F;
            case "ignaroth", "kronvael" -> 2.6F;
            default -> 0;
        };
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return draw.skin;
    }

    @Override
    public boolean shouldRender(T e, Frustum f, double x, double y, double z) {
        return true;
    }

    @Override
    protected boolean shouldShowName(T e) {
        return false;
    }

    static Vec3 world(Vec3 at, float yaw, Vector3f v) {
        double r = Math.toRadians(-yaw), c = Math.cos(r), s = Math.sin(r);
        return new Vec3(at.x + v.x * c + v.z * s, at.y + v.y, at.z - v.x * s + v.z * c);
    }

    private static boolean cut(Rig rig, String bone, int b) {
        return b == rig.bone(bone);
    }

    /** Never a black shape in the night: the fight has to be readable in any place. */
    @Override
    protected int getBlockLightLevel(T e, net.minecraft.core.BlockPos pos) {
        return Math.max(11, super.getBlockLightLevel(e, pos));
    }

    @Override
    public void render(T e, float yawIn, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Rig rig = e.animator.rig;
        if (e instanceof dev.toin.zenith.entity.Ismare i && i.veiled()) return;
        // She went out with the light: only the morning is left.
        if (e instanceof Titan o && o.dawn()) return;
        // Clips are sampled so that the frame at the end of a tick matches the pose used for collision in that tick.
        Matrix4f[] pose = e.animator.pose(e.tickCount - 1 + partial, null);
        float yaw = Mth.rotLerp(partial, e.yRotO, e.getYRot());
        Matrix4f local = RigRenderer.root(yaw);
        // A reflection is the same body seen in a mirror.
        if (e.isCopy()) local.scale(-1, 1, 1);
        Vec3 at = e.getPosition(partial);
        IntPredicate hidden = b -> false;
        float alpha = 1, bloom = .5F, strength = e.phase() >= 2 ? 1.15F : 1;
        double beat = .82 + .18 * Math.sin((e.tickCount + partial) * .13);
        switch (rig.name) {
            case "orogath" -> {
                Orogath o = (Orogath) (ZBoss) e;
                light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(at.x, at.y + 44, at.z));
                hidden = b -> {
                    for (int i = 0; i < 5; i++) if (o.broken(i) && b == rig.bone(o.getParts()[i] instanceof BossPart p ? p.bone : "")) return true;
                    return false;
                };
                beat = .55 + .45 * beat;
                bloom = .7F;
            }
            case "vesper" -> bloom = .62F;
            case "heliarch", "ismare", "zephyra", "maravel", "kronvael" -> light = Math.max(light & 0xFFFF, 0xD0) | (light & 0xFFFF0000);
            case "titan" -> {
                Titan o = (Titan) (ZBoss) e;
                light = 0xF000F0;
                hidden = b -> o.broken(0) && cut(rig, "seal_r", b) || o.broken(1) && cut(rig, "seal_l", b);
                bloom = .4F;
            }
            case "mordrake" -> {
                light = 0xF000F0;
                Mordrake o = (Mordrake) (ZBoss) e;
                alpha = o.solid() || o.dormant() || "stagger".equals(o.animator.clip()) ? 1 : .55F;
            }
            default -> {}
        }
        if (rig.name.equals("heliarch")) light = 0xF000F0;
        // Among the stars every pack has its own idea of air: some bury her in fog, others burn her white. There she keeps her own light.
        boolean own = rig.name.equals("titan") && Packs.active();
        // Packs turn full light into something far brighter than white, and pale skins lose their drawing.
        if (!own && Packs.active() && light == 0xF000F0) light = LightTexture.pack(11, 15);
        if (e.isCopy()) strength *= .8F;
        if (e.dormant()) strength *= .25F + .1F * (float) beat;
        draw.body(rig, pose, local, stack, buffers, hidden, light, e.hurtTime > 6, alpha, (float) beat * strength, bloom, own);
        float power = strength;
        FxWorld.late(p -> light(e, p, rig, pose, at, yaw, local, e.tickCount - 1 + partial, power));
    }

    private static Vec3 spot(Rig rig, Matrix4f[] pose, Vec3 at, float yaw, boolean mirror, String bone, double x, double y, double z) {
        Vector3f v = pose[rig.bone(bone)].transformPosition(new Vector3f((float) x, (float) y, (float) z));
        if (mirror) v.x = -v.x;
        return world(at, yaw, v);
    }

    private static void light(ZBoss e, Pen p, Rig rig, Matrix4f[] pose, Vec3 at, float yaw, Matrix4f local, double t, float power) {
        boolean two = e.phase() >= 2, m = e.isCopy();
        int c = e.color();
        if (!(e instanceof Heliarch || e instanceof Orogath)) RigDraw.matter(p, rig, pose, at, local, e instanceof Vesper ? Vesper.VIOLET : c, two && e instanceof Vesper ? 1.25 : 1);
        if (e.dormant()) return;
        if (e instanceof Heliarch) {
            Vec3 h = spot(rig, pose, at, yaw, false, "sun", 0, 0, 0);
            p.dim = .25;
            p.begin(FxShaders.astro, 0, 0, 2, .42);
            p.board(h, 6.0 * (two ? 1.2 : 1), Heliarch.GOLD, 1);
            p.end();
            p.dim = .46;
            p.begin(FxShaders.spark, 0, 0, 0, 0);
            Effect.star(p, spot(rig, pose, at, yaw, false, "chest", 0, 1.5, 1.2), 3.0 + .5 * Math.sin(t * .2), 0xffd58a, .55);
            Effect.glow(p, h, 11, Heliarch.GOLD, .2);
            p.end();
            return;
        }
        if (e instanceof Orogath o) {
            p.begin(FxShaders.spark, 0, 0, 0, 0);
            for (int i = 0; i < 5; i++) if (!o.broken(i)) {
                Vec3 s = spot(rig, pose, at, yaw, false, ((BossPart) o.getParts()[i]).bone, 0, 0, 0);
                double q = .8 + .2 * Math.sin(t * .12 + i);
                Effect.star(p, s, 5.5 * q, Orogath.TEAL, .75);
                Effect.glow(p, s, 4.2, Orogath.TEAL, .4 * q);
            }
            Effect.star(p, spot(rig, pose, at, yaw, false, "chest", 0, 4.9, 8.4), 8, Orogath.TEAL, .6);
            p.end();
            if (o.sealed() && !o.broken(Orogath.CROWN)) {
                p.begin(FxShaders.shell, 0, 0, 0, 3);
                p.sphere(spot(rig, pose, at, yaw, false, "sig_crown", 0, .5, 0), 3.1, Orogath.TEAL, .85);
                p.end();
            }
            return;
        }
        double beat = .8 + .2 * Math.sin(t * .14);
        switch (rig.name) {
            case "vesper" -> {
                p.begin(FxShaders.astro, 2, 0, 3, .33);
                p.board(spot(rig, pose, at, yaw, false, "halo", 0, 0, 0), two ? 3.7 : 2.9, Vesper.VIOLET, two ? 1 : .85);
                p.end();
                Trails.draw(p, e);
            }
            case "maravel" -> {
                Maravel w = (Maravel) e;
                String clip = e.animator.clip();
                // Dark water boils around the neck.
                if (!clip.equals("breach")) {
                    p.dim = .10;
                    p.begin(FxShaders.ground, 0, .5, 3, 0);
                    p.quad(at.add(0, -.55, 0), new Vec3(9.6, 0, 0), new Vec3(0, 0, 9.6), c, 1);
                    p.end();
                    p.dim = .46;
                }
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Vec3 th = spot(rig, pose, at, yaw, false, "throat", 0, 0, 2);
                Effect.glow(p, th, w.open() ? 9 : 4, w.open() ? 0xffffff : c, w.open() ? .7 * beat : .25);
                if (w.open()) Effect.star(p, th, 11 * beat, c, .9);
                p.end();
            }
            case "ignaroth" -> sparkle(p, spot(rig, pose, at, yaw, false, "core", 0, 0, .6), 4.6 * beat, 6, Ignaroth.EMBER, "stagger".equals(e.animator.clip()) ? .95 : .55);
            case "zephyra" -> {
                sparkle(p, spot(rig, pose, at, yaw, false, "head", 0, .4, .3), 1.6 * beat, 2.6, c, .5);
                if (e.animator.clip().equals("orb") && e.animator.time((float) t) < 34) {
                    double q = Math.clamp((e.animator.time((float) t) - 6) / 24, 0, 1);
                    orb(p, spot(rig, pose, at, yaw, false, "hand_l", 0, -.6, .6), .3 + .7 * q, c, t);
                }
                Trails.draw(p, e);
            }
            case "sylvaris" -> sparkle(p, spot(rig, pose, at, yaw, false, "heart", 0, 0, .3), 3 * beat, 4.6, 0xff7d9c, "stagger".equals(e.animator.clip()) ? 1 : .35);
            case "kronvael" -> sparkle(p, spot(rig, pose, at, yaw, false, "head", 0, .6, .7), 2.6 * beat, 3, c, .6);
            case "mordrake" -> {
                Mordrake o = (Mordrake) e;
                if (o.solid()) sparkle(p, spot(rig, pose, at, yaw, false, "chest", 0, .5, .2), 3, 4, 0xffd27a, .4);
                Trails.draw(p, e);
            }
            case "noctavar" -> {
                if (!m) sparkle(p, spot(rig, pose, at, yaw, false, "chest", -.24, .4, .4), 1.1 * beat, 1.4, 0xff3d6e, .6);
                else sparkle(p, spot(rig, pose, at, yaw, true, "chest", -.24, .4, .4), 1.1 * beat, 1.4, 0xbcd8ff, .4);
                Trails.draw(p, e);
            }
            case "ismare" -> {
                Vec3 h = spot(rig, pose, at, yaw, false, "ring", 0, 0, 0);
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, h, (two ? 7 : 5) * beat, c, .5);
                Effect.glow(p, h, two ? 7 : 5, c, .28);
                Effect.star(p, spot(rig, pose, at, yaw, false, "blade_b", 0, 0, 0), 2.6 * beat, 0xffffff, .6);
                p.end();
                Trails.draw(p, e);
                if (e instanceof dev.toin.zenith.entity.Ismare i && i.untouchable()) {
                    p.begin(FxShaders.shell, 0, 0, 0, 3);
                    p.sphere(spot(rig, pose, at, yaw, false, "chest", 0, -.4, 0), 6.2, i.fury() ? dev.toin.zenith.entity.Ismare.ABYSS : 0x58b4ff, .55);
                    p.end();
                }
                if (e instanceof dev.toin.zenith.entity.Ismare i && i.shielded()) {
                    p.begin(FxShaders.shell, 0, 0, 0, 3);
                    p.sphere(at.add(0, 4.6, 0), 5.4, dev.toin.zenith.entity.Ismare.VEIL, .5);
                    p.end();
                }
            }
            case "titan" -> {
                Titan o = (Titan) e;
                boolean down = "stagger".equals(e.animator.clip());
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, spot(rig, pose, at, yaw, false, "ring", 0, 0, 0), 46 * beat, 0xffdf9a, .35);
                Effect.star(p, spot(rig, pose, at, yaw, false, "brow", 0, .6, 1.4), down ? 14 * beat : 8, 0xffe9b8, down ? .95 : .5);
                for (int i = 0; i < 2; i++) {
                    Effect.star(p, spot(rig, pose, at, yaw, false, i == 0 ? "iris_r" : "iris_l", 0, 0, .8), 8 * beat, c, .5);
                    if (!o.broken(i)) Effect.star(p, spot(rig, pose, at, yaw, false, i == 0 ? "seal_r" : "seal_l", 0, .6, 0), 9 * beat, 0xffdf9a, .7);
                }
                Effect.glow(p, spot(rig, pose, at, yaw, false, "core", 0, 0, 0), 22, c, .3);
                if (o.open()) Effect.star(p, spot(rig, pose, at, yaw, false, "core", 0, 0, 1.4), 26 * beat, 0x8fe6ff, .9);
                p.end();
            }
            default -> {}
        }
    }

    private static void sparkle(Pen p, Vec3 at, double star, double glow, int c, double a) {
        p.begin(FxShaders.spark, 0, 0, 0, 0);
        Effect.star(p, at, star, c, a);
        Effect.glow(p, at, glow, c, a * .5);
        p.end();
    }

    /** A ball of storm. */
    static void orb(Pen p, Vec3 at, double r, int c, double t) {
        p.dim = .3;
        p.begin(FxShaders.shell, 1, .22, Math.floor(t * .5) % 7, r);
        p.sphere(at, r, c, .9);
        p.end();
        p.dim = .46;
        p.begin(FxShaders.spark, 0, 0, 0, 0);
        Effect.star(p, at, r * 4.4, 0xffffff, .8);
        Effect.glow(p, at, r * 4, c, .6);
        p.end();
        java.util.Random q = new java.util.Random((long) (t / 2));
        p.begin(FxShaders.beam, 4, 1, 0, 1);
        for (int i = 0; i < 5; i++) {
            Vec3 d = new Vec3(q.nextGaussian(), q.nextGaussian(), q.nextGaussian()).normalize(), a = at.add(d.scale(r * .5));
            for (int k = 0; k < 3; k++) {
                Vec3 b = a.add(d.scale(r * .45)).add(q.nextGaussian() * r * .22, q.nextGaussian() * r * .22, q.nextGaussian() * r * .22);
                p.ribbon(a, b, .07 * r + .03, k == 0 ? 0xffffff : c, .9);
                a = b;
            }
        }
        p.end();
    }
}
