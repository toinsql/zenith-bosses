package dev.toin.zenith.entity;

import dev.toin.zenith.Zenith;
import dev.toin.zenith.ZenithRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Development only: runs every attack of every boss on a dedicated server, against an iron golem. */
@EventBusSubscriber(modid = Zenith.ID)
final class QaServer {
    private static final boolean ON = Boolean.getBoolean("zenith.qa.server");
    private static int t, clip;
    private static ZBoss boss;
    private static IronGolem golem;
    private static List<String> left = List.copyOf(ZenithRegistry.BOSSES.keySet());

    private QaServer() {}

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (!ON) return;
        ServerLevel w = e.getServer().overworld();
        BlockPos o = w.getSharedSpawnPos();
        if (t++ == 0) {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w.setChunkForced(new ChunkPos(o).x + x, new ChunkPos(o).z + z, true);
        }
        if (t < 60) return;
        if (boss == null) {
            if (left.isEmpty()) {
                if (!QaRules.run(w, Vec3.atBottomCenterOf(o))) return;
                Zenith.LOGGER.info("[QA] PASS dedicated server");
                e.getServer().halt(false);
                return;
            }
            String n = left.getFirst();
            left = left.subList(1, left.size());
            Vec3 p = Vec3.atBottomCenterOf(o);
            boss = dev.toin.zenith.ZenithCommands.summon(w, ZenithRegistry.boss(n), p, 0, 12);
            golem = EntityType.IRON_GOLEM.create(w);
            golem.moveTo(p.x, p.y + 2, p.z);
            golem.setInvulnerable(true);
            w.addFreshEntity(golem);
            clip = 0;
            Zenith.LOGGER.info("[QA] {} on the dedicated server", n);
        }
        boss.setTarget(golem);
        if (t % 25 != 0) return;
        if (clip >= boss.animator.rig.clips.length) {
            boss.discard();
            golem.discard();
            boss = null;
            return;
        }
        String c = boss.animator.rig.clips[clip++].name;
        if (!c.equals("death")) boss.forceAttack(c);
    }
}
