package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;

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
    private static final int[] holdX = new int[NX];
    private static final int[] holdY = new int[NY];
    private static final int[] holdZ = new int[NZ];
    private static final boolean[] dirtyX = new boolean[NX];
    private static final boolean[] dirtyY = new boolean[NY];
    private static final boolean[] dirtyZ = new boolean[NZ];
    private static int texture = -1;
    private static ByteBuffer pixels;
    private static int solid;
    private static long[] lastAnchors;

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
        boolean active = minecraft.player != null && RealmFloat.isClientFloating();
        int id = textureId();
        boolean on = false;
        if (active) {
            Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
            refresh(id, camera);
            on = solid > 0;
            shader.safeGetUniform("NullCamera").set(wrap(camera.x / CELL, NX), wrap(camera.y / CELL, NY), wrap(camera.z / CELL, NZ));
        }
        shader.safeGetUniform("NullFieldOn").set(on ? 1.0F : 0.0F);
        shader.setSampler("NullField", id);
    }

    public static void release() {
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
    }

    private static float wrap(double cells, int period) {
        return (float) (cells - Math.floor(cells / period) * period);
    }

    private static int textureId() {
        if (texture == -1) {
            texture = GlStateManager._genTexture();
            pixels = MemoryUtil.memCalloc(WIDTH * HEIGHT);
            solid = 0;
            resetHolds();
            lastAnchors = null;
            GlStateManager._bindTexture(texture);
            unpackTight();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, WIDTH, HEIGHT, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, pixels);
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
        boolean all = anchors != lastAnchors;
        lastAnchors = anchors;
        boolean moved = mark(holdX, dirtyX, NX, Mth.floor(camera.x / CELL));
        moved |= mark(holdY, dirtyY, NY, Mth.floor(camera.y / CELL));
        moved |= mark(holdZ, dirtyZ, NZ, Mth.floor(camera.z / CELL));
        if (!moved && !all) {
            return;
        }
        for (int sy = 0; sy < NY; sy++) {
            double y = (holdY[sy] + 0.5) * CELL;
            for (int sz = 0; sz < NZ; sz++) {
                double z = (holdZ[sz] + 0.5) * CELL;
                for (int sx = 0; sx < NX; sx++) {
                    if (all || dirtyX[sx] || dirtyY[sy] || dirtyZ[sz]) {
                        store(sx, sy, sz, sample((holdX[sx] + 0.5) * CELL, y, z));
                    }
                }
            }
        }
        Arrays.fill(dirtyX, false);
        Arrays.fill(dirtyY, false);
        Arrays.fill(dirtyZ, false);
        GlStateManager._bindTexture(id);
        unpackTight();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, WIDTH, HEIGHT, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, pixels);
    }

    private static void store(int sx, int sy, int sz, int value) {
        int originX = (sy % COLS) * PAD;
        int originZ = (sy / COLS) * PAD;
        int centerIndex = (originZ + 1 + sz) * WIDTH + originX + 1 + sx;
        int before = pixels.get(centerIndex) & 0xFF;
        solid += (value > 0 ? 1 : 0) - (before > 0 ? 1 : 0);
        int[] columns = sx == 0 ? new int[] {1, NX + 1} : sx == NX - 1 ? new int[] {NX, 0} : new int[] {sx + 1};
        int[] rows = sz == 0 ? new int[] {1, NZ + 1} : sz == NZ - 1 ? new int[] {NZ, 0} : new int[] {sz + 1};
        for (int row : rows) {
            for (int column : columns) {
                pixels.put((originZ + row) * WIDTH + originX + column, (byte) value);
            }
        }
    }

    private static int sample(double x, double y, double z) {
        double base = RealmField.nullDepth(x, y, z);
        if (base <= 0.0) {
            return 0;
        }
        double depth = RealmField.depthFrom(base, x, y, z, RealmCompression.anchors());
        return (int) Math.round(Mth.clamp(depth, 0.0, 1.0) * 255.0);
    }
}
