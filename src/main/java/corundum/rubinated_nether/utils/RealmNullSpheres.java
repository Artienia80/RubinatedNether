package corundum.rubinated_nether.utils;

import net.minecraft.core.BlockPos;

import java.util.Arrays;

public final class RealmNullSpheres {
    public static final double CORE = 60.0;
    private static final double RAMP = RealmField.RAMP_BASE + RealmField.RAMP_SCALE * CORE;
    public static final double RADIUS = CORE + RAMP;
    private static final double LEYLINE_REACH = 1.8;
    private static volatile long[] centres = new long[0];
    private static volatile int revision;

    private RealmNullSpheres() {
    }

    public static synchronized void set(long[] positions) {
        long[] sorted = positions.clone();
        Arrays.sort(sorted);
        if (Arrays.equals(sorted, centres)) {
            return;
        }
        centres = sorted;
        revision++;
        RealmLeylines.reseed();
        RealmPath.reseed();
        RealmProbe.clear();
    }

    public static long[] centres() {
        return centres;
    }

    public static int revision() {
        return revision;
    }

    public static boolean isCentre(BlockPos pos) {
        return Arrays.binarySearch(centres, pos.asLong()) >= 0;
    }

    public static double depth(double x, double y, double z) {
        double best = 0.0;
        for (long key : centres) {
            double dx = x - BlockPos.getX(key) - 0.5;
            double dy = (y - BlockPos.getY(key) - 0.5) * RealmField.NULL_FLATTEN;
            double dz = z - BlockPos.getZ(key) - 0.5;
            double sq = dx * dx + dy * dy + dz * dz;
            if (sq >= RADIUS * RADIUS) {
                continue;
            }
            best = Math.max(best, RealmField.falloff(Math.sqrt(sq), CORE, RAMP));
        }
        return best;
    }

    static void push(double[] xs, double[] ys, double[] zs, double[] half) {
        long[] list = centres;
        if (list.length == 0) {
            return;
        }
        for (int i = 0; i < xs.length; i++) {
            for (long key : list) {
                double cx = BlockPos.getX(key) + 0.5;
                double cy = BlockPos.getY(key) + 0.5;
                double cz = BlockPos.getZ(key) + 0.5;
                double dx = xs[i] - cx;
                double dy = ys[i] - cy;
                double dz = zs[i] - cz;
                double clear = CORE + half[i] * 0.5 + 6.0;
                double reach = clear * LEYLINE_REACH;
                double sq = dx * dx + dy * dy + dz * dz;
                if (sq >= reach * reach) {
                    continue;
                }
                double d = Math.sqrt(sq);
                double t = d / reach;
                double pushed = clear + (reach - clear) * t * t * (3.0 - 2.0 * t);
                if (d < 1.0E-6) {
                    xs[i] = cx + pushed;
                } else {
                    double f = pushed / d;
                    xs[i] = cx + dx * f;
                    ys[i] = cy + dy * f;
                    zs[i] = cz + dz * f;
                }
            }
        }
    }
}
