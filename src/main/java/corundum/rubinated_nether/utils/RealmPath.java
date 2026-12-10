package corundum.rubinated_nether.utils;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

public final class RealmPath {
    private static final AtomicInteger REQUEST = new AtomicInteger();
    private static volatile List<double[]> points;
    private static volatile int version;
    private static volatile BlockPos target;

    private RealmPath() {
    }

    public static List<double[]> points() {
        return points;
    }

    public static int version() {
        return version;
    }

    public static BlockPos target() {
        return target;
    }

    public static void clear() {
        if (target == null && points == null) {
            return;
        }
        REQUEST.incrementAndGet();
        target = null;
        points = null;
        version++;
    }

    public static double[] ahead(double x, double z, double distance) {
        List<double[]> list = points;
        if (list == null || list.isEmpty()) {
            return null;
        }
        int bestSegment = 0;
        double bestT = 0.0;
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 1 < list.size(); i++) {
            double[] p = list.get(i);
            double[] q = list.get(i + 1);
            double sx = q[0] - p[0];
            double sz = q[1] - p[1];
            double len2 = sx * sx + sz * sz;
            double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - p[0]) * sx + (z - p[1]) * sz) / len2));
            double d = Math.hypot(x - (p[0] + t * sx), z - (p[1] + t * sz));
            if (d < best) {
                best = d;
                bestSegment = i;
                bestT = t;
            }
        }
        if (list.size() == 1) {
            return new double[] {list.get(0)[0], list.get(0)[1], 0.0, 1.0};
        }
        double left = distance;
        int i = bestSegment;
        double t = bestT;
        while (i + 1 < list.size()) {
            double[] p = list.get(i);
            double[] q = list.get(i + 1);
            double length = Math.hypot(q[0] - p[0], q[1] - p[1]);
            double remaining = length * (1.0 - t);
            if (remaining >= left && length > 0.0) {
                double u = t + left / length;
                return new double[] {p[0] + (q[0] - p[0]) * u, p[1] + (q[1] - p[1]) * u, best, 0.0};
            }
            left -= remaining;
            i++;
            t = 0.0;
        }
        double[] last = list.get(list.size() - 1);
        return new double[] {last[0], last[1], best, 1.0};
    }

    public static void compute(double x, double y, double z, BlockPos target) {
        int request = REQUEST.incrementAndGet();
        RealmPath.target = target.immutable();
        long[] anchors = RealmCompression.anchors();
        long anchor = target.asLong();
        double tx = target.getX() + 0.5;
        double tz = target.getZ() + 0.5;
        CompletableFuture.supplyAsync(() -> RealmLeylines.route(x, z, tx, tz, anchor, (px, pz) -> {
            double distance = RealmCompression.nearestDistance(anchors, px, y, pz);
            return distance < 0.0 ? 1.0 : RealmCompression.factorAt(distance);
        }, (px, pz) -> RealmField.nullDepth(px, y, pz, anchors)), Util.backgroundExecutor()).thenAccept(result -> {
            if (REQUEST.get() == request) {
                points = List.copyOf(result);
                version++;
            }
        });
    }
}
