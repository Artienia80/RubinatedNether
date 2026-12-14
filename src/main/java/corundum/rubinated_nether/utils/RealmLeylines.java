package corundum.rubinated_nether.utils;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Leylines as a three-dimensional "cosmic web": one jittered node per 3D cell, joined by the relative-neighbourhood
 * graph (always connected) plus some extra Gabriel-graph loops, drawn as filaments that bend in every direction and
 * whose width follows how connected their nodes are. Everything is a pure function of position, so it works for an
 * infinite world.
 */
public final class RealmLeylines {
    public static final double CELL = 480.0;
    public static final double CELL_Y = 240.0;
    public static final double Y_ORIGIN = -64.0;
    public static final double MIN_WIDTH = 50.0;
    public static final double MAX_WIDTH = 250.0;
    public static final double LOOP_CHANCE = 0.15;
    public static final double CURVE = 0.14;
    public static final double CURVE_Y = 0.03;
    public static final double VERT_STRETCH = 4.0;
    public static final double Y_SPREAD = 0.3;
    public static final double SEGMENT = 40.0;
    public static final double REACH = 200.0;
    public static final double SPUR_WIDTH = 80.0;
    public static final double SPUR_CURVE = 0.08;
    private static final int BLOCK = 4;
    private static final int RADIUS = 3;
    private static final int RADIUS_Y = 2;
    private static final double MAX_EDGE = 2.6 * CELL;
    private static final int MAX_TOPOLOGY = 65536;
    private static final int MAX_CACHE = 8192;
    private static final BoundedCache<Long, long[]> TOPOLOGY = new BoundedCache<>(MAX_TOPOLOGY);
    private static final BoundedCache<Long, Edge[]> EDGES = new BoundedCache<>(MAX_CACHE);
    private static final Edge[] NO_EDGES = new Edge[0];
    private static final BoundedCache<Long, Edge[]> SPURS = new BoundedCache<>(MAX_CACHE);
    private static final BoundedCache<Long, Edge[]> LOCAL = new BoundedCache<>(MAX_CACHE);

    /** The world seed changed: every leyline built so far is stale. */
    static void reseed() {
        TOPOLOGY.clear();
        EDGES.clear();
        SPURS.clear();
        LOCAL.clear();
        lastPrefetch = Long.MIN_VALUE;
    }

    public record Sample(double heat, double away) {
    }

    @FunctionalInterface
    public interface Field {
        double at(double x, double y, double z);
    }

    private static final class Edge {
        final double[] x;
        final double[] y;
        final double[] z;
        final double[] half;
        final double minX;
        final double maxX;
        final double minY;
        final double maxY;
        final double minZ;
        final double maxZ;
        final double[] blockX;
        final double[] blockY;
        final double[] blockZ;
        final double[] blockReach;

        Edge(double[] x, double[] y, double[] z, double[] half) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.half = half;
            double loX = Double.MAX_VALUE;
            double hiX = -Double.MAX_VALUE;
            double loY = Double.MAX_VALUE;
            double hiY = -Double.MAX_VALUE;
            double loZ = Double.MAX_VALUE;
            double hiZ = -Double.MAX_VALUE;
            double wide = 0.0;
            for (int i = 0; i < x.length; i++) {
                loX = Math.min(loX, x[i]);
                hiX = Math.max(hiX, x[i]);
                loY = Math.min(loY, y[i]);
                hiY = Math.max(hiY, y[i]);
                loZ = Math.min(loZ, z[i]);
                hiZ = Math.max(hiZ, z[i]);
                wide = Math.max(wide, half[i]);
            }
            this.minX = loX - wide;
            this.maxX = hiX + wide;
            this.minY = loY - wide;
            this.maxY = hiY + wide;
            this.minZ = loZ - wide;
            this.maxZ = hiZ + wide;
            int segments = Math.max(0, x.length - 1);
            int blocks = (segments + BLOCK - 1) / BLOCK;
            this.blockX = new double[blocks];
            this.blockY = new double[blocks];
            this.blockZ = new double[blocks];
            this.blockReach = new double[blocks];
            for (int b = 0; b < blocks; b++) {
                int from = b * BLOCK;
                int to = Math.min(from + BLOCK, segments);
                double bloX = Double.MAX_VALUE;
                double bhiX = -Double.MAX_VALUE;
                double bloY = Double.MAX_VALUE;
                double bhiY = -Double.MAX_VALUE;
                double bloZ = Double.MAX_VALUE;
                double bhiZ = -Double.MAX_VALUE;
                double bwide = 0.0;
                for (int i = from; i <= to; i++) {
                    bloX = Math.min(bloX, x[i]);
                    bhiX = Math.max(bhiX, x[i]);
                    bloY = Math.min(bloY, y[i]);
                    bhiY = Math.max(bhiY, y[i]);
                    bloZ = Math.min(bloZ, z[i]);
                    bhiZ = Math.max(bhiZ, z[i]);
                    bwide = Math.max(bwide, half[i]);
                }
                double cx = (bloX + bhiX) * 0.5;
                double cy = (bloY + bhiY) * 0.5;
                double cz = (bloZ + bhiZ) * 0.5;
                double radius = 0.0;
                for (int i = from; i <= to; i++) {
                    double dx = x[i] - cx;
                    double dy = y[i] - cy;
                    double dz = z[i] - cz;
                    radius = Math.max(radius, Math.sqrt(dx * dx + dy * dy + dz * dz));
                }
                this.blockX[b] = cx;
                this.blockY[b] = cy;
                this.blockZ[b] = cz;
                this.blockReach[b] = radius + bwide + 0.01;
            }
        }
    }

    private RealmLeylines() {
    }

    private static double hash(long a, long b, long c, int salt) {
        long h = (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (c * 0xBF58476D1CE4E5B9L) ^ (RealmSeed.mix() + (1000L + salt) * 0x165667B19E3779F9L);
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    private static double pairHash(long a, long b, int salt) {
        return hash(a, b, 0L, salt);
    }

    private static long key(int cx, int cy, int cz) {
        return ((long) (cx & 0x1FFFFF) << 42) | ((long) (cy & 0x1FFFFF) << 21) | (cz & 0x1FFFFF);
    }

    private static int keyX(long k) {
        return (int) ((k << 1) >> 43);
    }

    private static int keyY(long k) {
        return (int) ((k << 22) >> 43);
    }

    private static int keyZ(long k) {
        return (int) ((k << 43) >> 43);
    }

    private static int cellX(double x) {
        return (int) Math.floor(x / CELL);
    }

    private static int cellY(double y) {
        return (int) Math.floor((y - Y_ORIGIN) / CELL_Y);
    }

    private static int cellZ(double z) {
        return (int) Math.floor(z / CELL);
    }

    private static double nodeX(long cell) {
        return (keyX(cell) + 0.12 + 0.76 * hash(keyX(cell), keyY(cell), keyZ(cell), 1)) * CELL;
    }

    private static double nodeY(long cell) {
        return Y_ORIGIN + (keyY(cell) + 0.5 + (hash(keyX(cell), keyY(cell), keyZ(cell), 7) - 0.5) * Y_SPREAD) * CELL_Y;
    }

    private static double nodeZ(long cell) {
        return (keyZ(cell) + 0.12 + 0.76 * hash(keyX(cell), keyY(cell), keyZ(cell), 2)) * CELL;
    }

    private static boolean before(long a, long b) {
        int ax = keyX(a);
        int bx = keyX(b);
        if (ax != bx) {
            return ax < bx;
        }
        int ay = keyY(a);
        int by = keyY(b);
        if (ay != by) {
            return ay < by;
        }
        return keyZ(a) < keyZ(b);
    }

    private static long[] topology(long cell) {
        long[] cached = TOPOLOGY.get(cell);
        if (cached != null) {
            return cached;
        }
        int cx = keyX(cell);
        int cy = keyY(cell);
        int cz = keyZ(cell);
        int side = RADIUS * 2 + 1;
        int sideY = RADIUS_Y * 2 + 1;
        int total = side * sideY * side;
        long[] cells = new long[total];
        double[] px = new double[total];
        double[] py = new double[total];
        double[] pz = new double[total];
        int n = 0;
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < sideY; j++) {
                for (int k = 0; k < side; k++) {
                    long c = key(cx + i - RADIUS, cy + j - RADIUS_Y, cz + k - RADIUS);
                    cells[n] = c;
                    px[n] = nodeX(c);
                    py[n] = nodeY(c) * VERT_STRETCH;
                    pz[n] = nodeZ(c);
                    n++;
                }
            }
        }
        int self = (total - 1) / 2;
        double maxEdge2 = MAX_EDGE * MAX_EDGE;
        List<Long> out = new ArrayList<>();
        for (int c = 0; c < total; c++) {
            if (c == self) {
                continue;
            }
            double dx = px[c] - px[self];
            double dy = py[c] - py[self];
            double dz = pz[c] - pz[self];
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > maxEdge2) {
                continue;
            }
            double mx = (px[self] + px[c]) * 0.5;
            double my = (py[self] + py[c]) * 0.5;
            double mz = (pz[self] + pz[c]) * 0.5;
            double radius2 = d2 * 0.25;
            boolean gabriel = true;
            boolean rng = true;
            for (int r = 0; r < total; r++) {
                if (r == self || r == c) {
                    continue;
                }
                double gx = px[r] - mx;
                double gy = py[r] - my;
                double gz = pz[r] - mz;
                if (gx * gx + gy * gy + gz * gz < radius2) {
                    gabriel = false;
                    break;
                }
                if (rng) {
                    double ax = px[r] - px[self];
                    double ay = py[r] - py[self];
                    double az = pz[r] - pz[self];
                    double bx = px[r] - px[c];
                    double by = py[r] - py[c];
                    double bz = pz[r] - pz[c];
                    if (Math.max(ax * ax + ay * ay + az * az, bx * bx + by * by + bz * bz) < d2) {
                        rng = false;
                    }
                }
            }
            if (!gabriel) {
                continue;
            }
            double loop = before(cell, cells[c]) ? pairHash(cell, cells[c], 3) : pairHash(cells[c], cell, 3);
            if (rng || loop < LOOP_CHANCE) {
                out.add(cells[c]);
            }
        }
        long[] result = new long[out.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = out.get(i);
        }
        TOPOLOGY.put(cell, result);
        return result;
    }

    private static double mass(long cell) {
        double u1 = Math.max(hash(keyX(cell), keyY(cell), keyZ(cell), 5), 1.0E-6);
        double u2 = hash(keyX(cell), keyY(cell), keyZ(cell), 6);
        double gauss = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
        double v = Math.exp(0.45 * gauss) * (0.6 + topology(cell).length);
        return Math.min(1.0, Math.max(0.0, (v - 1.2) / 5.8));
    }

    private static double[][] curve(double ax, double ay, double az, double bx, double by, double bz, double curveA, double curveB, double[] phaseA, double[] phaseB, int n) {
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double ux = dx / length;
        double uy = dy / length;
        double uz = dz / length;
        double flat = Math.hypot(ux, uz);
        double n1x = 1.0;
        double n1z = 0.0;
        double n2x = 0.0;
        double n2y = 0.0;
        double n2z = 1.0;
        if (flat > 1.0E-6) {
            n1x = -uz / flat;
            n1z = ux / flat;
            n2x = ux * uy / flat;
            n2y = -flat;
            n2z = uy * uz / flat;
        }
        double[] xs = new double[n + 1];
        double[] ys = new double[n + 1];
        double[] zs = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double offA = 0.0;
            double offB = 0.0;
            for (int k = 1; k <= 3; k++) {
                double amp = length / Math.pow(k, 1.6);
                offA += amp * curveA * Math.sin(Math.PI * k * t + phaseA[k]);
                offB += amp * curveB * Math.sin(Math.PI * k * t + phaseB[k]);
            }
            double taper = Math.pow(Math.sin(Math.PI * t), 0.35);
            offA *= taper;
            offB *= taper;
            xs[i] = ax + t * dx + offA * n1x + offB * n2x;
            ys[i] = ay + t * dy + offB * n2y;
            zs[i] = az + t * dz + offA * n1z + offB * n2z;
        }
        return new double[][] {xs, ys, zs};
    }

    private static Edge buildEdge(long a, long b) {
        double pax = nodeX(a);
        double pay = nodeY(a);
        double paz = nodeZ(a);
        double pbx = nodeX(b);
        double pby = nodeY(b);
        double pbz = nodeZ(b);
        double length = Math.sqrt((pbx - pax) * (pbx - pax) + (pby - pay) * (pby - pay) + (pbz - paz) * (pbz - paz));
        int n = Math.max(4, (int) Math.rint(length / SEGMENT));
        double[] phaseA = new double[4];
        double[] phaseB = new double[4];
        for (int k = 1; k <= 3; k++) {
            phaseA[k] = 2.0 * Math.PI * pairHash(a, b, 10 + k);
            phaseB[k] = 2.0 * Math.PI * pairHash(a, b, 50 + k);
        }
        double ma = mass(a);
        double mb = mass(b);
        double mid = MIN_WIDTH + (MAX_WIDTH - MIN_WIDTH) * 0.5 * (ma + mb) * (0.35 + 0.45 * pairHash(a, b, 20));
        double wa = MIN_WIDTH + (MAX_WIDTH - MIN_WIDTH) * ma;
        double wb = MIN_WIDTH + (MAX_WIDTH - MIN_WIDTH) * mb;
        double[][] path = curve(pax, pay, paz, pbx, pby, pbz, CURVE, CURVE_Y, phaseA, phaseB, n);
        double[] half = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double width = 0.5 * (wa * (1.0 - t) + wb * t) + 0.5 * mid;
            half[i] = Math.min(MAX_WIDTH, Math.max(MIN_WIDTH, width)) * 0.5;
        }
        return new Edge(path[0], path[1], path[2], half);
    }

    private static Edge[] edgesOf(long cell) {
        Edge[] cached = EDGES.get(cell);
        if (cached != null) {
            return cached;
        }
        long[] links = topology(cell);
        Edge[] edges = links.length == 0 ? NO_EDGES : new Edge[links.length];
        for (int i = 0; i < links.length; i++) {
            edges[i] = before(cell, links[i]) ? buildEdge(cell, links[i]) : buildEdge(links[i], cell);
        }
        EDGES.put(cell, edges);
        return edges;
    }

    /** heat: 1 on a filament's centre line, 0 at its edge. away: signed distance outside its edge (negative inside). */
    private static final class Last {
        double x;
        double y;
        double z;
        Sample sample;
    }

    private static final ThreadLocal<Last> LAST = ThreadLocal.withInitial(Last::new);

    public static void warm(double x, double y, double z) {
        CompletableFuture.runAsync(() -> sample(x, y, z), Util.backgroundExecutor());
    }

    private static final AtomicBoolean PREFETCHING = new AtomicBoolean();
    private static volatile long lastPrefetch = Long.MIN_VALUE;

    /**
     * Builds the leyline cells the player is about to enter, off-thread, so crossing into them costs a cache hit instead of a
     * topology build on the calling thread. The ahead vector is the displacement to cover (for example velocity times a few
     * seconds of ticks); it is capped at two cells.
     */
    public static void prefetch(double x, double y, double z, double aheadX, double aheadY, double aheadZ) {
        double len = Math.sqrt(aheadX * aheadX + aheadY * aheadY * (CELL / CELL_Y) * (CELL / CELL_Y) + aheadZ * aheadZ);
        if (len < 1.0) {
            return;
        }
        double scale = Math.min(1.0, 2.0 * CELL / len);
        double fx = x + aheadX * scale;
        double fy = y + aheadY * scale;
        double fz = z + aheadZ * scale;
        long far = key(cellX(fx), cellY(fy), cellZ(fz));
        if (far == lastPrefetch || !PREFETCHING.compareAndSet(false, true)) {
            return;
        }
        lastPrefetch = far;
        CompletableFuture.runAsync(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    double t = i / 3.0;
                    localEdges(key(cellX(x + (fx - x) * t), cellY(y + (fy - y) * t), cellZ(z + (fz - z) * t)));
                }
            } finally {
                PREFETCHING.set(false);
            }
        }, Util.backgroundExecutor());
    }

    public static Sample sample(double x, double y, double z) {
        Last last = LAST.get();
        Sample held = last.sample;
        if (held != null && last.x == x && last.y == y && last.z == z) {
            return held;
        }
        double[] acc = {0.0, 1.0E9};
        for (Edge e : localEdges(key(cellX(x), cellY(y), cellZ(z)))) {
            accumulate(e, x, y, z, acc);
        }
        Sample fresh = new Sample(acc[0], acc[1]);
        last.x = x;
        last.y = y;
        last.z = z;
        last.sample = fresh;
        return fresh;
    }

    public static Sample spurSample(double x, double y, double z, long[] anchors) {
        double[] acc = {0.0, 1.0E9};
        if (anchors != null && anchors.length > 0) {
            SpurIndex index = spurIndex(anchors);
            for (int i : index.near(x, y, z)) {
                accumulate(index.edges[i], x, y, z, acc);
            }
        }
        return new Sample(acc[0], acc[1]);
    }

    private static final double SPUR_GRID = 256.0;
    private static final int SPUR_GRID_MAX_CELLS = 4096;
    private static final AtomicReferenceArray<SpurIndex> SPUR_INDEXES = new AtomicReferenceArray<>(4);
    private static final AtomicInteger SPUR_NEXT = new AtomicInteger();

    private static final class SpurIndex {
        final long[] anchors;
        final Edge[] edges;
        final Map<Long, int[]> grid;
        final int[] wide;

        SpurIndex(long[] anchors) {
            this.anchors = anchors;
            List<Edge> all = new ArrayList<>();
            for (long anchor : anchors) {
                for (Edge e : spurOf(anchor)) {
                    all.add(e);
                }
            }
            this.edges = all.toArray(new Edge[0]);
            Map<Long, List<Integer>> cells = new HashMap<>();
            List<Integer> oversize = new ArrayList<>();
            for (int i = 0; i < edges.length; i++) {
                Edge e = edges[i];
                int loX = gridCell(e.minX - REACH);
                int hiX = gridCell(e.maxX + REACH);
                int loY = gridCell(e.minY - REACH);
                int hiY = gridCell(e.maxY + REACH);
                int loZ = gridCell(e.minZ - REACH);
                int hiZ = gridCell(e.maxZ + REACH);
                long count = (long) (hiX - loX + 1) * (hiY - loY + 1) * (hiZ - loZ + 1);
                if (count > SPUR_GRID_MAX_CELLS) {
                    oversize.add(i);
                    continue;
                }
                for (int cx = loX; cx <= hiX; cx++) {
                    for (int cy = loY; cy <= hiY; cy++) {
                        for (int cz = loZ; cz <= hiZ; cz++) {
                            cells.computeIfAbsent(gridKey(cx, cy, cz), k -> new ArrayList<>()).add(i);
                        }
                    }
                }
            }
            this.grid = new HashMap<>();
            for (Map.Entry<Long, List<Integer>> entry : cells.entrySet()) {
                List<Integer> list = entry.getValue();
                list.addAll(oversize);
                list.sort(null);
                this.grid.put(entry.getKey(), toArray(list));
            }
            this.wide = toArray(oversize);
        }

        int[] near(double x, double y, double z) {
            int[] hit = grid.get(gridKey(gridCell(x), gridCell(y), gridCell(z)));
            return hit != null ? hit : wide;
        }
    }

    private static int[] toArray(List<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }

    private static int gridCell(double v) {
        return (int) Math.floor(v / SPUR_GRID);
    }

    private static long gridKey(int cx, int cy, int cz) {
        return ((long) (cx & 0x1FFFFF) << 42) | ((long) (cy & 0x1FFFFF) << 21) | (cz & 0x1FFFFF);
    }

    private record Building(long[] anchors, CompletableFuture<SpurIndex> future) {
    }

    private static final Object SPUR_LOCK = new Object();
    private static Building building;

    private static SpurIndex cachedSpurIndex(long[] anchors) {
        for (int i = 0; i < SPUR_INDEXES.length(); i++) {
            SpurIndex cached = SPUR_INDEXES.get(i);
            if (cached != null && cached.anchors == anchors) {
                return cached;
            }
        }
        return null;
    }

    /**
     * One build per anchor array: whoever asks first builds it (inline for a caller, on a worker for warmSpurs), everyone else
     * waits for that same result, so a warm-up never duplicates work and a caller never waits longer than the build itself.
     */
    private static SpurIndex spurIndex(long[] anchors) {
        SpurIndex cached = cachedSpurIndex(anchors);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<SpurIndex> future;
        boolean mine = false;
        synchronized (SPUR_LOCK) {
            cached = cachedSpurIndex(anchors);
            if (cached != null) {
                return cached;
            }
            if (building != null && building.anchors() == anchors) {
                future = building.future();
            } else {
                future = new CompletableFuture<>();
                building = new Building(anchors, future);
                mine = true;
            }
        }
        if (!mine) {
            return future.join();
        }
        try {
            SpurIndex built = new SpurIndex(anchors);
            SPUR_INDEXES.set(Math.floorMod(SPUR_NEXT.getAndIncrement(), SPUR_INDEXES.length()), built);
            future.complete(built);
            return built;
        } catch (Throwable failure) {
            synchronized (SPUR_LOCK) {
                if (building != null && building.future() == future) {
                    building = null;
                }
            }
            future.completeExceptionally(failure);
            throw failure;
        }
    }

    /** Builds the spur index for a new anchor array on a worker, so the next sample finds it ready. */
    public static void warmSpurs(long[] anchors) {
        if (anchors == null || anchors.length == 0) {
            return;
        }
        CompletableFuture.runAsync(() -> spurIndex(anchors), Util.backgroundExecutor());
    }

    public static Sample sample(double x, double y, double z, long[] anchors) {
        Sample base = sample(x, y, z);
        if (anchors == null || anchors.length == 0) {
            return base;
        }
        Sample spur = spurSample(x, y, z, anchors);
        return new Sample(Math.max(base.heat(), spur.heat()), Math.min(base.away(), spur.away()));
    }

    public static double heat(double x, double y, double z, long[] anchors) {
        return sample(x, y, z, anchors).heat();
    }

    public static double away(double x, double y, double z) {
        return sample(x, y, z).away();
    }

    private static void accumulate(Edge e, double x, double y, double z, double[] acc) {
        if (x < e.minX - REACH || x > e.maxX + REACH || y < e.minY - REACH || y > e.maxY + REACH || z < e.minZ - REACH || z > e.maxZ + REACH) {
            return;
        }
        int segments = e.x.length - 1;
        for (int b = 0; b < e.blockX.length; b++) {
            double bx = x - e.blockX[b];
            double by = y - e.blockY[b];
            double bz = z - e.blockZ[b];
            double lim = e.blockReach[b] + Math.max(0.0, acc[1]);
            if (bx * bx + by * by + bz * bz >= lim * lim) {
                continue;
            }
            int end = Math.min(b * BLOCK + BLOCK, segments);
            for (int s = b * BLOCK; s < end; s++) {
                double sx = e.x[s + 1] - e.x[s];
                double sy = e.y[s + 1] - e.y[s];
                double sz = e.z[s + 1] - e.z[s];
                double len2 = sx * sx + sy * sy + sz * sz;
                double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - e.x[s]) * sx + (y - e.y[s]) * sy + (z - e.z[s]) * sz) / len2));
                double ex = x - (e.x[s] + t * sx);
                double ey = y - (e.y[s] + t * sy);
                double ez = z - (e.z[s] + t * sz);
                double h = e.half[s] * (1.0 - t) + e.half[s + 1] * t;
                double reach = Math.max(h, acc[1] + h);
                double d2 = ex * ex + ey * ey + ez * ez;
                if (d2 >= reach * reach) {
                    continue;
                }
                double d = Math.sqrt(d2);
                acc[0] = Math.max(acc[0], Math.min(1.0, Math.max(0.0, 1.0 - d / h)));
                acc[1] = Math.min(acc[1], d - h);
            }
        }
    }

    private static Edge[] localEdges(long cell) {
        Edge[] cached = LOCAL.get(cell);
        if (cached != null) {
            return cached;
        }
        int cx = keyX(cell);
        int cy = keyY(cell);
        int cz = keyZ(cell);
        double loX = cx * CELL - REACH;
        double hiX = (cx + 1) * CELL + REACH;
        double loY = Y_ORIGIN + cy * CELL_Y - REACH;
        double hiY = Y_ORIGIN + (cy + 1) * CELL_Y + REACH;
        double loZ = cz * CELL - REACH;
        double hiZ = (cz + 1) * CELL + REACH;
        List<Edge> out = new ArrayList<>();
        for (int i = -RADIUS; i <= RADIUS; i++) {
            for (int j = -RADIUS_Y; j <= RADIUS_Y; j++) {
                for (int k = -RADIUS; k <= RADIUS; k++) {
                    long other = key(cx + i, cy + j, cz + k);
                    long[] links = topology(other);
                    Edge[] edges = edgesOf(other);
                    for (int n = 0; n < edges.length; n++) {
                        if (!before(other, links[n])) {
                            continue;
                        }
                        Edge e = edges[n];
                        if (e.maxX < loX || e.minX > hiX || e.maxY < loY || e.minY > hiY || e.maxZ < loZ || e.minZ > hiZ) {
                            continue;
                        }
                        out.add(e);
                    }
                }
            }
        }
        Edge[] result = out.toArray(new Edge[0]);
        LOCAL.put(cell, result);
        return result;
    }

    private static Edge[] spurOf(long anchor) {
        Edge[] cached = SPURS.get(anchor);
        if (cached != null) {
            return cached;
        }
        Edge[] built = buildSpur(anchor);
        SPURS.put(anchor, built);
        return built;
    }

    private record Attach(long cell, int index, int segment, double t, double x, double y, double z, double away) {
    }

    private static Attach nearestAttach(double ax, double ay, double az) {
        int cx = cellX(ax);
        int cy = cellY(ay);
        int cz = cellZ(az);
        Attach best = null;
        for (int i = -RADIUS; i <= RADIUS; i++) {
            for (int j = -RADIUS_Y; j <= RADIUS_Y; j++) {
                for (int m = -RADIUS; m <= RADIUS; m++) {
                    long cell = key(cx + i, cy + j, cz + m);
                    Edge[] edges = edgesOf(cell);
                    for (int k = 0; k < edges.length; k++) {
                        Edge e = edges[k];
                        for (int s = 0; s < e.x.length - 1; s++) {
                            double sx = e.x[s + 1] - e.x[s];
                            double sy = e.y[s + 1] - e.y[s];
                            double sz = e.z[s + 1] - e.z[s];
                            double len2 = sx * sx + sy * sy + sz * sz;
                            double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((ax - e.x[s]) * sx + (ay - e.y[s]) * sy + (az - e.z[s]) * sz) / len2));
                            double px = e.x[s] + t * sx;
                            double py = e.y[s] + t * sy;
                            double pz = e.z[s] + t * sz;
                            double dx = ax - px;
                            double dy = ay - py;
                            double dz = az - pz;
                            double away = Math.sqrt(dx * dx + dy * dy + dz * dz) - (e.half[s] * (1.0 - t) + e.half[s + 1] * t);
                            if (best == null || away < best.away()) {
                                best = new Attach(cell, k, s, t, px, py, pz, away);
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    private static Edge[] buildSpur(long anchor) {
        double ax = BlockPos.getX(anchor) + 0.5;
        double ay = BlockPos.getY(anchor) + 0.5;
        double az = BlockPos.getZ(anchor) + 0.5;
        Attach attach = nearestAttach(ax, ay, az);
        if (attach == null || attach.away() <= 0.0) {
            return NO_EDGES;
        }
        double tx = attach.x();
        double ty = attach.y();
        double tz = attach.z();
        double length = Math.sqrt((tx - ax) * (tx - ax) + (ty - ay) * (ty - ay) + (tz - az) * (tz - az));
        int n = Math.max(4, (int) Math.rint(length / SEGMENT));
        long hx = BlockPos.getX(anchor);
        long hy = BlockPos.getY(anchor);
        long hz = BlockPos.getZ(anchor);
        double[] phaseA = new double[4];
        double[] phaseB = new double[4];
        for (int k = 1; k <= 3; k++) {
            phaseA[k] = 2.0 * Math.PI * hash(hx, hy, hz, 30 + k);
            phaseB[k] = 2.0 * Math.PI * hash(hx, hy, hz, 60 + k);
        }
        double[][] path = curve(ax, ay, az, tx, ty, tz, SPUR_CURVE, CURVE_Y, phaseA, phaseB, n);
        double[] half = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            half[i] = SPUR_WIDTH * 0.5;
        }
        return new Edge[] {new Edge(path[0], path[1], path[2], half)};
    }

    private static final int ROUTE_MARGIN = 4;
    private static final long START = Long.MIN_VALUE;

    private record Item(double cost, long node) {
    }

    private static final Comparator<Item> BY_COST = Comparator.comparingDouble(Item::cost);

    private static int edgeIndex(long cell, long other) {
        long[] links = topology(cell);
        for (int i = 0; i < links.length; i++) {
            if (links[i] == other) {
                return i;
            }
        }
        return -1;
    }

    private static long[] ends(Attach a) {
        long other = topology(a.cell())[a.index()];
        return before(a.cell(), other) ? new long[] {a.cell(), other} : new long[] {other, a.cell()};
    }

    private static double[] point(Edge e, int s) {
        return new double[] {e.x[s], e.y[s], e.z[s]};
    }

    private static List<double[]> pointsOf(Edge e) {
        List<double[]> out = new ArrayList<>(e.x.length);
        for (int s = 0; s < e.x.length; s++) {
            out.add(point(e, s));
        }
        return out;
    }

    private static List<double[]> towardStart(Attach a) {
        Edge e = edgesOf(a.cell())[a.index()];
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {a.x(), a.y(), a.z()});
        for (int s = a.segment(); s >= 0; s--) {
            out.add(point(e, s));
        }
        return out;
    }

    private static List<double[]> towardEnd(Attach a) {
        Edge e = edgesOf(a.cell())[a.index()];
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {a.x(), a.y(), a.z()});
        for (int s = a.segment() + 1; s < e.x.length; s++) {
            out.add(point(e, s));
        }
        return out;
    }

    private static List<double[]> between(Attach from, Attach to) {
        Edge e = edgesOf(from.cell())[from.index()];
        double posFrom = from.segment() + from.t();
        double posTo = to.segment() + to.t();
        long[] a = ends(from);
        long[] b = ends(to);
        if (a[0] != b[0] || a[1] != b[1]) {
            return null;
        }
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {from.x(), from.y(), from.z()});
        if (posFrom <= posTo) {
            for (int s = from.segment() + 1; s <= to.segment(); s++) {
                out.add(point(e, s));
            }
        } else {
            for (int s = from.segment(); s > to.segment(); s--) {
                out.add(point(e, s));
            }
        }
        out.add(new double[] {to.x(), to.y(), to.z()});
        return out;
    }

    private static double cost(List<double[]> points, Field speed) {
        double total = 0.0;
        for (int i = 0; i + 1 < points.size(); i++) {
            double[] p = points.get(i);
            double[] q = points.get(i + 1);
            double dx = q[0] - p[0];
            double dy = q[1] - p[1];
            double dz = q[2] - p[2];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length > 0.0) {
                total += length / Math.max(1.0, speed.at((p[0] + q[0]) * 0.5, (p[1] + q[1]) * 0.5, (p[2] + q[2]) * 0.5));
            }
        }
        return total;
    }

    private static List<double[]> nodeToNode(long from, long to) {
        int index = edgeIndex(from, to);
        if (index < 0) {
            return null;
        }
        List<double[]> out = pointsOf(edgesOf(from)[index]);
        if (!before(from, to)) {
            Collections.reverse(out);
        }
        return out;
    }

    private static void append(List<double[]> path, List<double[]> part) {
        for (double[] p : part) {
            if (!path.isEmpty()) {
                double[] last = path.get(path.size() - 1);
                if (last[0] == p[0] && last[1] == p[1] && last[2] == p[2]) {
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

    private static final class MinHeap {
        double[] keys = new double[256];
        int[] values = new int[256];
        int size;

        boolean isEmpty() {
            return size == 0;
        }

        void add(double key, int value) {
            int k = size;
            if (k >= keys.length) {
                keys = java.util.Arrays.copyOf(keys, k * 2);
                values = java.util.Arrays.copyOf(values, k * 2);
            }
            size = k + 1;
            while (k > 0) {
                int parent = (k - 1) >>> 1;
                if (Double.compare(key, keys[parent]) >= 0) {
                    break;
                }
                keys[k] = keys[parent];
                values[k] = values[parent];
                k = parent;
            }
            keys[k] = key;
            values[k] = value;
        }

        int poll() {
            int result = values[0];
            int n = --size;
            if (n > 0) {
                double key = keys[n];
                int value = values[n];
                int half = n >>> 1;
                int k = 0;
                while (k < half) {
                    int child = (k << 1) + 1;
                    int right = child + 1;
                    if (right < n && Double.compare(keys[child], keys[right]) > 0) {
                        child = right;
                    }
                    if (Double.compare(key, keys[child]) <= 0) {
                        break;
                    }
                    keys[k] = keys[child];
                    values[k] = values[child];
                    k = child;
                }
                keys[k] = key;
                values[k] = value;
            }
            return result;
        }
    }

    private static final class SlotMap {
        long[] keys = new long[1024];
        int[] slots = newSlots(1024);
        int count;

        private static int[] newSlots(int n) {
            int[] out = new int[n];
            java.util.Arrays.fill(out, -1);
            return out;
        }

        private static int hash(long key) {
            long h = key * 0x9E3779B97F4A7C15L;
            return (int) (h >>> 32);
        }

        int get(long key) {
            int mask = keys.length - 1;
            int i = hash(key) & mask;
            while (slots[i] != -1) {
                if (keys[i] == key) {
                    return slots[i];
                }
                i = (i + 1) & mask;
            }
            return -1;
        }

        void put(long key, int slot) {
            if ((count + 1) * 2 > keys.length) {
                grow();
            }
            int mask = keys.length - 1;
            int i = hash(key) & mask;
            while (slots[i] != -1) {
                i = (i + 1) & mask;
            }
            keys[i] = key;
            slots[i] = slot;
            count++;
        }

        private void grow() {
            long[] oldKeys = keys;
            int[] oldSlots = slots;
            keys = new long[oldKeys.length * 2];
            slots = newSlots(oldKeys.length * 2);
            int mask = keys.length - 1;
            for (int j = 0; j < oldKeys.length; j++) {
                if (oldSlots[j] == -1) {
                    continue;
                }
                int i = hash(oldKeys[j]) & mask;
                while (slots[i] != -1) {
                    i = (i + 1) & mask;
                }
                keys[i] = oldKeys[j];
                slots[i] = oldSlots[j];
            }
        }
    }

    private static List<double[]> approach(double sx, double sy, double sz, Field nullAt, BooleanSupplier cancelled) {
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {sx, sy, sz});
        if (sample(sx, sy, sz).away() <= -APPROACH_INSIDE) {
            return out;
        }
        int ox = (int) Math.floor(sx / APPROACH_STEP);
        int oy = (int) Math.floor(sy / APPROACH_STEP);
        int oz = (int) Math.floor(sz / APPROACH_STEP);
        long origin = key(0, 0, 0);
        SlotMap map = new SlotMap();
        int capacity = 1024;
        long[] nodeKey = new long[capacity];
        double[] dist = new double[capacity];
        double[] depthAt = new double[capacity];
        double[] awayAt = new double[capacity];
        int[] prevSlot = new int[capacity];
        boolean[] settled = new boolean[capacity];
        int slots = 0;
        nodeKey[0] = origin;
        dist[0] = 0.0;
        depthAt[0] = Double.NaN;
        awayAt[0] = Double.NaN;
        prevSlot[0] = -1;
        map.put(origin, 0);
        slots = 1;
        MinHeap queue = new MinHeap();
        queue.add(0.0, 0);
        int goal = -1;
        int expanded = 0;
        while (!queue.isEmpty() && expanded < APPROACH_LIMIT) {
            int node = queue.poll();
            if (settled[node]) {
                continue;
            }
            settled[node] = true;
            expanded++;
            if ((expanded & 63) == 0) {
                check(cancelled);
            }
            long nodeId = nodeKey[node];
            int ix = keyX(nodeId);
            int iy = keyY(nodeId);
            int iz = keyZ(nodeId);
            if (node != 0 && awayAt[node] <= -APPROACH_INSIDE) {
                goal = node;
                break;
            }
            double base = dist[node];
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        long next = key(ix + dx, iy + dy, iz + dz);
                        int slot = map.get(next);
                        if (slot >= 0 && settled[slot]) {
                            continue;
                        }
                        double nx = (ox + ix + dx + 0.5) * APPROACH_STEP;
                        double ny = (oy + iy + dy + 0.5) * APPROACH_STEP;
                        double nz = (oz + iz + dz + 0.5) * APPROACH_STEP;
                        double step = APPROACH_STEP * Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (slot < 0) {
                            if (slots == capacity) {
                                capacity *= 2;
                                nodeKey = java.util.Arrays.copyOf(nodeKey, capacity);
                                dist = java.util.Arrays.copyOf(dist, capacity);
                                depthAt = java.util.Arrays.copyOf(depthAt, capacity);
                                awayAt = java.util.Arrays.copyOf(awayAt, capacity);
                                prevSlot = java.util.Arrays.copyOf(prevSlot, capacity);
                                settled = java.util.Arrays.copyOf(settled, capacity);
                            }
                            slot = slots++;
                            nodeKey[slot] = next;
                            dist[slot] = Double.POSITIVE_INFINITY;
                            depthAt[slot] = nullAt.at(nx, ny, nz);
                            awayAt[slot] = Double.NaN;
                            prevSlot[slot] = -1;
                            map.put(next, slot);
                        } else if (Double.isNaN(depthAt[slot])) {
                            depthAt[slot] = nullAt.at(nx, ny, nz);
                        }
                        double depth = depthAt[slot];
                        double c = base + step * (depth > 0.0 ? NULL_PENALTY * (1.0 + depth) : 1.0);
                        if (c < dist[slot]) {
                            dist[slot] = c;
                            prevSlot[slot] = node;
                            if (Double.isNaN(awayAt[slot])) {
                                awayAt[slot] = sample(nx, ny, nz).away();
                            }
                            queue.add(c + Math.max(0.0, awayAt[slot]), slot);
                        }
                    }
                }
            }
        }
        if (goal < 0) {
            return out;
        }
        List<double[]> cells = new ArrayList<>();
        int node = goal;
        while (node != 0) {
            long id = nodeKey[node];
            cells.add(new double[] {(ox + keyX(id) + 0.5) * APPROACH_STEP, (oy + keyY(id) + 0.5) * APPROACH_STEP, (oz + keyZ(id) + 0.5) * APPROACH_STEP});
            node = prevSlot[node];
        }
        Collections.reverse(cells);
        out.addAll(cells);
        return out;
    }

    public static final class EdgeCosts {
        private final Field speed;
        private final BoundedCache<Long, double[]> cells = new BoundedCache<>(MAX_CACHE);

        public EdgeCosts(Field speed) {
            this.speed = speed;
        }

        double of(long node, int index, Edge[] edges) {
            double[] row = cells.get(node);
            if (row == null) {
                row = new double[edges.length];
                java.util.Arrays.fill(row, Double.NaN);
                cells.put(node, row);
            }
            double c = row[index];
            if (Double.isNaN(c)) {
                c = cost(pointsOf(edges[index]), speed);
                row[index] = c;
            }
            return c;
        }
    }

    private static final BooleanSupplier NEVER = () -> false;

    private static void check(BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean()) {
            throw new CancellationException();
        }
    }

    public static List<double[]> route(double sx, double sy, double sz, double tx, double ty, double tz, long targetAnchor, Field speed, Field nullAt) {
        return route(sx, sy, sz, tx, ty, tz, targetAnchor, speed, nullAt, NEVER, null);
    }

    public static List<double[]> route(double sx, double sy, double sz, double tx, double ty, double tz, long targetAnchor, Field speed, Field nullAt, BooleanSupplier cancelled, EdgeCosts costs) {
        EdgeCosts edgeCosts = costs != null ? costs : new EdgeCosts(speed);
        List<double[]> head = approach(sx, sy, sz, nullAt, cancelled);
        check(cancelled);
        double[] entryPoint = head.get(head.size() - 1);
        Attach from = nearestAttach(entryPoint[0], entryPoint[1], entryPoint[2]);
        Attach to = nearestAttach(tx, ty, tz);
        List<double[]> path = new ArrayList<>();
        if (from == null || to == null) {
            path.add(new double[] {sx, sy, sz});
            path.add(new double[] {tx, ty, tz});
            return path;
        }
        List<double[]> tail = new ArrayList<>();
        Edge[] spur = spurOf(targetAnchor);
        if (spur.length > 0) {
            tail.addAll(reversed(pointsOf(spur[0])));
        } else {
            tail.add(new double[] {to.x(), to.y(), to.z()});
            tail.add(new double[] {tx, ty, tz});
        }
        long[] startEnds = ends(from);
        long[] targetEnds = ends(to);
        List<List<double[]>> startLegs = List.of(towardStart(from), towardEnd(from));
        List<List<double[]>> targetLegs = List.of(reversed(towardStart(to)), reversed(towardEnd(to)));
        int minX = Math.min(keyX(startEnds[0]), keyX(targetEnds[0])) - ROUTE_MARGIN;
        int maxX = Math.max(keyX(startEnds[0]), keyX(targetEnds[0])) + ROUTE_MARGIN;
        int minY = Math.min(keyY(startEnds[0]), keyY(targetEnds[0])) - ROUTE_MARGIN;
        int maxY = Math.max(keyY(startEnds[0]), keyY(targetEnds[0])) + ROUTE_MARGIN;
        int minZ = Math.min(keyZ(startEnds[0]), keyZ(targetEnds[0])) - ROUTE_MARGIN;
        int maxZ = Math.max(keyZ(startEnds[0]), keyZ(targetEnds[0])) + ROUTE_MARGIN;
        Map<Long, Double> dist = new HashMap<>();
        Map<Long, Long> prev = new HashMap<>();
        Map<Long, Integer> entry = new HashMap<>();
        PriorityQueue<Item> queue = new PriorityQueue<>(BY_COST);
        for (int i = 0; i < 2; i++) {
            double c = cost(startLegs.get(i), speed);
            Double known = dist.get(startEnds[i]);
            if (known == null || c < known) {
                dist.put(startEnds[i], c);
                prev.put(startEnds[i], START);
                entry.put(startEnds[i], i);
                queue.add(new Item(c, startEnds[i]));
            }
        }
        Set<Long> done = new HashSet<>();
        while (!queue.isEmpty()) {
            check(cancelled);
            Item top = queue.poll();
            long node = top.node();
            if (!done.add(node)) {
                continue;
            }
            if (done.contains(targetEnds[0]) && done.contains(targetEnds[1])) {
                break;
            }
            long[] links = topology(node);
            Edge[] edges = edgesOf(node);
            for (int i = 0; i < links.length; i++) {
                int ox = keyX(links[i]);
                int oy = keyY(links[i]);
                int oz = keyZ(links[i]);
                if (ox < minX || ox > maxX || oy < minY || oy > maxY || oz < minZ || oz > maxZ) {
                    continue;
                }
                long next = links[i];
                if (done.contains(next)) {
                    continue;
                }
                double c = top.cost() + edgeCosts.of(node, i, edges);
                Double known = dist.get(next);
                if (known == null || c < known) {
                    dist.put(next, c);
                    prev.put(next, node);
                    queue.add(new Item(c, next));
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
            append(path, List.of(new double[] {from.x(), from.y(), from.z()}, new double[] {to.x(), to.y(), to.z()}));
        }
        append(path, tail);
        if (spur.length > 0) {
            append(path, List.of(new double[] {tx, ty, tz}));
        }
        return path;
    }
}
