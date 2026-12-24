package dev.toin.zenith.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.rig.Rig;
import java.util.function.IntPredicate;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws any boss from its rig, plus the light that belongs to its body. */
final class BossRenderer<T extends ZBoss> extends EntityRenderer<T> {
    private final ResourceLocation skin, glow;

    BossRenderer(EntityRendererProvider.Context c, String name) {
        super(c);
        skin = Zenith.id("textures/entity/" + name + ".png");
        glow = Zenith.id("textures/entity/" + name + "_glow.png");
        shadowRadius = name.equals("vesper") ? 1.1F : 0;
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return skin;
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

    @Override
    public void render(T e, float yawIn, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Rig rig = e.animator.rig;
        // Clips are sampled so that the frame at the end of a tick matches the pose used for collision in that tick.
        Matrix4f[] pose = e.animator.pose(e.tickCount - 1 + partial, null);
        float yaw = Mth.rotLerp(partial, e.yRotO, e.getYRot());
        Matrix4f root = new Matrix4f(stack.last().pose()).mul(RigRenderer.root(yaw));
        Vec3 at = e.getPosition(partial);
        IntPredicate hidden = b -> false;
        if (e instanceof Orogath o) {
            light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(at.x, at.y + 44, at.z));
            hidden = b -> {
                for (int i = 0; i < 5; i++) if (o.broken(i) && b == rig.bone(o.getParts()[i] instanceof dev.toin.zenith.entity.BossPart p ? p.bone : "")) return true;
                return false;
            };
        } else if (e instanceof Heliarch) light = 0xF000F0;
        int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e.hurtTime > 6));
        RigRenderer.entity(rig, root, pose, hidden, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), -1, overlay, light);
        double beat = .82 + .18 * Math.sin((e.tickCount + partial) * .13);
        float power = (float) (e instanceof Orogath ? .55 + .45 * beat : beat) * (e.phase() >= 2 ? 1.15F : 1);
        int g = Math.min(255, (int) (power * 235));
        RigRenderer.entity(rig, root, pose, hidden, buffers.getBuffer(RenderType.eyes(glow)), 0xFF000000 | g << 16 | g << 8 | g, OverlayTexture.NO_OVERLAY, 0xF000F0);
        FxWorld.glow(rig, root, pose, glow, hidden, power * (e instanceof Heliarch ? .5F : e instanceof Orogath ? .7F : .62F));
        FxWorld.late(p -> light(e, p, rig, pose, at, yaw, e.tickCount - 1 + partial));
    }

    private static void light(ZBoss e, Pen p, Rig rig, Matrix4f[] pose, Vec3 at, float yaw, double t) {
        if (e instanceof Vesper) {
            // The cape is a window: it hides what is behind it, so it also writes depth.
            RenderSystem.depthMask(!p.mask);
            p.begin(FxShaders.galaxy, p.mask ? .8 : e.phase() >= 2 ? 1.25 : 1, 0, 0, 0);
            RigRenderer.solid(p, rig, pose, at, yaw, Rig.GALAXY, Vesper.VIOLET, 1);
            p.end();
            RenderSystem.depthMask(false);
            Vec3 h = world(at, yaw, pose[rig.bone("halo")].getTranslation(new Vector3f()));
            double s = e.phase() >= 2 ? 3.7 : 2.9;
            p.begin(FxShaders.astro, 2, 0, 3, .33);
            p.board(h, s, Vesper.VIOLET, e.phase() >= 2 ? 1 : .85);
            p.end();
            Trails.draw(p, e);
        } else if (e instanceof Heliarch) {
            Matrix4f m = pose[rig.bone("sun")];
            Vec3 h = world(at, yaw, m.getTranslation(new Vector3f()));
            p.dim = .25;
            p.begin(FxShaders.astro, 0, 0, 2, .42);
            p.board(h, 6.0 * (e.phase() >= 2 ? 1.2 : 1), Heliarch.GOLD, 1);
            p.end();
            p.dim = .46;
            Vec3 c = world(at, yaw, pose[rig.bone("chest")].transformPosition(new Vector3f(0, 1.5F, 1.2F)));
            p.begin(FxShaders.spark, 0, 0, 0, 0);
            Effect.star(p, c, 3.0 + .5 * Math.sin(t * .2), 0xffd58a, .55);
            Effect.glow(p, h, 11, Heliarch.GOLD, .2);
            p.end();
        } else if (e instanceof Orogath o) {
            p.begin(FxShaders.spark, 0, 0, 0, 0);
            for (int i = 0; i < 5; i++) if (!o.broken(i)) {
                Vec3 s = world(at, yaw, pose[rig.bone(((dev.toin.zenith.entity.BossPart) o.getParts()[i]).bone)].getTranslation(new Vector3f()));
                double q = .8 + .2 * Math.sin(t * .12 + i);
                Effect.star(p, s, 5.5 * q, Orogath.TEAL, .75);
                Effect.glow(p, s, 4.2, Orogath.TEAL, .4 * q);
            }
            Vec3 heart = world(at, yaw, pose[rig.bone("chest")].transformPosition(new Vector3f(0, 4.9F, 8.4F)));
            Effect.star(p, heart, 8, Orogath.TEAL, .6);
            p.end();
            if (o.sealed() && !o.broken(Orogath.CROWN)) {
                Vec3 s = world(at, yaw, pose[rig.bone("sig_crown")].transformPosition(new Vector3f(0, .5F, 0)));
                p.begin(FxShaders.shell, 0, 0, 0, 3);
                p.sphere(s, 3.1, Orogath.TEAL, .85);
                p.end();
            }
        }
    }
}
