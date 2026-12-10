package corundum.rubinated_nether.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Leylines as a "cosmic web": one jittered node per cell, joined by the relative-neighbourhood graph (always connected)
 * plus some extra Gabriel-graph loops, drawn as wavy filaments whose width follows how connected their nodes are.
 * Everything is a pure function of position, so it works for an infinite world.
 */
public final class RealmLeylines {
    public static final double CELL = 480.0;
    public static final double MIN_WIDTH = 50.0;
    public static final double MAX_WIDTH = 250.0;
    public static final double LOOP_CHANCE = 0.15;
    public static final double CURVE = 0.14;
    public static final double SEGMENT = 40.0;
    public static final double REACH = 200.0;
    private static final int RADIUS = 3;
    private static final double MAX_EDGE = 2.6 * CELL;
    private static final long SEED = 0x5DEECE66DL;
    private static final int MAX_CACHE = 4096;
    private static final Map<Long, int[][]> TOPOLOGY = new ConcurrentHashMap<>();
    private static final Map<Long, Edge[]> EDGES = new ConcurrentHashMap<>();
    private static final Edge[] NO_EDGES = new Edge[0];

    public record Sample(double heat, double away) {
    }

    private static final class Edge {
        final double[] x;
        final double[] z;
        final double[] half;
        final double minX;
        final double maxX;
        final double minZ;
        final double maxZ;

        Edge(double[] x, double[] z, double[] half) {
            this.x = x;
            this.z = z;
            this.half = half;
            double loX = Double.MAX_VALUE;
            double hiX = -Double.MAX_VALUE;
            double loZ = Double.MAX_VALUE;
            double hiZ = -Double.MAX_VALUE;
            double wide = 0.0;
            for (int i = 0; i < x.length; i++) {
                loX = Math.min(loX, x[i]);
                hiX = Math.max(hiX, x[i]);
                loZ = Math.min(loZ, z[i]);
                hiZ = Math.max(hiZ, z[i]);
                wide = Math.max(wide, half[i]);
            }
            this.minX = loX - wide;
            this.maxX = hiX + wide;
            this.minZ = loZ - wide;
            this.maxZ = hiZ + wide;
        }
    }

    private RealmLeylines() {
    }

    private static double hash(long x, long z, int salt) {
        long h = (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (SEED + (1000L + salt) * 0x165667B19E3779F9L);
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    private static double nodeX(int cx, int cz) {
        return (cx + 0.12 + 0.76 * hash(cx, cz, 1)) * CELL;
    }

    private static double nodeZ(int cx, int cz) {
        return (cz + 0.12 + 0.76 * hash(cx, cz, 2)) * CELL;
    }

    private static boolean before(int ax, int az, int bx, int bz) {
        return ax < bx || (ax == bx && az < bz);
    }

    private static double pairHash(int ax, int az, int bx, int bz, int salt) {
        return hash(ax * 9L + (bx - ax) + 4, az * 9L + (bz - az) + 4, salt);
    }

    private static int[][] topology(int cx, int cz) {
        long k = key(cx, cz);
        int[][] cached = TOPOLOGY.get(k);
        if (cached != null) {
            return cached;
        }
        int side = RADIUS * 2 + 1;
        double[] px = new double[side * side];
        double[] pz = new double[side * side];
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                px[i * side + j] = nodeX(cx + i - RADIUS, cz + j - RADIUS);
                pz[i * side + j] = nodeZ(cx + i - RADIUS, cz + j - RADIUS);
            }
        }
        int self = RADIUS * side + RADIUS;
        List<int[]> out = new ArrayList<>();
        for (int c = 0; c < px.length; c++) {
            if (c == self) {
                continue;
            }
            double d = Math.hypot(px[c] - px[self], pz[c] - pz[self]);
            if (d > MAX_EDGE) {
                continue;
            }
            double mx = (px[self] + px[c]) * 0.5;
            double mz = (pz[self] + pz[c]) * 0.5;
            boolean gabriel = true;
            boolean rng = true;
            for (int r = 0; r < px.length && gabriel; r++) {
                if (r == self || r == c) {
                    continue;
                }
                if (Math.hypot(px[r] - mx, pz[r] - mz) < d * 0.5) {
                    gabriel = false;
                } else if (Math.max(Math.hypot(px[r] - px[self], pz[r] - pz[self]), Math.hypot(px[r] - px[c], pz[r] - pz[c])) < d) {
                    rng = false;
                }
            }
            if (!gabriel) {
                continue;
            }
            int ox = c / side - RADIUS;
            int oz = c % side - RADIUS;
            boolean selfFirst = before(cx, cz, cx + ox, cz + oz);
            double loop = selfFirst ? pairHash(cx, cz, cx + ox, cz + oz, 3) : pairHash(cx + ox, cz + oz, cx, cz, 3);
            if (rng || loop < LOOP_CHANCE) {
                out.add(new int[] {cx + ox, cz + oz});
            }
        }
        int[][] result = out.toArray(new int[0][]);
        if (TOPOLOGY.size() > MAX_CACHE) {
            TOPOLOGY.clear();
        }
        TOPOLOGY.put(k, result);
        return result;
    }

    private static double mass(int cx, int cz) {
        double u1 = Math.max(hash(cx, cz, 5), 1.0E-6);
        double u2 = hash(cx, cz, 6);
        double gauss = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
        double v = Math.exp(0.45 * gauss) * (0.6 + topology(cx, cz).length);
        return Math.min(1.0, Math.max(0.0, (v - 1.2) / 5.8));
    }

    private static Edge buildEdge(int ax, int az, int bx, int bz) {
        double pax = nodeX(ax, az);
        double paz = nodeZ(ax, az);
        double pbx = nodeX(bx, bz);
        double pbz = nodeZ(bx, bz);
        double length = Math.hypot(pbx - pax, pbz - paz);
        int n = Math.max(4, (int) Math.rint(length / SEGMENT));
        double dirX = (pbx - pax) / length;
        double dirZ = (pbz - paz) / length;
        double nrmX = -dirZ;
        double nrmZ = dirX;
        double[] phase = new double[4];
        for (int k = 1; k <= 3; k++) {
            phase[k] = 2.0 * Math.PI * pairHash(ax, az, bx, bz, 10 + k);
        }
        double ma = mass(ax, az);
        double mb = mass(bx, bz);
        double mid = MIN_WIDTH + (MAX_WIDTH - MIN_WIDTH) * 0.5 * (ma + mb) * (0.35 + 0.45 * pairHash(ax, az, bx, bz, 20));
        double wa = MIN_WIDTH + (MAX_WIDTH - MIN_WIDTH) * ma;
        double wb = MIN_WIDTH + (MAX_WIDTH - MIN_WIDTH) * mb;
        double[] xs = new double[n + 1];
        double[] zs = new double[n + 1];
        double[] half = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double off = 0.0;
            for (int k = 1; k <= 3; k++) {
                off += length * CURVE / Math.pow(k, 1.6) * Math.sin(Math.PI * k * t + phase[k]);
            }
            off *= Math.pow(Math.sin(Math.PI * t), 0.35);
            xs[i] = pax + t * (pbx - pax) + off * nrmX;
            zs[i] = paz + t * (pbz - paz) + off * nrmZ;
            double width = 0.5 * (wa * (1.0 - t) + wb * t) + 0.5 * mid;
            half[i] = Math.min(MAX_WIDTH, Math.max(MIN_WIDTH, width)) * 0.5;
        }
        return new Edge(xs, zs, half);
    }

    private static Edge[] edgesOf(int cx, int cz) {
        long k = key(cx, cz);
        Edge[] cached = EDGES.get(k);
        if (cached != null) {
            return cached;
        }
        int[][] links = topology(cx, cz);
        Edge[] edges = links.length == 0 ? NO_EDGES : new Edge[links.length];
        for (int i = 0; i < links.length; i++) {
            int ox = links[i][0];
            int oz = links[i][1];
            edges[i] = before(cx, cz, ox, oz) ? buildEdge(cx, cz, ox, oz) : buildEdge(ox, oz, cx, cz);
        }
        if (EDGES.size() > MAX_CACHE) {
            EDGES.clear();
        }
        EDGES.put(k, edges);
        return edges;
    }

    /** heat: 1 on a filament's centre line, 0 at its edge. away: signed distance outside its edge (negative inside). */
    public static Sample sample(double x, double z) {
        int cx = (int) Math.floor(x / CELL);
        int cz = (int) Math.floor(z / CELL);
        double heat = 0.0;
        double away = 1.0E9;
        for (int i = -RADIUS; i <= RADIUS; i++) {
            for (int j = -RADIUS; j <= RADIUS; j++) {
                for (Edge e : edgesOf(cx + i, cz + j)) {
                    if (x < e.minX - REACH || x > e.maxX + REACH || z < e.minZ - REACH || z > e.maxZ + REACH) {
                        continue;
                    }
                    for (int s = 0; s < e.x.length - 1; s++) {
                        double sx = e.x[s + 1] - e.x[s];
                        double sz = e.z[s + 1] - e.z[s];
                        double len2 = sx * sx + sz * sz;
                        double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - e.x[s]) * sx + (z - e.z[s]) * sz) / len2));
                        double d = Math.hypot(x - (e.x[s] + t * sx), z - (e.z[s] + t * sz));
                        double h = e.half[s] * (1.0 - t) + e.half[s + 1] * t;
                        heat = Math.max(heat, Math.min(1.0, Math.max(0.0, 1.0 - d / h)));
                        away = Math.min(away, d - h);
                    }
                }
            }
        }
        return new Sample(heat, away);
    }

    public static double heat(double x, double z) {
        return sample(x, z).heat();
    }

    public static double away(double x, double z) {
        return sample(x, z).away();
    }
}
