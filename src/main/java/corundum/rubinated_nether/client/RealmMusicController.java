package corundum.rubinated_nether.client;

import corundum.rubinated_nether.content.RNSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

public final class RealmMusicController {
    /** Off for now: the zone music logic is kept but nothing is played. */
    private static final boolean MUSIC_ENABLED = false;
    private static final float BASE_VOLUME = 1.0F;
    private static final double FADE_RATE = 0.08;
    private static final int START_GRACE = 40;
    private static final int DEFAULT = 0;
    private static final int NULL = 1;
    private static final int LEY = 2;

    private static final RealmMusicSoundInstance[] tracks = new RealmMusicSoundInstance[3];
    private static final double[] blend = new double[3];
    private static double targetNull;
    private static double targetLey;
    private static int age;

    private RealmMusicController() {
    }

    public static RealmMusicSoundInstance track(int index) {
        return tracks[index];
    }

    public static void setZones(double nullAmount, double leyAmount) {
        targetNull = Double.isNaN(nullAmount) ? 0.0 : Mth.clamp(nullAmount, 0.0, 1.0);
        targetLey = Double.isNaN(leyAmount) ? 0.0 : Mth.clamp(leyAmount, 0.0, 1.0);
    }

    public static void tick(boolean inRealm) {
        if (!MUSIC_ENABLED || !inRealm) {
            stop();
            return;
        }
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        if (tracks[DEFAULT] != null) {
            age++;
            boolean dead = false;
            for (RealmMusicSoundInstance track : tracks) {
                if (track.isStopped() || (age > START_GRACE && !manager.isActive(track))) {
                    dead = true;
                }
            }
            if (dead) {
                stop();
            }
        }
        if (tracks[DEFAULT] == null) {
            start(manager);
        }
        blend[NULL] = approach(blend[NULL], targetNull);
        blend[LEY] = approach(blend[LEY], targetLey);
        apply();
    }

    private static double approach(double current, double target) {
        double next = current + (target - current) * FADE_RATE;
        return Math.abs(target - next) < 1.0E-4 ? target : next;
    }

    private static float shape(double value) {
        float u = (float) Mth.clamp(value, 0.0, 1.0);
        return u * u * (3.0F - 2.0F * u);
    }

    private static void apply() {
        float nullWeight = shape(blend[NULL]);
        float leyWeight = shape(blend[LEY]);
        float total = nullWeight + leyWeight;
        if (total > 1.0F) {
            nullWeight /= total;
            leyWeight /= total;
        }
        float defaultWeight = Math.max(0.0F, 1.0F - nullWeight - leyWeight);
        tracks[DEFAULT].setLevel(BASE_VOLUME * defaultWeight);
        tracks[NULL].setLevel(BASE_VOLUME * nullWeight);
        tracks[LEY].setLevel(BASE_VOLUME * leyWeight);
    }

    private static void start(SoundManager manager) {
        age = 0;
        SoundEvent[] events = {RNSoundEvents.REALM_NORMAL.get(), RNSoundEvents.REALM_NULL_DISTORTED.get(), RNSoundEvents.REALM_LEY.get()};
        for (int i = 0; i < tracks.length; i++) {
            tracks[i] = new RealmMusicSoundInstance(events[i], 0.0F);
        }
        apply();
        for (RealmMusicSoundInstance track : tracks) {
            manager.play(track);
        }
    }

    public static void stop() {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (int i = 0; i < tracks.length; i++) {
            if (tracks[i] != null) {
                manager.stop(tracks[i]);
                tracks[i].end();
                tracks[i] = null;
            }
        }
        age = 0;
    }

    public static void reset() {
        stop();
        targetNull = 0.0;
        targetLey = 0.0;
        blend[NULL] = 0.0;
        blend[LEY] = 0.0;
    }
}
