package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import corundum.rubinated_nether.utils.RealmClock;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import corundum.rubinated_nether.utils.RealmField;
import corundum.rubinated_nether.utils.RealmLeylines;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmNull;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class RealmNullSky {
    public static final int CELL = 16;
    public static final int NX = 48;
    public static final int NY = 32;
    public static final int NZ = 48;
    private static final int PAD = NX + 2;
    private static final int COLS = 8;
    private static final int ROWS = NY / COLS;
    private static final int WIDTH = COLS * PAD;
    private static final int HEIGHT = ROWS * PAD;
    private static final int CHANNELS = 2;
    private static final int[] holdX = new int[NX];
    private static final int[] holdY = new int[NY];
    private static final int[] holdZ = new int[NZ];
    private static final boolean[] dirtyX = new boolean[NX];
    private static final boolean[] dirtyY = new boolean[NY];
    private static final boolean[] dirtyZ = new boolean[NZ];
    private static final long LINGER_MS = RubinateRealmPayload.COLLAPSE_DURATION * 50L;
    private static final long FADE_IN_MS = 5000L;
    private static long holdUntil;
    private static long shownSince = -1L;
    private static float fade;
    private static long voidSince = -1L;
    private static float voidFade;
    private static boolean latchedWhileFloating;
    private static final double FLOW_TURN = 2.5;
    private static Vec3 flowAxis = new Vec3(0.0, 0.0, 1.0);
    private static float flow;
    private static Vec3 flowCamera;
    private static double travel;
    private static long flowMillis;
    private static final long STRAND_MS = 250L;
    private static final double STRAND_RANGE = 700.0;
    private static List<double[]> strands = List.of();
    private static long strandMillis;
    private static int texture = -1;
    private static ByteBuffer pixels;
    private static int solid;
    private static long[] lastAnchors;
    private static long lastBucket;
    private static CompletableFuture<Fill> pending;
    private static long[] pendingAnchors;

    private record Fill(long[] anchors, long bucket, int[] holdX, int[] holdY, int[] holdZ, byte[] atlas, int solid) {
    }

    static {
        resetHolds();
    }

    private RealmNullSky() {
    }

    private static void resetHolds() {
        Arrays.fill(holdX, Integer.MIN_VALUE);
        Arrays.fill(holdY, Integer.MIN_VALUE);
        Arrays.fill(holdZ, Integer.MIN_VALUE);
    }

    public static void apply(ShaderInstance shader) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean floating = minecraft.player != null && RealmFloat.isClientFloating();
        long now = Util.getMillis();
        if (floating) {
            holdUntil = now + LINGER_MS;
            latchedWhileFloating = RealmNull.isLatched();
        }
        boolean lingering = minecraft.player != null && !floating && texture != -1 && solid > 0 && !latchedWhileFloating && now < holdUntil;
        int id = textureId();
        if (floating || lingering) {
            Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
            if (floating) {
                refresh(id, camera);
                if (solid > 0) {
                    if (shownSince < 0L) {
                        shownSince = now;
                    }
                    float f = (float) Mth.clamp((now - shownSince) / (double) FADE_IN_MS, 0.0, 1.0);
                    fade = f * f * (3.0F - 2.0F * f);
                }
            }
            shader.safeGetUniform("NullCamera").set(wrap(camera.x / CELL, NX), wrap(camera.y / CELL, NY), wrap(camera.z / CELL, NZ));
        } else {
            shownSince = -1L;
            fade = 0.0F;
        }
        if (floating) {
            if (voidSince < 0L) {
                voidSince = now;
            }
            float f = (float) Mth.clamp((now - voidSince) / (double) FADE_IN_MS, 0.0, 1.0);
            voidFade = f * f * (3.0F - 2.0F * f);
        } else if (!lingering) {
            voidSince = -1L;
            voidFade = 0.0F;
        }
        if (minecraft.player != null && (floating || lingering)) {
            double cameraY = minecraft.gameRenderer.getMainCamera().getPosition().y;
            shader.safeGetUniform("VoidPlanes").set((float) (RealmLeylines.voidTop() - cameraY), (float) (cameraY - RealmLeylines.voidBottom()), voidFade);
        } else {
            shader.safeGetUniform("VoidPlanes").set(1.0E6F, 1.0E6F, 0.0F);
        }
        applyCores(shader, floating || lingering);
        applyWells(shader, floating || lingering);
        applyFlow(shader, floating);
        applyStrands(shader, floating);
        shader.safeGetUniform("NullFieldOn").set(solid > 0 && (floating || lingering) ? fade : 0.0F);
        shader.setSampler("NullField", id);
        RealmLeyFarSky.apply(shader, floating, floating || lingering);
    }

    public static void release() {
        RealmLeyFarSky.release();
        if (texture != -1) {
            GlStateManager._deleteTexture(texture);
            texture = -1;
        }
        if (pixels != null) {
            MemoryUtil.memFree(pixels);
            pixels = null;
        }
        resetHolds();
        solid = 0;
        lastAnchors = null;
        pending = null;
        pendingAnchors = null;
        holdUntil = 0L;
        latchedWhileFloating = false;
        shownSince = -1L;
        fade = 0.0F;
        voidSince = -1L;
        voidFade = 0.0F;
    }

    private static void applyFlow(ShaderInstance shader, boolean on) {
        long now = Util.getMillis();
        float dt = Math.min((now - flowMillis) * 0.001F, 0.1F);
        flowMillis = now;
        float want = 0.0F;
        if (on) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            long[] anchors = RealmCompression.anchors();
            if (flowCamera != null && flow > 0.0F && camera.distanceToSqr(flowCamera) < 1024.0) {
                travel = (travel + camera.subtract(flowCamera).dot(flowAxis)) % 65536.0;
            }
            flowCamera = camera;
            double heat = RealmLeylines.heat(camera.x, camera.y, camera.z, anchors);
            Vec3 along = heat > 0.0 ? RealmLeylines.direction(camera.x, camera.y, camera.z, anchors) : null;
            if (along != null) {
                if (flow == 0.0F) {
                    flowAxis = along;
                } else {
                    Vec3 aim = along.dot(flowAxis) < 0.0 ? along.scale(-1.0) : along;
                    flowAxis = flowAxis.add(aim.subtract(flowAxis).scale(1.0 - Math.exp(-FLOW_TURN * dt))).normalize();
                }
                want = (float) Mth.clamp(heat * 2.0, 0.0, 1.0);
            }
        }
        flow = on ? flow + Mth.clamp(want - flow, -dt, dt) : 0.0F;
        shader.safeGetUniform("LeyTravel").set((float) travel);
        shader.safeGetUniform("LeyFlow").set((float) flowAxis.x, (float) flowAxis.y, (float) flowAxis.z, flow);
    }

    private static void applyStrands(ShaderInstance shader, boolean on) {
        Matrix4f[] from = {new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero()};
        Matrix4f[] to = {new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero(), new Matrix4f().zero()};
        if (on) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            long now = Util.getMillis();
            if (now - strandMillis > STRAND_MS) {
                strandMillis = now;
                strands = RealmLeylines.chords(camera.x, camera.y, camera.z, RealmCompression.anchors(), STRAND_RANGE, 24);
            }
            for (int i = 0; i < strands.size(); i++) {
                double[] c = strands.get(i);
                from[i / 4].setColumn(i % 4, new Vector4f((float) (c[0] - camera.x), (float) (c[1] - camera.y), (float) (c[2] - camera.z), (float) c[3]));
                to[i / 4].setColumn(i % 4, new Vector4f((float) (c[4] - camera.x), (float) (c[5] - camera.y), (float) (c[6] - camera.z), (float) c[7]));
            }
        }
        for (int i = 0; i < 6; i++) {
            shader.safeGetUniform("LeyFrom" + i).set(from[i]);
            shader.safeGetUniform("LeyTo" + i).set(to[i]);
        }
    }

    private static void applyCores(ShaderInstance shader, boolean on) {
        Matrix4f near = new Matrix4f().zero();
        Matrix4f far = new Matrix4f().zero();
        Minecraft minecraft = Minecraft.getInstance();
        if (on && minecraft.level != null) {
            Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
            int count = 0;
            for (RealmField.Absence core : RealmAbsences.visible(minecraft.level, camera)) {
                float reveal = RealmAbsences.reveal(core, camera);
                if (reveal <= 0.0F || count >= 8 || !corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(net.minecraft.core.BlockPos.containing(core.centre()))) {
                    continue;
                }
                Vec3 offset = core.centre().subtract(camera);
                (count < 4 ? near : far).setColumn(count % 4, new Vector4f((float) offset.x, (float) offset.y, (float) offset.z, reveal));
                count++;
            }
        }
        shader.safeGetUniform("NullCoresA").set(near);
        shader.safeGetUniform("NullCoresB").set(far);
    }

    private static void applyWells(ShaderInstance shader, boolean on) {
        Matrix4f near = new Matrix4f().zero();
        Matrix4f far = new Matrix4f().zero();
        Minecraft minecraft = Minecraft.getInstance();
        if (on && minecraft.level != null) {
            Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
            java.util.List<RealmField.Absence> wells = RealmAbsences.visible(minecraft.level, camera).stream()
                    .filter(well -> !corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(net.minecraft.core.BlockPos.containing(well.centre())))
                    .sorted(java.util.Comparator.comparingDouble(well -> well.centre().distanceTo(camera) - RealmField.plateau(well.core())))
                    .limit(8)
                    .toList();
            for (int i = 0; i < wells.size(); i++) {
                RealmField.Absence well = wells.get(i);
                Vec3 offset = well.centre().subtract(camera);
                float packed = (float) Math.floor(RealmField.plateau(well.core()) * 10.0) + 0.99F * RealmAbsences.reveal(well, camera);
                (i < 4 ? near : far).setColumn(i % 4, new Vector4f((float) offset.x, (float) offset.y, (float) offset.z, packed));
            }
        }
        shader.safeGetUniform("NullWellsA").set(near);
        shader.safeGetUniform("NullWellsB").set(far);
    }

    private static float wrap(double cells, int period) {
        return (float) (cells - Math.floor(cells / period) * period);
    }

    private static int textureId() {
        if (texture == -1) {
            texture = GlStateManager._genTexture();
            pixels = MemoryUtil.memCalloc(WIDTH * HEIGHT * CHANNELS);
            solid = 0;
            resetHolds();
            lastAnchors = null;
            GlStateManager._bindTexture(texture);
            unpackTight();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG8, WIDTH, HEIGHT, 0, GL30.GL_RG, GL11.GL_UNSIGNED_BYTE, pixels);
        }
        return texture;
    }

    private static void unpackTight() {
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
    }

    private static boolean mark(int[] hold, boolean[] dirty, int period, int center) {
        int low = center - period / 2;
        boolean changed = false;
        for (int slot = 0; slot < period; slot++) {
            int world = low + Math.floorMod(slot - low, period);
            if (hold[slot] != world) {
                hold[slot] = world;
                dirty[slot] = true;
                changed = true;
            }
        }
        return changed;
    }

    private static void refresh(int id, Vec3 camera) {
        long[] anchors = RealmCompression.anchors();
        if (pending != null && pending.isDone()) {
            Fill fill = pending.isCompletedExceptionally() ? null : pending.getNow(null);
            pending = null;
            pendingAnchors = null;
            if (fill != null && fill.anchors() == anchors) {
                install(fill);
                lastAnchors = anchors;
                lastBucket = fill.bucket();
                upload(id);
            }
        }
        // The zones drift with time, so a new bucket makes the whole field stale even if the camera never moves.
        if (anchors != lastAnchors || RealmClock.bucket() != lastBucket) {
            if (pending == null || pendingAnchors != anchors) {
                startFill(anchors, camera);
            }
            return;
        }
        boolean moved = mark(holdX, dirtyX, NX, Mth.floor(camera.x / CELL));
        moved |= mark(holdY, dirtyY, NY, Mth.floor(camera.y / CELL));
        moved |= mark(holdZ, dirtyZ, NZ, Mth.floor(camera.z / CELL));
        if (!moved) {
            return;
        }
        for (int sy = 0; sy < NY; sy++) {
            double y = (holdY[sy] + 0.5) * CELL;
            for (int sz = 0; sz < NZ; sz++) {
                double z = (holdZ[sz] + 0.5) * CELL;
                for (int sx = 0; sx < NX; sx++) {
                    if (dirtyX[sx] || dirtyY[sy] || dirtyZ[sz]) {
                        store(sx, sy, sz, sample((holdX[sx] + 0.5) * CELL, y, z, anchors));
                    }
                }
            }
        }
        Arrays.fill(dirtyX, false);
        Arrays.fill(dirtyY, false);
        Arrays.fill(dirtyZ, false);
        upload(id);
    }

    private static void upload(int id) {
        GlStateManager._bindTexture(id);
        unpackTight();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, WIDTH, HEIGHT, GL30.GL_RG, GL11.GL_UNSIGNED_BYTE, pixels);
    }

    private static void startFill(long[] anchors, Vec3 camera) {
        int centerX = Mth.floor(camera.x / CELL);
        int centerY = Mth.floor(camera.y / CELL);
        int centerZ = Mth.floor(camera.z / CELL);
        pendingAnchors = anchors;
        pending = CompletableFuture.supplyAsync(() -> compute(anchors, centerX, centerY, centerZ), Util.backgroundExecutor());
    }

    private static int[] holds(int period, int center) {
        int[] out = new int[period];
        int low = center - period / 2;
        for (int slot = 0; slot < period; slot++) {
            out[slot] = low + Math.floorMod(slot - low, period);
        }
        return out;
    }

    private static Fill compute(long[] anchors, int centerX, int centerY, int centerZ) {
        long bucket = RealmClock.bucket();
        int[] hx = holds(NX, centerX);
        int[] hy = holds(NY, centerY);
        int[] hz = holds(NZ, centerZ);
        byte[] atlas = new byte[WIDTH * HEIGHT * CHANNELS];
        int solidCount = 0;
        for (int sy = 0; sy < NY; sy++) {
            double y = (hy[sy] + 0.5) * CELL;
            for (int sz = 0; sz < NZ; sz++) {
                double z = (hz[sz] + 0.5) * CELL;
                for (int sx = 0; sx < NX; sx++) {
                    int value = sample((hx[sx] + 0.5) * CELL, y, z, anchors);
                    if (value > 0) {
                        solidCount++;
                    }
                    place(atlas, sx, sy, sz, value);
                }
            }
        }
        return new Fill(anchors, bucket, hx, hy, hz, atlas, solidCount);
    }

    private static void install(Fill fill) {
        System.arraycopy(fill.holdX(), 0, holdX, 0, NX);
        System.arraycopy(fill.holdY(), 0, holdY, 0, NY);
        System.arraycopy(fill.holdZ(), 0, holdZ, 0, NZ);
        Arrays.fill(dirtyX, false);
        Arrays.fill(dirtyY, false);
        Arrays.fill(dirtyZ, false);
        pixels.put(0, fill.atlas());
        solid = fill.solid();
    }

    // Same layout as store(), but into a plain array and without allocating, so the worker thread can build the whole atlas.
    private static void place(byte[] atlas, int sx, int sy, int sz, int value) {
        int originX = (sy % COLS) * PAD;
        int originZ = (sy / COLS) * PAD;
        int column = sx == 0 ? 1 : sx == NX - 1 ? NX : sx + 1;
        int wrapColumn = sx == 0 ? NX + 1 : sx == NX - 1 ? 0 : -1;
        int row = sz == 0 ? 1 : sz == NZ - 1 ? NZ : sz + 1;
        int wrapRow = sz == 0 ? NZ + 1 : sz == NZ - 1 ? 0 : -1;
        byte n = (byte) value;
        byte h = (byte) (value >> 8);
        put(atlas, (originZ + row) * WIDTH + originX + column, n, h);
        if (wrapColumn >= 0) {
            put(atlas, (originZ + row) * WIDTH + originX + wrapColumn, n, h);
        }
        if (wrapRow >= 0) {
            put(atlas, (originZ + wrapRow) * WIDTH + originX + column, n, h);
            if (wrapColumn >= 0) {
                put(atlas, (originZ + wrapRow) * WIDTH + originX + wrapColumn, n, h);
            }
        }
    }

    private static void put(byte[] atlas, int texel, byte n, byte h) {
        atlas[texel * CHANNELS] = n;
        atlas[texel * CHANNELS + 1] = h;
    }

    private static void store(int sx, int sy, int sz, int value) {
        int originX = (sy % COLS) * PAD;
        int originZ = (sy / COLS) * PAD;
        int centerIndex = (originZ + 1 + sz) * WIDTH + originX + 1 + sx;
        int before = (pixels.get(centerIndex * CHANNELS) & 0xFF) | ((pixels.get(centerIndex * CHANNELS + 1) & 0xFF) << 8);
        solid += (value > 0 ? 1 : 0) - (before > 0 ? 1 : 0);
        int[] columns = sx == 0 ? new int[] {1, NX + 1} : sx == NX - 1 ? new int[] {NX, 0} : new int[] {sx + 1};
        int[] rows = sz == 0 ? new int[] {1, NZ + 1} : sz == NZ - 1 ? new int[] {NZ, 0} : new int[] {sz + 1};
        for (int row : rows) {
            for (int column : columns) {
                int texel = (originZ + row) * WIDTH + originX + column;
                pixels.put(texel * CHANNELS, (byte) value);
                pixels.put(texel * CHANNELS + 1, (byte) (value >> 8));
            }
        }
    }

    private static int sample(double x, double y, double z, long[] anchors) {
        int nullValue = 0;
        double base = RealmField.nullDepthBlobs(x, y, z);
        if (base > 0.0) {
            double depth = RealmField.depthFrom(base, x, y, z, anchors);
            nullValue = (int) Math.round(Mth.clamp(depth, 0.0, 1.0) * 255.0);
        }
        int heatValue = (int) Math.round(Mth.clamp(RealmLeylines.heat(x, y, z, anchors), 0.0, 1.0) * 255.0);
        return nullValue | (heatValue << 8);
    }
}
