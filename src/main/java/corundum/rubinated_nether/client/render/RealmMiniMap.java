package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class RealmMiniMap {
	private static final int RES = 128;
	private static final float[] BG = {0.0665F, 0.0095F, 0.019F};
	private static final float[][] COLORS = {
			{0.95F, 0.10F, 0.14F}, {1.00F, 0.18F, 0.12F}, {0.85F, 0.08F, 0.18F}, {0.65F, 0.05F, 0.10F},
			{1.00F, 0.25F, 0.15F}, {0.90F, 0.12F, 0.22F}, {0.75F, 0.07F, 0.20F}, {1.00F, 0.14F, 0.18F}
	};
	private static final float GLOW_BASE = 0.10F;
	private static final float COLUMN_BOOST = 2.0F;
	private static final float FADE_PERIOD = 20.0F;
	private static final float[] LEY_TINT = {1.0F, 0.42F, 0.30F};
	private static final float[] CELL_LEY = new float[RES * RES];
	private static final float[] CELL_KDOT = new float[RES * RES];
	private static final float[] CELL_KGLOW = new float[RES * RES];
	private static final float[] CELL_KVOID = new float[RES * RES];
	private static final float GLOW_LEY = 0.55F;
	private static final float DOT_LEY = 0.22F;
	private static final float DOT_BASE = 0.03F;
	private static final int HG = 49;
	private static final float[] HEAT = new float[HG * HG];
	private static final float[] DEPTH = new float[HG * HG];
	private static final ResourceLocation GLYPHS = ResourceLocation.fromNamespaceAndPath("rubinated_nether", "textures/font/rubin.png");
	private static final int[] RUNES = cells(4, 6, new int[] {0, 1, 2, 4, 5, 6, 8, 9, 10});
	private static final int[] LETTERS = cells(0, 2, new int[] {0, 1, 2, 4, 5, 6, 8, 9, 10});
	private static final int[] NUMBERS = cells(8, 11, new int[] {0, 1, 2, 3, 4, 5, 6, 7});
	private static final float GLYPH = 7.0F;
	private static final float FADE_Y = 48.0F;
	private static DynamicTexture texture;
	private static ResourceLocation id;
	private static long key = Long.MIN_VALUE;
	private static long paintKey = Long.MIN_VALUE;

	private RealmMiniMap() {
	}

	public static boolean active() {
		return RealmUiState.active();
	}

	private static int[] cells(int rowFrom, int rowTo, int[] cols) {
		int[] out = new int[(rowTo - rowFrom + 1) * cols.length];
		int n = 0;
		for (int row = rowFrom; row <= rowTo; row++) {
			for (int col : cols) {
				out[n++] = row * 16 + col;
			}
		}
		return out;
	}

	private static void glyph(BufferBuilder buffer, int[] pool, BlockPos pos, int salt, double playerY, int xFloored, int zFloored, double radius, float half) {
		double dy = Math.abs(pos.getY() + 0.5 - playerY);
		if (dy >= FADE_Y || Math.abs(pos.getX() + 0.5 - xFloored) > radius * 1.1 || Math.abs(pos.getZ() + 0.5 - zFloored) > radius * 1.1) {
			return;
		}
		int cell = pool[Math.floorMod(RealmCellData.pcg((int) (pos.asLong() ^ (pos.asLong() >>> 32)) + salt), pool.length)];
		float u0 = (cell % 16) / 16.0F;
		float v0 = (cell / 16) / 16.0F;
		float u1 = u0 + 1.0F / 16.0F;
		float v1 = v0 + 1.0F / 16.0F;
		float a = 1.0F - (float) (dy / FADE_Y);
		float x = (float) (pos.getX() + 0.5 - xFloored);
		float z = (float) (pos.getZ() + 0.5 - zFloored);
		buffer.addVertex(x - half, z - half, 0.0F).setUv(u0, v0).setColor(1.0F, 0.18F, 0.12F, a);
		buffer.addVertex(x - half, z + half, 0.0F).setUv(u0, v1).setColor(1.0F, 0.18F, 0.12F, a);
		buffer.addVertex(x + half, z + half, 0.0F).setUv(u1, v1).setColor(1.0F, 0.18F, 0.12F, a);
		buffer.addVertex(x + half, z - half, 0.0F).setUv(u1, v0).setColor(1.0F, 0.18F, 0.12F, a);
	}

	public static void drawRunes(double playerY, int xFloored, int zFloored, double radiusBlocks, double zoom) {
		float half = (float) (GLYPH / Math.max(zoom, 0.01));
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, GLYPHS);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		long[] anchors = RealmCompression.anchors();
		if (anchors != null) {
			for (long key : anchors) {
				glyph(buffer, RUNES, BlockPos.of(key), 1, playerY, xFloored, zFloored, radiusBlocks, half);
			}
		}
		List<BlockPos> altars = RubinateRealmRenderer.altarPositions();
		for (int i = 0; i < altars.size(); i++) {
			glyph(buffer, LETTERS, altars.get(i), 2, playerY, xFloored, zFloored, radiusBlocks, half);
		}
		List<BlockPos> waystones = RubinateRealmRenderer.waystonePositions();
		for (int i = 0; i < waystones.size(); i++) {
			glyph(buffer, NUMBERS, waystones.get(i), 3, playerY, xFloored, zFloored, radiusBlocks, half);
		}
		var built = buffer.build();
		if (built != null) {
			BufferUploader.drawWithShader(built);
		}
		RenderSystem.enableCull();
	}

	private static void ensure() {
		if (texture != null) {
			return;
		}
		texture = new DynamicTexture(RES, RES, false);
		texture.setFilter(false, false);
		id = ResourceLocation.fromNamespaceAndPath("rubinated_nether", "realm_minimap");
		Minecraft.getInstance().getTextureManager().register(id, texture);
	}

	private static float rnd(int h) {
		return (float) (h & 16777215) / 16777216.0F;
	}

	private static int hash(int x, int y, int z, int salt) {
		return RealmCellData.pcg(x * 73856093 + y * 19349663 + z * 83492791 + salt);
	}

	private static float lerp(float t, float a, float b) {
		return a + (b - a) * t;
	}

	private static float smoothstep(float e0, float e1, float x) {
		float t = Math.min(1.0F, Math.max(0.0F, (x - e0) / (e1 - e0)));
		return t * t * (3.0F - 2.0F * t);
	}

	private static float sampleGrid(float[] grid, float u, float v) {
		int a = Math.min(HG - 2, (int) u);
		int b = Math.min(HG - 2, (int) v);
		float fa = u - a;
		float fb = v - b;
		float top = lerp(fa, grid[b * HG + a], grid[b * HG + a + 1]);
		float bottom = lerp(fa, grid[(b + 1) * HG + a], grid[(b + 1) * HG + a + 1]);
		return lerp(fb, top, bottom);
	}

	private static int pack(float r, float g, float b) {
		int ri = Math.min(255, (int) (Math.max(0.0F, r) * 255.0F));
		int gi = Math.min(255, (int) (Math.max(0.0F, g) * 255.0F));
		int bi = Math.min(255, (int) (Math.max(0.0F, b) * 255.0F));
		return 0xFF000000 | bi << 16 | gi << 8 | ri;
	}

	private static void build(int originX, int originZ, int cell, int y) {
		long[] anchors = RealmCompression.anchors();
		float stepF = cell * (float) RES / (HG - 1);
		for (int b = 0; b < HG; b++) {
			for (int a = 0; a < HG; a++) {
				double x = originX + a * stepF;
				double z = originZ + b * stepF;
				double value = RealmField.value(x, y, z, anchors);
				double ley = value > 0.0 ? RealmCompression.leylineScale(RealmCompression.leylineHeat(x, y, z, anchors)) : 0.0;
				HEAT[b * HG + a] = (float) Math.min(1.0, Math.max(0.0, ley));
				DEPTH[b * HG + a] = (float) Math.min(1.0, Math.max(0.0, -value));
			}
		}
		for (int j = 0; j < RES; j++) {
			for (int i = 0; i < RES; i++) {
				float u = (i + 0.5F) * cell / stepF;
				float v = (j + 0.5F) * cell / stepF;
				float nd = sampleGrid(DEPTH, u, v);
				int n = j * RES + i;
				CELL_LEY[n] = sampleGrid(HEAT, u, v);
				CELL_KDOT[n] = 1.0F - smoothstep(0.08F, 0.55F, nd);
				CELL_KGLOW[n] = 1.0F - smoothstep(0.12F, 0.70F, nd);
				CELL_KVOID[n] = 1.0F - smoothstep(0.45F, 0.995F, nd);
			}
		}
	}

	private static float noise1(float t, int h) {
		int i = (int) Math.floor(t);
		float f = t - i;
		f = f * f * (3.0F - 2.0F * f);
		return lerp(f, rnd(hash(h, i, 0, 13)), rnd(hash(h, i + 1, 0, 13)));
	}

	private static void paint(int originX, int originZ, int cell, double y, long time) {
		NativeImage image = texture.getPixels();
		if (image == null) {
			return;
		}
		float clock = time * 0.04F;
		float drift = time * 0.002F;
		for (int j = 0; j < RES; j++) {
			int cz = originZ + j * cell;
			for (int i = 0; i < RES; i++) {
				int cx = originX + i * cell;
				int n = j * RES + i;
				float ley = CELL_LEY[n];
				float glow = (GLOW_BASE + GLOW_LEY * ley) * CELL_KGLOW[n];
				float r = BG[0] + (COLORS[1][0] + (LEY_TINT[0] - COLORS[1][0]) * ley) * glow;
				float g = BG[1] + (COLORS[1][1] + (LEY_TINT[1] - COLORS[1][1]) * ley) * glow;
				float b = BG[2] + (COLORS[1][2] + (LEY_TINT[2] - COLORS[1][2]) * ley) * glow;
				int h = hash(Math.floorDiv(cx, cell), 0, Math.floorDiv(cz, cell), 7);
				float chance = (DOT_BASE + DOT_LEY * ley) * CELL_KDOT[n] * COLUMN_BOOST;
				if (rnd(h) < chance) {
					float fade = smoothstep(0.30F, 0.70F, noise1((float) y / FADE_PERIOD + drift + rnd(h >>> 3) * 16.0F, h));
					if (fade > 0.0F) {
						float[] dc = COLORS[(h >>> 24) & 7];
						float twinkle = 0.75F + 0.25F * (float) Math.sin(clock + rnd(h >>> 11) * 6.2831855F);
						float dv = (0.45F + 0.55F * rnd(h >>> 5)) * (1.0F + 0.5F * ley) * twinkle * fade;
						r += dc[0] * dv;
						g += dc[1] * dv;
						b += dc[2] * dv;
					}
				}
				float kv = CELL_KVOID[n];
				image.setPixelRGBA(i, j, pack(r * kv, g * kv, b * kv));
			}
		}
		texture.upload();
	}

	public static void draw(double playerY, int xFloored, int zFloored, double radiusBlocks) {
		ensure();
		int cell = Math.max(1, (int) Math.ceil(2.0 * radiusBlocks / (RES - 4)));
		int originX = Math.floorDiv(xFloored - (int) Math.ceil(radiusBlocks), cell) * cell;
		int originZ = Math.floorDiv(zFloored - (int) Math.ceil(radiusBlocks), cell) * cell;
		int y = (int) Math.floor(playerY);
		long next = ((long) originX * 31L + originZ) * 31L + cell;
		next = (next * 31L + y) * 31L + System.identityHashCode(RealmCompression.anchors());
		if (next != key) {
			key = next;
			build(originX, originZ, cell, y);
		}
		long time = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
		long paintNext = (next * 31L + (time >> 2)) * 31L + (long) Math.floor(playerY * 4.0);
		if (paintNext != paintKey) {
			paintKey = paintNext;
			paint(originX, originZ, cell, playerY, time);
		}
		float size = (float) (RES * cell);
		float x0 = originX - xFloored;
		float z0 = originZ - zFloored;
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		RenderSystem.setShaderTexture(0, id);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		buffer.addVertex(x0, z0, 0.0F).setUv(0.0F, 0.0F);
		buffer.addVertex(x0, z0 + size, 0.0F).setUv(0.0F, 1.0F);
		buffer.addVertex(x0 + size, z0 + size, 0.0F).setUv(1.0F, 1.0F);
		buffer.addVertex(x0 + size, z0, 0.0F).setUv(1.0F, 0.0F);
		BufferUploader.drawWithShader(buffer.buildOrThrow());
		RenderSystem.enableCull();
	}
}
