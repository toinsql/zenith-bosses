package dev.toin.zenith.client;

import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.Ismare;
import dev.toin.zenith.entity.Titan;
import dev.toin.zenith.entity.ZBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Looping theme of the fight. When the fight turns, the next theme rises while the last one fades. */
final class BossMusic extends AbstractTickableSoundInstance {
    private static BossMusic playing;
    private final String key;
    private boolean fading;

    private BossMusic(SoundEvent s, String key) {
        super(s, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.key = key;
        looping = !key.equals("era");
        delay = 0;
        volume = .02F;
        relative = true;
        attenuation = Attenuation.NONE;
    }

    /** Which theme suits this moment, or an empty text for silence. */
    private static String key(ZBoss b) {
        String clip = b.animator.clip();
        if (b instanceof Titan t && t.dawn()) return "era";
        if (clip.equals("death") || clip.equals("silence")) return "";
        if (b instanceof Ismare i) return i.phase() == 1 ? "ismare" : i.phase() == 2 ? i.fury() ? "ismare_abyss" : "ismare_deluge" : "ismare_veil";
        return b.animator.rig.name;
    }

    static void tick(ZBoss boss) {
        if (playing != null && playing.isStopped()) playing = null;
        // The last song goes on after she is gone.
        if (boss == null && playing != null && playing.key.equals("era")) return;
        String want = boss == null || !ZenithConfig.music() ? "" : key(boss);
        if (playing != null && !playing.key.equals(want)) {
            playing.fading = true;
            playing = null;
        }
        if (want.isEmpty() || playing != null) return;
        Minecraft.getInstance().getMusicManager().stopPlaying();
        Minecraft.getInstance().getSoundManager().play(playing = new BossMusic(ZenithSounds.theme(want), want));
    }

    static boolean active() {
        return playing != null;
    }

    static void clear() {
        if (playing != null) playing.fading = true;
        playing = null;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        volume = fading ? volume - .012F : Math.min(.75F, volume + .02F);
        if (volume <= 0) stop();
    }
}
