package corundum.rubinated_nether.utils;

import net.minecraft.util.Mth;

public final class RealmField {
    public static final double BREAK_DEPTH = 0.99;
    public static final double NULL_SCALE = 420.0;
    public static final double NULL_DETAIL_SCALE = 150.0;
    public static final double NULL_WARP = 160.0;
    public static final double NULL_EDGE = 0.65;
    public static final double NULL_CORE = 0.77;
    public static final double LEYLINE_CLEARANCE = 60.0;
    public static final double ANCHOR_CLEARANCE = 50.0;
    public static final double ANCHOR_RAMP = 30.0;
    private static final long SEED = 0x5DEECE66DL;

    private RealmField() {
    }

    private static double lattice(int x, int z, int salt) {
        long h = (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (SEED + salt * 0x165667B19E3779F9L);
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double noise(double x, double z, int salt) {
        int ix = Mth.floor(x);
        int iz = Mth.floor(z);
        double fx = smooth(x - ix);
        double fz = smooth(z - iz);
        double a = lattice(ix, iz, salt);
        double b = lattice(ix + 1, iz, salt);
        double c = lattice(ix, iz + 1, salt);
        double d = lattice(ix + 1, iz + 1, salt);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    public static double nullDepth(double x, double z) {
        double warpScale = 1.7 / NULL_SCALE;
        double wx = x + (noise(x * warpScale + 31.4, z * warpScale - 17.2, 3) - 0.5) * 2.0 * NULL_WARP;
        double wz = z + (noise(x * warpScale - 9.1, z * warpScale + 52.6, 4) - 0.5) * 2.0 * NULL_WARP;
        double n = noise(wx / NULL_SCALE, wz / NULL_SCALE, 1) * 0.7 + noise(wx / NULL_DETAIL_SCALE, wz / NULL_DETAIL_SCALE, 2) * 0.3;
        double depth = smooth(Mth.clamp((n - NULL_EDGE) / (NULL_CORE - NULL_EDGE), 0.0, 1.0));
        if (depth <= 0.0) {
            return 0.0;
        }
        double away = RealmCompression.leylineDistance(x, z) - RealmCompression.LEYLINE_WIDTH;
        return depth * smooth(Mth.clamp(away / LEYLINE_CLEARANCE, 0.0, 1.0));
    }

    public static double anchorMask(double anchorDistance) {
        if (anchorDistance < 0.0) {
            return 1.0;
        }
        return smooth(Mth.clamp((anchorDistance - ANCHOR_CLEARANCE) / ANCHOR_RAMP, 0.0, 1.0));
    }

    public static double anchorInfluence(double anchorDistance) {
        return 1.0 - anchorMask(anchorDistance);
    }

    public static double value(double x, double z) {
        return RealmCompression.leylineHeat(x, z) - nullDepth(x, z);
    }

    public static double value(double x, double z, double anchorDistance) {
        return (RealmCompression.leylineHeat(x, z) - nullDepth(x, z)) * anchorMask(anchorDistance);
    }

    public static double depth(double x, double z, double anchorDistance) {
        return Math.max(0.0, -value(x, z, anchorDistance));
    }
}
