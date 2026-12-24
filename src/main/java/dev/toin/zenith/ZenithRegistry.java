package dev.toin.zenith;

import dev.toin.zenith.entity.Heliarch;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.Vesper;
import dev.toin.zenith.entity.ZBolt;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.item.EclipseBlade;
import dev.toin.zenith.item.HelioStaff;
import dev.toin.zenith.item.SigilItem;
import dev.toin.zenith.item.TitanFist;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ZenithRegistry {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Zenith.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Zenith.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Zenith.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Vesper>> VESPER = ENTITIES.register("vesper",
            () -> EntityType.Builder.of(Vesper::new, MobCategory.MONSTER).sized(1.7F, 4.8F).eyeHeight(4.3F).fireImmune().clientTrackingRange(12).updateInterval(1).build("zenith:vesper"));
    public static final DeferredHolder<EntityType<?>, EntityType<Heliarch>> HELIARCH = ENTITIES.register("heliarch",
            () -> EntityType.Builder.of(Heliarch::new, MobCategory.MONSTER).sized(3, 12).eyeHeight(10).fireImmune().clientTrackingRange(14).updateInterval(1).build("zenith:heliarch"));
    public static final DeferredHolder<EntityType<?>, EntityType<Orogath>> OROGATH = ENTITIES.register("orogath",
            () -> EntityType.Builder.of(Orogath::new, MobCategory.MONSTER).sized(12, 48).eyeHeight(45).fireImmune().clientTrackingRange(16).updateInterval(1).build("zenith:orogath"));
    public static final DeferredHolder<EntityType<?>, EntityType<ZBolt>> BOLT = ENTITIES.register("bolt",
            () -> EntityType.Builder.<ZBolt>of(ZBolt::new, MobCategory.MISC).sized(.7F, .7F).fireImmune().clientTrackingRange(10).updateInterval(1).build("zenith:bolt"));

    public static final DeferredItem<SigilItem> VESPER_SIGIL = ITEMS.register("vesper_sigil", () -> new SigilItem(VESPER, 9, sigil()));
    public static final DeferredItem<SigilItem> HELIARCH_SIGIL = ITEMS.register("heliarch_sigil", () -> new SigilItem(HELIARCH, 14, sigil()));
    public static final DeferredItem<SigilItem> OROGATH_SIGIL = ITEMS.register("orogath_sigil", () -> new SigilItem(OROGATH, 34, sigil()));
    public static final DeferredItem<EclipseBlade> ECLIPSE_BLADE = ITEMS.register("eclipse_blade",
            () -> new EclipseBlade(new Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.5F))));
    public static final DeferredItem<HelioStaff> HELIO_STAFF = ITEMS.register("helio_staff", () -> new HelioStaff(new Item.Properties().rarity(Rarity.EPIC).fireResistant().durability(900)));
    public static final DeferredItem<TitanFist> TITAN_FIST = ITEMS.register("titan_fist",
            () -> new TitanFist(new Item.Properties().rarity(Rarity.EPIC).fireResistant().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -3.2F))));

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.zenith")).icon(() -> ECLIPSE_BLADE.toStack()).displayItems((p, out) -> {
            out.accept(VESPER_SIGIL);
            out.accept(HELIARCH_SIGIL);
            out.accept(OROGATH_SIGIL);
            out.accept(ECLIPSE_BLADE);
            out.accept(HELIO_STAFF);
            out.accept(TITAN_FIST);
        }).build());
    }

    private ZenithRegistry() {}

    private static Item.Properties sigil() {
        return new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant();
    }

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static EntityType<? extends ZBoss> boss(String n) {
        return switch (n) {
            case "vesper" -> VESPER.get();
            case "heliarch" -> HELIARCH.get();
            case "orogath" -> OROGATH.get();
            default -> null;
        };
    }
}
