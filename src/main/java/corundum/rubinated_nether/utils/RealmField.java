package corundum.rubinated_nether.utils;

import net.minecraft.util.Mth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RealmField {
    public static final double BREAK_DEPTH = 0.99;
    public static final double BREAK_MARGIN = 6.0;
    public static final double BREAK_MARGIN_Y = 2.0;
    public static final double NULL_FLATTEN = 2.5;
    public static final double BLOB_CELL = 260.0;
    public static final double BLOB_CHANCE = 0.5;
    public static final double CORE_MIN = 14.0;
    public static final double CORE_MAX = 120.0;
    public static final double RAMP_BASE = 36.0;
    public static final double RAMP_SCALE = 0.5;
    public static final double SHAPE_WARP = 30.0;
    private static final int PLACE_TRIES = 3;
    public static final double LEYLINE_CLEARANCE = 60.0;
    public static final double ANCHOR_CLEARANCE = 64.0;
    public static final double ANCHOR_RAMP = 30.0;

    private RealmField() {
    }

    private static double lattice(int x, int y, int z, int salt) {
        long h = (x * 0x9E3779B97F4A7C15L) ^ (y * 0xBF58476D1CE4E5B9L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (RealmSeed.mix() + salt * 0x165667B19E3779F9L);
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double noise(double x, double y, double z, int salt) {
        int ix = Mth.floor(x);
        int iy = Mth.floor(y);
        int iz = Mth.floor(z);
        double fx = smooth(x - ix);
        double fy = smooth(y - iy);
        double fz = smooth(z - iz);
        double low = Mth.lerp(fz, Mth.lerp(fx, lattice(ix, iy, iz, salt), lattice(ix + 1, iy, iz, salt)), Mth.lerp(fx, lattice(ix, iy, iz + 1, salt), lattice(ix + 1, iy, iz + 1, salt)));
        double high = Mth.lerp(fz, Mth.lerp(fx, lattice(ix, iy + 1, iz, salt), lattice(ix + 1, iy + 1, iz, salt)), Mth.lerp(fx, lattice(ix, iy + 1, iz + 1, salt), lattice(ix + 1, iy + 1, iz + 1, salt)));
        return Mth.lerp(fy, low, high);
    }

    private record Blob(double x, double y, double z, double core) {
    }

    private static final Blob NONE = new Blob(0.0, 0.0, 0.0, -1.0);
    private static final Map<Long, Blob> BLOBS = new ConcurrentHashMap<>();
    private static final int BLOB_CACHE = 20000;
    private static volatile int generation;

    /** The world seed changed: every blob placed so far is stale. */
    static void reseed() {
        generation++;
        BLOBS.clear();
    }

    // Blobs are generated core-first: each cell may hold one core sphere (radius CORE_MIN..CORE_MAX, heavily
    // biased small) and the blob is a ramp wrapped around it. The core is always full depth, so every blob can expel.
    // A core is only placed where it clears the leyline filaments; otherwise the cell makes no blob at all.
    private static Blob placeBlob(int cx, int cy, int cz) {
        if (lattice(cx, cy, cz, 10) >= BLOB_CHANCE) {
            return NONE;
        }
        double u = lattice(cx, cy, cz, 11);
        double core = CORE_MIN + (CORE_MAX - CORE_MIN) * u * u * u;
        for (int k = 0; k < PLACE_TRIES; k++) {
            double px = (cx + 0.1 + 0.8 * lattice(cx, cy, cz, 12 + 3 * k)) * BLOB_CELL;
            double py = (cy + 0.1 + 0.8 * lattice(cx, cy, cz, 13 + 3 * k)) * BLOB_CELL;
            double pz = (cz + 0.1 + 0.8 * lattice(cx, cy, cz, 14 + 3 * k)) * BLOB_CELL;
            if (RealmLeylines.away(px, py / NULL_FLATTEN, pz) >= core + SHAPE_WARP) {
                return new Blob(px, py, pz, core);
            }
        }
        return NONE;
    }

    private static Blob blobAt(int cx, int cy, int cz) {
        long key = ((long) (cx & 0x1FFFFF) << 42) | ((long) (cy & 0x1FFFFF) << 21) | (cz & 0x1FFFFF);
        Blob blob = BLOBS.get(key);
        if (blob == null) {
            blob = placeBlob(cx, cy, cz);
            if (BLOBS.size() > BLOB_CACHE) {
                BLOBS.clear();
            }
            BLOBS.put(key, blob);
        }
        return blob;
    }

    private static final class Near {
        int cx = Integer.MIN_VALUE;
        int cy;
        int cz;
        int gen = -1;
        final Blob[] blobs = new Blob[27];
    }

    private static final ThreadLocal<Near> NEAR = ThreadLocal.withInitial(Near::new);

    private static double blobDepth(Blob blob, double wx, double wy, double wz, double shape) {
        if (blob.core < 0.0) {
            return 0.0;
        }
        double dx = wx - blob.x;
        double dy = wy - blob.y;
        double dz = wz - blob.z;
        double d2 = dx * dx + dy * dy + dz * dz;
        double reach = blob.core + (RAMP_BASE + RAMP_SCALE * blob.core) * 1.3;
        if (d2 > reach * reach * (1.0 + 1.0E-9)) {
            return 0.0;
        }
        double dist = Math.sqrt(d2);
        if (dist <= blob.core) {
            return 1.0;
        }
        double ramp = (RAMP_BASE + RAMP_SCALE * blob.core) * (0.7 + 0.6 * shape);
        return smooth(Mth.clamp(1.0 - (dist - blob.core) / ramp, 0.0, 1.0));
    }

    public static double nullDepth(double x, double y, double z) {
        return nullBase(x, y, z, null);
    }

    private static double nullBase(double x, double y, double z, RealmLeylines.Sample edge) {
        double vy = y * NULL_FLATTEN;
        double ws = 1.0 / 120.0;
        double wx = x + (noise(x * ws + 31.4, vy * ws + 5.3, z * ws - 17.2, 3) - 0.5) * 2.0 * SHAPE_WARP;
        double wy = vy + (noise(x * ws + 7.7, vy * ws - 23.9, z * ws + 11.1, 5) - 0.5) * 2.0 * SHAPE_WARP;
        double wz = z + (noise(x * ws - 9.1, vy * ws + 41.3, z * ws + 52.6, 4) - 0.5) * 2.0 * SHAPE_WARP;
        double shape = noise(wx / 70.0, wy / 70.0, wz / 70.0, 2);
        int cx = Mth.floor(x / BLOB_CELL);
        int cy = Mth.floor(vy / BLOB_CELL);
        int cz = Mth.floor(z / BLOB_CELL);
        double best = 0.0;
        Near near = NEAR.get();
        int gen = generation;
        if (near.cx != cx || near.cy != cy || near.cz != cz || near.gen != gen) {
            int n = 0;
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    for (int k = -1; k <= 1; k++) {
                        near.blobs[n++] = blobAt(cx + i, cy + j, cz + k);
                    }
                }
            }
            near.cx = cx;
            near.cy = cy;
            near.cz = cz;
            near.gen = gen;
        }
        for (int n = 0; n < 27; n++) {
            best = Math.max(best, blobDepth(near.blobs[n], wx, wy, wz, shape));
        }
        if (best <= 0.0 || best >= 1.0) {
            return best;
        }
        double away = edge == null ? RealmLeylines.away(x, y, z) : edge.away();
        return best * smooth(Mth.clamp(away / LEYLINE_CLEARANCE, 0.0, 1.0));
    }

    public static double nullDepth(double x, double y, double z, long[] anchors) {
        return clearSpurs(nullDepth(x, y, z), x, y, z, anchors);
    }

    public static double depthFrom(double base, double x, double y, double z, long[] anchors) {
        if (base <= 0.0) {
            return 0.0;
        }
        RealmProbe.Probe probe = RealmProbe.compute(x, y, z, anchors);
        double value = (probe.heat() - clearSpursWith(base, probe.spur())) * anchorMask(probe.distance());
        return Math.max(0.0, -value);
    }

    private static double clearSpurs(double base, double x, double y, double z, long[] anchors) {
        if (base <= 0.0 || anchors == null || anchors.length == 0) {
            return base;
        }
        double away = RealmLeylines.spurSample(x, y, z, anchors).away();
        return base * smooth(Mth.clamp(away / LEYLINE_CLEARANCE, 0.0, 1.0));
    }

    private static double clearSpursWith(double base, RealmLeylines.Sample spur) {
        if (base <= 0.0 || spur == null) {
            return base;
        }
        return base * smooth(Mth.clamp(spur.away() / LEYLINE_CLEARANCE, 0.0, 1.0));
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

    public static double value(double x, double y, double z, long[] anchors) {
        return valueFrom(RealmProbe.compute(x, y, z, anchors), x, y, z);
    }

    private static double valueFrom(RealmProbe.Probe probe, double x, double y, double z) {
        double nullDepth = clearSpursWith(nullBase(x, y, z, probe.edge()), probe.spur());
        return (probe.heat() - nullDepth) * anchorMask(probe.distance());
    }

    public static double depth(double x, double y, double z, long[] anchors) {
        return Math.max(0.0, -value(x, y, z, anchors));
    }

    public static double coreDepth(double x, double y, double z, long[] anchors) {
        RealmProbe.Probe probe = RealmProbe.at(x, y, z, anchors);
        double deepest = Math.max(0.0, -valueFrom(probe, x, y, z));
        if (deepest <= 0.0) {
            return 0.0;
        }
        deepest = Math.min(deepest, depth(x + BREAK_MARGIN, y, z, anchors));
        deepest = Math.min(deepest, depth(x - BREAK_MARGIN, y, z, anchors));
        deepest = Math.min(deepest, depth(x, y, z + BREAK_MARGIN, anchors));
        deepest = Math.min(deepest, depth(x, y, z - BREAK_MARGIN, anchors));
        deepest = Math.min(deepest, depth(x, y + BREAK_MARGIN_Y, z, anchors));
        return Math.min(deepest, depth(x, y - BREAK_MARGIN_Y, z, anchors));
    }
}
