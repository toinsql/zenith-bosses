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
import net.minecraft.world.level.block.Block;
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

    private static void cube(PoseStack s, MultiBufferSource b, Block k, double x, double y, double z, double size, int light) {
        s.pushPose();
        s.translate(x, y, z);
        s.scale((float) size, (float) size, (float) size);
        s.translate(-.5, -.5, -.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(k.defaultBlockState(), s, b, light, OverlayTexture.NO_OVERLAY);
        s.popPose();
    }

    private static void sprites(Vec3 at, double star, int a, double glow, int b, double k) {
        FxWorld.late(p -> {
            p.begin(FxShaders.spark, 0, 0, 0, 0);
            if (star > 0) Effect.star(p, at, star, a, k);
            Effect.glow(p, at, glow, b, k * .7);
            p.end();
        });
    }

    /** What flies off a bolt every tick. */
    static void trail(ZBolt e) {
        var r = Sparks.RND;
        Vec3 at = e.position().add(0, .35, 0), back = e.getDeltaMovement().scale(-.15);
        switch (e.kind()) {
            case ZBolt.SLAG -> {
                for (int i = 0; i < 4; i++) Sparks.add(i == 0 ? Sparks.SMOKE : Sparks.FLAME, at.add(Sparks.ball().scale(.4)), back.add(Sparks.ball().scale(.05)), i == 0 ? .4 : .5, i == 0 ? 0x2c211c : i == 1 ? 0xffe0a0 : 0xff7a1e, 18).grow(i == 0 ? 1.2 : .2).alpha(.6);
            }
            case ZBolt.CANNON -> {
                for (int i = 0; i < 3; i++) Sparks.add(i == 0 ? Sparks.SMOKE : Sparks.GLOW, at.add(Sparks.ball().scale(.3)), back, i == 0 ? .4 : .22, i == 0 ? 0x4c6a60 : 0x4dffc0, 20).grow(i == 0 ? 1.2 : 0).alpha(.6);
            }
            case ZBolt.STORM -> {
                for (int i = 0; i < 3; i++) Sparks.add(Sparks.STREAK, at.add(Sparks.ball().scale(.9)), back.add(Sparks.ball().scale(.12)), .1, i == 0 ? 0xffffff : 0x9fdcff, 12);
            }
            case ZBolt.PLANET -> {
                for (int i = 0; i < 9; i++) Sparks.add(i % 3 == 0 ? Sparks.SMOKE : Sparks.FLAME, at.add(Sparks.ball().scale(2.6)), back, 1, i % 3 == 0 ? 0x4a3830 : i % 3 == 1 ? 0xffd9a0 : 0xff8a4a, 22).alpha(.6);
            }
            case ZBolt.WATER -> {
                if (r.nextInt(2) == 0) Sparks.add(Sparks.STAR, at.add(Sparks.ball().scale(.7)), new Vec3(0, -.03, 0), .14, 0xc8f6ff, 16);
            }
            case ZBolt.PETAL -> Sparks.add(Sparks.SHARD, at, back.add(Sparks.ball().scale(.03)), .10, 0xff7d9c, 18).grav(.004);
            case ZBolt.GEAR -> {
                for (int i = 0; i < 3; i++) Sparks.add(Sparks.STREAK, e.position().add(0, .1, 0), back.scale(3).add(0, .2 + r.nextDouble() * .25, 0).add(Sparks.ball().scale(.1)), .08, i == 0 ? 0xffffff : 0xffc24a, 12).grav(.04);
            }
            case ZBolt.HARPOON -> Sparks.add(Sparks.STREAK, at, back, .1, 0xffe9b8, 12);
            default -> {}
        }
    }

    @Override
    public void render(ZBolt e, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Vec3 at = e.getPosition(partial).add(0, .35, 0), d = e.getDeltaMovement(), n = d.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : d.normalize();
        float t = e.tickCount + partial;
        switch (e.kind()) {
            case ZBolt.FEATHER -> FxWorld.late(p -> {
                p.beam(at.subtract(n.scale(2.6)), at.add(n.scale(.8)), .34, 1, Heliarch.GOLD, 0, e.getId());
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, at.add(n.scale(.5)), 1.25, 0xfff0c4, 1);
                p.end();
            });
            case ZBolt.BOULDER -> {
                stack.pushPose();
                stack.translate(0, .35, 0);
                stack.mulPose(new Quaternionf().rotationXYZ(t * .16F, t * .096F, t * .048F));
                for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) + Math.abs(y) + Math.abs(z) == 3) continue;
                    int h = Math.floorMod(x * 7 + y * 13 + z * 5, 4);
                    cube(stack, buffers, h == 0 ? Blocks.MOSSY_COBBLESTONE : h == 1 ? Blocks.STONE_BRICKS : h == 2 ? Blocks.COBBLESTONE : Blocks.STONE, x * 1.35, y * 1.35, z * 1.35, 1.35, light);
                }
                stack.popPose();
                sprites(at, 0, 0, 5, Orogath.TEAL, .5);
            }
            case ZBolt.STORM -> FxWorld.late(p -> BossRenderer.orb(p, at, 1 + .06 * e.rally, 0x9fdcff, t));
            case ZBolt.CANNON -> {
                stack.pushPose();
                stack.translate(0, .35, 0);
                stack.mulPose(new Quaternionf().rotationXYZ(t * .3F, t * .2F, 0));
                cube(stack, buffers, Blocks.BLACKSTONE, 0, 0, 0, .8, 0xF000F0);
                cube(stack, buffers, Blocks.POLISHED_BLACKSTONE, 0, 0, 0, .62, 0xF000F0);
                stack.mulPose(new Quaternionf().rotationXYZ(.78F, .78F, 0));
                cube(stack, buffers, Blocks.BLACKSTONE, 0, 0, 0, .76, 0xF000F0);
                stack.popPose();
                sprites(at, 1.6, 0x4dffc0, 2, 0x4dffc0, .6);
            }
            case ZBolt.SLAG -> {
                stack.pushPose();
                stack.translate(0, .35, 0);
                stack.mulPose(new Quaternionf().rotationXYZ(t * .2F, t * .3F, 0));
                cube(stack, buffers, Blocks.MAGMA_BLOCK, 0, 0, 0, 1.1, 0xF000F0);
                stack.mulPose(new Quaternionf().rotationXYZ(.78F, .5F, .4F));
                cube(stack, buffers, Blocks.MAGMA_BLOCK, 0, 0, 0, 1, 0xF000F0);
                stack.popPose();
                sprites(at, 3, 0xffb45a, 4, 0xff7a1e, .8);
            }
            case ZBolt.WATER -> FxWorld.late(p -> {
                double r = .75 + .06 * Math.sin(t * .4);
                p.dim = .2;
                p.begin(FxShaders.shell, 0, 0, e.getId() % 7, r);
                p.sphere(at, r, 0x5fe6ff, .85);
                p.end();
                p.dim = .46;
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, at.add(p.up.scale(r * .5)).subtract(p.right.scale(r * .4)), .9, 0xffffff, .9);
                Effect.glow(p, at, 1.9, 0x35dfe8, .4);
                p.end();
            });
            case ZBolt.SHARD -> FxWorld.late(p -> {
                p.beam(at.subtract(n.scale(1.1)), at.add(n.scale(.7)), .24, 1, 0xbcd8ff, 0, e.getId());
                p.beam(at.subtract(n.scale(.5)), at.add(n.scale(.6)), .1, 1, 0xffffff, 0, e.getId());
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, at.add(n.scale(.5)), .8, 0xffffff, .8);
                p.end();
            });
            case ZBolt.HARPOON -> FxWorld.late(p -> {
                p.beam(at.subtract(n.scale(2.4)), at.add(n.scale(.9)), .16, 1, 0xffe9b8, 0, 2);
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, at.add(n.scale(.9)), 1.5, 0xffffff, .9);
                p.end();
            });
            case ZBolt.PLANET -> FxWorld.late(p -> {
                p.dim = .14;
                p.begin(FxShaders.astro, 1, .2, e.getId() % 9, .6);
                p.board(at, 3.4 / .6, 0xffa06a, 1);
                p.end();
                p.begin(FxShaders.shell, 1, .4, e.getId() % 5, 3.4);
                p.sphere(at, 3.8, 0xff8a4a, .5);
                p.end();
                // A thin ring, tilted
                Vec3 x = new Vec3(1, .25, 0), z = new Vec3(0, .35, 1);
                p.begin(FxShaders.decal, 2, .3, 3, 1);
                p.quad(at, x.scale(7), z.scale(7), 0xffd9a0, .8);
                p.end();
                p.dim = .46;
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.glow(p, at, 9, 0xff8a4a, .4);
                p.end();
            });
            case ZBolt.GEAR -> {
                stack.pushPose();
                stack.translate(0, 1.5, 0);
                stack.mulPose(new Quaternionf().rotationY((float) Math.atan2(d.x, d.z)).rotateX(t * .55F));
                for (int i = 0; i < 10; i++) {
                    double q = Math.TAU * i / 10;
                    cube(stack, buffers, Blocks.WAXED_CUT_COPPER, 0, Math.cos(q) * 1.1, Math.sin(q) * 1.1, .72, 0xD000D0);
                    if (i % 2 == 0) cube(stack, buffers, Blocks.GOLD_BLOCK, 0, Math.cos(q) * 1.6, Math.sin(q) * 1.6, .42, 0xF000F0);
                }
                for (int i = 0; i < 4; i++) cube(stack, buffers, Blocks.WAXED_CUT_COPPER, 0, Math.cos(i * Math.PI / 2) * .5, Math.sin(i * Math.PI / 2) * .5, .36, 0xD000D0);
                cube(stack, buffers, Blocks.GOLD_BLOCK, 0, 0, 0, .5, 0xF000F0);
                stack.popPose();
                sprites(at.add(0, 1.15, 0), 0, 0, 3.4, 0xffc24a, .4);
            }
            case ZBolt.PETAL -> FxWorld.late(p -> {
                p.beam(at.subtract(n.scale(.9)), at.add(n.scale(.5)), .26, 1, 0xff5c86, 0, e.getId());
                p.begin(FxShaders.spark, 0, 0, 0, 0);
                Effect.star(p, at, .9, 0xffd0dc, .9);
                p.end();
            });
            case ZBolt.HAND -> {
                double left = e.hold() - t, k = Math.min(1, t / 6) * (left > 0 ? .55 + .45 * Math.max(0, 1 - left / 14) : 1);
                FxWorld.late(p -> {
                    p.beam(at.subtract(n.scale(1.6)), at.add(n.scale(1.1)), .15 + .1 * k, k, 0xffc24a, 0, e.getId());
                    p.begin(FxShaders.spark, 0, 0, 0, 0);
                    Effect.star(p, at.add(n.scale(1.1)), 1.1 * k, 0xffffff, k);
                    Effect.star(p, at.subtract(n.scale(1.5)), .8 * k, 0x6fd8ff, k);
                    p.end();
                });
            }
            default -> sprites(at, 1.6, 0xffffff, 1.6, 0xbfd4ff, .8);
        }
    }
}
