package corundum.rubinated_nether.utils;

import net.minecraft.util.Mth;

/** How much of the null and leyline loops to hear. Both start fading in well before the zone itself. */
public final class RealmAmbienceZones {
    public static final int INTERVAL = 5;
    private static final double NULL_FULL = 0.5;
    private static final double[] NULL_REACH = {24.0, 48.0};
    private static final double[] NULL_LEVEL = {0.6, 0.3};
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final double LEY_OUTSIDE = 56.0;
    private static final double LEY_INSIDE = 24.0;

    private RealmAmbienceZones() {
    }

    public static double nullAmount(double x, double y, double z) {
        double amount = nullAt(x, y, z);
        for (int ring = 0; ring < NULL_REACH.length; ring++) {
            double level = NULL_LEVEL[ring];
            for (int[] side : SIDES) {
                if (amount >= level) {
                    break;
                }
                double reach = NULL_REACH[ring];
                amount = Math.max(amount, level * nullAt(x + side[0] * reach, y + side[1] * reach, z + side[2] * reach));
            }
        }
        return amount;
    }

    private static double nullAt(double x, double y, double z) {
        double value = RealmField.value(x, y, z, RealmCompression.anchors());
        if (Double.isNaN(value) || value >= 0.0) {
            return 0.0;
        }
        return Mth.clamp(-value / NULL_FULL, 0.0, 1.0);
    }

    public static double leyAmount(double x, double y, double z) {
        RealmProbe.Probe probe = RealmProbe.at(x, y, z, RealmCompression.anchors());
        // Signed distance to the nearest leyline's edge, negative inside.
        double away = probe.edge().away();
        if (probe.spur() != null) {
            away = Math.min(away, probe.spur().away());
        }
        double u = Mth.clamp((LEY_OUTSIDE - away) / (LEY_OUTSIDE + LEY_INSIDE), 0.0, 1.0);
        return u * u * (3.0 - 2.0 * u) * RealmField.anchorMask(probe.distance());
    }
}
