package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.content.items.SextantItem;
import corundum.rubinated_nether.utils.RealmClock;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import net.minecraft.world.phys.Vec3;
import corundum.rubinated_nether.utils.RealmLeylines;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.List;

public final class RealmMiniMap {
	private static final float[] BG = {0.03325F, 0.00475F, 0.0095F};
	private static final float[][] COLORS = {
			{0.95F, 0.10F, 0.14F}, {1.00F, 0.18F, 0.12F}, {0.85F, 0.08F, 0.18F}, {0.65F, 0.05F, 0.10F},
			{1.00F, 0.25F, 0.15F}, {0.90F, 0.12F, 0.22F}, {0.75F, 0.07F, 0.20F}, {1.00F, 0.14F, 0.18F}
	};
	private static final float GLOW_BASE = 0.05F;
	private static final float COLUMN_BOOST = 2.0F;
	private static final float FADE_PERIOD = 20.0F;
	private static final float[] LEY_TINT = {1.0F, 0.10F, 0.08F};
	private static final float[] NULL_EDGE = {0.17F, 0.0F, 0.012F};
	private static final float[] NULL_DEEP = {0.0F, 0.0F, 0.0F};
	private static final float[] NULL_CORE = {0.13F, 0.035F, 0.22F};
	private static final float TAKEN_DEPTH = 0.97F;
	private static final float REVEAL_SECONDS = 1.2F;
	private static float reveal;
	private static long revealStamp;
	private static final float GLOW_LEY = 0.55F;
	private static final float DOT_LEY = 0.22F;
	private static final float DOT_BASE = 0.03F;
	private static final ResourceLocation GLYPHS = ResourceLocation.fromNamespaceAndPath("rubinated_nether", "textures/font/rubin.png");
	private static final int[] RUNES = cells(4, 6, new int[] {0, 1, 2, 4, 5, 6, 8, 9, 10});
	private static final int[] LETTERS = cells(0, 2, new int[] {0, 1, 2, 4, 5, 6, 8, 9, 10});
	private static final int[] NUMBERS = cells(8, 11, new int[] {0, 1, 2, 3, 4, 5, 6, 7});
	private static final float GLYPH = 7.0F;
	private static final float FADE_Y = 48.0F;

	private static final float[] DOT_MEAN = dotMean();

	private static final class View {
		final String name;
		final int res;
		final int hg;
		final int paintShift;
		final boolean world;
		float detail = 1.0F;
		float meanW;
		int spacing;
		boolean fieldStale = true;
		int fieldGen;
		int takenSeen;
		int dotGen = -1;
		long dotKey = Long.MIN_VALUE;
		int dotCount;
		int[] dotX = new int[0];
		int[] dotZ = new int[0];
		int[] dotH = new int[0];
		float[] dotLey = new float[0];
		float[] dotNd = new float[0];
		float[] dotGap = new float[0];
		float[] dotLw = new float[0];
		final float[] fieldLey;
		final float[] fieldNd;
		double gridOx;
		double gridOz;
		boolean complete = true;
		boolean dirty;
		long lastPaint;
		final float[] heat;
		final float[] depth;
		final RealmLeylines.Raster raster;
		long rasterKey = Long.MIN_VALUE;
		boolean nullRaster;
		boolean layers;
		DynamicTexture texture;
		ResourceLocation id;
		DynamicTexture frontTexture;
		ResourceLocation frontId;
		boolean shown;
		int shownOx;
		int shownOz;
		int shownCell = 1;
		long key = Long.MIN_VALUE;
		long paintKey = Long.MIN_VALUE;

		View(String name, int res, int hg, boolean world, int paintShift) {
			this.name = name;
			this.res = res;
			this.hg = hg;
			this.paintShift = paintShift;
			this.world = world;
			this.fieldLey = new float[res * res];
			this.fieldNd = new float[res * res];
			this.heat = new float[hg * hg];
			this.depth = new float[hg * hg];
			this.raster = world ? new RealmLeylines.Raster(res) : null;
		}
	}

	private record GridKey(int gx, int gz, int lvl, int y) {
	}

	private static final java.util.HashMap<GridKey, float[]> GRID = new java.util.HashMap<>();
	private static final int DOT_CAP = 200000;
	private static final float DOT_MIN_PIXELS = 5.0F;
	private static final float DOT_DRAW_PIXELS = 3.0F;
	private static final float DOT_BLOCKS = 4.0F;
	private static final long BUILD_BUDGET_NANOS = 10_000_000L;
	private static final long RASTER_BUDGET_NANOS = 12_000_000L;
	private static final int NULL_RASTER_SPACING = 24;
	private static final float NULL_CLEARANCE = 60.0F;
	private static final float[] LAYER_PEAK = {BG[0] + LEY_TINT[0] * (GLOW_BASE + GLOW_LEY), BG[1] + LEY_TINT[1] * (GLOW_BASE + GLOW_LEY), BG[2] + LEY_TINT[2] * (GLOW_BASE + GLOW_LEY)};
	private static final float[] LAYER_UP_TARGET = {1.00F, 0.80F, 0.92F};
	private static final float[] LAYER_DOWN_TARGET = {0.62F, 0.03F, 0.34F};
	private static final float LAYER_UP_MIX = 0.92F;
	private static final float LAYER_DOWN_MIX = 0.95F;
	private static final float LAYER_LIFT = 0.0F;
	private static final float LAYER_DARKEN = 0.3F;
	private static final float LAYER_OPACITY = 1.0F;
	private static final float LAYER_UP_OPACITY = 0.32F;
	private static final long PARTIAL_PAINT_NANOS = 120_000_000L;
	private static int gridAnchors;
	private static long gridStamp;
	private static long gridBucket = Long.MIN_VALUE;

	private static final View MINI = new View("realm_minimap", 128, 49, false, 2);
	private static final View WORLD = new View("realm_worldmap", 512, 137, true, 20);

	private RealmMiniMap() {
	}

	private static float[] dotMean() {
		float[] out = new float[3];
		for (float[] c : COLORS) {
			for (int k = 0; k < 3; k++) {
				out[k] += c[k] / COLORS.length;
			}
		}
		return out;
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

	private static VertexConsumer vtx(BufferBuilder buffer, Matrix4f pose, float x, float y) {
		return pose == null ? buffer.addVertex(x, y, 0.0F) : buffer.addVertex(pose, x, y, 0.0F);
	}

	private static boolean holdingSextant() {
		var player = Minecraft.getInstance().player;
		return player != null && (player.getMainHandItem().getItem() instanceof SextantItem || player.getOffhandItem().getItem() instanceof SextantItem);
	}

	private static void updateReveal() {
		long now = System.nanoTime();
		float dt = revealStamp == 0L ? 0.0F : Math.min(0.25F, (now - revealStamp) / 1.0E9F);
		revealStamp = now;
		float step = dt / REVEAL_SECONDS;
		reveal = holdingSextant() ? Math.min(1.0F, reveal + step) : Math.max(0.0F, reveal - step);
	}

	private static void glyph(BufferBuilder buffer, Matrix4f pose, int[] pool, BlockPos pos, int salt, double playerY, int xFloored, int zFloored, double radius, float half) {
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
		vtx(buffer, pose, x - half, z - half).setUv(u0, v0).setColor(1.0F, 0.18F, 0.12F, a);
		vtx(buffer, pose, x - half, z + half).setUv(u0, v1).setColor(1.0F, 0.18F, 0.12F, a);
		vtx(buffer, pose, x + half, z + half).setUv(u1, v1).setColor(1.0F, 0.18F, 0.12F, a);
		vtx(buffer, pose, x + half, z - half).setUv(u1, v0).setColor(1.0F, 0.18F, 0.12F, a);
	}

	public static void drawRunes(double playerY, int xFloored, int zFloored, double radiusBlocks, double zoom) {
		drawRunes(null, playerY, xFloored, zFloored, radiusBlocks, zoom);
	}

	public static void drawRunes(Matrix4f pose, double playerY, int xFloored, int zFloored, double radiusBlocks, double zoom) {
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
				glyph(buffer, pose, RUNES, BlockPos.of(key), 1, playerY, xFloored, zFloored, radiusBlocks, half);
			}
		}
		List<BlockPos> altars = RubinateRealmRenderer.altarPositions();
		for (int i = 0; i < altars.size(); i++) {
			glyph(buffer, pose, LETTERS, altars.get(i), 2, playerY, xFloored, zFloored, radiusBlocks, half);
		}
		List<BlockPos> waystones = RubinateRealmRenderer.waystonePositions();
		for (int i = 0; i < waystones.size(); i++) {
			glyph(buffer, pose, NUMBERS, waystones.get(i), 3, playerY, xFloored, zFloored, radiusBlocks, half);
		}
		var built = buffer.build();
		if (built != null) {
			BufferUploader.drawWithShader(built);
		}
		RenderSystem.enableCull();
	}

	private static void ensure(View v) {
		if (v.texture != null) {
			return;
		}
		v.texture = new DynamicTexture(v.res, v.res, false);
		v.texture.setFilter(v.world, false);
		v.id = ResourceLocation.fromNamespaceAndPath("rubinated_nether", v.name);
		Minecraft.getInstance().getTextureManager().register(v.id, v.texture);
		if (v.world) {
			v.frontTexture = new DynamicTexture(v.res, v.res, false);
			v.frontTexture.setFilter(true, false);
			v.frontId = ResourceLocation.fromNamespaceAndPath("rubinated_nether", v.name + "_front");
			Minecraft.getInstance().getTextureManager().register(v.frontId, v.frontTexture);
		} else {
			v.frontTexture = v.texture;
			v.frontId = v.id;
		}
	}

	// the world map is painted into the back texture and only swapped in once the build for that spot is complete, so
	// dragging keeps showing the last finished picture instead of a half built one
	private static void swap(View v, int originX, int originZ, int cell) {
		DynamicTexture t = v.frontTexture;
		ResourceLocation i = v.frontId;
		v.frontTexture = v.texture;
		v.frontId = v.id;
		v.texture = t;
		v.id = i;
		v.shownOx = originX;
		v.shownOz = originZ;
		v.shownCell = cell;
		v.shown = true;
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

	private static void weights(float t, float[] w, int at) {
		float t2 = t * t;
		float t3 = t2 * t;
		w[at] = -0.5F * t3 + t2 - 0.5F * t;
		w[at + 1] = 1.5F * t3 - 2.5F * t2 + 1.0F;
		w[at + 2] = -1.5F * t3 + 2.0F * t2 + 0.5F * t;
		w[at + 3] = 0.5F * t3 - 0.5F * t2;
	}

	private static void fieldFromRaster(View v, int originX, int originZ, int cell, double y) {
		RealmLeylines.Raster r = v.raster;
		long[] anchors = RealmCompression.anchors();
		boolean masked = anchors != null && anchors.length > 0;
		float band = (float) RealmLeylines.outsideBand(y);
		int res = v.res;
		for (int j = 0; j < res; j++) {
			double z = originZ + (j + 0.5) * cell;
			for (int i = 0; i < res; i++) {
				int n = j * res + i;
				float nd = Math.max(r.nulls[n], band);
				if (nd > 0.0F && nd < 1.0F) {
					float t = Math.min(1.0F, Math.max(0.0F, r.away[n] / NULL_CLEARANCE));
					nd *= t * t * (3.0F - 2.0F * t);
				}
				float value = r.heat[n] - nd;
				if (masked) {
					value *= (float) RealmField.anchorMask(RealmCompression.nearestDistance(anchors, originX + (i + 0.5) * cell, y, z));
				}
				v.fieldLey[n] = (float) RealmCompression.leylineScale(r.heat[n]) * smoothstep(0.0F, 0.06F, value);
				v.fieldNd[n] = Math.min(1.0F, Math.max(0.0F, -value));
				// Applied last, so no leyline, spur or anchor can thin a waystone's null sphere
				float sphere = (float) corundum.rubinated_nether.utils.RealmNullSpheres.depth(originX + (i + 0.5) * cell, y, z);
				if (sphere > 0.0F) {
					v.fieldLey[n] = 0.0F;
					v.fieldNd[n] = Math.max(v.fieldNd[n], sphere);
				}
			}
		}
		v.fieldGen++;
		v.fieldStale = false;
	}

	private static void field(View v, int originX, int originZ, int cell, double y) {
		if (v.world && v.nullRaster) {
			fieldFromRaster(v, originX, originZ, cell, Math.floor(y));
			return;
		}
		int res = v.res;
		int hg = v.hg;
		float stepF = v.world ? v.spacing : cell * (float) res / (hg - 1);
		int[] colBase = new int[res];
		float[] colW = new float[res * 4];
		for (int i = 0; i < res; i++) {
			float gu = (float) ((originX - v.gridOx + (i + 0.5) * cell) / stepF);
			int a = Math.min(hg - 2, Math.max(0, (int) gu));
			colBase[i] = a;
			weights(gu - a, colW, i * 4);
		}
		float[] colHeat = new float[hg];
		float[] colValue = new float[hg];
		float[] wy = new float[4];
		for (int j = 0; j < res; j++) {
			float gv = (float) ((originZ - v.gridOz + (j + 0.5) * cell) / stepF);
			int b = Math.min(hg - 2, Math.max(0, (int) gv));
			weights(gv - b, wy, 0);
			int r0 = Math.max(0, b - 1) * hg;
			int r1 = b * hg;
			int r2 = (b + 1) * hg;
			int r3 = Math.min(hg - 1, b + 2) * hg;
			for (int a = 0; a < hg; a++) {
				colHeat[a] = v.world ? 0.0F : wy[0] * v.heat[r0 + a] + wy[1] * v.heat[r1 + a] + wy[2] * v.heat[r2 + a] + wy[3] * v.heat[r3 + a];
				colValue[a] = wy[0] * v.depth[r0 + a] + wy[1] * v.depth[r1 + a] + wy[2] * v.depth[r2 + a] + wy[3] * v.depth[r3 + a];
			}
			for (int i = 0; i < res; i++) {
				int a = colBase[i];
				int a0 = Math.max(0, a - 1);
				int a3 = Math.min(hg - 1, a + 2);
				int w = i * 4;
				float heatV = v.world ? 0.0F : colW[w] * colHeat[a0] + colW[w + 1] * colHeat[a] + colW[w + 2] * colHeat[a + 1] + colW[w + 3] * colHeat[a3];
				float valueV = colW[w] * colValue[a0] + colW[w + 1] * colValue[a] + colW[w + 2] * colValue[a + 1] + colW[w + 3] * colValue[a3];
				int n = j * res + i;
				float scale = v.world ? (float) RealmCompression.leylineScale(v.raster.heat[n]) : (float) RealmCompression.leylineScale(heatV);
				v.fieldLey[n] = scale * smoothstep(0.0F, 0.06F, valueV);
				v.fieldNd[n] = Math.min(1.0F, Math.max(0.0F, -valueV));
			}
		}
		v.fieldGen++;
		v.fieldStale = false;
	}

	private static void hideTaken(View v, int originX, int originZ, int cell, double y) {
		double span = (double) v.res * cell;
		for (RealmField.Absence taken : RealmAbsences.taken()) {
			Vec3 centre = taken.centre();
			double radius = RealmField.plateau(taken.core()) * 1.5 + 12.0;
			double dy = (y - centre.y) * RealmField.NULL_FLATTEN;
			if (Math.abs(dy) >= radius || centre.x + radius < originX || centre.x - radius > originX + span
					|| centre.z + radius < originZ || centre.z - radius > originZ + span) {
				continue;
			}
			var others = RealmAbsences.untaken(RealmField.absences(centre.x, centre.y, centre.z, radius * 2.0, RealmCompression.anchors()));
			int i0 = Math.max(0, (int) Math.floor((centre.x - radius - originX) / cell));
			int i1 = Math.min(v.res - 1, (int) Math.floor((centre.x + radius - originX) / cell));
			int j0 = Math.max(0, (int) Math.floor((centre.z - radius - originZ) / cell));
			int j1 = Math.min(v.res - 1, (int) Math.floor((centre.z + radius - originZ) / cell));
			for (int j = j0; j <= j1; j++) {
				double z = originZ + (j + 0.5) * cell;
				for (int i = i0; i <= i1; i++) {
					double x = originX + (i + 0.5) * cell;
					double own = (x - centre.x) * (x - centre.x) + dy * dy + (z - centre.z) * (z - centre.z);
					if (own >= radius * radius) {
						continue;
					}
					boolean shared = others.stream().anyMatch(other -> {
						double oy = (y - other.centre().y) * RealmField.NULL_FLATTEN;
						return (x - other.centre().x) * (x - other.centre().x) + oy * oy + (z - other.centre().z) * (z - other.centre().z) < own;
					});
					if (!shared) {
						v.fieldNd[j * v.res + i] = Math.min(v.fieldNd[j * v.res + i], TAKEN_DEPTH);
					}
				}
			}
		}
	}

	private static float[] glowColor(float ley) {
		float glow = GLOW_BASE + GLOW_LEY * ley;
		return new float[] {
				BG[0] + (COLORS[1][0] + (LEY_TINT[0] - COLORS[1][0]) * ley) * glow,
				BG[1] + (COLORS[1][1] + (LEY_TINT[1] - COLORS[1][1]) * ley) * glow,
				BG[2] + (COLORS[1][2] + (LEY_TINT[2] - COLORS[1][2]) * ley) * glow
		};
	}

	private static float[] shade(float[] base, float gap, boolean above) {
		float u = Math.min(1.0F, Math.abs(gap) / (float) RealmLeylines.Raster.LAYER_RANGE);
		float k = above ? smoothstep(0.0F, 0.10F, u) : 1.0F - (1.0F - u) * (1.0F - u) * (1.0F - u);
		float[] target = above ? LAYER_UP_TARGET : LAYER_DOWN_TARGET;
		float mix = k * (above ? LAYER_UP_MIX : LAYER_DOWN_MIX);
		float tone = above ? 1.0F + k * LAYER_LIFT : 1.0F - LAYER_DARKEN * k;
		float[] out = new float[3];
		for (int i = 0; i < 3; i++) {
			out[i] = Math.min(1.0F, lerp(mix, base[i], target[i]) * tone);
		}
		return out;
	}

	private static float nullShade(float base, float nd, int channel) {
		float out = lerp(smoothstep(0.02F, 0.20F, nd), base, NULL_EDGE[channel]);
		out = lerp(smoothstep(0.30F, 0.65F, nd), out, NULL_DEEP[channel]);
		return lerp(smoothstep(0.985F, 0.998F, nd), out, NULL_CORE[channel]);
	}

	private static int pack(float r, float g, float b) {
		int ri = Math.min(255, (int) (Math.max(0.0F, r) * 255.0F));
		int gi = Math.min(255, (int) (Math.max(0.0F, g) * 255.0F));
		int bi = Math.min(255, (int) (Math.max(0.0F, b) * 255.0F));
		return 0xFF000000 | bi << 16 | gi << 8 | ri;
	}

	private static boolean build(View v, int originX, int originZ, int cell, int y) {
		long[] anchors = RealmCompression.anchors();
		int res = v.res;
		int hg = v.hg;
		float stepF = cell * (float) res / (hg - 1);
		v.fieldStale = true;
		if (!v.world) {
			v.gridOx = originX;
			v.gridOz = originZ;
			for (int b = 0; b < hg; b++) {
				for (int a = 0; a < hg; a++) {
					float[] pair = probe(originX + a * stepF, y, originZ + b * stepF, anchors);
					v.heat[b * hg + a] = pair[0];
					v.depth[b * hg + a] = pair[1];
				}
			}
			v.detail = 1.0F;
			return true;
		}
		long time = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
		int anchorId = System.identityHashCode(anchors);
		long bucket = RealmClock.bucket();
		if (anchorId != gridAnchors || bucket != gridBucket || GRID.size() > 200000 || Math.abs(time - gridStamp) > 12000L) {
			GRID.clear();
			v.rasterKey = Long.MIN_VALUE;
			gridAnchors = anchorId;
			gridBucket = bucket;
			gridStamp = time;
		}
		v.nullRaster = v.spacing >= NULL_RASTER_SPACING;
		if (v.rasterKey != v.key) {
			v.rasterKey = v.key;
			v.raster.begin(originX, originZ, cell, y, anchors, v.nullRaster, v.layers);
		}
		boolean rastered = v.raster.step(System.nanoTime() + RASTER_BUDGET_NANOS);
		v.detail = 1.0F;
		if (v.nullRaster) {
			return rastered;
		}
		int step = v.spacing;
		int gx0 = Math.floorDiv(originX, step);
		int gz0 = Math.floorDiv(originZ, step);
		v.gridOx = (double) gx0 * step;
		v.gridOz = (double) gz0 * step;
		long limit = System.nanoTime() + BUILD_BUDGET_NANOS;
		boolean complete = true;
		for (int b = 0; b < hg; b++) {
			for (int a = 0; a < hg; a++) {
				GridKey key = new GridKey(gx0 + a, gz0 + b, step, y);
				float[] pair = GRID.get(key);
				if (pair == null) {
					if (System.nanoTime() >= limit) {
						complete = false;
						v.heat[b * hg + a] = 0.0F;
						v.depth[b * hg + a] = 1.0F;
						continue;
					}
					pair = new float[] {0.0F, (float) RealmField.value(v.gridOx + a * (double) step, y, v.gridOz + b * (double) step, anchors)};
					GRID.put(key, pair);
				}
				v.heat[b * hg + a] = pair[0];
				v.depth[b * hg + a] = pair[1];
			}
		}
		return complete && rastered;
	}

	private static float[] probe(double x, double y, double z, long[] anchors) {
		double value = RealmField.value(x, y, z, anchors);
		double heat = value > -0.3 ? RealmCompression.leylineHeat(x, y, z, anchors) : 0.0;
		return new float[] {(float) heat, (float) value};
	}

	private static float noise1(float t, int h) {
		int i = (int) Math.floor(t);
		float f = t - i;
		f = f * f * (3.0F - 2.0F * f);
		return lerp(f, rnd(hash(h, i, 0, 13)), rnd(hash(h, i + 1, 0, 13)));
	}

	private static void paint(View v, int originX, int originZ, int cell, double y, long time) {
		NativeImage image = v.texture.getPixels();
		if (image == null) {
			return;
		}
		if (v.fieldStale || v.takenSeen != RealmAbsences.takenVersion()) {
			field(v, originX, originZ, cell, y);
			hideTaken(v, originX, originZ, cell, y);
			v.takenSeen = RealmAbsences.takenVersion();
		}
		float clock = time * 0.04F;
		float drift = time * 0.002F;
		int res = v.res;
		for (int j = 0; j < res; j++) {
			int cz = originZ + j * cell;
			for (int i = 0; i < res; i++) {
				int cx = originX + i * cell;
				int n = j * res + i;
				float ley = v.fieldLey[n] * reveal;
				float nd = v.fieldNd[n] * reveal * v.detail;
				float kdot = 1.0F - smoothstep(0.05F, 0.40F, nd);
				float kglow = 1.0F - smoothstep(0.30F, 0.75F, nd);
				float kvoid = 1.0F - smoothstep(0.55F, 1.0F, nd);
				float glow = (GLOW_BASE + GLOW_LEY * ley) * kglow;
				float r = BG[0] + (COLORS[1][0] + (LEY_TINT[0] - COLORS[1][0]) * ley) * glow;
				float g = BG[1] + (COLORS[1][1] + (LEY_TINT[1] - COLORS[1][1]) * ley) * glow;
				float b = BG[2] + (COLORS[1][2] + (LEY_TINT[2] - COLORS[1][2]) * ley) * glow;
				float keep = 1.0F - smoothstep(0.05F, 0.35F, ley);
				float ar = 0.0F;
				float ag = 0.0F;
				float ab = 0.0F;
				float lw = 0.0F;
				float lgap = 0.0F;
				boolean labove = true;
				if (v.layers) {
					float up = v.raster.upW[n];
					if (up > 0.02F) {
						lw = up;
						lgap = v.raster.upD[n];
					} else {
						lw = v.raster.downW[n];
						lgap = v.raster.downD[n];
						labove = false;
					}
					lw *= (labove ? LAYER_UP_OPACITY : LAYER_OPACITY) * reveal * RealmLeylines.Raster.layerFade(lgap);
				}
				boolean exempt = lw > 0.0F && labove;
				if (exempt) {
					kdot = 1.0F;
				}
				float dl = Math.max(ley, lw);
				float chance = (DOT_BASE + DOT_LEY * dl) * kdot * COLUMN_BOOST;
				if (v.world) {
					float mean = chance * 0.272F * (1.0F + 0.5F * dl) * v.meanW;
					float[] mc = DOT_MEAN;
					float mw = lw * keep;
					if (mw > 0.0F) {
						float[] sc = shade(DOT_MEAN, lgap, labove);
						mc = new float[] {lerp(mw, DOT_MEAN[0], sc[0]), lerp(mw, DOT_MEAN[1], sc[1]), lerp(mw, DOT_MEAN[2], sc[2])};
					}
					ar = mc[0] * mean;
					ag = mc[1] * mean;
					ab = mc[2] * mean;
				} else {
					int h = hash(Math.floorDiv(cx, cell), 0, Math.floorDiv(cz, cell), 7);
					if (rnd(h) < chance) {
						float fade = smoothstep(0.30F, 0.70F, noise1((float) y / FADE_PERIOD + drift + rnd(h >>> 3) * 16.0F, h));
						if (fade > 0.0F) {
							float[] dc = COLORS[(h >>> 24) & 7];
							float twinkle = 0.75F + 0.25F * (float) Math.sin(clock + rnd(h >>> 11) * 6.2831855F);
							float dv = (0.45F + 0.55F * rnd(h >>> 5)) * (1.0F + 0.5F * ley) * twinkle * fade;
							ar = dc[0] * dv;
							ag = dc[1] * dv;
							ab = dc[2] * dv;
						}
					}
				}
				r = nullShade(r, nd, 0);
				g = nullShade(g, nd, 1);
				b = nullShade(b, nd, 2);
				if (v.layers) {
					float ur = nullShade(BG[0] + COLORS[1][0] * GLOW_BASE * kglow, nd, 0);
					float ug = nullShade(BG[1] + COLORS[1][1] * GLOW_BASE * kglow, nd, 1);
					float ub = nullShade(BG[2] + COLORS[1][2] * GLOW_BASE * kglow, nd, 2);
					float ld = v.raster.downW[n] * LAYER_OPACITY * reveal * RealmLeylines.Raster.layerFade(v.raster.downD[n]);
					if (ld > 0.0F) {
						float[] c = shade(LAYER_PEAK, v.raster.downD[n], false);
						float ad = ld * kvoid;
						ur = lerp(ad, ur, c[0]);
						ug = lerp(ad, ug, c[1]);
						ub = lerp(ad, ub, c[2]);
					}
					float ap = smoothstep(0.0F, 0.2F, ley) * smoothstep(-0.05F, 0.1F, ley - ld);
					r = lerp(ap, ur, r);
					g = lerp(ap, ug, g);
					b = lerp(ap, ub, b);
					float lu = v.raster.upW[n] * LAYER_UP_OPACITY * reveal * RealmLeylines.Raster.layerFade(v.raster.upD[n]);
					if (lu > 0.0F) {
						float[] c = shade(LAYER_PEAK, v.raster.upD[n], true);
						float au = lu * smoothstep(-0.05F, 0.1F, lu - ley);
						r = lerp(au, r, c[0]);
						g = lerp(au, g, c[1]);
						b = lerp(au, b, c[2]);
					}
				}
				float kdots = exempt ? 1.0F : kvoid;
				r += ar * kdots;
				g += ag * kdots;
				b += ab * kdots;
				image.setPixelRGBA(i, j, pack(r, g, b));
			}
		}
		v.texture.upload();
	}

	private static float dotChance(float leyRaw, float ndRaw, float rv) {
		float ley = leyRaw * rv;
		float kdot = 1.0F - smoothstep(0.05F, 0.40F, ndRaw * rv);
		return (DOT_BASE + DOT_LEY * ley) * kdot * COLUMN_BOOST;
	}

	private static void genDots(View v, int originX, int originZ, int cell, int level) {
		int stride = 1 << level;
		int extent = v.res * cell;
		int cx0 = Math.floorDiv(Math.floorDiv(originX, 4), stride) * stride;
		int cz0 = Math.floorDiv(Math.floorDiv(originZ, 4), stride) * stride;
		int cx1 = Math.floorDiv(originX + extent, 4);
		int cz1 = Math.floorDiv(originZ + extent, 4);
		int count = 0;
		if (v.dotX.length == 0) {
			v.dotX = new int[DOT_CAP];
			v.dotZ = new int[DOT_CAP];
			v.dotH = new int[DOT_CAP];
			v.dotLey = new float[DOT_CAP];
			v.dotNd = new float[DOT_CAP];
			v.dotGap = new float[DOT_CAP];
			v.dotLw = new float[DOT_CAP];
		}
		for (int cz = cz0; cz <= cz1 && count < DOT_CAP; cz += stride) {
			for (int cx = cx0; cx <= cx1 && count < DOT_CAP; cx += stride) {
				int h = hash(cx, 0, cz, 7);
				float roll = rnd(h);
				if (roll >= 0.5F) {
					continue;
				}
				int tx = Math.min(v.res - 1, Math.max(0, (cx * 4 + 2 - originX) / cell));
				int tz = Math.min(v.res - 1, Math.max(0, (cz * 4 + 2 - originZ) / cell));
				int n = tz * v.res + tx;
				float ley = v.fieldLey[n];
				float dlw = 0.0F;
				float dgap = 0.0F;
				if (v.layers) {
					float up = v.raster.upW[n];
					if (up > 0.02F) {
						dlw = up;
						dgap = v.raster.upD[n] + 0.001F;
						dlw *= RealmLeylines.Raster.layerFade(v.raster.upD[n]) * LAYER_UP_OPACITY;
					} else {
						dlw = v.raster.downW[n];
						dgap = -(v.raster.downD[n] + 0.001F);
						dlw *= RealmLeylines.Raster.layerFade(v.raster.downD[n]) * LAYER_OPACITY;
					}
				}
				float keepLey = 1.0F - smoothstep(0.05F, 0.35F, ley);
				ley = Math.max(ley, dlw);
				float nd = v.fieldNd[n] * v.detail;
				if (dgap > 0.0F && dlw > 0.0F) {
					nd = 0.0F;
				}
				float most = Math.max(dotChance(ley, nd, 0.0F), Math.max(dotChance(ley, nd, 0.5F), dotChance(ley, nd, 1.0F)));
				if (roll >= most) {
					continue;
				}
				v.dotX[count] = cx;
				v.dotZ[count] = cz;
				v.dotH[count] = h;
				v.dotLey[count] = ley;
				v.dotNd[count] = nd;
				v.dotGap[count] = dgap;
				v.dotLw[count] = dlw * keepLey;
				count++;
			}
		}
		v.dotCount = count;
	}

	private static int trailing(int c) {
		return c == 0 ? 30 : Integer.numberOfTrailingZeros(c);
	}

	private static void drawDots(View v, Matrix4f pose, double playerY, int xFloored, int zFloored, double ppb, float kf, long time) {
		float clock = time * 0.04F;
		float drift = time * 0.002F;
		float size = (float) Math.max(DOT_BLOCKS, DOT_DRAW_PIXELS / Math.max(ppb, 1.0E-6)) * 0.5F;
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		boolean any = false;
		for (int k = 0; k < v.dotCount; k++) {
			int h = v.dotH[k];
			float w = Math.min(1.0F, Math.max(0.0F, Math.min(trailing(v.dotX[k]), trailing(v.dotZ[k])) - kf + 1.0F));
			if (w <= 0.0F) {
				continue;
			}
			float ley = v.dotLey[k] * reveal;
			float nd = v.dotNd[k] * reveal;
			float kdot = 1.0F - smoothstep(0.05F, 0.40F, nd);
			float chance = (DOT_BASE + DOT_LEY * ley) * kdot * COLUMN_BOOST;
			if (rnd(h) >= chance) {
				continue;
			}
			float fade = smoothstep(0.30F, 0.70F, noise1((float) playerY / FADE_PERIOD + drift + rnd(h >>> 3) * 16.0F, h));
			if (fade <= 0.0F) {
				continue;
			}
			float kvoid = 1.0F - smoothstep(0.55F, 1.0F, nd);
			float twinkle = 0.75F + 0.25F * (float) Math.sin(clock + rnd(h >>> 11) * 6.2831855F);
			float dv = (0.45F + 0.55F * rnd(h >>> 5)) * (1.0F + 0.5F * ley) * twinkle * fade * w * kvoid;
			if (dv < 0.02F) {
				continue;
			}
			float[] dc = COLORS[(h >>> 24) & 7];
			float dw = v.dotLw[k];
			if (dw > 0.0F) {
				float[] sc = shade(dc, v.dotGap[k], v.dotGap[k] >= 0.0F);
				dc = new float[] {lerp(dw, dc[0], sc[0]), lerp(dw, dc[1], sc[1]), lerp(dw, dc[2], sc[2])};
			}
			float r = Math.min(1.0F, dc[0] * dv);
			float g = Math.min(1.0F, dc[1] * dv);
			float b = Math.min(1.0F, dc[2] * dv);
			float x = v.dotX[k] * 4.0F + 2.0F - xFloored;
			float z = v.dotZ[k] * 4.0F + 2.0F - zFloored;
			vtx(buffer, pose, x - size, z - size).setColor(r, g, b, 1.0F);
			vtx(buffer, pose, x - size, z + size).setColor(r, g, b, 1.0F);
			vtx(buffer, pose, x + size, z + size).setColor(r, g, b, 1.0F);
			vtx(buffer, pose, x + size, z - size).setColor(r, g, b, 1.0F);
			any = true;
		}
		if (any) {
			BufferUploader.drawWithShader(buffer.buildOrThrow());
		}
		RenderSystem.defaultBlendFunc();
		RenderSystem.enableCull();
	}

	public static void draw(double playerY, int xFloored, int zFloored, double radiusBlocks) {
		draw(MINI, null, playerY, xFloored, zFloored, radiusBlocks, 1.0, false);
	}

	public static void drawWorldMap(Matrix4f pose, int centerX, int centerZ, double halfSpanBlocks, double pixelsPerBlock) {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		double radius = halfSpanBlocks * 1.05 + 2.0;
		double zoom = pixelsPerBlock / Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
		boolean cave = RealmMapCave.active();
		double level = cave ? RealmMapCave.level(player.getY()) : player.getY();
		draw(WORLD, pose, level, centerX, centerZ, radius, pixelsPerBlock, cave);
		drawRunes(pose, level, centerX, centerZ, radius, zoom);
	}

	private static void draw(View v, Matrix4f pose, double playerY, int xFloored, int zFloored, double radiusBlocks, double ppb, boolean cave) {
		updateReveal();
		ensure(v);
		int cell;
		int align;
		float kf = 0.0F;
		if (v.world) {
			float cellF = (float) (2.0 * radiusBlocks / (v.res - 16));
			cell = Math.max(1, (int) Math.ceil(cellF));
			kf = Math.max(0.0F, (float) (Math.log(DOT_MIN_PIXELS / (DOT_BLOCKS * Math.max(ppb, 1.0E-6))) / Math.log(2.0)));
			v.meanW = 0.5F * smoothstep(0.0F, 1.0F, kf);
			int need = (int) Math.ceil((double) v.res * cell / (v.hg - 3));
			int level = 4;
			while (need > level) {
				level = need <= level * 3 / 2 ? level * 3 / 2 : level * 2;
			}
			v.spacing = level;
			align = cell * 8;
		} else {
			cell = Math.max(1, (int) Math.ceil(2.0 * radiusBlocks / (v.res - 4)));
			align = cell;
		}
		int originX = Math.floorDiv(xFloored - (int) Math.ceil(radiusBlocks), align) * align;
		int originZ = Math.floorDiv(zFloored - (int) Math.ceil(radiusBlocks), align) * align;
		int y = (int) Math.floor(playerY);
		long next = ((long) originX * 31L + originZ) * 31L + cell;
		v.layers = v.world && cave;
		next = (((next * 31L + y) * 31L + System.identityHashCode(RealmCompression.anchors())) * 31L + (v.layers ? 1L : 0L)) * 31L + RealmClock.bucket();
		if (next != v.key || !v.complete) {
			v.key = next;
			v.complete = build(v, originX, originZ, cell, y);
			v.dirty = true;
		}
		long time = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
		long paintNext = (((next * 31L + (time >> v.paintShift)) * 31L + (long) Math.floor(playerY * 4.0)) * 31L + (long) (reveal * 64.0F)) * 31L + (long) (v.meanW * 32.0F);
		long now = System.nanoTime();
		if (v.world) {
			// only a finished build is ever shown; the very first picture may be partial so the map is not blank
			boolean first = !v.shown && v.dirty && now - v.lastPaint > PARTIAL_PAINT_NANOS;
			if ((v.complete && (v.dirty || paintNext != v.paintKey)) || first) {
				v.paintKey = paintNext;
				v.dirty = false;
				v.lastPaint = now;
				paint(v, originX, originZ, cell, playerY, time);
				swap(v, originX, originZ, cell);
			}
		} else {
			if (paintNext != v.paintKey || (v.dirty && (v.complete || now - v.lastPaint > PARTIAL_PAINT_NANOS))) {
				v.paintKey = paintNext;
				v.dirty = false;
				v.lastPaint = now;
				paint(v, originX, originZ, cell, playerY, time);
			}
			v.shownOx = originX;
			v.shownOz = originZ;
			v.shownCell = cell;
			v.shown = true;
		}
		if (v.shown) {
			float size = (float) (v.res * v.shownCell);
			float x0 = v.shownOx - xFloored;
			float z0 = v.shownOz - zFloored;
			RenderSystem.disableCull();
			RenderSystem.setShader(GameRenderer::getPositionTexShader);
			RenderSystem.setShaderTexture(0, v.frontId);
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
			BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
			vtx(buffer, pose, x0, z0).setUv(0.0F, 0.0F);
			vtx(buffer, pose, x0, z0 + size).setUv(0.0F, 1.0F);
			vtx(buffer, pose, x0 + size, z0 + size).setUv(1.0F, 1.0F);
			vtx(buffer, pose, x0 + size, z0).setUv(1.0F, 0.0F);
			BufferUploader.drawWithShader(buffer.buildOrThrow());
			RenderSystem.enableCull();
		}
		if (v.world) {
			int level = (int) Math.floor(kf);
			long dotKey = next * 31L + level;
			if (!v.fieldStale && (dotKey != v.dotKey || v.dotGen != v.fieldGen)) {
				v.dotKey = dotKey;
				v.dotGen = v.fieldGen;
				genDots(v, originX, originZ, cell, level);
			}
			drawDots(v, pose, playerY, xFloored, zFloored, ppb, kf, time);
		}
	}
}
