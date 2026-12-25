package corundum.rubinated_nether.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class RealmMusicSoundInstance extends AbstractTickableSoundInstance {
    public RealmMusicSoundInstance(SoundEvent sound, float volume) {
        this(sound, SoundSource.MUSIC, volume);
    }

    public RealmMusicSoundInstance(SoundEvent sound, SoundSource source, float volume) {
        super(sound, source, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.volume = volume;
        this.pitch = 1.0F;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.x = 0.0;
        this.y = 0.0;
        this.z = 0.0;
    }

    public void setLevel(float volume) {
        this.volume = volume;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return true;
    }

    @Override
    public void tick() {
    }

    public void end() {
        stop();
    }
}
