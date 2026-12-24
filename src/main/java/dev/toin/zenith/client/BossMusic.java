package dev.toin.zenith.client;

import dev.toin.zenith.ZenithConfig;
import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.entity.ZBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Looping theme that fades with the fight. */
final class BossMusic extends AbstractTickableSoundInstance {
    private static BossMusic playing;
    private final Class<?> owner;
    private boolean fading;

    private BossMusic(SoundEvent s, Class<?> owner) {
        super(s, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.owner = owner;
        looping = true;
        delay = 0;
        volume = .02F;
        relative = true;
        attenuation = Attenuation.NONE;
    }

    static void tick(ZBoss boss) {
        if (playing != null && (boss == null || playing.owner != boss.getClass() || !ZenithConfig.music() || boss.animator.clip().equals("death"))) {
            playing.fading = true;
            if (playing.isStopped()) playing = null;
            return;
        }
        if (playing != null && playing.isStopped()) playing = null;
        if (boss == null || playing != null || !ZenithConfig.music() || boss.animator.clip().equals("death")) return;
        Minecraft.getInstance().getMusicManager().stopPlaying();
        SoundEvent s = ZenithSounds.theme(boss.animator.rig.name);
        Minecraft.getInstance().getSoundManager().play(playing = new BossMusic(s, boss.getClass()));
    }

    static boolean active() {
        return playing != null;
    }

    static void clear() {
        if (playing != null) playing.stop();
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
