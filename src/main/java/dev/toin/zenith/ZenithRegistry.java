package dev.toin.zenith;

import dev.toin.zenith.entity.Heliarch;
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
import dev.toin.zenith.entity.ZBolt;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.entity.ZProp;
import dev.toin.zenith.entity.Zephyra;
import dev.toin.zenith.item.EclipseBlade;
import dev.toin.zenith.item.HelioStaff;
import dev.toin.zenith.item.Relic;
import dev.toin.zenith.item.SigilItem;
import dev.toin.zenith.item.TitanFist;
import dev.toin.zenith.item.ZenithCompass;
import dev.toin.zenith.shrine.DrownedBellBlock;
import dev.toin.zenith.shrine.HarpoonBlock;
import dev.toin.zenith.shrine.ShrineBlock;
import dev.toin.zenith.shrine.ShrineEntity;
import dev.toin.zenith.shrine.SiteStructure;
import dev.toin.zenith.shrine.SunMirrorBlock;
import dev.toin.zenith.shrine.WindChimeBlock;
import dev.toin.zenith.shrine.XMarkBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ZenithRegistry {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Zenith.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Zenith.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Zenith.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Zenith.ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Zenith.ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Zenith.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Zenith.ID);
    /** Every boss by name, in the order of their shrines. */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends ZBoss>>> BOSSES = new LinkedHashMap<>();

    public static final DeferredHolder<EntityType<?>, EntityType<Vesper>> VESPER = boss("vesper", Vesper::new, 1.7F, 4.8F, 4.3F, 12);
    public static final DeferredHolder<EntityType<?>, EntityType<Heliarch>> HELIARCH = boss("heliarch", Heliarch::new, 3, 12, 10, 14);
    public static final DeferredHolder<EntityType<?>, EntityType<Orogath>> OROGATH = boss("orogath", Orogath::new, 12, 48, 45, 16);
    public static final DeferredHolder<EntityType<?>, EntityType<Maravel>> MARAVEL = boss("maravel", Maravel::new, 7, 16, 14, 16);
    public static final DeferredHolder<EntityType<?>, EntityType<Ignaroth>> IGNAROTH = boss("ignaroth", Ignaroth::new, 5, 9, 8, 14);
    public static final DeferredHolder<EntityType<?>, EntityType<Zephyra>> ZEPHYRA = boss("zephyra", Zephyra::new, 2.2F, 6, 5.4F, 14);
    public static final DeferredHolder<EntityType<?>, EntityType<Sylvaris>> SYLVARIS = boss("sylvaris", Sylvaris::new, 3.4F, 11, 9, 14);
    public static final DeferredHolder<EntityType<?>, EntityType<Noctavar>> NOCTAVAR = boss("noctavar", Noctavar::new, 1.3F, 4.7F, 4.3F, 12);
    public static final DeferredHolder<EntityType<?>, EntityType<Kronvael>> KRONVAEL = boss("kronvael", Kronvael::new, 3.2F, 10.4F, 8.6F, 14);
    public static final DeferredHolder<EntityType<?>, EntityType<Mordrake>> MORDRAKE = boss("mordrake", Mordrake::new, 1.6F, 5, 4.4F, 14);
    public static final DeferredHolder<EntityType<?>, EntityType<Ismare>> ISMARE = boss("ismare", Ismare::new, 1.8F, 8, 7.2F, 16);
    public static final DeferredHolder<EntityType<?>, EntityType<Titan>> TITAN = boss("titan", Titan::new, 1, 2, 1, 16);
    public static final DeferredHolder<EntityType<?>, EntityType<ZBolt>> BOLT = ENTITIES.register("bolt",
            () -> EntityType.Builder.<ZBolt>of(ZBolt::new, MobCategory.MISC).sized(.7F, .7F).fireImmune().clientTrackingRange(10).updateInterval(1).build("zenith:bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<ZProp>> PROP = ENTITIES.register("prop",
            () -> EntityType.Builder.<ZProp>of(ZProp::new, MobCategory.MISC).sized(2.6F, 6.6F).fireImmune().clientTrackingRange(16).updateInterval(1).build("zenith:prop"));
    public static final DeferredHolder<EntityType<?>, EntityType<Minion>> CREW = ENTITIES.register("crew",
            () -> EntityType.Builder.<Minion>of((t, l) -> new Minion(t, l, 0), MobCategory.MONSTER).sized(.8F, 2.2F).eyeHeight(1.9F).fireImmune().clientTrackingRange(10).build("zenith:crew"));
    public static final DeferredHolder<EntityType<?>, EntityType<Minion>> FALLEN = ENTITIES.register("fallen",
            () -> EntityType.Builder.<Minion>of((t, l) -> new Minion(t, l, 1), MobCategory.MONSTER).sized(.8F, 2.4F).eyeHeight(2).fireImmune().clientTrackingRange(10).build("zenith:fallen"));

    public static final DeferredHolder<EntityType<?>, EntityType<Minion>> ECHO = ENTITIES.register("echo",
            () -> EntityType.Builder.<Minion>of((t, l) -> new Minion(t, l, 2), MobCategory.MONSTER).sized(1.1F, 3.6F).eyeHeight(3.2F).fireImmune().clientTrackingRange(10).build("zenith:echo"));

    public static final DeferredBlock<ShrineBlock> SHRINE = block("shrine", ShrineBlock::new, stone().strength(-1, 3600000).lightLevel(s -> 9));
    public static final DeferredBlock<SunMirrorBlock> SUN_MIRROR = block("sun_mirror", SunMirrorBlock::new, stone().strength(-1, 3600000).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<WindChimeBlock> WIND_CHIME = block("wind_chime", WindChimeBlock::new, stone().strength(-1, 3600000).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 7));
    public static final DeferredBlock<DrownedBellBlock> DROWNED_BELL = block("drowned_bell", DrownedBellBlock::new, stone().strength(-1, 3600000).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<HarpoonBlock> HARPOON = block("harpoon", HarpoonBlock::new, stone().strength(-1, 3600000).sound(SoundType.ANVIL).noOcclusion());
    public static final DeferredBlock<XMarkBlock> X_MARK = block("x_mark", XMarkBlock::new, stone().strength(-1, 3600000).sound(SoundType.SAND).noCollission());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShrineEntity>> SHRINE_ENTITY = BLOCK_ENTITIES.register("shrine", () -> BlockEntityType.Builder.of(ShrineEntity::new, SHRINE.get()).build(null));
    public static final DeferredHolder<StructureType<?>, StructureType<SiteStructure>> SITE_TYPE = STRUCTURES.register("site", () -> () -> SiteStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SITE_PIECE = PIECES.register("site", () -> (StructurePieceType.ContextlessType) SiteStructure.Piece::new);

    public static final Map<String, DeferredItem<SigilItem>> SIGILS = new LinkedHashMap<>();

    static {
        sigil("vesper", 9);
        sigil("heliarch", 14);
        sigil("orogath", 34);
        sigil("maravel", 22);
        sigil("ignaroth", 14);
        sigil("zephyra", 14);
        sigil("sylvaris", 16);
        sigil("noctavar", 9);
        sigil("kronvael", 14);
        sigil("mordrake", 9);
        sigil("ismare", 18);
    }

    public static final DeferredItem<ZenithCompass> COMPASS = ITEMS.register("zenith_compass", () -> new ZenithCompass(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<EclipseBlade> ECLIPSE_BLADE = ITEMS.register("eclipse_blade",
            () -> new EclipseBlade(epic().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.5F))));
    public static final DeferredItem<HelioStaff> HELIO_STAFF = ITEMS.register("helio_staff", () -> new HelioStaff(epic().durability(900)));
    public static final DeferredItem<TitanFist> TITAN_FIST = ITEMS.register("titan_fist",
            () -> new TitanFist(epic().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -3.2F))));
    public static final DeferredItem<Relic> TIDE_HORN = relic("tide_horn", Relic.Power.TIDE, epic().stacksTo(1));
    public static final DeferredItem<Relic> EMBER_HAMMER = relic("ember_hammer", Relic.Power.EMBER, epic().stacksTo(1).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 9, -3.3F)));
    public static final DeferredItem<Relic> STORM_PLUME = relic("storm_plume", Relic.Power.STORM, epic().stacksTo(1));
    public static final DeferredItem<Relic> BLOOM_HEART = relic("bloom_heart", Relic.Power.BLOOM, epic().stacksTo(1));
    public static final DeferredItem<Relic> MIRROR_RAPIER = relic("mirror_rapier", Relic.Power.MIRROR, epic().stacksTo(1).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 3, -1.9F)));
    public static final DeferredItem<Relic> LAST_HOUR = relic("last_hour", Relic.Power.HOUR, epic().stacksTo(1));
    public static final DeferredItem<Relic> CAPTAIN_LANTERN = relic("captain_lantern", Relic.Power.BROADSIDE, epic().stacksTo(1));
    public static final DeferredItem<Relic> FLOOD_SCEPTER = relic("flood_scepter", Relic.Power.FLOOD, epic().stacksTo(1).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 7, -2.6F)));

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.zenith")).icon(() -> ECLIPSE_BLADE.toStack()).displayItems((p, out) -> {
            out.accept(COMPASS);
            SIGILS.values().forEach(out::accept);
            for (var i : new DeferredItem<?>[] {ECLIPSE_BLADE, HELIO_STAFF, TITAN_FIST, TIDE_HORN, EMBER_HAMMER, STORM_PLUME, BLOOM_HEART, MIRROR_RAPIER, LAST_HOUR, CAPTAIN_LANTERN, FLOOD_SCEPTER}) out.accept(i);
            for (var b : new DeferredBlock<?>[] {SHRINE, SUN_MIRROR, WIND_CHIME, DROWNED_BELL, HARPOON, X_MARK}) out.accept(b);
        }).build());
    }

    private ZenithRegistry() {}

    private static <T extends ZBoss> DeferredHolder<EntityType<?>, EntityType<T>> boss(String name, EntityType.EntityFactory<T> f, float w, float h, float eye, int range) {
        DeferredHolder<EntityType<?>, EntityType<T>> d = ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).eyeHeight(eye).fireImmune().clientTrackingRange(range).updateInterval(1).build("zenith:" + name));
        BOSSES.put(name, d);
        return d;
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Function<BlockBehaviour.Properties, T> f, BlockBehaviour.Properties p) {
        DeferredBlock<T> b = BLOCKS.registerBlock(name, f, p);
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties().rarity(Rarity.EPIC)));
        return b;
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }

    private static Item.Properties epic() {
        return new Item.Properties().rarity(Rarity.EPIC).fireResistant();
    }

    private static DeferredItem<Relic> relic(String name, Relic.Power p, Item.Properties q) {
        return ITEMS.register(name, () -> new Relic(p, q));
    }

    private static void sigil(String name, double ahead) {
        SIGILS.put(name, ITEMS.register(name + "_sigil", () -> new SigilItem(BOSSES.get(name), ahead, epic().stacksTo(16))));
    }

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static EntityType<? extends ZBoss> boss(String n) {
        var h = BOSSES.get(n);
        return h == null ? null : h.get();
    }
}
