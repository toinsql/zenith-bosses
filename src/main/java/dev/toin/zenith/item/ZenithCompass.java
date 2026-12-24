package dev.toin.zenith.item;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.shrine.SiteBook;
import dev.toin.zenith.shrine.Sites;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Points to the resting place of a boss. Sneak and use to choose another one. */
public class ZenithCompass extends Item {
    public ZenithCompass(Properties p) {
        super(p);
    }

    private static int chosen(ItemStack s) {
        return Math.floorMod(s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("who"), 10);
    }

    private static Component name(int who) {
        return Component.translatable("entity.zenith." + Sites.NAMES.get(who)).withStyle(ChatFormatting.GOLD);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (level instanceof ServerLevel w) {
            int who = chosen(s);
            if (p.isShiftKeyDown()) {
                int next = (who + 1) % 10;
                CustomData.update(DataComponents.CUSTOM_DATA, s, (CompoundTag t) -> t.putInt("who", next));
                p.displayClientMessage(Component.translatable("item.zenith.compass.choose", name(next)), true);
                w.playSound(null, p.blockPosition(), ZenithSounds.TICK.get(), p.getSoundSource(), 1, 1.2F);
                return InteractionResultHolder.success(s);
            }
            p.getCooldowns().addCooldown(this, 60);
            BlockPos at = find(w, p.blockPosition(), who);
            if (at == null) {
                p.displayClientMessage(Component.translatable("item.zenith.compass.none", name(who)).withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.success(s);
            }
            Vec3 d = new Vec3(at.getX() + .5 - p.getX(), 0, at.getZ() + .5 - p.getZ());
            p.displayClientMessage(Component.translatable("item.zenith.compass.far", name(who), (int) Math.round(d.length() / 10) * 10), true);
            Vec3 from = p.position().add(0, 1.2, 0), f = ZBoss.flat(d);
            Fx.send(w, Fx.Kind.CUT, 0, from.add(f), from.add(f.scale(26)).add(0, 1.4, 0), Vec3.ZERO, .3, 6, 0xffd98a, 60);
            Fx.send(w, Fx.Kind.SEAL, 0, from.add(f.scale(1.4)), f, Vec3.ZERO, .9, 0, 0xffd98a, 40);
            w.playSound(null, p.blockPosition(), ZenithSounds.CHIME.get(), p.getSoundSource(), 1, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    public static BlockPos find(ServerLevel w, BlockPos from, int who) {
        BlockPos a = SiteBook.of(w).nearest(who, from), b = null;
        var reg = w.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var h = reg.getHolder(ResourceKey.create(Registries.STRUCTURE, Zenith.id(Sites.NAMES.get(who))));
        if (h.isPresent() && w.getServer().getWorldData().worldGenOptions().generateStructures()) {
            var r = w.getChunkSource().getGenerator().findNearestMapStructure(w, HolderSet.direct(h.get()), from, 64, false);
            if (r != null) b = r.getFirst();
        }
        if (a == null || b == null) return a == null ? b : a;
        double da = flat(a, from), db = flat(b, from);
        return da <= db ? a : b;
    }

    private static double flat(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.zenith.compass.now", name(chosen(s))).withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("item.zenith.zenith_compass.desc").withStyle(ChatFormatting.DARK_GRAY));
    }
}
