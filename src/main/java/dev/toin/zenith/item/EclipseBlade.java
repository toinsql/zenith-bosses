package dev.toin.zenith.item;

import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBolt;
import dev.toin.zenith.net.Fx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Use: throws a crescent that passes through everything on its way. */
public class EclipseBlade extends SwordItem {
    public EclipseBlade(Properties p) {
        super(Tiers.NETHERITE, p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (level instanceof ServerLevel w) {
            Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(look).add(0, -.3, 0), v = look.scale(1.3);
            ZBolt b = new ZBolt(ZenithRegistry.BOLT.get(), w);
            b.setup(player, ZBolt.MOON, null, 11);
            b.setPos(from);
            b.setDeltaMovement(v);
            w.addFreshEntity(b);
            Fx.send(w, Fx.Kind.CRESCENT, player.getId(), from, v, Vec3.ZERO, 5, 12, Vesper.VIOLET, 26);
            Fx.send(w, Fx.Kind.ARC, player.getId(), player.position().add(0, 1.2, 0), new Vec3(player.getYRot(), player.getXRot(), 12), Vec3.ZERO, 3.2, 190, Vesper.VIOLET, 9);
            w.playSound(null, player.blockPosition(), ZenithSounds.SLASH.get(), player.getSoundSource(), 1, 1.25F);
            s.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, 24);
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
