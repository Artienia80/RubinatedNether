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
    private static volatile int finished;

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

    /** True while the latest route request is still being worked out. */
    public static boolean busy() {
        return target != null && finished != REQUEST.get();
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

    static void reseed() {
        clear();
        costs = null;
        lastAhead = null;
    }

    private record Ahead(List<double[]> list, double x, double y, double z, double distance, double[] result) {
    }

    private static volatile Ahead lastAhead;

    public static double[] ahead(double x, double y, double z, double distance) {
        List<double[]> list = points;
        if (list == null || list.isEmpty()) {
            return null;
        }
        Ahead held = lastAhead;
        if (held != null && held.list == list && held.x == x && held.y == y && held.z == z && held.distance == distance) {
            return held.result;
        }
        double[] result = computeAhead(list, x, y, z, distance);
        lastAhead = new Ahead(list, x, y, z, distance, result);
        return result;
    }

    private static double[] computeAhead(List<double[]> list, double x, double y, double z, double distance) {
        int bestSegment = 0;
        double bestT = 0.0;
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 1 < list.size(); i++) {
            double[] p = list.get(i);
            double[] q = list.get(i + 1);
            double sx = q[0] - p[0];
            double sy = q[1] - p[1];
            double sz = q[2] - p[2];
            double len2 = sx * sx + sy * sy + sz * sz;
            double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - p[0]) * sx + (y - p[1]) * sy + (z - p[2]) * sz) / len2));
            double dx = x - (p[0] + t * sx);
            double dy = y - (p[1] + t * sy);
            double dz = z - (p[2] + t * sz);
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < best) {
                best = d;
                bestSegment = i;
                bestT = t;
            }
        }
        if (list.size() == 1) {
            return new double[] {list.get(0)[0], list.get(0)[1], list.get(0)[2], 0.0, 1.0};
        }
        double left = distance;
        int i = bestSegment;
        double t = bestT;
        while (i + 1 < list.size()) {
            double[] p = list.get(i);
            double[] q = list.get(i + 1);
            double dx = q[0] - p[0];
            double dy = q[1] - p[1];
            double dz = q[2] - p[2];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double remaining = length * (1.0 - t);
            if (remaining >= left && length > 0.0) {
                double u = t + left / length;
                return new double[] {p[0] + dx * u, p[1] + dy * u, p[2] + dz * u, best, 0.0};
            }
            left -= remaining;
            i++;
            t = 0.0;
        }
        double[] last = list.get(list.size() - 1);
        return new double[] {last[0], last[1], last[2], best, 1.0};
    }

    private record Costs(long[] anchors, RealmLeylines.EdgeCosts costs) {
    }

    private static volatile Costs costs;

    private static double speedAt(long[] anchors, double px, double py, double pz) {
        double distance = RealmCompression.nearestDistance(anchors, px, py, pz);
        return RealmCompression.factorFor(distance);
    }

    private static RealmLeylines.EdgeCosts costsFor(long[] anchors) {
        Costs held = costs;
        if (held != null && held.anchors == anchors) {
            return held.costs;
        }
        RealmLeylines.EdgeCosts fresh = new RealmLeylines.EdgeCosts((px, py, pz) -> speedAt(anchors, px, py, pz));
        costs = new Costs(anchors, fresh);
        return fresh;
    }

    public static void compute(double x, double y, double z, BlockPos target) {
        int request = REQUEST.incrementAndGet();
        RealmPath.target = target.immutable();
        long[] anchors = RealmCompression.anchors();
        long anchor = target.asLong();
        double tx = target.getX() + 0.5;
        double ty = target.getY() + 0.5;
        double tz = target.getZ() + 0.5;
        RealmLeylines.EdgeCosts edgeCosts = costsFor(anchors);
        CompletableFuture.supplyAsync(() -> RealmLeylines.route(x, y, z, tx, ty, tz, anchor, (px, py, pz) -> speedAt(anchors, px, py, pz), (px, py, pz) -> RealmField.nullDepth(px, py, pz, anchors), () -> REQUEST.get() != request, edgeCosts), Util.backgroundExecutor()).whenComplete((result, failure) -> {
            if (REQUEST.get() == request) {
                if (failure == null) {
                    points = List.copyOf(result);
                    version++;
                }
                finished = request;
            }
        });
    }
}
