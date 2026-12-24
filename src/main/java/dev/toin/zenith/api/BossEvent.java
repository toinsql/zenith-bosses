package dev.toin.zenith.api;

import dev.toin.zenith.entity.ZBoss;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Posted on the server's game bus at the turning points of a fight, so that another mod can add its own cutscenes,
 * titles or world changes. The boss is always loaded and in its level when this arrives.
 */
public class BossEvent extends Event {
    public enum Moment {
        AWAKEN, PHASE, LEAVE, DEFEATED,
        /** Phase 1: she rises and the four echoes appear; then she falls. */
        WINGS, WINGS_FALLEN,
        /** Phase 2: the shield of seals, broken in time or not, and the fury of the abyss. */
        SEALS, SEALS_BROKEN, SEALS_LOST, FURY,
        /** Phase 3: the dragon in chains, and the dragon set free. */
        CHAINS, DRAGON_FREE,
        /** Phase 4: the falling star, destroyed or not, and the open heart. */
        STAR, STAR_BROKEN, STAR_LOST, HEART,
        /** The last touch: she stops fighting; she comes back if somebody was missing; or the new era begins. */
        LAST_TOUCH, LAST_TOUCH_LOST, NEW_ERA
    }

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

    /** Everyone who has struck her so far. */
    public java.util.Set<java.util.UUID> fighters() {
        return boss.fighters();
    }

    public static void post(ZBoss boss, Moment moment) {
        if (!boss.level().isClientSide && !boss.isCopy()) NeoForge.EVENT_BUS.post(new BossEvent(boss, moment));
    }
}
