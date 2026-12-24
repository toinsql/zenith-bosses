package dev.toin.zenith.item;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.net.Fx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Use: a lance of sunlight that pierces every creature up to the first wall. */
public class HelioStaff extends Item {
    public HelioStaff(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (level instanceof ServerLevel w) {
            Vec3 a = player.getEyePosition(), b = a.add(player.getLookAngle().scale(48));
            b = w.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            Vec3 end = b, muzzle = a.add(player.getLookAngle().scale(1.4)).add(ZenithHand.side(player, hand));
            for (Entity e : w.getEntities(player, new AABB(a, end).inflate(1.5), e -> e.isPickable() && e.isAlive()))
                if (e.getBoundingBox().inflate(.6).clip(a, end).isPresent()) {
                    e.hurt(w.damageSources().indirectMagic(player, player), 16);
                    e.igniteForSeconds(4);
                }
            Fx.send(w, Fx.Kind.BEAM, player.getId(), muzzle, end, Vec3.ZERO, .55, 0, Heliarch.GOLD, 12);
            Fx.send(w, Fx.Kind.BURST, player.getId(), end, Vec3.ZERO, Vec3.ZERO, 26, .8, Heliarch.GOLD, 24);
            Fx.send(w, Fx.Kind.CRACK, player.getId(), end.add(0, .05, 0), Vec3.ZERO, Vec3.ZERO, 2.4, 0, Heliarch.GOLD, 40);
            w.playSound(null, player.blockPosition(), ZenithSounds.PILLAR.get(), player.getSoundSource(), 1.2F, 1.2F);
            s.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, 30);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
