package dev.toin.zenith.shrine;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The mark of a buried treasure. It wants a shovel, three times. */
public class XMarkBlock extends Block {
    public static final IntegerProperty DUG = IntegerProperty.create("dug", 0, 3);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 2, 16);

    public XMarkBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(DUG, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DUG);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof ShovelItem) || s.getValue(DUG) > 2) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            ShrineEntity e = ShrineEntity.near(level, pos, 12, Sites.MORDRAKE);
            if (e == null || !e.ready(p)) return ItemInteractionResult.CONSUME;
            stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
            int d = s.getValue(DUG) + 1;
            level.setBlock(pos, s.setValue(DUG, d), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 1.4F, 1 - d * .12F);
            e.dig(p, d);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (!level.isClientSide) {
            ShrineEntity e = ShrineEntity.near(level, pos, 12, Sites.MORDRAKE);
            if (e != null) e.touched(p);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
