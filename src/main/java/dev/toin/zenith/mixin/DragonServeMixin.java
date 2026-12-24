package dev.toin.zenith.mixin;

import dev.toin.zenith.entity.Ismare;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In chains, or on the side of the players, the dragon of the goddess neither pushes nor bites them. */
@Mixin(EnderDragon.class)
abstract class DragonServeMixin {
    private boolean zenith$tame() {
        var t = ((Entity) (Object) this).getTags();
        return t.contains(Ismare.BOUND) || t.contains(Ismare.FREE);
    }

    @Inject(method = "knockBack(Ljava/util/List;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void zenith$calmWings(List<Entity> l, CallbackInfo ci) {
        if (zenith$tame()) ci.cancel();
    }

    @Inject(method = "hurt(Ljava/util/List;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void zenith$calmHead(List<Entity> l, CallbackInfo ci) {
        if (zenith$tame()) ci.cancel();
    }
}
