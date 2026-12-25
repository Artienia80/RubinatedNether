package corundum.rubinated_nether.client;

import corundum.rubinated_nether.content.RNSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

/** The realm's always-on loop, faded like a vanilla biome ambience. */
public final class RealmAmbienceController {
    private static final int FADE_TICKS = 40;
    private static final int START_GRACE = 40;

    private static RealmMusicSoundInstance loop;
    private static int fade;
    private static int age;

    private RealmAmbienceController() {
    }

    public static RealmMusicSoundInstance loop() {
        return loop;
    }

    public static void tick(boolean inRealm) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        if (loop != null && (loop.isStopped() || (++age > START_GRACE && !manager.isActive(loop)))) {
            stop();
        }
        fade = inRealm ? Math.min(FADE_TICKS, fade + 1) : Math.max(0, fade - 1);
        if (fade == 0) {
            stop();
            return;
        }
        float volume = fade / (float) FADE_TICKS;
        if (loop == null) {
            loop = new RealmMusicSoundInstance(RNSoundEvents.REALM_AMBIENCE.get(), SoundSource.AMBIENT, volume);
            age = 0;
            manager.play(loop);
        }
        loop.setLevel(volume);
    }

    public static void stop() {
        if (loop != null) {
            Minecraft.getInstance().getSoundManager().stop(loop);
            loop.end();
            loop = null;
        }
        age = 0;
    }
}
