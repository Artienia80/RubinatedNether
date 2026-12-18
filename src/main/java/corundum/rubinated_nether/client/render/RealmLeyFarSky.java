package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import corundum.rubinated_nether.utils.RealmClock;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmLeylines;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.concurrent.CompletableFuture;

final class RealmLeyFarSky {
    private static final int CELL = 48;
    private static final int NX = RealmNullSky.NX;
    private static final int NY = RealmNullSky.NY;
    private static final int NZ = RealmNullSky.NZ;
    private static final int PAD = NX + 2;
    private static final int COLS = 8;
    private static final int WIDTH = COLS * PAD;
    private static final int HEIGHT = NY / COLS * PAD;
    private static final double SOFT = 24.0;
    private static final int TUBES = 32;
    private static int texture = -1;
    private static int tubes = -1;
    private static CompletableFuture<byte[]> pending;
    private static Key built;
    private static Key building;

    private record Key(long[] anchors, long bucket, int x, int y, int z) {
    }

    static void apply(ShaderInstance shader, boolean refresh, boolean visible) {
        if (texture == -1) {
            texture = GlStateManager._genTexture();
            upload(new byte[WIDTH * HEIGHT], true);
        }
        if (tubes == -1) {
            tubes = GlStateManager._genTexture();
            uploadTubes(new float[TUBES * 8]);
        }
        if (visible) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            if (refresh) {
                refresh(camera);
            }
            uploadTubes(RealmLeylines.tubes(camera.x, camera.y, camera.z, RealmCompression.anchors(), TUBES));
            shader.safeGetUniform("LeyCamera").set(wrap(camera.x / CELL, NX), wrap(camera.y / CELL, NY), wrap(camera.z / CELL, NZ));
        }
        shader.setSampler("LeyField", texture);
        shader.setSampler("LeyTubes", tubes);
    }

    static void release() {
        if (texture != -1) {
            GlStateManager._deleteTexture(texture);
            texture = -1;
        }
        if (tubes != -1) {
            GlStateManager._deleteTexture(tubes);
            tubes = -1;
        }
        pending = null;
        built = null;
    }

    private static void uploadTubes(float[] data) {
        FloatBuffer buffer = MemoryUtil.memAllocFloat(data.length);
        buffer.put(0, data);
        GlStateManager._bindTexture(tubes);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, TUBES, 2, 0, GL11.GL_RGBA, GL11.GL_FLOAT, buffer);
        MemoryUtil.memFree(buffer);
    }

    private static float wrap(double cells, int period) {
        return (float) (cells - Math.floor(cells / period) * period);
    }

    private static void refresh(Vec3 camera) {
        if (pending != null) {
            if (!pending.isDone()) {
                return;
            }
            if (!pending.isCompletedExceptionally()) {
                upload(pending.join(), false);
                built = building;
            }
            pending = null;
        }
        Key want = new Key(RealmCompression.anchors(), RealmClock.bucket(),
                Mth.floor(camera.x / (CELL * 4)) * 4, Mth.floor(camera.y / (CELL * 4)) * 4, Mth.floor(camera.z / (CELL * 4)) * 4);
        if (!want.equals(built)) {
            building = want;
            pending = CompletableFuture.supplyAsync(() -> compute(want), Util.backgroundExecutor());
        }
    }

    private static int world(int slot, int period, int center) {
        int low = center - period / 2;
        return low + Math.floorMod(slot - low, period);
    }

    private static byte[] compute(Key key) {
        byte[] atlas = new byte[WIDTH * HEIGHT];
        for (int sy = 0; sy < NY; sy++) {
            double y = (world(sy, NY, key.y()) + 0.5) * CELL;
            if (RealmLeylines.outsideBand(y) >= 1.0) {
                continue;
            }
            int originX = (sy % COLS) * PAD;
            int originZ = (sy / COLS) * PAD;
            for (int sz = 0; sz < NZ; sz++) {
                double z = (world(sz, NZ, key.z()) + 0.5) * CELL;
                for (int sx = 0; sx < NX; sx++) {
                    double x = (world(sx, NX, key.x()) + 0.5) * CELL;
                    RealmLeylines.Sample sample = RealmLeylines.sample(x, y, z, key.anchors());
                    double heat = Math.max(sample.heat(), 0.6 * (1.0 - sample.away() / SOFT));
                    byte value = (byte) Math.round(Mth.clamp(heat, 0.0, 1.0) * 255.0);
                    for (int row : sz == 0 ? new int[] {1, NZ + 1} : sz == NZ - 1 ? new int[] {NZ, 0} : new int[] {sz + 1}) {
                        for (int column : sx == 0 ? new int[] {1, NX + 1} : sx == NX - 1 ? new int[] {NX, 0} : new int[] {sx + 1}) {
                            atlas[(originZ + row) * WIDTH + originX + column] = value;
                        }
                    }
                }
            }
        }
        return atlas;
    }

    private static void upload(byte[] atlas, boolean create) {
        ByteBuffer buffer = MemoryUtil.memAlloc(atlas.length);
        buffer.put(0, atlas);
        GlStateManager._bindTexture(texture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        if (create) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, WIDTH, HEIGHT, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, buffer);
        } else {
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, WIDTH, HEIGHT, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, buffer);
        }
        MemoryUtil.memFree(buffer);
    }
}
