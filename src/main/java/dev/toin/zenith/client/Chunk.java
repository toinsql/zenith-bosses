package dev.toin.zenith.client;

import dev.toin.zenith.net.Fx;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A piece of the floor in the air. It exists on this client only, and the floor stays whole. */
final class Chunk extends FallingBlockEntity {
    private static int next = -4_000_000, alive;

    private Chunk(ClientLevel l) {
        super(EntityType.FALLING_BLOCK, l);
        noPhysics = true;
    }

    static void burst(Fx f) {
        ClientLevel l = Minecraft.getInstance().level;
        var r = Sparks.RND;
        if (l == null) return;
        for (int i = 0; i < f.q() && alive < 190; i++) {
            double q = r.nextDouble() * Math.TAU, d = f.p() * Math.sqrt(r.nextDouble());
            Vec3 p = f.a().add(Math.cos(q) * d, .6, Math.sin(q) * d);
            BlockPos.MutableBlockPos m = BlockPos.containing(p).mutable();
            BlockState s = l.getBlockState(m);
            for (int k = 0; k < 4 && !s.isSolidRender(l, m); k++) s = l.getBlockState(m.move(0, -1, 0));
            if (!s.isSolidRender(l, m) || s.getRenderShape() != RenderShape.MODEL) continue;
            Chunk c = new Chunk(l);
            Vec3 v = new Vec3(Math.cos(q) * .10, .30 + r.nextDouble() * .42 + Math.min(.2, f.p() * .012), Math.sin(q) * .10);
            c.recreateFromPacket(new ClientboundAddEntityPacket(next--, new UUID(r.nextLong(), r.nextLong()), m.getX() + .5, m.getY() + .1, m.getZ() + .5, 0, 0, EntityType.FALLING_BLOCK, Block.getId(s), v, 0));
            c.setDeltaMovement(v);
            l.addEntity(c);
            alive++;
        }
    }

    static void clear() {
        alive = 0;
    }

    @Override
    public void tick() {
        Vec3 v = getDeltaMovement();
        setPos(position().add(v));
        setDeltaMovement(v.x * .98, (v.y - .055) * .98, v.z * .98);
        if (tickCount++ > 60 || getY() < getStartPos().getY() - .95) discard();
    }

    @Override
    public void onClientRemoval() {
        alive = Math.max(0, alive - 1);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }
}
