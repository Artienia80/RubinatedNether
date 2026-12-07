package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import corundum.rubinated_nether.content.blocks.PetrifiedRootsBlock;
import corundum.rubinated_nether.content.blocks.entities.PetrifiedRootsBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class PetrifiedRootsModel implements IDynamicBakedModel {
    private static final int VERTEX_SIZE = 8;
    private static final int TRANSPARENT_BELOW = 26;
    private static final Map<ResourceLocation, Mask> MASKS = new ConcurrentHashMap<>();

    private record Mask(int width, int height, boolean[] transparent) {
    }

    private final BakedModel roots;
    private final Map<BlockState, List<List<BakedQuad>>> fused = new ConcurrentHashMap<>();

    public PetrifiedRootsModel(BakedModel roots) {
        this.roots = roots;
    }

    public static void clearMasks() {
        MASKS.clear();
    }

    private static BakedModel modelOf(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand, @NotNull ModelData data, @Nullable RenderType renderType) {
        BlockState contained = data.get(PetrifiedRootsBlockEntity.CONTAINED_MODEL);
        if (state == null || contained == null || contained.isAir() || !state.getValue(PetrifiedRootsBlock.FILLED)) {
            return roots.getQuads(state, side, rand, data, renderType);
        }
        if (state.getValue(PetrifiedRootsBlock.STRIPPED)) {
            return modelOf(contained).getQuads(contained, side, rand, ModelData.EMPTY, null);
        }
        return fused.computeIfAbsent(contained, key -> fuse(state, key)).get(side == null ? 6 : side.ordinal());
    }

    private List<List<BakedQuad>> fuse(BlockState state, BlockState contained) {
        BakedModel base = modelOf(contained);
        List<List<BakedQuad>> result = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            Direction side = i == 6 ? null : Direction.values()[i];
            List<BakedQuad> rootQuads = roots.getQuads(state, side, RandomSource.create(42L), ModelData.EMPTY, null);
            List<BakedQuad> baseQuads = base.getQuads(contained, side, RandomSource.create(42L), ModelData.EMPTY, null);
            List<BakedQuad> quads = new ArrayList<>(rootQuads);
            for (BakedQuad rootQuad : rootQuads) {
                for (BakedQuad baseQuad : baseQuads) {
                    if (baseQuad.getDirection() == rootQuad.getDirection()) {
                        fill(rootQuad, baseQuad, quads);
                        break;
                    }
                }
            }
            result.add(List.copyOf(quads));
        }
        return result;
    }

    private static Mask mask(TextureAtlasSprite sprite) {
        return MASKS.computeIfAbsent(sprite.contents().name(), PetrifiedRootsModel::readMask);
    }

    private static Mask readMask(ResourceLocation name) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(name.getNamespace(), "textures/" + name.getPath() + ".png");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int height = image.getHeight();
            boolean[] transparent = new boolean[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    transparent[y * width + x] = (image.getPixelRGBA(x, y) >>> 24) < TRANSPARENT_BELOW;
                }
            }
            return new Mask(width, height, transparent);
        } catch (IOException e) {
            return null;
        }
    }

    private static float readFloat(int[] vertices, int vertex, int offset) {
        return Float.intBitsToFloat(vertices[vertex * VERTEX_SIZE + offset]);
    }

    private static void fill(BakedQuad root, BakedQuad base, List<BakedQuad> out) {
        TextureAtlasSprite sprite = root.getSprite();
        Mask mask = mask(sprite);
        if (mask == null) {
            return;
        }
        int[] rv = root.getVertices();
        int[] bv = base.getVertices();

        float u0 = sprite.getU0();
        float v0 = sprite.getV0();
        float du = sprite.getU1() - u0;
        float dv = sprite.getV1() - v0;
        if (du == 0.0F || dv == 0.0F) {
            return;
        }

        float[] lu = new float[4];
        float[] lv = new float[4];
        for (int k = 0; k < 4; k++) {
            lu[k] = (readFloat(rv, k, 4) - u0) / du * mask.width();
            lv[k] = (readFloat(rv, k, 5) - v0) / dv * mask.height();
        }
        float a1 = lu[1] - lu[0];
        float b1 = lv[1] - lv[0];
        float a3 = lu[3] - lu[0];
        float b3 = lv[3] - lv[0];
        float det = a1 * b3 - a3 * b1;
        if (Math.abs(det) < 1.0E-4F) {
            return;
        }
        float midU = (Math.min(Math.min(lu[0], lu[1]), Math.min(lu[2], lu[3])) + Math.max(Math.max(lu[0], lu[1]), Math.max(lu[2], lu[3]))) / 2.0F;
        float midV = (Math.min(Math.min(lv[0], lv[1]), Math.min(lv[2], lv[3])) + Math.max(Math.max(lv[0], lv[1]), Math.max(lv[2], lv[3]))) / 2.0F;

        float[] p0 = {readFloat(rv, 0, 0), readFloat(rv, 0, 1), readFloat(rv, 0, 2)};
        float[] e1 = {readFloat(rv, 1, 0) - p0[0], readFloat(rv, 1, 1) - p0[1], readFloat(rv, 1, 2) - p0[2]};
        float[] e3 = {readFloat(rv, 3, 0) - p0[0], readFloat(rv, 3, 1) - p0[1], readFloat(rv, 3, 2) - p0[2]};

        float[] c0 = {readFloat(bv, 0, 0), readFloat(bv, 0, 1), readFloat(bv, 0, 2)};
        float[] f1 = {readFloat(bv, 1, 0) - c0[0], readFloat(bv, 1, 1) - c0[1], readFloat(bv, 1, 2) - c0[2]};
        float[] f3 = {readFloat(bv, 3, 0) - c0[0], readFloat(bv, 3, 1) - c0[1], readFloat(bv, 3, 2) - c0[2]};
        float len1 = f1[0] * f1[0] + f1[1] * f1[1] + f1[2] * f1[2];
        float len3 = f3[0] * f3[0] + f3[1] * f3[1] + f3[2] * f3[2];
        if (len1 == 0.0F || len3 == 0.0F) {
            return;
        }
        float bu0 = readFloat(bv, 0, 4);
        float bw0 = readFloat(bv, 0, 5);
        float bu1 = readFloat(bv, 1, 4) - bu0;
        float bw1 = readFloat(bv, 1, 5) - bw0;
        float bu3 = readFloat(bv, 3, 4) - bu0;
        float bw3 = readFloat(bv, 3, 5) - bw0;

        for (int y = 0; y < mask.height(); y++) {
            int x = 0;
            while (x < mask.width()) {
                if (!mask.transparent()[y * mask.width() + x]) {
                    x++;
                    continue;
                }
                int start = x;
                while (x < mask.width() && mask.transparent()[y * mask.width() + x]) {
                    x++;
                }
                int[] vertices = new int[4 * VERTEX_SIZE];
                for (int k = 0; k < 4; k++) {
                    float cu = lu[k] > midU ? x : start;
                    float cv = lv[k] > midV ? y + 1 : y;
                    float a = cu - lu[0];
                    float b = cv - lv[0];
                    float s = (a * b3 - a3 * b) / det;
                    float t = (a1 * b - a * b1) / det;
                    float px = p0[0] + s * e1[0] + t * e3[0];
                    float py = p0[1] + s * e1[1] + t * e3[1];
                    float pz = p0[2] + s * e1[2] + t * e3[2];
                    float dx = px - c0[0];
                    float dy = py - c0[1];
                    float dz = pz - c0[2];
                    float ds = (dx * f1[0] + dy * f1[1] + dz * f1[2]) / len1;
                    float dt = (dx * f3[0] + dy * f3[1] + dz * f3[2]) / len3;
                    int o = k * VERTEX_SIZE;
                    vertices[o] = Float.floatToRawIntBits(px);
                    vertices[o + 1] = Float.floatToRawIntBits(py);
                    vertices[o + 2] = Float.floatToRawIntBits(pz);
                    vertices[o + 3] = bv[3];
                    vertices[o + 4] = Float.floatToRawIntBits(bu0 + ds * bu1 + dt * bu3);
                    vertices[o + 5] = Float.floatToRawIntBits(bw0 + ds * bw1 + dt * bw3);
                    vertices[o + 6] = bv[6];
                    vertices[o + 7] = bv[7];
                }
                out.add(new BakedQuad(vertices, -1, root.getDirection(), base.getSprite(), root.isShade()));
            }
        }
    }

    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        return ChunkRenderTypeSet.of(RenderType.cutout());
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon() {
        return roots.getParticleIcon();
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon(@NotNull ModelData data) {
        BlockState contained = data.get(PetrifiedRootsBlockEntity.CONTAINED_MODEL);
        if (contained == null || contained.isAir()) {
            return roots.getParticleIcon(data);
        }
        return modelOf(contained).getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public @NotNull ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
