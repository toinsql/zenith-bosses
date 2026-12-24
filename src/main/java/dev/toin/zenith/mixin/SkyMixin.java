package dev.toin.zenith.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.toin.zenith.client.SkyFx;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Dims daylight under the skies of the fights. */
@Mixin(ClientLevel.class)
abstract class SkyMixin {
    @ModifyReturnValue(method = "getSkyDarken(F)F", at = @At("RETURN"))
    private float zenith$dim(float light) {
        return light * SkyFx.daylight();
    }
}
