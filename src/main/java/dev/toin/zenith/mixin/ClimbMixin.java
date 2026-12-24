package dev.toin.zenith.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.toin.zenith.Footing;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The fur of the colossus works like a ladder. */
@Mixin(LivingEntity.class)
abstract class ClimbMixin {
    @ModifyReturnValue(method = "onClimbable", at = @At("RETURN"))
    private boolean zenith$fur(boolean climbing) {
        return climbing || (Object) this instanceof Player p && Footing.onFur(p);
    }
}
