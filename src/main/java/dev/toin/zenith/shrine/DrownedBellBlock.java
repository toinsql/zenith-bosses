package dev.toin.zenith.shrine;

import dev.toin.zenith.ZenithSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bell from a sunken ship. The sea answers when it is rung slowly. */
public class DrownedBellBlock extends Block {
    private static final VoxelShape SHAPE = box(1, 1, 1, 15, 16, 15);

    public DrownedBellBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (!level.isClientSide) {
            level.playSound(null, pos, ZenithSounds.BELL.get(), SoundSource.BLOCKS, 6, .75F);
            ShrineEntity e = ShrineEntity.near(level, pos, 24, Sites.MARAVEL);
            if (e != null) e.toll(p, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
