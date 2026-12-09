package corundum.rubinated_nether.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

public final class RealmCompression {
    public static final double SAFE_RADIUS = 50.0;
    public static final double RAMP_LENGTH = 40.0;
    public static final double MAX_FACTOR = 16.0;
    public static final double MAX_STEP = 6.0;
    public static final double LEYLINE_SPACING = 1000.0;
    public static final double LEYLINE_WIDTH = 40.0;
    public static final double LEYLINE_MIN_HEAT = 0.5;
    public static final double LEYLINE_FULL_HEAT = 0.9;
    private static final double SMOOTHING = 0.3;
    private static volatile long[] anchors = new long[0];
    private static double applied = 1.0;

    private RealmCompression() {
    }

    public static void setAnchors(long[] positions) {
        anchors = positions;
    }

    public static long[] anchors() {
        return anchors;
    }

    public static void reset() {
        applied = 1.0;
    }

    public static double factorAt(double distance) {
        double t = Mth.clamp((distance - SAFE_RADIUS) / RAMP_LENGTH, 0.0, 1.0);
        double s = t * t * (3.0 - 2.0 * t);
        return 1.0 + (MAX_FACTOR - 1.0) * s;
    }

    private static double lineDistance(double coordinate) {
        double m = coordinate % LEYLINE_SPACING;
        if (m < 0.0) {
            m += LEYLINE_SPACING;
        }
        return Math.min(m, LEYLINE_SPACING - m);
    }

    public static double leylineDistance(double x, double z) {
        return Math.min(lineDistance(x), lineDistance(z));
    }

    public static double leylineHeat(double x, double z) {
        return Mth.clamp(1.0 - leylineDistance(x, z) / LEYLINE_WIDTH, 0.0, 1.0);
    }

    public static double leylineScale(double heat) {
        return Mth.clamp((heat - LEYLINE_MIN_HEAT) / (LEYLINE_FULL_HEAT - LEYLINE_MIN_HEAT), 0.0, 1.0);
    }

    public static double nearestDistance(double x, double y, double z) {
        long[] list = anchors;
        double best = Double.MAX_VALUE;
        for (long key : list) {
            double dx = BlockPos.getX(key) + 0.5 - x;
            double dy = BlockPos.getY(key) + 0.5 - y;
            double dz = BlockPos.getZ(key) + 0.5 - z;
            double sq = dx * dx + dy * dy + dz * dz;
            if (sq < best) {
                best = sq;
            }
        }
        return best == Double.MAX_VALUE ? -1.0 : Math.sqrt(best);
    }

    public static double nextFactor(double x, double y, double z) {
        double distance = nearestDistance(x, y, z);
        double target = distance < 0.0 ? 1.0 : factorAt(distance);
        target = 1.0 + (target - 1.0) * leylineScale(leylineHeat(x, z));
        if (target > applied) {
            applied = target;
        } else {
            applied += (target - applied) * SMOOTHING;
        }
        return applied;
    }

    public static double limited(double factor, double horizontalStep) {
        if (horizontalStep <= 1.0E-6) {
            return factor;
        }
        return Math.max(1.0, Math.min(factor, MAX_STEP / horizontalStep));
    }
}
