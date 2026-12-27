package dev.toin.zenith;

import com.mojang.logging.LogUtils;
import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Host;
import dev.toin.zenith.entity.Ignaroth;
import dev.toin.zenith.entity.Ismare;
import dev.toin.zenith.entity.Kronvael;
import dev.toin.zenith.entity.Maravel;
import dev.toin.zenith.entity.Minion;
import dev.toin.zenith.entity.Mordrake;
import dev.toin.zenith.entity.Noctavar;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.Sylvaris;
import dev.toin.zenith.entity.Titan;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.entity.Zephyra;
import dev.toin.zenith.net.Caption;
import dev.toin.zenith.net.DodgePayload;
import dev.toin.zenith.net.Fx;
import dev.toin.zenith.item.Relic;
import dev.toin.zenith.trial.Trial;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

@Mod(Zenith.ID)
public final class Zenith {
    public static final String ID = "zenith";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final int DODGE_TICKS = 9, DODGE_COOLDOWN = 17;
    private static final Map<UUID, Long> DODGING = new ConcurrentHashMap<>();

    public Zenith(IEventBus bus, ModContainer mod) {
        ZenithRegistry.register(bus);
        ZenithSounds.SOUNDS.register(bus);
        mod.registerConfig(ModConfig.Type.COMMON, ZenithConfig.COMMON);
        mod.registerConfig(ModConfig.Type.CLIENT, ZenithConfig.CLIENT);
        bus.addListener(Zenith::attributes);
        bus.addListener(Zenith::payloads);
        NeoForge.EVENT_BUS.addListener(Zenith::incoming);
        NeoForge.EVENT_BUS.addListener(Zenith::fall);
        NeoForge.EVENT_BUS.addListener(ZenithCommands::register);
        NeoForge.EVENT_BUS.addListener(ZenithCommands::tick);
        NeoForge.EVENT_BUS.addListener(Trial::tick);
        NeoForge.EVENT_BUS.addListener(Trial::changed);
        NeoForge.EVENT_BUS.addListener(Relic::remember);
        NeoForge.EVENT_BUS.addListener(Zenith::destroy);
        NeoForge.EVENT_BUS.addListener(Host::drops);
        NeoForge.EVENT_BUS.addListener(Host::experience);
        NeoForge.EVENT_BUS.addListener(Host::grief);
        NeoForge.EVENT_BUS.addListener(Host::fell);
        NeoForge.EVENT_BUS.addListener(Host::struck);
        NeoForge.EVENT_BUS.addListener(Host::mend);
        NeoForge.EVENT_BUS.addListener(Host::joined);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> dev.toin.zenith.entity.Orogath.LOADED.removeIf(o -> !o.level().isClientSide));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void attributes(EntityAttributeCreationEvent e) {
        e.put(ZenithRegistry.VESPER.get(), Vesper.attributes().build());
        e.put(ZenithRegistry.HELIARCH.get(), Heliarch.attributes().build());
        e.put(ZenithRegistry.OROGATH.get(), Orogath.attributes().build());
        e.put(ZenithRegistry.MARAVEL.get(), Maravel.attributes().build());
        e.put(ZenithRegistry.IGNAROTH.get(), Ignaroth.attributes().build());
        e.put(ZenithRegistry.ZEPHYRA.get(), Zephyra.attributes().build());
        e.put(ZenithRegistry.SYLVARIS.get(), Sylvaris.attributes().build());
        e.put(ZenithRegistry.NOCTAVAR.get(), Noctavar.attributes().build());
        e.put(ZenithRegistry.KRONVAEL.get(), Kronvael.attributes().build());
        e.put(ZenithRegistry.MORDRAKE.get(), Mordrake.attributes().build());
        e.put(ZenithRegistry.ISMARE.get(), Ismare.attributes().build());
        e.put(ZenithRegistry.TITAN.get(), Titan.attributes().build());
        e.put(ZenithRegistry.CREW.get(), Minion.attributes().build());
        e.put(ZenithRegistry.FALLEN.get(), Minion.attributes().build());
        e.put(ZenithRegistry.ECHO.get(), Minion.attributes().build());
    }

    private static void payloads(RegisterPayloadHandlersEvent e) {
        e.registrar("2").playToClient(Fx.TYPE, Fx.CODEC, (fx, c) -> c.enqueueWork(() -> Fx.handler.accept(fx)))
                .playToClient(Caption.TYPE, Caption.CODEC, (x, c) -> c.enqueueWork(() -> Caption.handler.accept(x)))
                .playToServer(DodgePayload.TYPE, DodgePayload.CODEC, (d, c) -> c.enqueueWork(() -> dodge((ServerPlayer) c.player())));
    }

    /** The nearest living boss, or null. */
    public static ZBoss bossNear(Level level, Vec3 p, double range) {
        ZBoss best = null;
        double d = range * range;
        for (ZBoss b : level.getEntitiesOfClass(ZBoss.class, new net.minecraft.world.phys.AABB(p, p).inflate(range))) {
            double q = b.distanceToSqr(p);
            if (q < d) {
                d = q;
                best = b;
            }
        }
        return best;
    }

    private static void dodge(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long last = DODGING.get(p.getUUID());
        if (!ZenithConfig.dodge() || Styles.fighting(p) || last != null && now - last < DODGE_COOLDOWN - 2 || bossNear(p.level(), p.position(), 128) == null) return;
        DODGING.put(p.getUUID(), now);
        p.causeFoodExhaustion(.25F);
        Fx.send(p.serverLevel(), Fx.Kind.AFTERIMAGE, p.getId(), p.position(), Vec3.ZERO, Vec3.ZERO, 0, 0, 0xbfd8ff, 12);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ZenithSounds.DODGE.get(), p.getSoundSource(), .8F, 1);
    }

    private static boolean ally(net.minecraft.world.entity.Entity e) {
        return e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon && e.getTags().contains(Ismare.ALLY);
    }

    /** The dragon that serves the goddess leaves the arena whole. */
    private static void destroy(net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent e) {
        if (ally(e.getEntity())) e.setCanceled(true);
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        var by = e.getSource().getEntity();
        // She does not strike those who came for her, and the freed dragon is on the side of the players.
        if (Host.of(e.getEntity()) && (by instanceof ZBoss || Host.of(by)) || by != null && by.getTags().contains(Ismare.FREE) || e.getEntity().getTags().contains(Ismare.FREE) || e.getEntity().getTags().contains(Ismare.BOUND)) {
            e.setCanceled(true);
            return;
        }
        if (ally(e.getEntity()) && e.getSource().getEntity() instanceof Player) {
            if (bossNear(e.getEntity().level(), new Vec3(0, Trial.FLOOR, 0), 200) instanceof Ismare i) i.share(e.getAmount());
            return;
        }
        if (!(e.getEntity() instanceof Player p) || !(e.getSource().getEntity() instanceof ZBoss)) return;
        Long t = DODGING.get(p.getUUID());
        if (t != null && !Styles.fighting(p) && p.level().getGameTime() - t <= DODGE_TICKS) e.setCanceled(true);
    }

    /** Falling off the colossus hurts, but it is part of the climb and should not end the fight by itself. */
    private static void fall(LivingFallEvent e) {
        if (e.getDistance() > 18 && e.getEntity() instanceof Player p && bossNear(p.level(), p.position(), 90) instanceof Orogath) e.setDistance(18);
    }
}
