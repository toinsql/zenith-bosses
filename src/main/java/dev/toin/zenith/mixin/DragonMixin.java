package dev.toin.zenith.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.Zenith;
import dev.toin.zenith.client.Packs;
import dev.toin.zenith.trial.Trial;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The dragon that serves the goddess glows through its scales. Every other dragon is left alone. */
@Mixin(EnderDragonRenderer.class)
public abstract class DragonMixin {
    private static final RenderType ZENITH_VEINS = RenderType.eyes(Zenith.id("textures/entity/dragon_veins.png"));
    // Shader packs may put a glowing layer in place of the body, so theirs has holes.
    private static final RenderType ZENITH_LIT = RenderType.eyes(Zenith.id("textures/entity/dragon_veins_lit.png"));

    @Shadow @Final private EnderDragonRenderer.DragonModel model;

    // The first pop closes the rays of a dying dragon, the second one the body.
    // Not required: another mod may have replaced the dragon's renderer, and the light is only decoration.
    @Inject(method = "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", ordinal = 1), require = 0)
    private void zenith$veins(EnderDragon d, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!Trial.sky(d.level()) || d.dragonDeathTime > 0 || Packs.shadow()) return;
        float k = .72F + .28F * Mth.sin((d.tickCount + partial) * .09F);
        model.renderToBuffer(pose, buffers.getBuffer(Packs.active() ? ZENITH_LIT : ZENITH_VEINS), light, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.colorFromFloat(1, k, k, k));
    }
}
