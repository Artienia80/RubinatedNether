package corundum.rubinated_nether.utils;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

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
import java.util.function.Supplier;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
    public static final double CELL = 640.0;
    public static final double CELL_Y = 192.0;
    public static final double Y_ORIGIN = -64.0;
    public static final double BAND_MIN = -64.0;
    public static final double BAND_MAX = 320.0;
    public static final double BAND_FADE = 16.0;
    public static final double VOID_GAP = 64.0;
    public static final double BAND_SOFT = 48.0;
    public static final double BAND_PAD = 30.0;
    private static final int LAYERS = (int) Math.round((BAND_MAX - BAND_MIN) / CELL_Y);
    public static final double MIN_WIDTH = 30.0;
    public static final double MAX_WIDTH = 100.0;
    public static final double LOOP_CHANCE = 0.08;
    public static final double CURVE = 0.09;
    public static final double CURVE_Y = 0.06;
    public static final double VERT_STRETCH = 3.5;
    public static final double Y_SPREAD = 0.5;
    public static final double SEGMENT = 40.0;
    public static final double REACH = 200.0;
    public static final double SPUR_WIDTH = 50.0;
    public static final double SPUR_CURVE = 0.08;
    public static final double ROAM = 1.5;
    public static final double ROAM_Y = 0.45;
    public static final double LINK_FADE = 0.25;
    public static final double LENGTH_FADE = 0.15;
    public static final double ROUTABLE = 0.5;
    public static final double SPACING = 800.0;
    private static final int SPACING_RADIUS = 4;
    public static final double DRIFT_DAYS = 180.0;
    public static final double WANDER = 3.0;
    public static final double MASS_DRIFT = 0.7;
    private static final int BLOCK = 4;
    private static final double CHORD = 96.0;
    private static final double CHORD_DEPTH = 0.35;
    private static final int RADIUS = 3;
    private static final int RADIUS_Y = 2;
    private static final int LINK_RADIUS = 5;
    private static final int LOCAL_RADIUS = 4;
    private static final double BOUND_CURVE = 0.3;
    private static final double BOUND_SLACK = 450.0;
    private static final double[] OCTAVE_PERIOD = {1.0, 3.7, 13.3};
    private static final double[] OCTAVE_PHASE = {0.0, 0.31, 0.77};
    private static final double[] OCTAVE_WEIGHT = {0.2, 0.33, 0.47};
    private static final double MAX_EDGE = 2.6 * CELL;
    private static final int MAX_TOPOLOGY = 65536;
    private static final int MAX_CACHE = 8192;
    private static final Edge[] NO_EDGES = new Edge[0];
    private static final int BUILD_AT = (int) (RealmClock.BUCKET / 4);
    private static final int BUILD_AROUND = 1;
    private static final long SETTLE = 40L;

    static final class Frame {
        final long bucket;
        final RealmField.Placed nulls;
        private final BoundedCache<Long, double[]> roamed = new BoundedCache<>(MAX_TOPOLOGY);
        private final BoundedCache<Long, double[]> positions = new BoundedCache<>(MAX_TOPOLOGY);
        private final BoundedCache<Long, Links> topology = new BoundedCache<>(MAX_TOPOLOGY);
        private final BoundedCache<Long, Web> edges = new BoundedCache<>(MAX_CACHE);
        private final BoundedCache<Long, Edge[]> spurs = new BoundedCache<>(MAX_CACHE);
        private final BoundedCache<Long, Edge[]> local = new BoundedCache<>(MAX_CACHE);
        private final Set<Long> used = ConcurrentHashMap.newKeySet();
        private final Set<long[]> anchorsUsed = ConcurrentHashMap.newKeySet();
        private volatile boolean ready;
        private final long born = RealmClock.ticks();

        private Frame(long bucket) {
            this.bucket = bucket;
            this.nulls = new RealmField.Placed(bucket);
        }
    }

    private static final Object FRAME_LOCK = new Object();
    private static final ThreadLocal<Frame> PINNED = new ThreadLocal<>();
    private static final ExecutorService BUILDER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Realm Leyline Builder");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 2);
        return thread;
    });
    private static volatile Frame current;
    private static volatile Frame next;
    private static volatile double[] focus;

    static Frame frame() {
        Frame pinned = PINNED.get();
        if (pinned != null) {
            return pinned;
        }
        Frame held = current;
        long want = RealmClock.raw();
        if (held != null && held.bucket == want) {
            Frame queued = next;
            if ((queued == null || queued.bucket != want + 1) && Math.floorMod(RealmClock.ticks(), RealmClock.BUCKET) >= BUILD_AT && Math.abs(RealmClock.ticks() - held.born) >= SETTLE) {
                schedule(want + 1);
            }
            return held;
        }
        return advance(want);
    }

    private static Frame advance(long want) {
        synchronized (FRAME_LOCK) {
            Frame held = current;
            if (held == null) {
                held = new Frame(want);
                current = held;
                return held;
            }
            if (held.bucket == want) {
                return held;
            }
            Frame queued = next;
            // With ticks sped up a build can outlast its bucket. Publish it anyway while it is still ahead of what is
            // shown, then chase the clock; throwing it away would leave the field frozen for as long as the clock runs fast.
            if (queued != null && queued.ready && (queued.bucket == want || queued.bucket > held.bucket && queued.bucket < want)) {
                current = queued;
                next = null;
                lastPrefetch = Long.MIN_VALUE;
                if (queued.bucket != want) {
                    schedule(want);
                }
                return queued;
            }
            if (queued == null || queued.bucket != want && queued.ready) {
                schedule(want);
            }
            return held;
        }
    }

    private static void schedule(long bucket) {
        synchronized (FRAME_LOCK) {
            Frame from = current;
            Frame queued = next;
            if (from == null || queued != null && (queued.bucket == bucket || !queued.ready)) {
                return;
            }
            Frame target = new Frame(bucket);
            next = target;
            BUILDER.execute(() -> build(from, target));
        }
    }

    private static void build(Frame from, Frame target) {
        if (next != target) {
            return;
        }
        PINNED.set(target);
        try {
            for (long[] anchors : from.anchorsUsed) {
                spurIndex(anchors);
            }
            for (long cell : from.used) {
                localEdges(cell);
            }
            double[] at = focus;
            if (at != null) {
                for (int i = -BUILD_AROUND; i <= BUILD_AROUND; i++) {
                    for (int k = -BUILD_AROUND; k <= BUILD_AROUND; k++) {
                        for (int j = 0; j < LAYERS; j++) {
                            localEdges(key(cellX(at[0]) + i, j, cellZ(at[2]) + k));
                        }
                    }
                }
                RealmField.nullDepth(at[0], at[1], at[2]);
            }
        } finally {
            PINNED.remove();
            target.ready = true;
        }
    }

    private static <T> T pinned(Supplier<T> work) {
        if (PINNED.get() != null) {
            return work.get();
        }
        PINNED.set(frame());
        try {
            return work.get();
        } finally {
            PINNED.remove();
        }
    }

    static void reseed() {
        synchronized (FRAME_LOCK) {
            current = null;
            next = null;
            focus = null;
        }
        for (int i = 0; i < SPUR_INDEXES.length(); i++) {
            SPUR_INDEXES.set(i, null);
        }
        synchronized (SPUR_LOCK) {
            building = null;
        }
        lastPrefetch = Long.MIN_VALUE;
    }

    public record Sample(double heat, double away) {
    }

    private record Links(long[] cells, float[] strength) {
    }

    private record Web(Links links, Edge[] edges) {
    }

    private static final Links NO_LINKS = new Links(new long[0], new float[0]);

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

    private static boolean inBand(int layer) {
        return layer >= 0 && layer < LAYERS;
    }

    public static double outsideBand(double y) {
        double d = y > BAND_MAX ? y - BAND_MAX - VOID_GAP : BAND_MIN - VOID_GAP - y;
        return d <= 0.0 ? 0.0 : smooth(d / BAND_FADE);
    }

    public static boolean beyondLeylines(double y) {
        return y >= BAND_MAX + BAND_FADE || y <= BAND_MIN - BAND_FADE;
    }

    public static double voidTop() {
        return BAND_MAX + VOID_GAP + BAND_FADE * 0.5;
    }

    public static double voidBottom() {
        return BAND_MIN - VOID_GAP - BAND_FADE * 0.5;
    }

    private static double fold(double y) {
        double hi = BAND_MAX - BAND_PAD - BAND_SOFT;
        double lo = BAND_MIN + BAND_PAD + BAND_SOFT;
        if (y > hi) {
            return hi + BAND_SOFT * Math.sin((y - hi) / BAND_SOFT);
        }
        if (y < lo) {
            return lo - BAND_SOFT * Math.sin((lo - y) / BAND_SOFT);
        }
        return y;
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

    private static double smooth(double v) {
        double c = Math.min(1.0, Math.max(0.0, v));
        return c * c * (3.0 - 2.0 * c);
    }

    private static double roam(long cell, double t, int salt) {
        double sum = 0.0;
        for (int o = 0; o < OCTAVE_PERIOD.length; o++) {
            sum += OCTAVE_WEIGHT[o] * RealmDrift.signed(t / OCTAVE_PERIOD[o] + OCTAVE_PHASE[o], keyX(cell), keyY(cell), keyZ(cell), salt + o);
        }
        return sum;
    }

    private static double[] roamed(long cell) {
        double[] cached = frame().roamed.get(cell);
        if (cached != null) {
            return cached;
        }
        double t = RealmClock.days(frame().bucket) / DRIFT_DAYS;
        double[] p = {
                nodeX(cell) + ROAM * CELL * roam(cell, t, 200),
                nodeY(cell) + ROAM_Y * CELL_Y * roam(cell, t, 210),
                nodeZ(cell) + ROAM * CELL * roam(cell, t, 220)
        };
        frame().roamed.put(cell, p);
        return p;
    }

    private static double[] position(long cell) {
        double[] cached = frame().positions.get(cell);
        if (cached != null) {
            return cached;
        }
        double[] self = roamed(cell);
        double pushX = 0.0;
        double pushZ = 0.0;
        for (int i = -SPACING_RADIUS; i <= SPACING_RADIUS; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int k = -SPACING_RADIUS; k <= SPACING_RADIUS; k++) {
                    if (i == 0 && j == 0 && k == 0) {
                        continue;
                    }
                    if (!inBand(keyY(cell) + j)) {
                        continue;
                    }
                    double[] other = roamed(key(keyX(cell) + i, keyY(cell) + j, keyZ(cell) + k));
                    double dx = self[0] - other[0];
                    double dy = (self[1] - other[1]) * VERT_STRETCH;
                    double dz = self[2] - other[2];
                    double d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 >= SPACING * SPACING || d2 < 1.0) {
                        continue;
                    }
                    double d = Math.sqrt(d2);
                    double f = 0.5 * (SPACING - d) / d;
                    pushX += dx * f;
                    pushZ += dz * f;
                }
            }
        }
        double[] p = {self[0] + pushX, self[1], self[2] + pushZ};
        frame().positions.put(cell, p);
        return p;
    }

    private static Links topology(long cell) {
        Links cached = frame().topology.get(cell);
        if (cached != null) {
            return cached;
        }
        int cx = keyX(cell);
        int cy = keyY(cell);
        int cz = keyZ(cell);
        if (!inBand(cy)) {
            frame().topology.put(cell, NO_LINKS);
            return NO_LINKS;
        }
        double[] self = position(cell);
        double selfY = self[1] * VERT_STRETCH;
        double maxEdge2 = MAX_EDGE * MAX_EDGE;
        int limit = (LINK_RADIUS * 2 + 1) * (LINK_RADIUS * 2 + 1) * (RADIUS_Y * 2 + 1);
        long[] cells = new long[limit];
        double[] px = new double[limit];
        double[] py = new double[limit];
        double[] pz = new double[limit];
        double[] d2 = new double[limit];
        int n = 0;
        for (int i = -LINK_RADIUS; i <= LINK_RADIUS; i++) {
            for (int j = -RADIUS_Y; j <= RADIUS_Y; j++) {
                for (int k = -LINK_RADIUS; k <= LINK_RADIUS; k++) {
                    if (i == 0 && j == 0 && k == 0) {
                        continue;
                    }
                    if (!inBand(cy + j)) {
                        continue;
                    }
                    long c = key(cx + i, cy + j, cz + k);
                    double[] p = position(c);
                    double dx = p[0] - self[0];
                    double dy = p[1] * VERT_STRETCH - selfY;
                    double dz = p[2] - self[2];
                    double dist2 = dx * dx + dy * dy + dz * dz;
                    if (dist2 >= maxEdge2 || dist2 < 1.0) {
                        continue;
                    }
                    cells[n] = c;
                    px[n] = p[0];
                    py[n] = p[1] * VERT_STRETCH;
                    pz[n] = p[2];
                    d2[n] = dist2;
                    n++;
                }
            }
        }
        long[] out = new long[n];
        float[] strength = new float[n];
        int found = 0;
        double floor = 1.0 - LINK_FADE;
        for (int c = 0; c < n; c++) {
            double mx = (self[0] + px[c]) * 0.5;
            double my = (selfY + py[c]) * 0.5;
            double mz = (self[2] + pz[c]) * 0.5;
            double radius2 = d2[c] * 0.25;
            double loop = before(cell, cells[c]) ? pairHash(cell, cells[c], 3) : pairHash(cells[c], cell, 3);
            boolean looped = loop < LOOP_CHANCE;
            double lune = Double.MAX_VALUE;
            double ball = Double.MAX_VALUE;
            for (int r = 0; r < n; r++) {
                if (r == c) {
                    continue;
                }
                double bx = px[r] - px[c];
                double by = py[r] - py[c];
                double bz = pz[r] - pz[c];
                lune = Math.min(lune, Math.max(d2[r], bx * bx + by * by + bz * bz) / d2[c]);
                if (looped) {
                    double gx = px[r] - mx;
                    double gy = py[r] - my;
                    double gz = pz[r] - mz;
                    ball = Math.min(ball, (gx * gx + gy * gy + gz * gz) / radius2);
                }
                if (lune <= floor * floor && (!looped || ball <= floor * floor)) {
                    break;
                }
            }
            double s = smooth((Math.sqrt(lune) - floor) / LINK_FADE);
            if (looped) {
                s = Math.max(s, smooth((Math.sqrt(ball) - floor) / LINK_FADE));
            }
            s *= smooth((MAX_EDGE - Math.sqrt(d2[c])) / (LENGTH_FADE * MAX_EDGE));
            if (s > 0.01) {
                out[found] = cells[c];
                strength[found] = (float) s;
                found++;
            }
        }
        Links result = new Links(java.util.Arrays.copyOf(out, found), java.util.Arrays.copyOf(strength, found));
        frame().topology.put(cell, result);
        return result;
    }

    private static double degree(long cell) {
        double sum = 0.0;
        for (float s : topology(cell).strength()) {
            sum += s;
        }
        return sum;
    }

    private static double driftMass(long cell, double t) {
        double swing = 1.0 + MASS_DRIFT * RealmDrift.signed(t + 5.0, keyX(cell), keyY(cell), keyZ(cell), 14);
        return Math.min(1.0, Math.max(0.0, mass(cell) * swing));
    }

    private static double mass(long cell) {
        double u1 = Math.max(hash(keyX(cell), keyY(cell), keyZ(cell), 5), 1.0E-6);
        double u2 = hash(keyX(cell), keyY(cell), keyZ(cell), 6);
        double gauss = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
        double v = Math.exp(0.45 * gauss) * (0.6 + degree(cell));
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
                double ampA = length / Math.pow(k, 2.0);
                double ampB = length / Math.pow(k, 2.4);
                offA += ampA * curveA * Math.sin(Math.PI * k * t + phaseA[k]);
                offB += ampB * curveB * Math.sin(Math.PI * k * t + phaseB[k]);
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

    private static void relax(double[] values, int passes) {
        int last = values.length - 1;
        if (last < 2) {
            return;
        }
        double[] next = new double[values.length];
        for (int pass = 0; pass < passes; pass++) {
            next[0] = values[0];
            next[last] = values[last];
            for (int i = 1; i < last; i++) {
                next[i] = 0.25 * values[i - 1] + 0.5 * values[i] + 0.25 * values[i + 1];
            }
            System.arraycopy(next, 0, values, 0, values.length);
        }
    }

    private static Edge buildEdge(long a, long b, double days, double strength) {
        double drift = days / DRIFT_DAYS;
        double[] from = position(a);
        double[] to = position(b);
        double pax = from[0];
        double pay = from[1];
        double paz = from[2];
        double pbx = to[0];
        double pby = to[1];
        double pbz = to[2];
        double length = Math.sqrt((pbx - pax) * (pbx - pax) + (pby - pay) * (pby - pay) + (pbz - paz) * (pbz - paz));
        int n = Math.max(4, (int) Math.rint(length / SEGMENT));
        double[] phaseA = new double[4];
        double[] phaseB = new double[4];
        for (int k = 1; k <= 3; k++) {
            phaseA[k] = 2.0 * Math.PI * pairHash(a, b, 10 + k) + WANDER * RealmDrift.signed(drift, a, b, 0L, 100 + k);
            phaseB[k] = 2.0 * Math.PI * pairHash(a, b, 50 + k) + WANDER * RealmDrift.signed(drift, a, b, 0L, 150 + k);
        }
        double ma = driftMass(a, drift);
        double mb = driftMass(b, drift);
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
        RealmField.yieldLeylines(path[0], path[1], path[2], half);
        RealmNullSpheres.push(path[0], path[1], path[2], half);
        for (int i = 0; i <= n; i++) {
            path[1][i] = fold(path[1][i]);
        }
        relax(path[1], 5);
        relax(path[0], 2);
        relax(path[2], 2);
        if (strength < 1.0) {
            for (int i = 0; i <= n; i++) {
                half[i] *= smooth(2.0 * strength - Math.sin(Math.PI * i / n));
            }
        }
        return new Edge(path[0], path[1], path[2], half);
    }

    private static Web webOf(long cell) {
        double days = RealmClock.days(frame().bucket);
        Web cached = frame().edges.get(cell);
        if (cached != null) {
            return cached;
        }
        Links links = topology(cell);
        Web web = new Web(links, links.cells().length == 0 ? NO_EDGES : new Edge[links.cells().length]);
        frame().edges.put(cell, web);
        return web;
    }

    private static Edge edge(long cell, Web web, int i) {
        Edge built = web.edges()[i];
        if (built == null) {
            long other = web.links().cells()[i];
            double strength = web.links().strength()[i];
            double days = RealmClock.days(frame().bucket);
            built = before(cell, other) ? buildEdge(cell, other, days, strength) : buildEdge(other, cell, days, strength);
            web.edges()[i] = built;
        }
        return built;
    }

    /** heat: 1 on a filament's centre line, 0 at its edge. away: signed distance outside its edge (negative inside). */
    private static final class Last {
        double x;
        double y;
        double z;
        double cap;
        long epoch;
        Sample sample;
    }

    private static final ThreadLocal<Last> LAST = ThreadLocal.withInitial(Last::new);
    private static final ThreadLocal<Last> LAST_NEAR = ThreadLocal.withInitial(Last::new);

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
        focus = new double[] {x, y, z};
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
        CompletableFuture.runAsync(() -> pinned(() -> {
            try {
                for (int i = 1; i <= 3; i++) {
                    double t = i / 3.0;
                    long cell = key(cellX(x + (fx - x) * t), cellY(y + (fy - y) * t), cellZ(z + (fz - z) * t));
                    frame().used.add(cell);
                    localEdges(cell);
                }
            } finally {
                PREFETCHING.set(false);
            }
            return null;
        }), Util.backgroundExecutor());
    }

    public static Sample sample(double x, double y, double z) {
        Last last = LAST.get();
        Frame frame = frame();
        long now = frame.bucket;
        Sample held = last.sample;
        if (held != null && last.epoch == now && last.x == x && last.y == y && last.z == z) {
            return held;
        }
        double[] acc = {0.0, 1.0E9};
        long cell = key(cellX(x), cellY(y), cellZ(z));
        if (PINNED.get() == null) {
            frame.used.add(cell);
        }
        for (Edge e : pinned(() -> localEdges(cell))) {
            accumulate(e, x, y, z, acc);
        }
        Sample fresh = new Sample(acc[0], acc[1]);
        last.x = x;
        last.y = y;
        last.z = z;
        last.epoch = now;
        last.sample = fresh;
        return fresh;
    }

    public static Sample sampleNear(double x, double y, double z, double cap) {
        Last last = LAST_NEAR.get();
        Frame frame = frame();
        long now = frame.bucket;
        Sample held = last.sample;
        if (held != null && last.epoch == now && last.cap == cap && last.x == x && last.y == y && last.z == z) {
            return held;
        }
        double[] acc = {0.0, cap};
        long cell = key(cellX(x), cellY(y), cellZ(z));
        if (PINNED.get() == null) {
            frame.used.add(cell);
        }
        for (Edge e : pinned(() -> localEdges(cell))) {
            accumulate(e, x, y, z, acc);
        }
        Sample fresh = new Sample(acc[0], acc[1]);
        last.x = x;
        last.y = y;
        last.z = z;
        last.cap = cap;
        last.epoch = now;
        last.sample = fresh;
        return fresh;
    }

    public static Sample spurSampleNear(double x, double y, double z, long[] anchors, double cap) {
        double[] acc = {0.0, cap};
        if (anchors != null && anchors.length > 0) {
            if (PINNED.get() == null) {
                frame().anchorsUsed.add(anchors);
            }
            SpurIndex index = pinned(() -> spurIndex(anchors));
            for (int i : index.near(x, y, z)) {
                accumulate(index.edges[i], x, y, z, acc);
            }
        }
        return new Sample(acc[0], acc[1]);
    }

    public static Sample spurSample(double x, double y, double z, long[] anchors) {
        double[] acc = {0.0, 1.0E9};
        if (anchors != null && anchors.length > 0) {
            if (PINNED.get() == null) {
                frame().anchorsUsed.add(anchors);
            }
            SpurIndex index = pinned(() -> spurIndex(anchors));
            for (int i : index.near(x, y, z)) {
                accumulate(index.edges[i], x, y, z, acc);
            }
        }
        return new Sample(acc[0], acc[1]);
    }

    private static final double SPUR_GRID = 256.0;
    private static final int SPUR_GRID_MAX_CELLS = 4096;
    private static final AtomicReferenceArray<SpurIndex> SPUR_INDEXES = new AtomicReferenceArray<>(8);
    private static final AtomicInteger SPUR_NEXT = new AtomicInteger();

    private static final class SpurIndex {
        final long[] anchors;
        final long epoch;
        final Edge[] edges;
        final Map<Long, int[]> grid;
        final int[] wide;

        SpurIndex(long[] anchors) {
            this.anchors = anchors;
            this.epoch = frame().bucket;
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

    private record Building(long[] anchors, long epoch, CompletableFuture<SpurIndex> future) {
    }

    private static final Object SPUR_LOCK = new Object();
    private static Building building;

    private static SpurIndex cachedSpurIndex(long[] anchors) {
        long now = frame().bucket;
        for (int i = 0; i < SPUR_INDEXES.length(); i++) {
            SpurIndex cached = SPUR_INDEXES.get(i);
            if (cached != null && cached.anchors == anchors && cached.epoch == now) {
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
            long now = frame().bucket;
            if (building != null && building.anchors() == anchors && building.epoch() == now) {
                future = building.future();
            } else {
                future = new CompletableFuture<>();
                building = new Building(anchors, now, future);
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
        CompletableFuture.runAsync(() -> pinned(() -> spurIndex(anchors)), Util.backgroundExecutor());
        Frame queued = next;
        if (queued != null) {
            BUILDER.execute(() -> {
                PINNED.set(queued);
                try {
                    spurIndex(anchors);
                } finally {
                    PINNED.remove();
                }
            });
        }
    }

    public static Sample sample(double x, double y, double z, long[] anchors) {
        Sample base = sample(x, y, z);
        if (anchors == null || anchors.length == 0) {
            return base;
        }
        Sample spur = spurSample(x, y, z, anchors);
        return new Sample(Math.max(base.heat(), spur.heat()), Math.min(base.away(), spur.away()));
    }

    public static final class Raster {
        public static final float AWAY_CAP = 64.0F;
        public static final double LAYER_RANGE = 160.0;

        public static final float LAYER_MIN_ALPHA = 0.05F;

        public static float layerFade(float gap) {
            float u = Math.min(1.0F, Math.abs(gap) / (float) LAYER_RANGE);
            return LAYER_MIN_ALPHA + (1.0F - LAYER_MIN_ALPHA) * (1.0F - u * u * (3.0F - 2.0F * u));
        }
        private static final int MARGIN_CELLS = 4;
        public final int res;
        public final float[] heat;
        public final float[] away;
        public final float[] nulls;
        public final float[] upW;
        public final float[] upD;
        public final float[] downW;
        public final float[] downD;
        private boolean layers;
        private double originX;
        private double originZ;
        private double cell;
        private double y;
        private long[] anchors;
        private boolean wantAway;
        private boolean wantNulls;
        private long[] order = new long[0];
        private int next;
        private boolean spursDone;
        private int nullCursor;
        private boolean finished = true;
        private double geoX = Double.NaN;
        private double geoZ = Double.NaN;
        private double geoCell = Double.NaN;
        private long[] geoAnchors;
        private long geoBucket = Long.MIN_VALUE;
        private boolean candComplete;
        private boolean replaying;
        private int replayAt;
        private int candCount;
        private long[] candCell = new long[256];
        private Web[] candWeb = new Web[256];
        private int[] candLink = new int[256];
        private double[] candLo = new double[256];
        private double[] candHi = new double[256];

        public Raster(int res) {
            this.res = res;
            this.heat = new float[res * res];
            this.away = new float[res * res];
            this.nulls = new float[res * res];
            this.upW = new float[res * res];
            this.upD = new float[res * res];
            this.downW = new float[res * res];
            this.downD = new float[res * res];
        }

        public boolean finished() {
            return finished;
        }

        public void begin(double originX, double originZ, double cell, double y, long[] anchors, boolean wantNulls, boolean layers) {
            this.layers = layers;
            this.originX = originX;
            this.originZ = originZ;
            this.cell = cell;
            this.y = y;
            this.anchors = anchors;
            this.wantNulls = wantNulls;
            this.wantAway = wantNulls;
            java.util.Arrays.fill(heat, 0.0F);
            java.util.Arrays.fill(away, AWAY_CAP);
            java.util.Arrays.fill(nulls, 0.0F);
            java.util.Arrays.fill(upW, 0.0F);
            java.util.Arrays.fill(upD, 0.0F);
            java.util.Arrays.fill(downW, 0.0F);
            java.util.Arrays.fill(downD, 0.0F);
            long bucket = frame().bucket;
            if (candComplete && geoX == originX && geoZ == originZ && geoCell == cell && geoAnchors == anchors && geoBucket == bucket) {
                replaying = true;
                replayAt = 0;
                order = new long[0];
                next = 0;
                spursDone = false;
                nullCursor = 0;
                finished = false;
                return;
            }
            replaying = false;
            candComplete = false;
            candCount = 0;
            geoX = originX;
            geoZ = originZ;
            geoCell = cell;
            geoAnchors = anchors;
            geoBucket = bucket;
            double span = res * cell;
            int cx0 = cellX(originX) - MARGIN_CELLS;
            int cx1 = cellX(originX + span) + MARGIN_CELLS;
            int cz0 = cellZ(originZ) - MARGIN_CELLS;
            int cz1 = cellZ(originZ + span) + MARGIN_CELLS;
            int count = (cx1 - cx0 + 1) * (cz1 - cz0 + 1) * LAYERS;
            long[] keys = new long[count];
            double[] dist = new double[count];
            Integer[] index = new Integer[count];
            double midX = originX + span * 0.5;
            double midZ = originZ + span * 0.5;
            int n = 0;
            for (int cx = cx0; cx <= cx1; cx++) {
                for (int cz = cz0; cz <= cz1; cz++) {
                    double dx = (cx + 0.5) * CELL - midX;
                    double dz = (cz + 0.5) * CELL - midZ;
                    for (int cy = 0; cy < LAYERS; cy++) {
                        keys[n] = key(cx, cy, cz);
                        dist[n] = dx * dx + dz * dz;
                        index[n] = n;
                        n++;
                    }
                }
            }
            java.util.Arrays.sort(index, Comparator.comparingDouble((Integer i) -> dist[i]));
            order = new long[count];
            for (int i = 0; i < count; i++) {
                order[i] = keys[index[i]];
            }
            next = 0;
            spursDone = false;
            nullCursor = 0;
            finished = false;
        }

        public boolean step(long deadline) {
            if (finished) {
                return true;
            }
            Boolean done = pinned(() -> {
                if (replaying) {
                    while (replayAt < candCount) {
                        replayCandidate(replayAt++);
                        if ((replayAt & 63) == 0 && System.nanoTime() > deadline) {
                            return Boolean.FALSE;
                        }
                    }
                } else {
                    while (next < order.length) {
                        gatherCell(order[next++]);
                        if (System.nanoTime() > deadline) {
                            return Boolean.FALSE;
                        }
                    }
                    candComplete = true;
                }
                if (!spursDone) {
                    if (anchors != null && anchors.length > 0) {
                        for (Edge e : spurIndex(anchors).edges) {
                            splat(e);
                        }
                    }
                    spursDone = true;
                }
                if (wantNulls) {
                    int[] cursor = {nullCursor};
                    boolean complete = RealmField.rasterizeNulls(originX, originZ, cell, res, y, nulls, cursor, deadline);
                    nullCursor = cursor[0];
                    return complete;
                }
                return Boolean.TRUE;
            });
            finished = done;
            return finished;
        }

        private void gatherCell(long cell) {
            Web web = webOf(cell);
            long[] links = web.links().cells();
            if (links.length == 0) {
                return;
            }
            double[] p = position(cell);
            double span = res * this.cell;
            double pad = this.cell;
            double yReach = layers ? LAYER_RANGE : 0.0;
            for (int n = 0; n < links.length; n++) {
                if (!before(cell, links[n])) {
                    continue;
                }
                double[] q = position(links[n]);
                double margin = BOUND_CURVE * Math.sqrt((q[0] - p[0]) * (q[0] - p[0]) + (q[1] - p[1]) * (q[1] - p[1]) + (q[2] - p[2]) * (q[2] - p[2])) + BOUND_SLACK + pad;
                if (Math.max(p[0], q[0]) + margin < originX || Math.min(p[0], q[0]) - margin > originX + span
                        || Math.max(p[2], q[2]) + margin < originZ || Math.min(p[2], q[2]) - margin > originZ + span) {
                    continue;
                }
                double lo = Math.min(p[1], q[1]) - margin;
                double hi = Math.max(p[1], q[1]) + margin;
                remember(cell, web, n, lo, hi);
                if (hi < y - yReach || lo > y + yReach) {
                    continue;
                }
                splat(edge(cell, web, n));
            }
        }

        private void remember(long cell, Web web, int n, double lo, double hi) {
            if (candCount == candCell.length) {
                int size = candCount * 2;
                candCell = java.util.Arrays.copyOf(candCell, size);
                candWeb = java.util.Arrays.copyOf(candWeb, size);
                candLink = java.util.Arrays.copyOf(candLink, size);
                candLo = java.util.Arrays.copyOf(candLo, size);
                candHi = java.util.Arrays.copyOf(candHi, size);
            }
            candCell[candCount] = cell;
            candWeb[candCount] = web;
            candLink[candCount] = n;
            candLo[candCount] = lo;
            candHi[candCount] = hi;
            candCount++;
        }

        private void replayCandidate(int i) {
            double yReach = layers ? LAYER_RANGE : 0.0;
            if (candHi[i] < y - yReach || candLo[i] > y + yReach) {
                return;
            }
            splat(edge(candCell[i], candWeb[i], candLink[i]));
        }

        private void splat(Edge e) {
            splatPlane(e, y, heat, wantAway ? away : null);
            if (layers) {
                splatLayers(e);
            }
        }

        private void splatLayers(Edge e) {
            double span = res * cell;
            if (y < e.minY - LAYER_RANGE || y > e.maxY + LAYER_RANGE || e.maxX < originX - cell || e.minX > originX + span + cell || e.maxZ < originZ - cell || e.minZ > originZ + span + cell) {
                return;
            }
            int segments = e.x.length - 1;
            for (int s = 0; s < segments; s++) {
                double x0 = e.x[s];
                double y0 = e.y[s];
                double z0 = e.z[s];
                double sx = e.x[s + 1] - x0;
                double sy = e.y[s + 1] - y0;
                double sz = e.z[s + 1] - z0;
                double h0 = e.half[s];
                double h1 = e.half[s + 1];
                double hm = Math.max(h0, h1);
                if (hm < 1.0 || Math.max(y0, y0 + sy) + hm < y - LAYER_RANGE || Math.min(y0, y0 + sy) - hm > y + LAYER_RANGE) {
                    continue;
                }
                double reach = Math.max(hm, cell);
                int i0 = Math.max(0, (int) Math.floor((Math.min(x0, x0 + sx) - reach - originX) / cell - 0.5));
                int i1 = Math.min(res - 1, (int) Math.ceil((Math.max(x0, x0 + sx) + reach - originX) / cell - 0.5));
                int j0 = Math.max(0, (int) Math.floor((Math.min(z0, z0 + sz) - reach - originZ) / cell - 0.5));
                int j1 = Math.min(res - 1, (int) Math.ceil((Math.max(z0, z0 + sz) + reach - originZ) / cell - 0.5));
                double flat2 = sx * sx + sz * sz;
                for (int j = j0; j <= j1; j++) {
                    double z = originZ + (j + 0.5) * cell;
                    for (int i = i0; i <= i1; i++) {
                        double x = originX + (i + 0.5) * cell;
                        double t = flat2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - x0) * sx + (z - z0) * sz) / flat2));
                        double ex = x - (x0 + t * sx);
                        double ez = z - (z0 + t * sz);
                        double h = h0 * (1.0 - t) + h1 * t;
                        if (h < 1.0) {
                            continue;
                        }
                        double flat = Math.sqrt(ex * ex + ez * ez);
                        double wide = Math.max(h, cell);
                        if (flat >= wide) {
                            continue;
                        }
                        double vertical = Math.sqrt(Math.max(0.0, h * h - flat * flat));
                        double offset = y0 + t * sy - y;
                        double gap = Math.max(0.0, Math.abs(offset) - vertical);
                        if (gap >= LAYER_RANGE) {
                            continue;
                        }
                        double reachT = gap / LAYER_RANGE;
                        float w = (float) RealmCompression.leylineScale(1.0 - flat / wide);
                        float score = w * layerFade((float) gap);
                        int n = j * res + i;
                        if (offset >= 0.0) {
                            if (score > upW[n] * layerFade(upD[n])) {
                                upW[n] = w;
                                upD[n] = (float) gap;
                            }
                        } else if (score > downW[n] * layerFade(downD[n])) {
                            downW[n] = w;
                            downD[n] = (float) gap;
                        }
                    }
                }
            }
        }

        private void splatPlane(Edge e, double y, float[] heat, float[] away) {
            boolean wantAway = away != null;
            double span = res * cell;
            double extra = wantAway ? AWAY_CAP : 0.0;
            if (y < e.minY - extra || y > e.maxY + extra || e.maxX + extra < originX - cell || e.minX - extra > originX + span + cell || e.maxZ + extra < originZ - cell || e.minZ - extra > originZ + span + cell) {
                return;
            }
            int segments = e.x.length - 1;
            for (int s = 0; s < segments; s++) {
                double x0 = e.x[s];
                double y0 = e.y[s];
                double z0 = e.z[s];
                double sx = e.x[s + 1] - x0;
                double sy = e.y[s + 1] - y0;
                double sz = e.z[s + 1] - z0;
                double h0 = e.half[s];
                double h1 = e.half[s + 1];
                double hm = Math.max(h0, h1);
                if (hm < 1.0 || y < Math.min(y0, y0 + sy) - hm - extra || y > Math.max(y0, y0 + sy) + hm + extra) {
                    continue;
                }
                double reach = Math.max(hm, cell) + extra;
                int i0 = Math.max(0, (int) Math.floor((Math.min(x0, x0 + sx) - reach - originX) / cell - 0.5));
                int i1 = Math.min(res - 1, (int) Math.ceil((Math.max(x0, x0 + sx) + reach - originX) / cell - 0.5));
                int j0 = Math.max(0, (int) Math.floor((Math.min(z0, z0 + sz) - reach - originZ) / cell - 0.5));
                int j1 = Math.min(res - 1, (int) Math.ceil((Math.max(z0, z0 + sz) + reach - originZ) / cell - 0.5));
                double len2 = sx * sx + sy * sy + sz * sz;
                for (int j = j0; j <= j1; j++) {
                    double z = originZ + (j + 0.5) * cell;
                    for (int i = i0; i <= i1; i++) {
                        double x = originX + (i + 0.5) * cell;
                        double t = len2 <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((x - x0) * sx + (y - y0) * sy + (z - z0) * sz) / len2));
                        double ex = x - (x0 + t * sx);
                        double ey = y - (y0 + t * sy);
                        double ez = z - (z0 + t * sz);
                        double h = h0 * (1.0 - t) + h1 * t;
                        if (h < 1.0) {
                            continue;
                        }
                        int n = j * res + i;
                        if (wantAway) {
                            float a = (float) (Math.sqrt(ex * ex + ey * ey + ez * ez) - h);
                            if (a < away[n]) {
                                away[n] = a;
                            }
                        }
                        double wide = Math.max(h, cell);
                        double q = (ex * ex + ez * ez) / (wide * wide) + ey * ey / (h * h);
                        if (q >= 1.0) {
                            continue;
                        }
                        float v = (float) (1.0 - Math.sqrt(q));
                        if (v > heat[n]) {
                            heat[n] = v;
                        }
                    }
                }
            }
        }
    }

    public static double heat(double x, double y, double z, long[] anchors) {
        return RealmNullSpheres.depth(x, y, z) > 0.0 ? 0.0 : sample(x, y, z, anchors).heat();
    }

    public static double away(double x, double y, double z) {
        return sample(x, y, z).away();
    }

    public static List<double[]> chords(double x, double y, double z, long[] anchors, double range, int max) {
        List<double[]> out = new ArrayList<>();
        for (Edge e : pinned(() -> localEdges(key(cellX(x), cellY(y), cellZ(z))))) {
            split(e, x, y, z, anchors, range, out);
        }
        if (anchors != null && anchors.length > 0) {
            SpurIndex index = pinned(() -> spurIndex(anchors));
            for (int i : index.near(x, y, z)) {
                split(index.edges[i], x, y, z, anchors, range, out);
            }
        }
        out.sort(Comparator.comparingDouble(c -> c[8]));
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    private static void split(Edge e, double x, double y, double z, long[] anchors, double range, List<double[]> out) {
        int from = 0;
        double start = 0.0;
        double run = 0.0;
        for (int i = 1; i < e.x.length; i++) {
            double sx = e.x[i] - e.x[i - 1];
            double sy = e.y[i] - e.y[i - 1];
            double sz = e.z[i] - e.z[i - 1];
            run += Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (run - start < CHORD && i < e.x.length - 1) {
                continue;
            }
            double ax = e.x[i] - e.x[from];
            double ay = e.y[i] - e.y[from];
            double az = e.z[i] - e.z[from];
            double len2 = ax * ax + ay * ay + az * az;
            int mid = (from + i) / 2;
            if (len2 > 1.0 && e.half[mid] >= 1.0 && RealmNullSpheres.depth(e.x[mid], e.y[mid], e.z[mid]) <= 0.0
                    && clear(e, from, anchors) && clear(e, mid, anchors) && clear(e, i, anchors)) {
                double t = Math.min(1.0, Math.max(0.0, ((x - e.x[from]) * ax + (y - e.y[from]) * ay + (z - e.z[from]) * az) / len2));
                double dx = e.x[from] + t * ax - x;
                double dy = e.y[from] + t * ay - y;
                double dz = e.z[from] + t * az - z;
                double away = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (away < range) {
                    out.add(new double[] {e.x[from], e.y[from], e.z[from], start, e.x[i], e.y[i], e.z[i], e.half[mid], away});
                }
            }
            from = i;
            start = run;
        }
    }

    private static boolean clear(Edge e, int i, long[] anchors) {
        return RealmField.depth(e.x[i], e.y[i], e.z[i], anchors) < CHORD_DEPTH;
    }

    public static Vec3 direction(double x, double y, double z, long[] anchors) {
        double[] best = {0.0, 0.0, 0.0, 0.0};
        for (Edge e : pinned(() -> localEdges(key(cellX(x), cellY(y), cellZ(z))))) {
            align(e, x, y, z, best);
        }
        if (anchors != null && anchors.length > 0) {
            SpurIndex index = pinned(() -> spurIndex(anchors));
            for (int i : index.near(x, y, z)) {
                align(index.edges[i], x, y, z, best);
            }
        }
        return best[0] > 0.0 ? new Vec3(best[1], best[2], best[3]) : null;
    }

    private static void align(Edge e, double x, double y, double z, double[] best) {
        for (int s = 0; s < e.x.length - 1; s++) {
            double sx = e.x[s + 1] - e.x[s];
            double sy = e.y[s + 1] - e.y[s];
            double sz = e.z[s + 1] - e.z[s];
            double len2 = sx * sx + sy * sy + sz * sz;
            if (len2 <= 0.0) {
                continue;
            }
            double t = Math.min(1.0, Math.max(0.0, ((x - e.x[s]) * sx + (y - e.y[s]) * sy + (z - e.z[s]) * sz) / len2));
            double ex = x - (e.x[s] + t * sx);
            double ey = y - (e.y[s] + t * sy);
            double ez = z - (e.z[s] + t * sz);
            double h = e.half[s] * (1.0 - t) + e.half[s + 1] * t;
            double near = h < 1.0 ? 0.0 : 1.0 - Math.sqrt(ex * ex + ey * ey + ez * ez) / h;
            if (near > best[0]) {
                double len = Math.sqrt(len2);
                best[0] = near;
                best[1] = sx / len;
                best[2] = sy / len;
                best[3] = sz / len;
            }
        }
    }

    private static void accumulate(Edge e, double x, double y, double z, double[] acc) {
        // A waystone's null sphere beats every leyline and spur: nothing of them reaches inside it
        if (RealmNullSpheres.depth(x, y, z) > 0.0) {
            return;
        }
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
                if (h < 1.0 || d2 >= reach * reach) {
                    continue;
                }
                double d = Math.sqrt(d2);
                acc[0] = Math.max(acc[0], Math.min(1.0, Math.max(0.0, 1.0 - d / h)));
                acc[1] = Math.min(acc[1], d - h);
            }
        }
    }

    private static Edge[] localEdges(long cell) {
        Edge[] cached = frame().local.get(cell);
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
        for (int i = -LOCAL_RADIUS; i <= LOCAL_RADIUS; i++) {
            for (int j = -RADIUS_Y; j <= RADIUS_Y; j++) {
                for (int k = -LOCAL_RADIUS; k <= LOCAL_RADIUS; k++) {
                    long other = key(cx + i, cy + j, cz + k);
                    Web web = webOf(other);
                    long[] links = web.links().cells();
                    for (int n = 0; n < links.length; n++) {
                        if (!before(other, links[n])) {
                            continue;
                        }
                        double[] p = position(other);
                        double[] q = position(links[n]);
                        double margin = BOUND_CURVE * Math.sqrt((q[0] - p[0]) * (q[0] - p[0]) + (q[1] - p[1]) * (q[1] - p[1]) + (q[2] - p[2]) * (q[2] - p[2])) + BOUND_SLACK;
                        if (Math.max(p[0], q[0]) + margin < loX || Math.min(p[0], q[0]) - margin > hiX
                                || Math.max(p[1], q[1]) + margin < loY || Math.min(p[1], q[1]) - margin > hiY
                                || Math.max(p[2], q[2]) + margin < loZ || Math.min(p[2], q[2]) - margin > hiZ) {
                            continue;
                        }
                        Edge e = edge(other, web, n);
                        if (e.maxX < loX || e.minX > hiX || e.maxY < loY || e.minY > hiY || e.maxZ < loZ || e.minZ > hiZ) {
                            continue;
                        }
                        out.add(e);
                    }
                }
            }
        }
        Edge[] result = out.toArray(new Edge[0]);
        frame().local.put(cell, result);
        return result;
    }

    private static Edge[] spurOf(long anchor) {
        Edge[] cached = frame().spurs.get(anchor);
        if (cached != null) {
            return cached;
        }
        Edge[] built = buildSpur(anchor);
        frame().spurs.put(anchor, built);
        return built;
    }

    private record Attach(long cell, long other, Edge edge, int segment, double t, double x, double y, double z, double away) {
    }

    private record Candidate(long cell, Web web, int index, double bound, int order) {
    }

    private static double gap(double v, double a, double b, double margin) {
        return Math.max(0.0, Math.max(Math.min(a, b) - margin - v, v - Math.max(a, b) - margin));
    }

    private static Attach nearestAttach(double ax, double ay, double az) {
        int cx = cellX(ax);
        int cy = cellY(ay);
        int cz = cellZ(az);
        List<Candidate> candidates = new ArrayList<>();
        for (int i = -LOCAL_RADIUS; i <= LOCAL_RADIUS; i++) {
            for (int j = -RADIUS_Y; j <= RADIUS_Y; j++) {
                for (int m = -LOCAL_RADIUS; m <= LOCAL_RADIUS; m++) {
                    long cell = key(cx + i, cy + j, cz + m);
                    Web web = webOf(cell);
                    for (int k = 0; k < web.edges().length; k++) {
                        if (web.links().strength()[k] <= ROUTABLE) {
                            continue;
                        }
                        double[] p = position(cell);
                        double[] q = position(web.links().cells()[k]);
                        double margin = BOUND_CURVE * Math.sqrt((q[0] - p[0]) * (q[0] - p[0]) + (q[1] - p[1]) * (q[1] - p[1]) + (q[2] - p[2]) * (q[2] - p[2])) + BOUND_SLACK;
                        double gx = gap(ax, p[0], q[0], margin);
                        double gy = gap(ay, p[1], q[1], margin);
                        double gz = gap(az, p[2], q[2], margin);
                        double bound = Math.sqrt(gx * gx + gy * gy + gz * gz) - MAX_WIDTH * 0.5;
                        candidates.add(new Candidate(cell, web, k, bound, candidates.size()));
                    }
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::bound));
        Attach best = null;
        int bestOrder = Integer.MAX_VALUE;
        for (Candidate candidate : candidates) {
            if (best != null && candidate.bound() > best.away()) {
                break;
            }
            long cell = candidate.cell();
            Web web = candidate.web();
            int k = candidate.index();
            Edge e = edge(cell, web, k);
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
                if (best == null || away < best.away() || away == best.away() && candidate.order() < bestOrder) {
                    best = new Attach(cell, web.links().cells()[k], e, s, t, px, py, pz, away);
                    bestOrder = candidate.order();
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

    private static int edgeIndex(long[] links, long other) {
        for (int i = 0; i < links.length; i++) {
            if (links[i] == other) {
                return i;
            }
        }
        return -1;
    }

    private static long[] ends(Attach a) {
        return before(a.cell(), a.other()) ? new long[] {a.cell(), a.other()} : new long[] {a.other(), a.cell()};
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
        Edge e = a.edge();
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {a.x(), a.y(), a.z()});
        for (int s = a.segment(); s >= 0; s--) {
            out.add(point(e, s));
        }
        return out;
    }

    private static List<double[]> towardEnd(Attach a) {
        Edge e = a.edge();
        List<double[]> out = new ArrayList<>();
        out.add(new double[] {a.x(), a.y(), a.z()});
        for (int s = a.segment() + 1; s < e.x.length; s++) {
            out.add(point(e, s));
        }
        return out;
    }

    private static List<double[]> between(Attach from, Attach to) {
        Edge e = from.edge();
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
        Web web = webOf(from);
        int index = edgeIndex(web.links().cells(), to);
        if (index < 0) {
            return null;
        }
        List<double[]> out = pointsOf(edge(from, web, index));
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

        private long built = Long.MIN_VALUE;

        public EdgeCosts(Field speed) {
            this.speed = speed;
        }

        double of(long node, int index, Web web) {
            long now = frame().bucket;
            if (now != built) {
                cells.clear();
                built = now;
            }
            double[] row = cells.get(node);
            if (row == null || row.length != web.edges().length) {
                row = new double[web.edges().length];
                java.util.Arrays.fill(row, Double.NaN);
                cells.put(node, row);
            }
            double c = row[index];
            if (Double.isNaN(c)) {
                c = cost(pointsOf(edge(node, web, index)), speed);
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
        return pinned(() -> routeIn(sx, sy, sz, tx, ty, tz, targetAnchor, speed, nullAt, cancelled, costs));
    }

    private static List<double[]> routeIn(double sx, double sy, double sz, double tx, double ty, double tz, long targetAnchor, Field speed, Field nullAt, BooleanSupplier cancelled, EdgeCosts costs) {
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
            Web web = webOf(node);
            long[] links = web.links().cells();
            for (int i = 0; i < links.length; i++) {
                if (web.links().strength()[i] <= ROUTABLE) {
                    continue;
                }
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
                double c = top.cost() + edgeCosts.of(node, i, web);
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
