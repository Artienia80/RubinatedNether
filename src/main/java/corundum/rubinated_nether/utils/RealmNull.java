package corundum.rubinated_nether.utils;

import net.minecraft.util.Mth;

public final class RealmNull {
    private static final double SMOOTHING = 0.35;
    private static final int LINGER_TICKS = 30;
    private static double previous;
    private static double current;
    private static double target;
    private static boolean latched;
    private static int linger;

    private RealmNull() {
    }

    public static void tick(double x, double y, double z) {
        previous = current;
        target = RealmField.coreDepth(x, y, z, RealmCompression.anchors());
        current += (target - current) * SMOOTHING;
    }

    public static void reset() {
        previous = 0.0;
        current = 0.0;
        target = 0.0;
        latched = false;
        linger = 0;
    }

    public static void latch() {
        latched = true;
    }

    public static boolean fadeOut() {
        if (!latched) {
            reset();
            return false;
        }
        if (linger == 0) {
            linger = LINGER_TICKS;
        }
        previous = 1.0;
        current = 1.0;
        linger--;
        if (linger <= 0) {
            reset();
            return true;
        }
        return false;
    }

    public static boolean isLatched() {
        return latched;
    }

    public static boolean broken() {
        return target >= RealmField.BREAK_DEPTH;
    }

    public static double current() {
        return current;
    }

    public static float depth(float partialTick) {
        return (float) Mth.lerp(partialTick, previous, current);
    }
}
