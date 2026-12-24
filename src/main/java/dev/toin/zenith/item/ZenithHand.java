package dev.toin.zenith.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class ZenithHand {
    private ZenithHand() {}

    /** Offset from the eyes to about where the held item shows. */
    static Vec3 side(Player p, InteractionHand hand) {
        boolean right = (p.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        return Vec3.directionFromRotation(0, p.getYRot() + (right ? 90 : -90)).scale(.45).add(0, -.35, 0);
    }
}
