package dev.toin.zenith.shrine;

import dev.toin.zenith.ZenithSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A disc of polished gold on a joint. Each touch turns it by an eighth. */
public class SunMirrorBlock extends Block {
    /** Direction of the light it throws, in eighths from south to west. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 7);
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

    public SunMirrorBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(TURN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(TURN);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    /** The turn that points from pos to the shrine. */
    public static int towards(BlockPos pos, BlockPos to) {
        double yaw = Math.toDegrees(Math.atan2(pos.getX() - to.getX(), to.getZ() - pos.getZ()));
        return Math.floorMod((int) Math.round(yaw / 45), 8);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (!level.isClientSide) {
            int t = (s.getValue(TURN) + (p.isShiftKeyDown() ? 7 : 1)) % 8;
            level.setBlock(pos, s.setValue(TURN, t), Block.UPDATE_ALL);
            level.playSound(null, pos, ZenithSounds.CHIME.get(), net.minecraft.sounds.SoundSource.BLOCKS, .8F, .7F + t * .08F);
            ShrineEntity e = ShrineEntity.near(level, pos, 40, Sites.HELIARCH);
            if (e != null) e.mirror(p, pos, t);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
