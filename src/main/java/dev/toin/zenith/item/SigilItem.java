package dev.toin.zenith.item;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithCommands;
import dev.toin.zenith.entity.ZBoss;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Calls a boss in front of the player. */
public class SigilItem extends Item {
    private final Supplier<? extends EntityType<? extends ZBoss>> boss;
    private final double ahead;

    public SigilItem(Supplier<? extends EntityType<? extends ZBoss>> boss, double ahead, Properties p) {
        super(p);
        this.boss = boss;
        this.ahead = ahead;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (level instanceof ServerLevel w) {
            if (Zenith.bossNear(w, player.position(), 128) != null) {
                player.displayClientMessage(Component.translatable("item.zenith.sigil.busy").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(s);
            }
            ZBoss b = ZenithCommands.summon(w, boss.get(), player.position(), player.getYRot(), ahead);
            if (b == null) return InteractionResultHolder.fail(s);
            s.consume(1, player);
            player.getCooldowns().addCooldown(this, 100);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
