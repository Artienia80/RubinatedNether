package corundum.rubinated_nether.utils;

import net.minecraft.util.Mth;

public final class RealmDrift {
    private RealmDrift() {
    }

    private static double lattice(long i, long a, long b, long c, int salt) {
        long h = (i * 0x9E3779B97F4A7C15L) ^ (a * 0xC2B2AE3D27D4EB4FL) ^ (b * 0xBF58476D1CE4E5B9L) ^ (c * 0x94D049BB133111EBL) ^ (RealmSeed.mix() + (3000L + salt) * 0x165667B19E3779F9L);
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    public static double signed(double t, long a, long b, long c, int salt) {
        long i = (long) Math.floor(t);
        double f = t - i;
        double u = f * f * (3.0 - 2.0 * f);
        return 2.0 * Mth.lerp(u, lattice(i, a, b, c, salt), lattice(i + 1, a, b, c, salt)) - 1.0;
    }
}
