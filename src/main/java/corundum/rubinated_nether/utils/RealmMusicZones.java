package corundum.rubinated_nether.utils;

import net.minecraft.util.Mth;

public final class RealmMusicZones {
    public static final int INTERVAL = 5;
    public static final double NULL_FULL = 0.5;

    private RealmMusicZones() {
    }

    public static double nullAmount(double x, double y, double z) {
        double value = RealmField.value(x, y, z, RealmCompression.anchors());
        if (Double.isNaN(value) || value >= 0.0) {
            return 0.0;
        }
        return Mth.clamp(-value / NULL_FULL, 0.0, 1.0);
    }

    public static double leyAmount(double x, double y, double z) {
        RealmProbe.Probe probe = RealmProbe.at(x, y, z, RealmCompression.anchors());
        double heat = probe.heat();
        if (Double.isNaN(heat)) {
            return 0.0;
        }
        return RealmCompression.leylineScale(heat) * RealmField.anchorMask(probe.distance());
    }
}
