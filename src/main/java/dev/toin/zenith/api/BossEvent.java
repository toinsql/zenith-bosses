package dev.toin.zenith.api;

import dev.toin.zenith.entity.ZBoss;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Posted on the server's game bus at the turning points of a fight, so that another mod can add its own cutscenes,
 * titles or world changes. The boss is always loaded and in its level when this arrives.
 */
public class BossEvent extends Event {
    public enum Moment { AWAKEN, PHASE, LEAVE, DEFEATED }

    public final ZBoss boss;
    public final Moment moment;

    public BossEvent(ZBoss boss, Moment moment) {
        this.boss = boss;
        this.moment = moment;
    }

    /** Phase that the boss is in now. 1 to 4 for the goddess, 1 or 2 for the others. */
    public int phase() {
        return boss.phase();
    }

    public static void post(ZBoss boss, Moment moment) {
        if (!boss.level().isClientSide && !boss.isCopy()) NeoForge.EVENT_BUS.post(new BossEvent(boss, moment));
    }
}
