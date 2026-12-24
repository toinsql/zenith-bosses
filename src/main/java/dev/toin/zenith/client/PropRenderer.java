package dev.toin.zenith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.entity.Minion;
import dev.toin.zenith.entity.ZProp;
import dev.toin.zenith.rig.Animator;
import dev.toin.zenith.rig.Rig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Crystals, hourglasses, the ghost ship, the crew and the fallen. */
final class PropRenderer<T extends Entity> extends EntityRenderer<T> {
    private final RigDraw[] draws;

    PropRenderer(EntityRendererProvider.Context c, String... names) {
        super(c);
        draws = new RigDraw[names.length];
        for (int i = 0; i < names.length; i++) draws[i] = new RigDraw(names[i]);
    }

    private static Animator animator(Entity e) {
        return e instanceof ZProp p ? p.animator : ((Minion) e).animator;
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return draws[0].skin;
    }

    @Override
    public boolean shouldRender(T e, Frustum f, double x, double y, double z) {
        return true;
    }

    @Override
    protected boolean shouldShowName(T e) {
        return false;
    }

    /** Never a black shape in the night: the fight has to be readable in any place. */
    @Override
    protected int getBlockLightLevel(T e, net.minecraft.core.BlockPos pos) {
        return Math.max(10, super.getBlockLightLevel(e, pos));
    }

    @Override
    public void render(T e, float yawIn, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Animator an = animator(e);
        Rig rig = an.rig;
        RigDraw d = draws[e instanceof ZProp p && draws.length > 1 ? p.kind() : 0];
        Matrix4f[] pose = an.pose(e.tickCount - 1 + partial, null);
        float yaw = e instanceof Minion m ? Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot) : Mth.rotLerp(partial, e.yRotO, e.getYRot());
        Vec3 at = e.getPosition(partial);
        Matrix4f local = RigRenderer.root(yaw);
        boolean ghost = rig.name.equals("ship") || rig.name.equals("crew");
        int color = e instanceof ZProp p ? p.color() : ((Minion) e).color();
        float beat = (float) (.8 + .2 * Math.sin((e.tickCount + partial) * .15)), life = e instanceof ZProp p ? .45F + .55F * p.life() : 1;
        d.body(rig, pose, local, stack, buffers, b -> false, 0xF000F0, e instanceof Minion m && m.hurtTime > 6, ghost ? .72F : 1, beat * life, .5F);
        FxWorld.late(p -> {
            RigDraw.matter(p, rig, pose, at, local, color, 1);
            if (e instanceof ZProp z && z.kind() != ZProp.SHIP) {
                Vec3 c = at.add(0, z.getBbHeight() * .62, 0);
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, c, 3.4 * beat, color, .55 * life);
                Effect.glow(p, c, 4.4, color, .35 * life);
                p.end();
            }
        });
    }
}
