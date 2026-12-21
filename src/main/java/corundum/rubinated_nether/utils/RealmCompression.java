package corundum.rubinated_nether.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

public final class RealmCompression {
    public static final double SAFE_RADIUS = 64.0;
    public static final double RAMP_LENGTH = 448.0;
    public static final double MAX_FACTOR = 6.0;
    public static final double MAX_STEP = 6.0;
    public static final double LEYLINE_MIN_HEAT = 0.0;
    public static final double LEYLINE_FULL_HEAT = 0.5;
    public static final double NULL_MAX_DRAG = 2.0;
    private static final double SMOOTHING = 0.3;
    private static volatile long[] anchors = new long[0];
    private static double applied = 1.0;
    private static double effective = 1.0;

    private RealmCompression() {
    }

    public static void setAnchors(long[] positions) {
        anchors = positions;
        RealmProbe.clear();
        RealmLeylines.warmSpurs(positions);
    }

    public static long[] anchors() {
        return anchors;
    }

    public static void reset() {
        applied = 1.0;
        effective = 1.0;
    }

    public static double effective() {
        return effective;
    }

    public static void setEffective(double factor) {
        effective = factor;
    }

    public static double factorAt(double distance) {
        double t = Mth.clamp((distance - SAFE_RADIUS) / RAMP_LENGTH, 0.0, 1.0);
        return 1.0 + (MAX_FACTOR - 1.0) * t;
    }

    public static double factorFor(double distance) {
        return distance < 0.0 ? MAX_FACTOR : factorAt(distance);
    }

    public static double dragAt(double x, double y, double z) {
        double depth = RealmField.humeDepth(x, y, z, anchors);
        return 1.0 + (NULL_MAX_DRAG - 1.0) * depth * depth * (3.0 - 2.0 * depth);
    }

    public static double leylineHeat(double x, double y, double z, long[] anchors) {
        return RealmLeylines.heat(x, y, z, anchors);
    }

    public static double leylineScale(double heat) {
        return Mth.clamp((heat - LEYLINE_MIN_HEAT) / (LEYLINE_FULL_HEAT - LEYLINE_MIN_HEAT), 0.0, 1.0);
    }

    public static double nearestDistance(double x, double y, double z) {
        return nearestDistance(anchors, x, y, z);
    }

    public static double nearestDistance(long[] list, double x, double y, double z) {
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

    /** Space only compresses for someone who knows the way: guided is true while a tracking sextant is held. */
    public static double nextFactor(double x, double y, double z, boolean guided) {
        RealmProbe.Probe probe = RealmProbe.at(x, y, z, anchors);
        double distance = probe.distance();
        double target = factorFor(distance);
        target = guided ? 1.0 + (target - 1.0) * leylineScale(probe.heat()) : 1.0;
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
