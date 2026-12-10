package corundum.rubinated_nether.utils;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleBinaryOperator;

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
    public static final double SPUR_WIDTH = 80.0;
    public static final double SPUR_CURVE = 0.08;
    private static final Map<Long, Edge[]> SPURS = new ConcurrentHashMap<>();
    private static final Map<Long, Edge[]> LOCAL = new ConcurrentHashMap<>();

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
        double[] acc = {0.0, 1.0E9};
        for (Edge e : localEdges(cx, cz)) {
            accumulate(e, x, z, acc);
        }
        return new Sample(acc[0], acc[1]);
    }

    private static Edge[] localEdges(int cx, int cz) {
        long k = key(cx, cz);
        Edge[] cached = LOCAL.get(k);
        if (cached != null) {
            return cached;
        }
        double loX = cx * CELL - REACH;
        double hiX = (cx + 1) * CELL + REACH;
        double loZ = cz * CELL - REACH;
        double hiZ = (cz + 1) * CELL + REACH;
        List<Edge> out = new ArrayList<>();
        for (int i = -RADIUS; i <= RADIUS; i++) {
            for (int j = -RADIUS; j <= RADIUS; j++) {
                int ox = cx + i;
                int oz = cz + j;
                int[][] links = topology(ox, oz);
                Edge[] edges = edgesOf(ox, oz);
                for (int n = 0; n < edges.length; n++) {
                    if (!before(ox, oz, links[n][0], links[n][1])) {
                        continue;
                    }
                    Edge e = edges[n];
                    if (e.maxX < loX || e.minX > hiX || e.maxZ < loZ || e.minZ > hiZ) {
                        continue;
                    }
                    out.add(e);
                }
            }
        }
        Edge[] result = out.toArray(new Edge[0]);
        if (LOCAL.size() > MAX_CACHE) {
            LOCAL.clear();
        }
        LOCAL.put(k, result);
        return result;
    }

    public static Sample spurSample(double x, double z, long[] anchors) {
        double[] acc = {0.0, 1.0E9};
        if (anchors != null) {
            for (long anchor : anchors) {
                for (Edge e : spurOf(anchor)) {
                    accumulate(e, x, z, acc);
                }
            }
        }
        return new Sample(acc[0], acc[1]);
    }

    public static Sample sample(double x, double z, long[] anchors) {
        Sample base = sample(x, z);
        if (anchors == null || anchors.length == 0) {
            return base;
        }
        Sample spur = spurSample(x, z, anchors);
        return new Sample(Math.max(base.heat(), spur.heat()), Math.min(base.away(), spur.away()));
    }

    private static void accumulate(Edge e, double x, double z, double[] acc) {
        if (x < e.minX - REACH || x > e.maxX + REACH || z < e.minZ - REACH || z > e.maxZ + REACH) {
            return;
        }
        for (int s = 0; s < e.x.length - 1; s++) {
            double sx = e.x[s + 1] - e.x[s];
            double sz = e.z[s + 1] - e.z[s];
            double len2 = sx * sx + sz * sz;
            double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - e.x[s]) * sx + (z - e.z[s]) * sz) / len2));
            double ex = x - (e.x[s] + t * sx);
            double ez = z - (e.z[s] + t * sz);
            double h = e.half[s] * (1.0 - t) + e.half[s + 1] * t;
            double reach = Math.max(h, acc[1] + h);
            double d2 = ex * ex + ez * ez;
            if (d2 >= reach * reach) {
                continue;
            }
            double d = Math.sqrt(d2);
            acc[0] = Math.max(acc[0], Math.min(1.0, Math.max(0.0, 1.0 - d / h)));
            acc[1] = Math.min(acc[1], d - h);
        }
    }

    private static Edge[] spurOf(long anchor) {
        Edge[] cached = SPURS.get(anchor);
        if (cached != null) {
            return cached;
        }
        Edge[] built = buildSpur(anchor);
        if (SPURS.size() > MAX_CACHE) {
            SPURS.clear();
        }
        SPURS.put(anchor, built);
        return built;
    }

    private record Attach(int cx, int cz, int index, int segment, double t, double x, double z, double away) {
    }

    private static Attach nearestAttach(double ax, double az) {
        int cx = (int) Math.floor(ax / CELL);
        int cz = (int) Math.floor(az / CELL);
        Attach best = null;
        for (int i = -RADIUS; i <= RADIUS; i++) {
            for (int j = -RADIUS; j <= RADIUS; j++) {
                Edge[] edges = edgesOf(cx + i, cz + j);
                for (int k = 0; k < edges.length; k++) {
                    Edge e = edges[k];
                    for (int s = 0; s < e.x.length - 1; s++) {
                        double sx = e.x[s + 1] - e.x[s];
                        double sz = e.z[s + 1] - e.z[s];
                        double len2 = sx * sx + sz * sz;
                        double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((ax - e.x[s]) * sx + (az - e.z[s]) * sz) / len2));
                        double px = e.x[s] + t * sx;
                        double pz = e.z[s] + t * sz;
                        double away = Math.hypot(ax - px, az - pz) - (e.half[s] * (1.0 - t) + e.half[s + 1] * t);
                        if (best == null || away < best.away()) {
                            best = new Attach(cx + i, cz + j, k, s, t, px, pz, away);
                        }
                    }
                }
            }
        }
        return best;
    }

    private static Edge[] buildSpur(long anchor) {
        double ax = BlockPos.getX(anchor) + 0.5;
        double az = BlockPos.getZ(anchor) + 0.5;
        Attach attach = nearestAttach(ax, az);
        if (attach == null || attach.away() <= 0.0) {
            return NO_EDGES;
        }
        double tx = attach.x();
        double tz = attach.z();
        double length = Math.hypot(tx - ax, tz - az);
        int n = Math.max(4, (int) Math.rint(length / SEGMENT));
        double nrmX = -(tz - az) / length;
        double nrmZ = (tx - ax) / length;
        long hx = BlockPos.getX(anchor);
        long hz = BlockPos.getZ(anchor);
        double[] phase = new double[4];
        for (int k = 1; k <= 3; k++) {
            phase[k] = 2.0 * Math.PI * hash(hx, hz, 30 + k);
        }
        double[] xs = new double[n + 1];
        double[] zs = new double[n + 1];
        double[] half = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double off = 0.0;
            for (int k = 1; k <= 3; k++) {
                off += length * SPUR_CURVE / Math.pow(k, 1.6) * Math.sin(Math.PI * k * t + phase[k]);
            }
            off *= Math.pow(Math.sin(Math.PI * t), 0.35);
            xs[i] = ax + t * (tx - ax) + off * nrmX;
            zs[i] = az + t * (tz - az) + off * nrmZ;
            half[i] = SPUR_WIDTH * 0.5;
        }
        return new Edge[] {new Edge(xs, zs, half)};
    }

    public static double heat(double x, double z) {
        return sample(x, z).heat();
    }

    private static final int ROUTE_MARGIN = 4;
    private static final long START = Long.MIN_VALUE;

    private static int keyX(long k) {
        return (int) (k >> 32);
    }

    private static int keyZ(long k) {
        return (int) k;
    }

    private static int edgeIndex(int cx, int cz, int ox, int oz) {
        int[][] links = topology(cx, cz);
        for (int i = 0; i < links.length; i++) {
            if (links[i][0] == ox && links[i][1] == oz) {
                return i;
            }
        }
        return -1;
    }

    private static long[] ends(Attach a) {
        int[] other = topology(a.cx(), a.cz())[a.index()];
        boolean selfFirst = before(a.cx(), a.cz(), other[0], other[1]);
        long self = key(a.cx(), a.cz());
        long far = key(other[0], other[1]);
        return selfFirst ? new long[] {self, far} : new long[] {far, self};
    }

    private static List<double[]> towardStart(Attach a) {
        Edge e = edgesOf(a.cx(), a.cz())[a.index()];
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {a.x(), a.z()});
        for (int s = a.segment(); s >= 0; s--) {
            out.add(new double[] {e.x[s], e.z[s]});
        }
        return out;
    }

    private static List<double[]> towardEnd(Attach a) {
        Edge e = edgesOf(a.cx(), a.cz())[a.index()];
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {a.x(), a.z()});
        for (int s = a.segment() + 1; s < e.x.length; s++) {
            out.add(new double[] {e.x[s], e.z[s]});
        }
        return out;
    }

    private static List<double[]> between(Attach from, Attach to) {
        Edge e = edgesOf(from.cx(), from.cz())[from.index()];
        double posFrom = from.segment() + from.t();
        double posTo = to.segment() + to.t();
        long[] a = ends(from);
        long[] b = ends(to);
        if (a[0] != b[0] || a[1] != b[1]) {
            return null;
        }
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {from.x(), from.z()});
        if (posFrom <= posTo) {
            for (int s = from.segment() + 1; s <= to.segment(); s++) {
                out.add(new double[] {e.x[s], e.z[s]});
            }
        } else {
            for (int s = from.segment(); s > to.segment(); s--) {
                out.add(new double[] {e.x[s], e.z[s]});
            }
        }
        out.add(new double[] {to.x(), to.z()});
        return out;
    }

    private static double cost(List<double[]> points, DoubleBinaryOperator speed) {
        double total = 0.0;
        for (int i = 0; i + 1 < points.size(); i++) {
            double[] p = points.get(i);
            double[] q = points.get(i + 1);
            double length = Math.hypot(q[0] - p[0], q[1] - p[1]);
            if (length > 0.0) {
                total += length / Math.max(1.0, speed.applyAsDouble((p[0] + q[0]) * 0.5, (p[1] + q[1]) * 0.5));
            }
        }
        return total;
    }

    private static List<double[]> nodeToNode(long from, long to) {
        int fx = keyX(from);
        int fz = keyZ(from);
        int tx = keyX(to);
        int tz = keyZ(to);
        int index = edgeIndex(fx, fz, tx, tz);
        if (index < 0) {
            return null;
        }
        Edge e = edgesOf(fx, fz)[index];
        List<double[]> out = new ArrayList<>();
        if (before(fx, fz, tx, tz)) {
            for (int s = 0; s < e.x.length; s++) {
                out.add(new double[] {e.x[s], e.z[s]});
            }
        } else {
            for (int s = e.x.length - 1; s >= 0; s--) {
                out.add(new double[] {e.x[s], e.z[s]});
            }
        }
        return out;
    }

    private static void append(List<double[]> path, List<double[]> part) {
        for (double[] p : part) {
            if (!path.isEmpty()) {
                double[] last = path.get(path.size() - 1);
                if (last[0] == p[0] && last[1] == p[1]) {
                    continue;
                }
            }
            path.add(p);
        }
    }

    private static List<double[]> reversed(List<double[]> points) {
        List<double[]> out = new ArrayList<>(points);
        Collections.reverse(out);
        return out;
    }

    private static final double APPROACH_STEP = 8.0;
    private static final double APPROACH_INSIDE = 8.0;
    private static final double NULL_PENALTY = 1000.0;
    private static final int APPROACH_LIMIT = 60000;

    private static List<double[]> approach(double sx, double sz, DoubleBinaryOperator nullAt) {
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {sx, sz});
        if (sample(sx, sz).away() <= -APPROACH_INSIDE) {
            return out;
        }
        int ox = (int) Math.floor(sx / APPROACH_STEP);
        int oz = (int) Math.floor(sz / APPROACH_STEP);
        long origin = key(0, 0);
        Map<Long, Double> dist = new HashMap<>();
        Map<Long, Long> prev = new HashMap<>();
        Map<Long, Double> heuristic = new HashMap<>();
        PriorityQueue<double[]> queue = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0]));
        dist.put(origin, 0.0);
        queue.add(new double[] {0.0, Double.longBitsToDouble(origin)});
        Set<Long> done = new HashSet<>();
        long goal = Long.MIN_VALUE;
        int expanded = 0;
        while (!queue.isEmpty() && expanded < APPROACH_LIMIT) {
            long node = Double.doubleToRawLongBits(queue.poll()[1]);
            if (!done.add(node)) {
                continue;
            }
            expanded++;
            int ix = keyX(node);
            int iz = keyZ(node);
            double x = (ox + ix + 0.5) * APPROACH_STEP;
            double z = (oz + iz + 0.5) * APPROACH_STEP;
            if (node != origin && sample(x, z).away() <= -APPROACH_INSIDE) {
                goal = node;
                break;
            }
            double base = dist.get(node);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    long next = key(ix + dx, iz + dz);
                    if (done.contains(next)) {
                        continue;
                    }
                    double nx = (ox + ix + dx + 0.5) * APPROACH_STEP;
                    double nz = (oz + iz + dz + 0.5) * APPROACH_STEP;
                    double step = APPROACH_STEP * ((dx != 0 && dz != 0) ? Math.sqrt(2.0) : 1.0);
                    double depth = nullAt.applyAsDouble(nx, nz);
                    double c = base + step * (depth > 0.0 ? NULL_PENALTY * (1.0 + depth) : 1.0);
                    Double known = dist.get(next);
                    if (known == null || c < known) {
                        dist.put(next, c);
                        prev.put(next, node);
                        Double h = heuristic.get(next);
                        if (h == null) {
                            h = Math.max(0.0, sample(nx, nz).away());
                            heuristic.put(next, h);
                        }
                        queue.add(new double[] {c + h, Double.longBitsToDouble(next)});
                    }
                }
            }
        }
        if (goal == Long.MIN_VALUE) {
            return out;
        }
        List<double[]> cells = new ArrayList<>();
        long node = goal;
        while (node != origin) {
            cells.add(new double[] {(ox + keyX(node) + 0.5) * APPROACH_STEP, (oz + keyZ(node) + 0.5) * APPROACH_STEP});
            node = prev.get(node);
        }
        Collections.reverse(cells);
        out.addAll(cells);
        return out;
    }

    public static List<double[]> route(double sx, double sz, double tx, double tz, long targetAnchor, DoubleBinaryOperator speed, DoubleBinaryOperator nullAt) {
        List<double[]> head = approach(sx, sz, nullAt);
        double[] entryPoint = head.get(head.size() - 1);
        Attach from = nearestAttach(entryPoint[0], entryPoint[1]);
        Attach to = nearestAttach(tx, tz);
        List<double[]> path = new ArrayList<>();
        if (from == null || to == null) {
            path.add(new double[] {sx, sz});
            path.add(new double[] {tx, tz});
            return path;
        }
        List<double[]> tail = new ArrayList<>();
        Edge[] spur = spurOf(targetAnchor);
        if (spur.length > 0) {
            Edge e = spur[0];
            for (int s = e.x.length - 1; s >= 0; s--) {
                tail.add(new double[] {e.x[s], e.z[s]});
            }
        } else {
            tail.add(new double[] {to.x(), to.z()});
            tail.add(new double[] {tx, tz});
        }
        long[] startEnds = ends(from);
        long[] targetEnds = ends(to);
        List<List<double[]>> startLegs = List.of(towardStart(from), towardEnd(from));
        List<List<double[]>> targetLegs = List.of(reversed(towardStart(to)), reversed(towardEnd(to)));
        int minX = Math.min(keyX(startEnds[0]), keyX(targetEnds[0])) - ROUTE_MARGIN;
        int maxX = Math.max(keyX(startEnds[0]), keyX(targetEnds[0])) + ROUTE_MARGIN;
        int minZ = Math.min(keyZ(startEnds[0]), keyZ(targetEnds[0])) - ROUTE_MARGIN;
        int maxZ = Math.max(keyZ(startEnds[0]), keyZ(targetEnds[0])) + ROUTE_MARGIN;
        Map<Long, Double> dist = new HashMap<>();
        Map<Long, Long> prev = new HashMap<>();
        Map<Long, Integer> entry = new HashMap<>();
        PriorityQueue<double[]> queue = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0]));
        for (int i = 0; i < 2; i++) {
            double c = cost(startLegs.get(i), speed);
            Double known = dist.get(startEnds[i]);
            if (known == null || c < known) {
                dist.put(startEnds[i], c);
                prev.put(startEnds[i], START);
                entry.put(startEnds[i], i);
                queue.add(new double[] {c, Double.longBitsToDouble(startEnds[i])});
            }
        }
        Set<Long> done = new HashSet<>();
        while (!queue.isEmpty()) {
            double[] top = queue.poll();
            long node = Double.doubleToRawLongBits(top[1]);
            if (!done.add(node)) {
                continue;
            }
            int nx = keyX(node);
            int nz = keyZ(node);
            int[][] links = topology(nx, nz);
            Edge[] edges = edgesOf(nx, nz);
            for (int i = 0; i < links.length; i++) {
                int ox = links[i][0];
                int oz = links[i][1];
                if (ox < minX || ox > maxX || oz < minZ || oz > maxZ) {
                    continue;
                }
                long next = key(ox, oz);
                if (done.contains(next)) {
                    continue;
                }
                List<double[]> points = new ArrayList<>();
                Edge e = edges[i];
                for (int s = 0; s < e.x.length; s++) {
                    points.add(new double[] {e.x[s], e.z[s]});
                }
                double c = top[0] + cost(points, speed);
                Double known = dist.get(next);
                if (known == null || c < known) {
                    dist.put(next, c);
                    prev.put(next, node);
                    queue.add(new double[] {c, Double.longBitsToDouble(next)});
                }
            }
        }
        double best = Double.MAX_VALUE;
        int bestEnd = -1;
        for (int i = 0; i < 2; i++) {
            Double d = dist.get(targetEnds[i]);
            if (d != null) {
                double c = d + cost(targetLegs.get(i), speed);
                if (c < best) {
                    best = c;
                    bestEnd = i;
                }
            }
        }
        List<double[]> direct = between(from, to);
        append(path, head);
        if (direct != null && cost(direct, speed) <= best) {
            append(path, direct);
        } else if (bestEnd >= 0) {
            List<Long> nodes = new ArrayList<>();
            long node = targetEnds[bestEnd];
            while (node != START) {
                nodes.add(node);
                node = prev.get(node);
            }
            Collections.reverse(nodes);
            append(path, startLegs.get(entry.get(nodes.get(0))));
            for (int i = 0; i + 1 < nodes.size(); i++) {
                List<double[]> leg = nodeToNode(nodes.get(i), nodes.get(i + 1));
                if (leg != null) {
                    append(path, leg);
                }
            }
            append(path, targetLegs.get(bestEnd));
        } else {
            append(path, List.of(new double[] {from.x(), from.z()}, new double[] {to.x(), to.z()}));
        }
        append(path, tail);
        if (spur.length > 0) {
            append(path, List.of(new double[] {tx, tz}));
        }
        return path;
    }

    public static double heat(double x, double z, long[] anchors) {
        return sample(x, z, anchors).heat();
    }

    public static double away(double x, double z) {
        return sample(x, z).away();
    }
}
