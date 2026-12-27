package corundum.rubinated_nether.client;

import corundum.rubinated_nether.content.RNSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

/** The realm's three loops (expanse, null, leyline), always in step and crossfaded by where you are. */
public final class RealmAmbienceController {
    public static final int EXPANSE = 0;
    public static final int NULL = 1;
    public static final int LEY = 2;
    private static final int FADE_TICKS = 40;
    private static final int START_GRACE = 40;
    /** Share of the remaining distance covered each tick; lower is slower. */
    private static final double BLEND_RATE = 0.025;

    private static final RealmAmbienceSoundInstance[] loops = new RealmAmbienceSoundInstance[3];
    private static double targetNull;
    private static double targetLey;
    private static double blendNull;
    private static double blendLey;
    private static int fade;
    private static int age;

    private RealmAmbienceController() {
    }

    public static RealmAmbienceSoundInstance loop(int index) {
        return loops[index];
    }

    public static void setZones(double nullAmount, double leyAmount) {
        targetNull = Double.isNaN(nullAmount) ? 0.0 : Mth.clamp(nullAmount, 0.0, 1.0);
        targetLey = Double.isNaN(leyAmount) ? 0.0 : Mth.clamp(leyAmount, 0.0, 1.0);
    }

    public static void tick(boolean inRealm) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        if (loops[EXPANSE] != null) {
            age++;
            for (RealmAmbienceSoundInstance loop : loops) {
                if (loop.isStopped() || (age > START_GRACE && !manager.isActive(loop))) {
                    stop();
                    break;
                }
            }
        }
        fade = inRealm ? Math.min(FADE_TICKS, fade + 1) : Math.max(0, fade - 1);
        if (fade == 0) {
            reset();
            return;
        }
        if (inRealm) {
            blendNull += (targetNull - blendNull) * BLEND_RATE;
            blendLey += (targetLey - blendLey) * BLEND_RATE;
        }
        if (loops[EXPANSE] == null) {
            SoundEvent[] events = {RNSoundEvents.REALM_LOOP_EXP.get(), RNSoundEvents.REALM_LOOP_NULL.get(), RNSoundEvents.REALM_LOOP_LEY.get()};
            for (int i = 0; i < loops.length; i++) {
                loops[i] = new RealmAmbienceSoundInstance(events[i]);
            }
            apply();
            for (RealmAmbienceSoundInstance loop : loops) {
                manager.play(loop);
            }
            age = 0;
        }
        apply();
    }

    private static void apply() {
        double nullWeight = blendNull;
        double leyWeight = blendLey;
        double total = nullWeight + leyWeight;
        if (total > 1.0) {
            nullWeight /= total;
            leyWeight /= total;
        }
        double expanseWeight = Math.max(0.0, 1.0 - nullWeight - leyWeight);
        float master = fade / (float) FADE_TICKS;
        // Equal-power crossfade, so the overall loudness holds steady mid-blend.
        loops[EXPANSE].setLevel(master * (float) Math.sqrt(expanseWeight));
        loops[NULL].setLevel(master * (float) Math.sqrt(nullWeight));
        loops[LEY].setLevel(master * (float) Math.sqrt(leyWeight));
    }

    private static void stop() {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (int i = 0; i < loops.length; i++) {
            if (loops[i] != null) {
                manager.stop(loops[i]);
                loops[i].end();
                loops[i] = null;
            }
        }
        age = 0;
    }

    public static void reset() {
        stop();
        fade = 0;
        targetNull = 0.0;
        targetLey = 0.0;
        blendNull = 0.0;
        blendLey = 0.0;
    }
}
