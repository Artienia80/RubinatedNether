package corundum.rubinated_nether.client.particles;

import com.mojang.blaze3d.platform.NativeImage;
import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.io.InputStream;

public final class RippleTextures implements ResourceManagerReloadListener {
    public static final RippleTextures INSTANCE = new RippleTextures();
    public static final ResourceLocation ATLAS = RubinatedNether.id("ripple_atlas");
    public static final int FRAME_SIZE = 32;
    public static final int FRAMES = 15;
    public static final int VARIANTS = 12;

    private static final ResourceLocation MASK = RubinatedNether.id("textures/particle/ripple_mask.png");
    private static final int[] PALETTE = {0x6D0239, 0x990B31, 0xBB2035, 0xE9594C};
    private static final float TONE_START = 3.0F;
    private static final float TONE_DROP = 1.7F;
    private static final float SPREAD = 6.5F;

    private static boolean ready;
    private static boolean failed;
    private static boolean registered;

    private RippleTextures() {
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        ready = false;
        failed = false;
    }

    public static boolean ensure() {
        if (ready) {
            return true;
        }
        if (failed) {
            return false;
        }
        ResourceManager manager = Minecraft.getInstance().getResourceManager();
        try (InputStream stream = manager.open(MASK); NativeImage mask = NativeImage.read(stream)) {
            if (mask.getWidth() != FRAME_SIZE || mask.getHeight() != FRAME_SIZE * FRAMES) {
                RubinatedNether.LOGGER.error("Ripple mask must be {}x{}", FRAME_SIZE, FRAME_SIZE * FRAMES);
                failed = true;
                return false;
            }
            upload(generate(mask));
            ready = true;
            return true;
        } catch (IOException e) {
            RubinatedNether.LOGGER.error("Could not load the ripple mask", e);
            failed = true;
            return false;
        }
    }

    private static void upload(NativeImage image) {
        if (registered) {
            Minecraft.getInstance().getTextureManager().release(ATLAS);
        }
        Minecraft.getInstance().getTextureManager().register(ATLAS, new DynamicTexture(image));
        registered = true;
    }

    private static NativeImage generate(NativeImage mask) {
        NativeImage image = new NativeImage(FRAME_SIZE * VARIANTS, FRAME_SIZE * FRAMES, true);
        RandomSource random = RandomSource.create();
        for (int variant = 0; variant < VARIANTS; variant++) {
            int seed = random.nextInt();
            for (int frame = 0; frame < FRAMES; frame++) {
                float tone = TONE_START - TONE_DROP * frame / (FRAMES - 1);
                for (int y = 0; y < FRAME_SIZE; y++) {
                    for (int x = 0; x < FRAME_SIZE; x++) {
                        int alpha = (mask.getPixelRGBA(x, frame * FRAME_SIZE + y) >>> 24) & 0xFF;
                        int rgb;
                        if (alpha == 0) {
                            rgb = PALETTE[Math.round(tone)];
                        } else {
                            float noise = 0.7F * valueNoise((x + frame * 5.3F) / 3.0F, (y - frame * 3.1F) / 3.0F, seed)
                                    + 0.3F * valueNoise((x - frame * 2.7F) / 1.3F + 17.0F, (y + frame * 4.1F) / 1.3F + 31.0F, seed * 31 + 7);
                            int index = Math.max(0, Math.min(PALETTE.length - 1, Math.round(tone + (noise - 0.5F) * SPREAD)));
                            rgb = PALETTE[index];
                        }
                        int abgr = (alpha << 24) | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
                        image.setPixelRGBA(variant * FRAME_SIZE + x, frame * FRAME_SIZE + y, abgr);
                    }
                }
            }
        }
        return image;
    }

    private static float hash(int x, int y, int seed) {
        int value = x * 374761393 + y * 668265263 + seed * 1442695041;
        value = (value ^ (value >>> 13)) * 1274126177;
        value ^= value >>> 16;
        return (value & 0xFFFFFF) / 16777216.0F;
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    private static float valueNoise(float x, float y, int seed) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        float fx = smooth(x - x0);
        float fy = smooth(y - y0);
        float a = hash(x0, y0, seed);
        float b = hash(x0 + 1, y0, seed);
        float c = hash(x0, y0 + 1, seed);
        float d = hash(x0 + 1, y0 + 1, seed);
        float top = a + (b - a) * fx;
        float bottom = c + (d - c) * fx;
        return top + (bottom - top) * fy;
    }
}
