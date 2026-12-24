package dev.toin.zenith.shrine;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.net.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One of four chimes. Each has its own note and colour. */
public class WindChimeBlock extends Block {
    public static final IntegerProperty NOTE = IntegerProperty.create("note", 0, 3);
    static final int[] COLORS = {0x7fe4ff, 0xffe08a, 0xff9ac4, 0xa8ff9a};
    private static final float[] PITCH = {.7F, .94F, 1.19F, 1.41F};
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 16, 13);

    public WindChimeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(NOTE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NOTE);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    static void ring(ServerLevel w, BlockPos pos, int note) {
        Vec3 c = Vec3.atCenterOf(pos);
        w.playSound(null, pos, ZenithSounds.CHIME.get(), SoundSource.BLOCKS, 4, PITCH[note]);
        Fx.send(w, Fx.Kind.NOVA, 0, c, Vec3.ZERO, Vec3.ZERO, 2, 0, COLORS[note], 12);
        Fx.send(w, Fx.Kind.BURST, 0, c, Vec3.ZERO, Vec3.ZERO, 22, .5, COLORS[note], 26);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (level instanceof ServerLevel w) {
            ring(w, pos, s.getValue(NOTE));
            ShrineEntity e = ShrineEntity.near(level, pos, 24, Sites.ZEPHYRA);
            if (e != null) e.note(p, s.getValue(NOTE));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
