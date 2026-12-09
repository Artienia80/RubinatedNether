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

public final class RealmNullSky {
    public static final int AZIMUTHS = 256;
    public static final int RANGES = 64;
    public static final double RANGE = 512.0;
    private static final double REFRESH_SQUARED = 0.09;
    private static final double[] COS = new double[AZIMUTHS];
    private static final double[] SIN = new double[AZIMUTHS];
    private static int texture = -1;
    private static ByteBuffer pixels;
    private static boolean fresh;
    private static double lastX;
    private static double lastY;
    private static double lastZ;
    private static long[] lastAnchors;

    static {
        for (int i = 0; i < AZIMUTHS; i++) {
            double angle = ((double) i / AZIMUTHS - 0.5) * (Math.PI * 2.0);
            COS[i] = Math.cos(angle);
            SIN[i] = Math.sin(angle);
        }
    }

    private RealmNullSky() {
    }

    public static void apply(ShaderInstance shader) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean active = minecraft.player != null && RealmFloat.isClientFloating();
        int id = textureId();
        if (active) {
            Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
            refresh(id, camera.x, camera.y, camera.z);
        } else {
            fresh = false;
        }
        shader.safeGetUniform("NullFieldOn").set(active ? 1.0F : 0.0F);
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
        fresh = false;
    }

    private static int textureId() {
        if (texture == -1) {
            texture = GlStateManager._genTexture();
            pixels = MemoryUtil.memCalloc(AZIMUTHS * RANGES * 2);
            GlStateManager._bindTexture(texture);
            unpackTight();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG8, AZIMUTHS, RANGES, 0, GL30.GL_RG, GL11.GL_UNSIGNED_BYTE, pixels);
        }
        return texture;
    }

    private static void unpackTight() {
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
    }

    private static void refresh(int id, double x, double y, double z) {
        long[] anchors = RealmCompression.anchors();
        double dx = x - lastX;
        double dy = y - lastY;
        double dz = z - lastZ;
        if (fresh && anchors == lastAnchors && dx * dx + dy * dy + dz * dz < REFRESH_SQUARED) {
            return;
        }
        lastX = x;
        lastY = y;
        lastZ = z;
        lastAnchors = anchors;
        fresh = true;
        generate(x, y, z);
        GlStateManager._bindTexture(id);
        unpackTight();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, AZIMUTHS, RANGES, GL30.GL_RG, GL11.GL_UNSIGNED_BYTE, pixels);
    }

    private static void generate(double x, double y, double z) {
        int origin = sample(x, y, z);
        for (int i = 0; i < AZIMUTHS; i++) {
            pixels.put(i * 2, (byte) origin);
            pixels.put(i * 2 + 1, (byte) origin);
        }
        for (int i = 0; i < AZIMUTHS; i++) {
            int lowest = origin;
            int highest = origin;
            for (int j = 1; j < RANGES; j++) {
                double t = (double) j / (RANGES - 1);
                double reach = RANGE * t * t;
                int value = sample(x + COS[i] * reach, y, z + SIN[i] * reach);
                lowest = Math.min(lowest, value);
                highest = Math.max(highest, value);
                int index = (j * AZIMUTHS + i) * 2;
                pixels.put(index, (byte) lowest);
                pixels.put(index + 1, (byte) highest);
            }
        }
    }

    private static int sample(double x, double y, double z) {
        if (RealmField.nullDepth(x, z) <= 0.0) {
            return 0;
        }
        double depth = RealmField.depth(x, z, RealmCompression.nearestDistance(x, y, z));
        return (int) Math.round(Mth.clamp(depth, 0.0, 1.0) * 255.0);
    }
}
