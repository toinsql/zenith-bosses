package dev.toin.zenith.shrine;

import dev.toin.zenith.ZenithRegistry;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.ZBolt;
import dev.toin.zenith.net.Fx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A harpoon on a swivel. It flies where the player looks and winds itself back after a while. */
public class HarpoonBlock extends Block {
    public static final BooleanProperty LOADED = BooleanProperty.create("loaded");
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 15, 14);

    public HarpoonBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(LOADED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LOADED);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (level instanceof ServerLevel w) {
            if (!s.getValue(LOADED)) {
                p.displayClientMessage(Component.translatable("block.zenith.harpoon.empty").withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }
            Vec3 d = p.getLookAngle(), from = Vec3.atCenterOf(pos).add(0, .5, 0).add(d.scale(.9));
            ZBolt b = new ZBolt(ZenithRegistry.BOLT.get(), w);
            b.setup(p, ZBolt.HARPOON, null, 14);
            b.setPos(from);
            b.setDeltaMovement(d.scale(2.6));
            w.addFreshEntity(b);
            Fx.send(w, Fx.Kind.BURST, 0, from, Vec3.ZERO, Vec3.ZERO, 14, .6, 0xfff0c0, 16);
            w.playSound(null, pos, ZenithSounds.CLANG.get(), SoundSource.BLOCKS, 2, .8F);
            w.setBlock(pos, s.setValue(LOADED, false), Block.UPDATE_ALL);
            w.scheduleTick(pos, this, 180);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState s, ServerLevel w, BlockPos pos, RandomSource r) {
        if (!s.getValue(LOADED)) {
            w.setBlock(pos, s.setValue(LOADED, true), Block.UPDATE_ALL);
            w.playSound(null, pos, ZenithSounds.CLANG.get(), SoundSource.BLOCKS, 1, 1.6F);
        }
    }
}
