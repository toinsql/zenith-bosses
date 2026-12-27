package dev.toin.zenith;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ZenithConfig {
    public static final ModConfigSpec COMMON, CLIENT;
    private static final ModConfigSpec.DoubleValue HEALTH, DAMAGE, PARTY;
    private static final ModConfigSpec.IntValue COOLDOWN;
    private static final ModConfigSpec.DoubleValue SHAKE, BLOOM, FLASH;
    private static final ModConfigSpec.BooleanValue SKY, BAR, MUSIC, DODGE, SHARE;

    static {
        var b = new ModConfigSpec.Builder();
        HEALTH = b.comment("Multiplies the health of every Zenith boss").defineInRange("bossHealth", 1.0, .1, 20);
        DAMAGE = b.comment("Multiplies the damage of every Zenith boss").defineInRange("bossDamage", 1.0, 0, 20);
        DODGE = b.comment("Allows the dodge step near a Zenith boss. It is always off with Fighting Arts installed, which brings its own dash").define("dodge", true);
        PARTY = b.comment("Extra health of a boss for each player beyond the first").defineInRange("healthPerExtraPlayer", .55, 0, 5);
        SHARE = b.comment("Every player who fought gets a share of the loot").define("shareLoot", true);
        COOLDOWN = b.comment("Minutes until a defeated boss can be awakened again at the same place").defineInRange("shrineCooldown", 60, 0, 100000);
        COMMON = b.build();
        b = new ModConfigSpec.Builder();
        SHAKE = b.comment("Camera shake strength").defineInRange("cameraShake", 1.0, 0, 2);
        BLOOM = b.comment("Glow strength. 0 turns the glow pass off").defineInRange("bloom", 1.0, 0, 2);
        FLASH = b.comment("Screen flash strength. Lower it if you are sensitive to flashes").defineInRange("flashes", 1.0, 0, 1);
        SKY = b.comment("Draws the sky of each fight").define("bossSky", true);
        BAR = b.comment("Draws the boss bar of this mod").define("bossBar", true);
        MUSIC = b.comment("Plays the theme of each boss").define("music", true);
        CLIENT = b.build();
    }

    private ZenithConfig() {}

    private static double get(ModConfigSpec s, ModConfigSpec.DoubleValue v) {
        return s.isLoaded() ? v.get() : v.getDefault();
    }

    private static boolean get(ModConfigSpec s, ModConfigSpec.BooleanValue v) {
        return s.isLoaded() ? v.get() : v.getDefault();
    }

    public static float health() { return (float) get(COMMON, HEALTH); }
    public static float damage() { return (float) get(COMMON, DAMAGE); }
    public static float party() { return (float) get(COMMON, PARTY); }
    public static boolean shareLoot() { return get(COMMON, SHARE); }
    public static int cooldown() { return COMMON.isLoaded() ? COOLDOWN.get() : COOLDOWN.getDefault(); }
    /** Fighting Arts brings its own dash, so the step of this mod and its key leave when both are installed. */
    public static boolean hasDodge() { return !ModList.get().isLoaded("fightingarts"); }
    public static boolean dodge() { return hasDodge() && get(COMMON, DODGE); }
    public static float shake() { return (float) get(CLIENT, SHAKE); }
    public static float bloom() { return (float) get(CLIENT, BLOOM); }
    public static float flash() { return (float) get(CLIENT, FLASH); }
    public static boolean sky() { return get(CLIENT, SKY); }
    public static boolean bar() { return get(CLIENT, BAR); }
    public static boolean music() { return get(CLIENT, MUSIC); }
}
