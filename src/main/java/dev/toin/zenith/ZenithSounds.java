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
            MUSIC_VESPER = of("music_vesper"), MUSIC_HELIARCH = of("music_heliarch"), MUSIC_OROGATH = of("music_orogath");

    private ZenithSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> of(String n) {
        return SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Zenith.id(n)));
    }
}
