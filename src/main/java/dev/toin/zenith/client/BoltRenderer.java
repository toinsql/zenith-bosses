package dev.toin.zenith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.ZBolt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class BoltRenderer extends EntityRenderer<ZBolt> {
    private static final ResourceLocation NONE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    BoltRenderer(EntityRendererProvider.Context c) {
        super(c);
    }

    @Override
    public ResourceLocation getTextureLocation(ZBolt e) {
        return NONE;
    }

    @Override
    public void render(ZBolt e, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Vec3 at = e.getPosition(partial).add(0, .35, 0), d = e.getDeltaMovement();
        if (e.kind() == ZBolt.FEATHER) {
            Vec3 n = d.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : d.normalize();
            FxWorld.late(p -> {
                p.beam(at.subtract(n.scale(2.6)), at.add(n.scale(.8)), .34, 1, Heliarch.GOLD, 0, e.getId());
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, at.add(n.scale(.5)), 1.25, 0xfff0c4, 1);
                p.end();
            });
        } else if (e.kind() == ZBolt.BOULDER) {
            float t = (e.tickCount + partial) * .16F;
            var blocks = Minecraft.getInstance().getBlockRenderer();
            stack.pushPose();
            stack.translate(0, .35, 0);
            stack.mulPose(new Quaternionf().rotationXYZ(t, t * .6F, t * .3F));
            stack.scale(1.35F, 1.35F, 1.35F);
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                if (Math.abs(x) + Math.abs(y) + Math.abs(z) == 3) continue;
                stack.pushPose();
                stack.translate(x - .5, y - .5, z - .5);
                int h = Math.floorMod(x * 7 + y * 13 + z * 5, 4);
                blocks.renderSingleBlock((h == 0 ? Blocks.MOSSY_COBBLESTONE : h == 1 ? Blocks.STONE_BRICKS : h == 2 ? Blocks.COBBLESTONE : Blocks.STONE).defaultBlockState(), stack, buffers, light, OverlayTexture.NO_OVERLAY);
                stack.popPose();
            }
            stack.popPose();
            FxWorld.late(p -> {
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.glow(p, at, 5, Orogath.TEAL, .35);
                p.end();
            });
        }
    }
}
