package dev.toin.zenith.item;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.net.Fx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Use on the ground: a shockwave. Sneak and use: a leap. */
public class TitanFist extends SwordItem {
    public TitanFist(Properties p) {
        super(Tiers.NETHERITE, p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            Vec3 l = player.getLookAngle();
            player.setDeltaMovement(l.x * 1.1, 1.25, l.z * 1.1);
            player.resetFallDistance();
        } else if (!player.onGround()) return InteractionResultHolder.pass(s);
        if (level instanceof ServerLevel w) {
            Vec3 p = player.position();
            if (!player.isShiftKeyDown()) for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(9, 3, 9), e -> e != player && e.isAlive())) {
                e.hurt(w.damageSources().playerAttack(player), 13);
                Vec3 k = e.position().subtract(p).multiply(1, 0, 1).normalize();
                e.setDeltaMovement(k.x * .7, .75, k.z * .7);
                e.hurtMarked = true;
            }
            Fx.send(w, Fx.Kind.SHOCK, player.getId(), p, Vec3.ZERO, Vec3.ZERO, 11, 1, Orogath.TEAL, 11);
            Fx.send(w, Fx.Kind.CRACK, player.getId(), p.add(0, .05, 0), Vec3.ZERO, Vec3.ZERO, 6, 0, Orogath.TEAL, 60);
            Fx.send(w, Fx.Kind.ROCKS, player.getId(), p, Vec3.ZERO, Vec3.ZERO, 3, 30, 0x6a6e72, 40);
            Fx.send(w, Fx.Kind.SHAKE, player.getId(), p, Vec3.ZERO, Vec3.ZERO, .8, 24, 0, 12);
            w.playSound(null, player.blockPosition(), ZenithSounds.IMPACT.get(), player.getSoundSource(), 1.6F, 1.1F);
            s.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, 50);
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
