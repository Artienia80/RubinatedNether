package corundum.rubinated_nether.utils;

import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RealmField {
    public static final double BREAK_DEPTH = 0.99;
    public static final double BREAK_MARGIN = 1.0;
    public static final double BREAK_MARGIN_Y = 0.5;
    public static final double NULL_FLATTEN = 2.5;
    public static final double BLOB_CELL = 260.0;
    public static final double BLOB_CHANCE = 0.5;
    public static final double CORE_MAX = 120.0;
    public static final double CORE_RARITY = Math.log(10.0) / Math.log(2.0);
    public static final double CORE_MEAN = 40.5;
    public static final double CORE_MIN = CORE_MEAN * (CORE_RARITY - 1.0) / CORE_RARITY;
    public static final double PLATEAU_CORE = 14.0;
    public static final double GRID_CORE = 220.0;
    public static final double PLATEAU_MIN = 4.0;
    public static final double PLATEAU_MAX = 37.5;
    public static final double RAMP_BASE = 36.0;
    public static final double RAMP_SCALE = 0.5;
    public static final double SHAPE_WARP = 30.0;
    public static final double NULL_DRIFT = 250.0;
    public static final double NULL_DRIFT_DAYS = 6.0;
    public static final double NULL_SIZE_DRIFT = 0.2;
    public static final double SHAPE_DRIFT = 0.5;
    public static final double YIELD_FACTOR = 0.8;
    public static final double YIELD_MAX = 120.0;
    public static final double YIELD_CAP = 320.0;
    private static final double YIELD_MARGIN = 620.0;
    private static final double GATHER_CELL = 1040.0;
    private static final double DRIFT_SPAN = Math.max(NULL_DRIFT, NULL_DRIFT * NULL_FLATTEN * 0.5);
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

    record Blob(double x, double y, double z, double core) {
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

    private static Blob placeBlob(int cx, int cy, int cz) {
        if (lattice(cx, cy, cz, 10) >= BLOB_CHANCE) {
            return NONE;
        }
        double core = CORE_MIN * Math.pow(1.0 - lattice(cx, cy, cz, 11), -1.0 / CORE_RARITY);
        if (core > GRID_CORE) {
            return NONE;
        }
        double px = (cx + 0.1 + 0.8 * lattice(cx, cy, cz, 12)) * BLOB_CELL;
        double py = (cy + 0.1 + 0.8 * lattice(cx, cy, cz, 13)) * BLOB_CELL;
        double pz = (cz + 0.1 + 0.8 * lattice(cx, cy, cz, 14)) * BLOB_CELL;
        return new Blob(px, py, pz, core);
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

    static final class Placed {
        final long bucket;
        final Map<Long, Blob> blobs = new ConcurrentHashMap<>();
        final Map<Long, Blob[]> gathered = new ConcurrentHashMap<>();

        Placed(long bucket) {
            this.bucket = bucket;
        }
    }

    private static Blob drifted(int cx, int cy, int cz, long bucket) {
        return driftedAt(cx, cy, cz, RealmClock.days(bucket));
    }

    private static Blob driftedAt(int cx, int cy, int cz, double days) {
        Blob home = blobAt(cx, cy, cz);
        if (home.core < 0.0) {
            return home;
        }
        double k = days / NULL_DRIFT_DAYS;
        double dx = NULL_DRIFT * RealmDrift.signed(k, cx, cy, cz, 31);
        double dy = NULL_DRIFT * 0.5 * NULL_FLATTEN * RealmDrift.signed(k, cx, cy, cz, 32);
        double dz = NULL_DRIFT * RealmDrift.signed(k, cx, cy, cz, 33);
        double size = 1.0 + NULL_SIZE_DRIFT * RealmDrift.signed(k + 7.0, cx, cy, cz, 34);
        return new Blob(home.x + dx, home.y + dy, home.z + dz, home.core * size);
    }

    private static final double GIANT_CELL = BLOB_CELL * 8.0;
    private static final int GIANT_TIERS = 20;
    private static final double GIANT_CHANCE = BLOB_CHANCE * Math.pow(GRID_CORE / CORE_MIN, -CORE_RARITY) * 512.0 * 0.9;

    private record Giant(Blob blob, long cell) {
    }

    private static List<Giant> giants(double loX, double loY, double loZ, double hiX, double hiY, double hiZ, double margin, double days) {
        double k = days / NULL_DRIFT_DAYS;
        List<Giant> out = new ArrayList<>();
        for (int tier = 0; tier < GIANT_TIERS; tier++) {
            double scale = 1 << tier;
            double size = GIANT_CELL * scale;
            double low = GRID_CORE * scale;
            double widest = low * 2.0 * (1.0 + NULL_SIZE_DRIFT);
            double span = widest + (RAMP_BASE + RAMP_SCALE * widest) * 1.3 + NULL_DRIFT * NULL_FLATTEN * 0.5 + margin;
            double chance = GIANT_CHANCE * Math.pow(0.8, tier);
            int salt = 100 + tier * 8;
            for (int cx = Mth.floor((loX - span) / size); cx <= Mth.floor((hiX + span) / size); cx++) {
                for (int cy = Mth.floor((loY - span) / size); cy <= Mth.floor((hiY + span) / size); cy++) {
                    for (int cz = Mth.floor((loZ - span) / size); cz <= Mth.floor((hiZ + span) / size); cz++) {
                        if (lattice(cx, cy, cz, salt) >= chance) {
                            continue;
                        }
                        Blob blob = giantBlob(tier, cx, cy, cz, k);
                        double core = blob.core;
                        double x = blob.x;
                        double y = blob.y;
                        double z = blob.z;
                        double reach = core + (RAMP_BASE + RAMP_SCALE * core) * 1.3 + margin;
                        double ex = Math.max(Math.max(loX - x, 0.0), x - hiX);
                        double ey = Math.max(Math.max(loY - y, 0.0), y - hiY);
                        double ez = Math.max(Math.max(loZ - z, 0.0), z - hiZ);
                        if (ex * ex + ey * ey + ez * ez <= reach * reach) {
                            long cell = BlockPos.asLong(cx, 512 + tier * 64 + Math.floorMod(cy, 64), cz);
                            out.add(new Giant(blob, cell));
                        }
                    }
                }
            }
        }
        return out;
    }

    private static Blob giantBlob(int tier, int cx, int cy, int cz, double k) {
        double scale = 1 << tier;
        double size = GIANT_CELL * scale;
        int salt = 100 + tier * 8;
        double core = GRID_CORE * scale * Math.pow(1.0 - 0.9 * lattice(cx, cy, cz, salt + 1), -1.0 / CORE_RARITY);
        core *= 1.0 + NULL_SIZE_DRIFT * RealmDrift.signed(k + 7.0, cx, cy, cz, salt + 2);
        double x = (cx + 0.1 + 0.8 * lattice(cx, cy, cz, salt + 3)) * size + NULL_DRIFT * RealmDrift.signed(k, cx, cy, cz, salt + 3);
        double y = (cy + 0.1 + 0.8 * lattice(cx, cy, cz, salt + 4)) * size + NULL_DRIFT * 0.5 * NULL_FLATTEN * RealmDrift.signed(k, cx, cy, cz, salt + 4);
        double z = (cz + 0.1 + 0.8 * lattice(cx, cy, cz, salt + 5)) * size + NULL_DRIFT * RealmDrift.signed(k, cx, cy, cz, salt + 5);
        return new Blob(x, y, z, core);
    }

    /** Where the absence with this id is now. */
    public static Absence byCell(long cell) {
        int cx = BlockPos.getX(cell);
        int cy = BlockPos.getY(cell);
        int cz = BlockPos.getZ(cell);
        double days = RealmClock.ticks() / (double) RealmClock.DAY;
        Blob blob = cy >= 512
                ? giantBlob((cy - 512) / 64, cx, ((cy - 512) % 64 + 32) % 64 - 32, cz, days / NULL_DRIFT_DAYS)
                : driftedAt(cx, cy, cz, days);
        return new Absence(unwarped(blob, days * SHAPE_DRIFT), blob.core, cell);
    }

    private static Vec3 unwarped(Blob blob, double ts) {
        double px = blob.x;
        double py = blob.y;
        double pz = blob.z;
        for (int step = 0; step < CENTRE_STEPS; step++) {
            double nx = blob.x - warpX(px, py, pz, ts);
            double ny = blob.y - warpY(px, py, pz, ts);
            double nz = blob.z - warpZ(px, py, pz, ts);
            px = nx;
            py = ny;
            pz = nz;
        }
        return new Vec3(px, py / NULL_FLATTEN, pz);
    }

    private static Blob blobNow(int cx, int cy, int cz, long bucket) {
        return blobIn(RealmLeylines.frame().nulls, cx, cy, cz, bucket);
    }

    private static Blob blobIn(Placed current, int cx, int cy, int cz, long bucket) {
        if (current.bucket != bucket) {
            return drifted(cx, cy, cz, bucket);
        }
        long key = ((long) (cx & 0x1FFFFF) << 42) | ((long) (cy & 0x1FFFFF) << 21) | (cz & 0x1FFFFF);
        Blob held = current.blobs.get(key);
        return held != null ? held : current.blobs.computeIfAbsent(key, k -> drifted(cx, cy, cz, bucket));
    }

    private static final int NEAR_SLOTS = 256;
    private static final double WARP_MAX = SHAPE_WARP * Math.sqrt(3.0) + 1.0E-3;

    private static final class Cell {
        final Blob[] blobs;
        final double[] gate;

        Cell(Blob[] blobs, double[] gate) {
            this.blobs = blobs;
            this.gate = gate;
        }
    }

    private static final Cell EMPTY = new Cell(new Blob[0], new double[0]);

    private static final class Near {
        int gen = -1;
        long bucket = Long.MIN_VALUE;
        long lastKey = Long.MIN_VALUE;
        Cell last;
        final long[] keys = new long[NEAR_SLOTS];
        final Cell[] cells = new Cell[NEAR_SLOTS];

        Near() {
            Arrays.fill(keys, Long.MIN_VALUE);
        }

        void reset(int gen, long bucket) {
            Arrays.fill(keys, Long.MIN_VALUE);
            Arrays.fill(cells, null);
            lastKey = Long.MIN_VALUE;
            last = null;
            this.gen = gen;
            this.bucket = bucket;
        }
    }

    private static final ThreadLocal<Near> NEAR = ThreadLocal.withInitial(Near::new);

    private static Cell buildCell(int cx, int cy, int cz, long bucket) {
        Placed placed = RealmLeylines.frame().nulls;
        double loX = cx * BLOB_CELL;
        double loY = cy * BLOB_CELL;
        double loZ = cz * BLOB_CELL;
        Blob[] found = new Blob[343];
        double[] gates = new double[343];
        int n = 0;
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                for (int k = -3; k <= 3; k++) {
                    Blob blob = blobIn(placed, cx + i, cy + j, cz + k, bucket);
                    if (blob.core < 0.0) {
                        continue;
                    }
                    double ramp = (RAMP_BASE + RAMP_SCALE * blob.core) * 1.3;
                    double reach = blob.core + ramp + SHAPE_WARP + 8.0;
                    double ex = Math.max(Math.max(loX - blob.x, 0.0), blob.x - (loX + BLOB_CELL));
                    double ey = Math.max(Math.max(loY - blob.y, 0.0), blob.y - (loY + BLOB_CELL));
                    double ez = Math.max(Math.max(loZ - blob.z, 0.0), blob.z - (loZ + BLOB_CELL));
                    if (ex * ex + ey * ey + ez * ez <= reach * reach) {
                        double cut = (blob.core + ramp) * 1.0000001 + WARP_MAX;
                        found[n] = blob;
                        gates[n] = cut * cut;
                        n++;
                    }
                }
            }
        }
        for (Giant giant : giants(loX, loY, loZ, loX + BLOB_CELL, loY + BLOB_CELL, loZ + BLOB_CELL, SHAPE_WARP + 8.0, RealmClock.days(bucket))) {
            if (n == found.length) {
                break;
            }
            Blob blob = giant.blob();
            double cut = (blob.core + (RAMP_BASE + RAMP_SCALE * blob.core) * 1.3) * 1.0000001 + WARP_MAX;
            found[n] = blob;
            gates[n] = cut * cut;
            n++;
        }
        if (n == 0) {
            return EMPTY;
        }
        return new Cell(Arrays.copyOf(found, n), Arrays.copyOf(gates, n));
    }

    private static Cell cellFor(int cx, int cy, int cz) {
        Near near = NEAR.get();
        int gen = generation;
        long bucket = RealmClock.bucket();
        if (near.gen != gen || near.bucket != bucket) {
            near.reset(gen, bucket);
        }
        long key = cellKey(cx, cy, cz);
        if (key == near.lastKey) {
            return near.last;
        }
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> 56);
        Cell cell;
        if (near.keys[slot] == key) {
            cell = near.cells[slot];
        } else {
            cell = buildCell(cx, cy, cz, bucket);
            near.keys[slot] = key;
            near.cells[slot] = cell;
        }
        near.lastKey = key;
        near.last = cell;
        return cell;
    }

    public static double plateau(double core) {
        double size = Mth.clamp((core - PLATEAU_CORE) / (CORE_MAX * (1.0 + NULL_SIZE_DRIFT) - PLATEAU_CORE), 0.0, Double.MAX_VALUE);
        return PLATEAU_MIN + (PLATEAU_MAX - PLATEAU_MIN) * size;
    }

    static double falloff(double dist, double core, double ramp) {
        double inner = plateau(core);
        if (dist <= inner) {
            return 1.0;
        }
        double t = Mth.clamp(1.0 - (dist - inner) / (core - inner + ramp), 0.0, 1.0);
        return t * t * (2.0 - t);
    }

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
        double ramp = (RAMP_BASE + RAMP_SCALE * blob.core) * (0.7 + 0.6 * shape);
        return falloff(Math.sqrt(d2), blob.core, ramp);
    }

    private static final double WARP_SCALE = 1.0 / 120.0;
    private static final int CENTRE_STEPS = 6;

    private static double warpX(double x, double vy, double z, double ts) {
        return (noise(x * WARP_SCALE + 31.4, vy * WARP_SCALE + 5.3 + ts, z * WARP_SCALE - 17.2, 3) - 0.5) * 2.0 * SHAPE_WARP;
    }

    private static double warpY(double x, double vy, double z, double ts) {
        return (noise(x * WARP_SCALE + 7.7, vy * WARP_SCALE - 23.9 + ts, z * WARP_SCALE + 11.1, 5) - 0.5) * 2.0 * SHAPE_WARP;
    }

    private static double warpZ(double x, double vy, double z, double ts) {
        return (noise(x * WARP_SCALE - 9.1, vy * WARP_SCALE + 41.3 + ts, z * WARP_SCALE + 52.6, 4) - 0.5) * 2.0 * SHAPE_WARP;
    }

    public static List<Absence> absences(double x, double y, double z, double range, long[] anchors) {
        double days = RealmClock.ticks() / (double) RealmClock.DAY;
        double ts = days * SHAPE_DRIFT;
        double vy = y * NULL_FLATTEN;
        double widest = GRID_CORE * (1.0 + NULL_SIZE_DRIFT);
        double spanH = range + widest + NULL_DRIFT + SHAPE_WARP;
        double spanV = (range + NULL_DRIFT * 0.5) * NULL_FLATTEN + widest + SHAPE_WARP;
        List<Absence> out = new ArrayList<>();
        for (int cx = Mth.floor((x - spanH) / BLOB_CELL); cx <= Mth.floor((x + spanH) / BLOB_CELL); cx++) {
            for (int cy = Mth.floor((vy - spanV) / BLOB_CELL); cy <= Mth.floor((vy + spanV) / BLOB_CELL); cy++) {
                for (int cz = Mth.floor((z - spanH) / BLOB_CELL); cz <= Mth.floor((z + spanH) / BLOB_CELL); cz++) {
                    Blob blob = driftedAt(cx, cy, cz, days);
                    double reach = range + blob.core;
                    if (blob.core < 0.0
                            || Math.abs(blob.x - x) > reach + SHAPE_WARP
                            || Math.abs(blob.y - vy) > range * NULL_FLATTEN + blob.core + SHAPE_WARP
                            || Math.abs(blob.z - z) > reach + SHAPE_WARP) {
                        continue;
                    }
                    addAbsence(out, blob, BlockPos.asLong(cx, cy, cz), x, y, z, reach, ts, anchors);
                }
            }
        }
        for (Giant giant : giants(x, vy, z, x, vy, z, range * NULL_FLATTEN + SHAPE_WARP, days)) {
            addAbsence(out, giant.blob(), giant.cell(), x, y, z, range + giant.blob().core, ts, anchors);
        }
        for (long key : RealmNullSpheres.centres()) {
            Vec3 centre = Vec3.atCenterOf(BlockPos.of(key));
            double reach = range + RealmNullSpheres.RADIUS;
            if (centre.distanceToSqr(x, y, z) <= reach * reach) {
                // The flipped top bit keeps a sphere's id clear of the blob cell ids
                out.add(new Absence(centre, RealmNullSpheres.CORE, key ^ Long.MIN_VALUE));
            }
        }
        return out;
    }

    private static void addAbsence(List<Absence> out, Blob blob, long cell, double x, double y, double z, double reach, double ts, long[] anchors) {
        Vec3 centre = unwarped(blob, ts);
        if (centre.distanceToSqr(x, y, z) <= reach * reach
                && depth(centre.x, centre.y, centre.z, anchors) >= BREAK_DEPTH) {
            out.add(new Absence(centre, blob.core, cell));
        }
    }

    /** cell identifies the absence for good, however far it drifts. */
    public record Absence(Vec3 centre, double core, long cell) {
    }

    /** The first absence the sight line from eye to end passes through, or null. size is the width of its hit box. */
    public static Absence aimed(List<Absence> absences, Vec3 eye, Vec3 end, double size) {
        for (Absence absence : absences) {
            if (RealmNullSpheres.isCentre(BlockPos.containing(absence.centre()))) continue;
            AABB box = AABB.ofSize(absence.centre(), size, size, size);
            if (box.contains(eye) || box.clip(eye, end).isPresent()) {
                return absence;
            }
        }
        return null;
    }

    public static double humeDepth(double x, double y, double z, long[] anchors) {
        return Mth.clamp(-valueFrom(RealmProbe.at(x, y, z, anchors), x, y, z), 0.0, 1.0);
    }

    public static double nullDepth(double x, double y, double z) {
        return Math.max(RealmNullSpheres.depth(x, y, z), nullBase(x, y, z, true));
    }

    public static double nullDepthBlobs(double x, double y, double z) {
        return Math.max(RealmNullSpheres.depth(x, y, z), nullBase(x, y, z, false));
    }

    private static double nullBase(double x, double y, double z) {
        return nullBase(x, y, z, true);
    }

    private static double nullBase(double x, double y, double z, boolean band) {
        double vy = y * NULL_FLATTEN;
        Cell cell = cellFor(Mth.floor(x / BLOB_CELL), Mth.floor(vy / BLOB_CELL), Mth.floor(z / BLOB_CELL));
        Blob[] blobs = cell.blobs;
        double[] gate = cell.gate;
        int count = blobs.length;
        double best = 0.0;
        int first = -1;
        for (int n = 0; n < count; n++) {
            Blob blob = blobs[n];
            double dx = x - blob.x;
            double dy = vy - blob.y;
            double dz = z - blob.z;
            if (dx * dx + dy * dy + dz * dz <= gate[n]) {
                first = n;
                break;
            }
        }
        if (first >= 0) {
            double ts = RealmClock.ticks() / (double) RealmClock.DAY * SHAPE_DRIFT;
            double wx = x + warpX(x, vy, z, ts);
            double wy = vy + warpY(x, vy, z, ts);
            double wz = z + warpZ(x, vy, z, ts);
            double shape = noise(wx / 70.0, wy / 70.0 + ts, wz / 70.0, 2);
            for (int n = first; n < count; n++) {
                Blob blob = blobs[n];
                double dx = x - blob.x;
                double dy = vy - blob.y;
                double dz = z - blob.z;
                if (dx * dx + dy * dy + dz * dz <= gate[n]) {
                    best = Math.max(best, blobDepth(blob, wx, wy, wz, shape));
                }
            }
        }
        if (band) {
            best = Math.max(best, RealmLeylines.outsideBand(y));
        }
        if (best <= 0.0 || best >= 1.0) {
            return best;
        }
        return best * smooth(Mth.clamp(RealmLeylines.sampleNear(x, y, z, LEYLINE_CLEARANCE).away() / LEYLINE_CLEARANCE, 0.0, 1.0));
    }

    public static boolean rasterizeNulls(double originX, double originZ, double cell, int res, double y, float[] out, int[] cursor, long deadline) {
        Placed placed = RealmLeylines.frame().nulls;
        long bucket = placed.bucket;
        double vy = y * NULL_FLATTEN;
        double maxReach = GRID_CORE * 1.2 + (RAMP_BASE + RAMP_SCALE * GRID_CORE * 1.2) * 1.3 + NULL_DRIFT * 1.2;
        double span = res * cell;
        int cx0 = Mth.floor((originX - maxReach) / BLOB_CELL);
        int cx1 = Mth.floor((originX + span + maxReach) / BLOB_CELL);
        int cz0 = Mth.floor((originZ - maxReach) / BLOB_CELL);
        int cz1 = Mth.floor((originZ + span + maxReach) / BLOB_CELL);
        int cy0 = Mth.floor((vy - maxReach - NULL_DRIFT * 0.5 * NULL_FLATTEN) / BLOB_CELL);
        int cy1 = Mth.floor((vy + maxReach + NULL_DRIFT * 0.5 * NULL_FLATTEN) / BLOB_CELL);
        for (long key : RealmNullSpheres.centres()) {
            BlockPos centre = BlockPos.of(key);
            int i0 = Math.max(0, (int) Math.floor((centre.getX() - RealmNullSpheres.RADIUS - originX) / cell - 0.5));
            int i1 = Math.min(res - 1, (int) Math.ceil((centre.getX() + RealmNullSpheres.RADIUS - originX) / cell + 0.5));
            int j0 = Math.max(0, (int) Math.floor((centre.getZ() - RealmNullSpheres.RADIUS - originZ) / cell - 0.5));
            int j1 = Math.min(res - 1, (int) Math.ceil((centre.getZ() + RealmNullSpheres.RADIUS - originZ) / cell + 0.5));
            for (int j = j0; j <= j1; j++) {
                for (int i = i0; i <= i1; i++) {
                    int n = j * res + i;
                    out[n] = Math.max(out[n], (float) RealmNullSpheres.depth(originX + (i + 0.5) * cell, y, originZ + (j + 0.5) * cell));
                }
            }
        }
        if (cursor[0] == 0) {
            for (Giant giant : giants(originX, vy, originZ, originX + span, vy, originZ + span, 0.0, RealmClock.days(bucket))) {
                rasterizeBlob(giant.blob(), originX, originZ, cell, res, vy, out);
            }
        }
        for (int cx = cx0 + cursor[0]; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                for (int cy = cy0; cy <= cy1; cy++) {
                    Blob blob = blobIn(placed, cx, cy, cz, bucket);
                    if (blob.core < 0.0) {
                        continue;
                    }
                    rasterizeBlob(blob, originX, originZ, cell, res, vy, out);
                }
            }
            cursor[0] = cx - cx0 + 1;
            if (System.nanoTime() > deadline) {
                return cx >= cx1;
            }
        }
        return true;
    }

    private static void rasterizeBlob(Blob blob, double originX, double originZ, double cell, int res, double vy, float[] out) {
        double ddy = vy - blob.y;
        double ramp = RAMP_BASE + RAMP_SCALE * blob.core;
        double reach = blob.core + ramp * 1.3;
        if (Math.abs(ddy) >= reach) {
            return;
        }
        int i0 = Math.max(0, (int) Math.floor((blob.x - reach - originX) / cell - 0.5));
        int i1 = Math.min(res - 1, (int) Math.ceil((blob.x + reach - originX) / cell - 0.5));
        int j0 = Math.max(0, (int) Math.floor((blob.z - reach - originZ) / cell - 0.5));
        int j1 = Math.min(res - 1, (int) Math.ceil((blob.z + reach - originZ) / cell - 0.5));
        for (int j = j0; j <= j1; j++) {
            double dz = originZ + (j + 0.5) * cell - blob.z;
            for (int i = i0; i <= i1; i++) {
                double dx = originX + (i + 0.5) * cell - blob.x;
                double dist2 = dx * dx + dz * dz + ddy * ddy;
                double cut = blob.core + ramp;
                if (dist2 >= cut * cut) {
                    continue;
                }
                double depth = falloff(Math.sqrt(dist2), blob.core, ramp);
                int n = j * res + i;
                if (depth > out[n]) {
                    out[n] = (float) depth;
                }
            }
        }
    }

    private static long cellKey(int x, int y, int z) {
        return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0x1FFFFF) << 21) | (z & 0x1FFFFF);
    }

    private static Blob[] gatherCompute(int sx, int sy, int sz, long bucket) {
        double span = YIELD_MARGIN + DRIFT_SPAN;
        double loX = sx * GATHER_CELL;
        double loY = sy * GATHER_CELL;
        double loZ = sz * GATHER_CELL;
        List<Blob> out = new ArrayList<>();
        for (int cx = Mth.floor((loX - span) / BLOB_CELL); cx <= Mth.floor((loX + GATHER_CELL + span) / BLOB_CELL); cx++) {
            for (int cy = Mth.floor((loY - span) / BLOB_CELL); cy <= Mth.floor((loY + GATHER_CELL + span) / BLOB_CELL); cy++) {
                for (int cz = Mth.floor((loZ - span) / BLOB_CELL); cz <= Mth.floor((loZ + GATHER_CELL + span) / BLOB_CELL); cz++) {
                    Blob blob = blobNow(cx, cy, cz, bucket);
                    if (blob.core < 0.0) {
                        continue;
                    }
                    double rc = yieldClearance(blob, RealmLeylines.MAX_WIDTH * 0.5);
                    double ri = rc + Math.min(YIELD_FACTOR * rc, YIELD_MAX);
                    double ex = Math.max(Math.max(loX - blob.x, 0.0), blob.x - (loX + GATHER_CELL));
                    double ey = Math.max(Math.max(loY - blob.y, 0.0), blob.y - (loY + GATHER_CELL));
                    double ez = Math.max(Math.max(loZ - blob.z, 0.0), blob.z - (loZ + GATHER_CELL));
                    if (ex * ex + ey * ey + ez * ez < ri * ri) {
                        out.add(blob);
                    }
                }
            }
        }
        for (Giant giant : giants(loX, loY, loZ, loX + GATHER_CELL, loY + GATHER_CELL, loZ + GATHER_CELL, YIELD_MARGIN, RealmClock.days(bucket))) {
            out.add(giant.blob());
        }
        return out.toArray(new Blob[0]);
    }

    private static Blob[] gather(int sx, int sy, int sz, long bucket) {
        Placed current = RealmLeylines.frame().nulls;
        if (current.bucket != bucket) {
            return gatherCompute(sx, sy, sz, bucket);
        }
        return current.gathered.computeIfAbsent(cellKey(sx, sy, sz), k -> gatherCompute(sx, sy, sz, bucket));
    }

    static void yieldLeylines(double[] xs, double[] ys, double[] zs, double[] half) {
        long bucket = RealmClock.bucket();
        double loX = Double.MAX_VALUE;
        double hiX = -Double.MAX_VALUE;
        double loY = Double.MAX_VALUE;
        double hiY = -Double.MAX_VALUE;
        double loZ = Double.MAX_VALUE;
        double hiZ = -Double.MAX_VALUE;
        for (int i = 0; i < xs.length; i++) {
            loX = Math.min(loX, xs[i]);
            hiX = Math.max(hiX, xs[i]);
            loY = Math.min(loY, ys[i] * NULL_FLATTEN);
            hiY = Math.max(hiY, ys[i] * NULL_FLATTEN);
            loZ = Math.min(loZ, zs[i]);
            hiZ = Math.max(hiZ, zs[i]);
        }
        long cachedKey = Long.MIN_VALUE;
        Blob[] list = null;
        for (int i = 0; i < xs.length; i++) {
            double x = xs[i];
            double vy = ys[i] * NULL_FLATTEN;
            double z = zs[i];
            int sx = Mth.floor(x / GATHER_CELL);
            int sy = Mth.floor(vy / GATHER_CELL);
            int sz = Mth.floor(z / GATHER_CELL);
            long key = cellKey(sx, sy, sz);
            if (list == null || key != cachedKey) {
                List<Blob> kept = new ArrayList<>();
                for (Blob blob : gather(sx, sy, sz, bucket)) {
                    double rc = yieldClearance(blob, RealmLeylines.MAX_WIDTH * 0.5);
                    double ri = rc + Math.min(YIELD_FACTOR * rc, YIELD_MAX);
                    double ex = Math.max(Math.max(loX - blob.x, 0.0), blob.x - hiX);
                    double ey = Math.max(Math.max(loY - blob.y, 0.0), blob.y - hiY);
                    double ez = Math.max(Math.max(loZ - blob.z, 0.0), blob.z - hiZ);
                    if (ex * ex + ey * ey + ez * ez < ri * ri) {
                        kept.add(blob);
                    }
                }
                list = kept.toArray(new Blob[0]);
                cachedKey = key;
            }
            double mx = 0.0;
            double my = 0.0;
            double mz = 0.0;
            for (Blob blob : list) {
                double rc = yieldClearance(blob, half[i]);
                double ri = rc + Math.min(YIELD_FACTOR * rc, YIELD_MAX);
                double ex = x - blob.x;
                double ey = vy - blob.y;
                double ez = z - blob.z;
                double d2 = ex * ex + ey * ey + ez * ez;
                if (d2 >= ri * ri) {
                    continue;
                }
                double d = Math.sqrt(d2);
                double pushed = rc + (ri - rc) * smooth(d / ri);
                if (d < 1.0E-6) {
                    mx += pushed;
                } else {
                    double f = (pushed - d) / d;
                    mx += ex * f;
                    my += ey * f;
                    mz += ez * f;
                }
            }
            double moved = Math.sqrt(mx * mx + my * my + mz * mz);
            if (moved > YIELD_CAP) {
                double f = YIELD_CAP / moved;
                mx *= f;
                my *= f;
                mz *= f;
            }
            xs[i] = x + mx;
            ys[i] = (vy + my) / NULL_FLATTEN;
            zs[i] = z + mz;
        }
    }

    private static double yieldClearance(Blob blob, double halfWidth) {
        return blob.core + (RAMP_BASE + RAMP_SCALE * blob.core) * 0.95 + halfWidth * 0.5 + 6.0;
    }

    public static double nullDepth(double x, double y, double z, long[] anchors) {
        return Math.max(RealmNullSpheres.depth(x, y, z), clearSpurs(nullBase(x, y, z), x, y, z, anchors));
    }

    public static double depthFrom(double base, double x, double y, double z, long[] anchors) {
        double sphere = RealmNullSpheres.depth(x, y, z);
        if (base <= 0.0) {
            return sphere;
        }
        RealmProbe.Probe probe = RealmProbe.compute(x, y, z, anchors);
        double value = (probe.heat() - clearSpursWith(base, probe.spur())) * anchorMask(probe.distance());
        return Math.max(sphere, -value);
    }

    private static double clearSpurs(double base, double x, double y, double z, long[] anchors) {
        if (base <= 0.0 || anchors == null || anchors.length == 0) {
            return base;
        }
        double away = RealmLeylines.spurSampleNear(x, y, z, anchors, LEYLINE_CLEARANCE).away();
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
        double nullDepth = clearSpursWith(nullBase(x, y, z), probe.spur());
        double value = (probe.heat() - nullDepth) * anchorMask(probe.distance());
        double sphere = RealmNullSpheres.depth(x, y, z);
        return sphere > 0.0 ? Math.min(value, -sphere) : value;
    }

    public static double depth(double x, double y, double z, long[] anchors) {
        return depthFrom(nullBase(x, y, z), x, y, z, anchors);
    }

    public static double coreDepth(double x, double y, double z, long[] anchors) {
        RealmProbe.Probe probe = RealmProbe.at(x, y, z, anchors);
        double deepest = Math.max(0.0, -valueFrom(probe, x, y, z));
        if (deepest <= 0.0) {
            return 0.0;
        }
        deepest = Math.min(deepest, depth(x + BREAK_MARGIN, y, z, anchors));
        if (deepest <= 0.0) {
            return 0.0;
        }
        deepest = Math.min(deepest, depth(x - BREAK_MARGIN, y, z, anchors));
        if (deepest <= 0.0) {
            return 0.0;
        }
        deepest = Math.min(deepest, depth(x, y, z + BREAK_MARGIN, anchors));
        if (deepest <= 0.0) {
            return 0.0;
        }
        deepest = Math.min(deepest, depth(x, y, z - BREAK_MARGIN, anchors));
        if (deepest <= 0.0) {
            return 0.0;
        }
        deepest = Math.min(deepest, depth(x, y + BREAK_MARGIN_Y, z, anchors));
        if (deepest <= 0.0) {
            return 0.0;
        }
        return Math.min(deepest, depth(x, y - BREAK_MARGIN_Y, z, anchors));
    }

    public static boolean breaks(double x, double y, double z, long[] anchors) {
        if (nullDepth(x, y, z) < BREAK_DEPTH
                || nullDepth(x + BREAK_MARGIN, y, z) < BREAK_DEPTH
                || nullDepth(x - BREAK_MARGIN, y, z) < BREAK_DEPTH
                || nullDepth(x, y, z + BREAK_MARGIN) < BREAK_DEPTH
                || nullDepth(x, y, z - BREAK_MARGIN) < BREAK_DEPTH
                || nullDepth(x, y + BREAK_MARGIN_Y, z) < BREAK_DEPTH
                || nullDepth(x, y - BREAK_MARGIN_Y, z) < BREAK_DEPTH) {
            return false;
        }
        return depth(x, y, z, anchors) >= BREAK_DEPTH
                && depth(x + BREAK_MARGIN, y, z, anchors) >= BREAK_DEPTH
                && depth(x - BREAK_MARGIN, y, z, anchors) >= BREAK_DEPTH
                && depth(x, y, z + BREAK_MARGIN, anchors) >= BREAK_DEPTH
                && depth(x, y, z - BREAK_MARGIN, anchors) >= BREAK_DEPTH
                && depth(x, y + BREAK_MARGIN_Y, z, anchors) >= BREAK_DEPTH
                && depth(x, y - BREAK_MARGIN_Y, z, anchors) >= BREAK_DEPTH;
    }
}
