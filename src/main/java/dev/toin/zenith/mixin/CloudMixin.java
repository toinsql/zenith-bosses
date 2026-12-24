package dev.toin.zenith.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.toin.zenith.client.SkyFx;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class CloudMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void zenith$clearSky(PoseStack pose, Matrix4f a, Matrix4f b, float partial, double x, double y, double z, CallbackInfo ci) {
        if (SkyFx.fade() > .4F) ci.cancel();
    }
}
