package corundum.rubinated_nether.utils;

public final class RealmProbe {
    public record Probe(double x, double y, double z, long[] anchors, double distance, RealmLeylines.Sample edge, RealmLeylines.Sample spur, double heat, long bucket) {
    }

    private static volatile Probe last;

    private RealmProbe() {
    }

    public static Probe compute(double x, double y, double z, long[] anchors) {
        double distance = RealmCompression.nearestDistance(anchors, x, y, z);
        RealmLeylines.Sample edge = RealmLeylines.sampleNear(x, y, z, RealmField.LEYLINE_CLEARANCE);
        if (anchors == null || anchors.length == 0) {
            return new Probe(x, y, z, anchors, distance, edge, null, edge.heat(), RealmClock.bucket());
        }
        RealmLeylines.Sample spur = RealmLeylines.spurSampleNear(x, y, z, anchors, RealmField.LEYLINE_CLEARANCE);
        return new Probe(x, y, z, anchors, distance, edge, spur, Math.max(edge.heat(), spur.heat()), RealmClock.bucket());
    }

    public static Probe at(double x, double y, double z, long[] anchors) {
        Probe cached = last;
        if (cached != null && cached.anchors == anchors && cached.bucket == RealmClock.bucket() && cached.x == x && cached.y == y && cached.z == z) {
            return cached;
        }
        Probe fresh = compute(x, y, z, anchors);
        last = fresh;
        return fresh;
    }

    public static void clear() {
        last = null;
    }
}
