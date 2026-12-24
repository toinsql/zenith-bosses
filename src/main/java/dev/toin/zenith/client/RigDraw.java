package dev.toin.zenith.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.rig.Rig;
import java.util.function.IntPredicate;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Skin, light and living material of one rig, for bosses, minions and props alike. */
final class RigDraw {
    final ResourceLocation skin, glow;

    RigDraw(String name) {
        skin = Zenith.id("textures/entity/" + name + ".png");
        glow = Zenith.id("textures/entity/" + name + "_glow.png");
    }

    /** alpha below 1 draws a ghost. */
    void body(Rig rig, Matrix4f[] pose, Matrix4f local, PoseStack stack, MultiBufferSource buffers, IntPredicate hidden, int light, boolean hurt, float alpha, float power, float bloom) {
        Matrix4f root = new Matrix4f(stack.last().pose()).mul(local);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(hurt));
        RenderType type = alpha < 1 ? RenderType.entityTranslucent(skin) : RenderType.entityCutoutNoCull(skin);
        RigRenderer.entity(rig, root, pose, hidden, buffers.getBuffer(type), (int) (alpha * 255) << 24 | 0xffffff, overlay, light);
        int g = Math.clamp((int) (power * 235), 0, 255);
        RigRenderer.entity(rig, root, pose, hidden, buffers.getBuffer(RenderType.eyes(glow)), 0xFF000000 | g << 16 | g << 8 | g, OverlayTexture.NO_OVERLAY, 0xF000F0);
        FxWorld.glow(rig, root, pose, glow, hidden, power * bloom);
    }

    /** The boxes that are windows into something else. They also write depth. */
    static void matter(Pen p, Rig rig, Matrix4f[] pose, Vec3 at, Matrix4f local, int color, double strength) {
        RenderSystem.depthMask(!p.mask);
        double d = p.dim;
        if (rig.material > 0) p.dim = .30;
        p.begin(FxShaders.galaxy, p.mask ? strength * .8 : strength, rig.material, 0, 0);
        RigRenderer.solid(p, rig, pose, at, local, Rig.GALAXY, color, 1);
        p.end();
        p.dim = d;
        RenderSystem.depthMask(false);
    }
}
