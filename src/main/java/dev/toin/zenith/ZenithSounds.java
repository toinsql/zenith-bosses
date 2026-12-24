package dev.toin.zenith;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ZenithSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Zenith.ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> STAGGER = of("stagger"), FELLED = of("felled"), SLASH = of("slash"), CHARGE = of("charge"),
            BLACK_HOLE = of("black_hole"), IMPLODE = of("implode"), IMPACT = of("impact"), CUT = of("cut"), MOON = of("moon"), BEAM = of("beam"), PILLAR = of("pillar"),
            CLANG = of("clang"), SHATTER = of("shatter"), RUMBLE = of("rumble"), FOOTSTEP = of("footstep"), DODGE = of("dodge"),
            VESPER_VOICE = of("vesper_voice"), HELIARCH_VOICE = of("heliarch_voice"), OROGATH_VOICE = of("orogath_voice"),
            THUNDER = of("thunder"), WAVE = of("wave"), SPLASH = of("splash"), BELL = of("bell"), CHIME = of("chime"), GLASS = of("glass"), TICK = of("tick"), CANNON = of("cannon"), FIRE = of("fire"), HISS = of("hiss"), VINE = of("vine"), GUST = of("gust"), RIFT = of("rift"), HEART = of("heart"),
            MARAVEL_VOICE = of("maravel_voice"), IGNAROTH_VOICE = of("ignaroth_voice"), ZEPHYRA_VOICE = of("zephyra_voice"), SYLVARIS_VOICE = of("sylvaris_voice"), NOCTAVAR_VOICE = of("noctavar_voice"), KRONVAEL_VOICE = of("kronvael_voice"), MORDRAKE_VOICE = of("mordrake_voice"), ISMARE_VOICE = of("ismare_voice"),
            MUSIC_MARAVEL = of("music_maravel"), MUSIC_IGNAROTH = of("music_ignaroth"), MUSIC_ZEPHYRA = of("music_zephyra"), MUSIC_SYLVARIS = of("music_sylvaris"), MUSIC_NOCTAVAR = of("music_noctavar"), MUSIC_KRONVAEL = of("music_kronvael"), MUSIC_MORDRAKE = of("music_mordrake"), MUSIC_ISMARE = of("music_ismare"), MUSIC_COSMOS = of("music_cosmos"), MUSIC_DELUGE = of("music_deluge"), MUSIC_ABYSS = of("music_abyss"), MUSIC_VEIL = of("music_veil"), MUSIC_ERA = of("music_era"),
            MUSIC_VESPER = of("music_vesper"), MUSIC_HELIARCH = of("music_heliarch"), MUSIC_OROGATH = of("music_orogath");

    private ZenithSounds() {}

    /** Theme of a fight, by the name of the body that is fighting. */
    public static SoundEvent theme(String n) {
        return (switch (n) {
            case "vesper" -> MUSIC_VESPER;
            case "heliarch" -> MUSIC_HELIARCH;
            case "orogath" -> MUSIC_OROGATH;
            case "maravel" -> MUSIC_MARAVEL;
            case "ignaroth" -> MUSIC_IGNAROTH;
            case "zephyra" -> MUSIC_ZEPHYRA;
            case "sylvaris" -> MUSIC_SYLVARIS;
            case "noctavar" -> MUSIC_NOCTAVAR;
            case "kronvael" -> MUSIC_KRONVAEL;
            case "mordrake" -> MUSIC_MORDRAKE;
            case "ismare" -> MUSIC_ISMARE;
            case "ismare_deluge" -> MUSIC_DELUGE;
            case "ismare_abyss" -> MUSIC_ABYSS;
            case "ismare_veil" -> MUSIC_VEIL;
            case "era" -> MUSIC_ERA;
            default -> MUSIC_COSMOS;
        }).get();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> of(String n) {
        return SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Zenith.id(n)));
    }
}
