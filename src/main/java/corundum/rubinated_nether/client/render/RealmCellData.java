package corundum.rubinated_nether.client.render;

final class RealmCellData {
	static final int LAYERS = 32;
	private static final float PI = 3.14159265359F;
	private static final float TAU = 6.28318530718F;
	private static final float EXTRA_START = 0.30F;
	private static final float EXTRA_STEP = 0.025F;
	private static final float EXTRA_SPAN = 6.643856F;
	private static final int[] SCALE_IDX = {0, 0, 0, 0, 1, 1, 1, 2};
	private static final float[] SCALE_VALS = {2.0F, 3.0F, 4.0F};
	private static final int[] PRZ = {817759070, (int) 3911864714L, 2047839475, (int) 3540083553L, (int) 3637793521L, (int) 2614696773L, 1220186068, (int) 2158420637L};
	private static final float[] LENS = {200.0F, 250.0F, 300.0F, 400.0F, 500.0F, 600.0F};
	private static final float[] CYCLES = {120.0F, 96.0F, 80.0F, 60.0F, 48.0F, 40.0F};
	private static final float[] INV_LENS = new float[6];
	private static final float[] INV_CYCLES = new float[6];
	private static final float AMBIGUITY = 2.0E-4F;

	static {
		for (int i = 0; i < 6; i++) {
			INV_LENS[i] = 1.0F / LENS[i];
			INV_CYCLES[i] = 1.0F / CYCLES[i];
		}
	}

	int nrMax;
	int generation;
	int ncMax;
	int width;
	int height;
	float[] texels = new float[0];

	private float configuredPix = Float.NaN;
	private int configuredMask = -1;
	private boolean usable;
	private int[] rowIndex = new int[0];
	private int[] rowCols = new int[0];
	private int[] rowLayer = new int[0];
	private int[] rowRow = new int[0];
	private float[] rowLim = new float[0];
	private int[] cellH0 = new int[0];
	private float[] cellPhase = new float[0];
	private byte[] cellLi = new byte[0];
	private float[] cellCidx = new float[0];
	private int[] cellHc = new int[0];
	private float[] cellSx = new float[0];
	private float[] cellSy = new float[0];
	private float[] cellEx = new float[0];
	private float[] cellEy = new float[0];

	static int pcg(int v) {
		int s = v * 747796405 + (int) 2891336453L;
		int w = ((s >>> ((s >>> 28) + 4)) ^ s) * 277803737;
		return (w >>> 22) ^ w;
	}

	private static float rnd(int h) {
		return (float) (h & 16777215) / 16777216.0F;
	}

	private static boolean ambiguous(double v) {
		double f = v - Math.floor(v);
		return f < AMBIGUITY || f > 1.0 - AMBIGUITY;
	}

	static float extraOccupancy(int layer, float progress) {
		float s = EXTRA_START + (float) (layer - 8) * EXTRA_STEP;
		float reach = Math.min(Math.max((progress - s) / (1.0F - s), 0.0F), 1.0F);
		if (reach <= 0.0F) {
			return 0.0F;
		}
		return ((float) Math.pow(2.0, (double) (EXTRA_SPAN * reach)) - 1.0F) / 99.0F;
	}

	static int layerMask(float progress, float culled) {
		int mask = 0;
		for (int l = 0; l < LAYERS; l++) {
			if (((l * 13) % 32) < culled) {
				continue;
			}
			if (l >= 8 && extraOccupancy(l, progress) <= 0.0F) {
				continue;
			}
			mask |= 1 << l;
		}
		return mask;
	}

	boolean configure(float pix, int layerMask) {
		if (Float.floatToIntBits(pix) == Float.floatToIntBits(configuredPix) && layerMask == configuredMask) {
			return usable;
		}
		configuredPix = pix;
		configuredMask = layerMask;
		usable = false;
		float[] nr = new float[3];
		float[] dth = new float[3];
		float[] ta = new float[3];
		float[] sinH = new float[3];
		float[] cosH = new float[3];
		int nrMaxLocal = 0;
		for (int s = 0; s < 3; s++) {
			ta[s] = SCALE_VALS[s] * pix;
			double y = (double) PI / (34.0 * (double) ta[s]) + 0.5;
			if (!(y > 0.0) || y > 4000.0 || ambiguous(y)) {
				return false;
			}
			nr[s] = Math.max(8.0F, (float) Math.floor(PI / (34.0F * ta[s]) + 0.5F));
			dth[s] = PI / nr[s];
			float hD = 0.5F * dth[s];
			float h2 = hD * hD;
			sinH[s] = hD * (1.0F - h2 * (1.0F / 6.0F) * (1.0F - h2 * 0.05F));
			cosH[s] = 1.0F - h2 * 0.5F * (1.0F - h2 * (1.0F / 12.0F) * (1.0F - h2 * (1.0F / 30.0F)));
			nrMaxLocal = Math.max(nrMaxLocal, (int) nr[s] + 1);
		}
		int ncMaxLocal = 1;
		int cells = 0;
		int rows = 0;
		for (int l = 0; l < LAYERS; l++) {
			if ((layerMask & (1 << l)) == 0) {
				continue;
			}
			int s = SCALE_IDX[l & 7];
			for (int r = 3; r <= (int) nr[s] - 4; r++) {
				float thMid = ((float) r + 0.5F) * dth[s];
				double x = (double) TAU * Math.sin((double) thMid) / (double) dth[s] + 0.5;
				if (ambiguous(x)) {
					return false;
				}
				int nc = (int) Math.max(1.0F, (float) Math.floor(TAU * (float) Math.sin((double) thMid) / dth[s] + 0.5F));
				ncMaxLocal = Math.max(ncMaxLocal, nc);
				cells += nc;
				rows++;
			}
		}
		if ((long) ncMaxLocal * LAYERS * nrMaxLocal * 16L > 40L * 1024L * 1024L) {
			return false;
		}
		nrMax = nrMaxLocal;
		ncMax = ncMaxLocal;
		width = ncMax;
		height = LAYERS * nrMax;
		if (texels.length != width * height * 4) {
			texels = new float[width * height * 4];
		} else {
			java.util.Arrays.fill(texels, 0.0F);
		}
		rowIndex = new int[rows];
		rowCols = new int[rows];
		rowLayer = new int[rows];
		rowRow = new int[rows];
		rowLim = new float[rows];
		cellH0 = new int[cells];
		cellPhase = new float[cells];
		cellLi = new byte[cells];
		cellCidx = new float[cells];
		cellHc = new int[cells];
		cellSx = new float[cells];
		cellSy = new float[cells];
		cellEx = new float[cells];
		cellEy = new float[cells];
		java.util.Arrays.fill(cellCidx, Float.NaN);
		int ri = 0;
		int ci = 0;
		for (int l = 0; l < LAYERS; l++) {
			if ((layerMask & (1 << l)) == 0) {
				continue;
			}
			int grp = l >> 3;
			int j = l & 7;
			int s = SCALE_IDX[j];
			int salt = (int) (2654435769L * (long) grp);
			float invTA = 1.0F / ta[s];
			for (int r = 3; r <= (int) nr[s] - 4; r++) {
				float thMid = ((float) r + 0.5F) * dth[s];
				float sM = (float) Math.sin((double) thMid);
				float cM = (float) Math.cos((double) thMid);
				int nc = (int) Math.max(1.0F, (float) Math.floor(TAU * sM / dth[s] + 0.5F));
				float invN = 1.0F / (float) nc;
				float cellW = (TAU * invN) * invTA;
				float sinLo = Math.max(sM * cosH[s] - Math.abs(cM) * sinH[s], 0.0F);
				float wMin = cellW * sinLo;
				float h = dth[s] * invTA;
				float lim = Math.max(0.0F, 0.5F * Math.min(wMin, h) - 6.6F);
				rowIndex[ri] = ci;
				rowCols[ri] = nc;
				rowLayer[ri] = l;
				rowRow[ri] = r;
				rowLim[ri] = lim;
				ri++;
				for (int c = 0; c < nc; c++) {
					int h0 = pcg(c * 73856093 + r * 19349663 + (PRZ[j] ^ salt));
					int li = Integer.remainderUnsigned(h0, 6);
					cellH0[ci] = h0;
					cellLi[ci] = (byte) li;
					cellPhase[ci] = rnd(pcg(h0 + 7)) * LENS[li];
					ci++;
				}
			}
		}
		usable = true;
		generation++;
		return true;
	}

	void update(float gameTime, float progress, float culled, float occupancy, float fill) {
		float base = gameTime * 24000.0F;
		float lenMix = 0.75F * (1.0F - fill) + 1.0F * fill;
		float[] t = texels;
		int w = width;
		for (int ri = 0; ri < rowIndex.length; ri++) {
			int l = rowLayer[ri];
			float occ;
			if (((l * 13) % 32) < culled) {
				occ = 0.0F;
			} else if (l < 8) {
				occ = occupancy;
			} else {
				occ = extraOccupancy(l, progress);
			}
			int nc = rowCols[ri];
			int first = rowIndex[ri];
			int tbase = ((l * nrMax + rowRow[ri]) * w) * 4;
			if (occ <= 0.0F) {
				for (int c = 0; c < nc; c++) {
					t[tbase + c * 4 + 3] = 0.0F;
				}
				continue;
			}
			float lim = rowLim[ri];
			for (int c = 0; c < nc; c++) {
				int ci = first + c;
				int li = cellLi[ci];
				float len = LENS[li];
				float a = base + cellPhase[ci];
				float cidx = (float) Math.floor(a * INV_LENS[li]);
				int hc;
				if (cidx != cellCidx[ci]) {
					float cm = cidx - CYCLES[li] * (float) Math.floor(cidx * INV_CYCLES[li]);
					hc = pcg(cellH0[ci] ^ ((int) cm * (int) 2654435761L));
					int hs = pcg(hc + 3);
					int he = pcg(hc + 6);
					cellHc[ci] = hc;
					cellSx[ci] = ((float) (hs & 65535) * (2.0F / 65536.0F) - 1.0F) * lim;
					cellSy[ci] = ((float) (hs >>> 16) * (2.0F / 65536.0F) - 1.0F) * lim;
					cellEx[ci] = ((float) (he & 65535) * (2.0F / 65536.0F) - 1.0F) * lim;
					cellEy[ci] = ((float) (he >>> 16) * (2.0F / 65536.0F) - 1.0F) * lim;
					cellCidx[ci] = cidx;
				} else {
					hc = cellHc[ci];
				}
				float age = a - cidx * len;
				int o = tbase + c * 4;
				if (rnd(hc) >= occ || age >= lenMix * len) {
					t[o + 3] = 0.0F;
					continue;
				}
				float u = Math.min(age / (0.75F * len), 1.0F);
				t[o] = cellSx[ci] * (1.0F - u) + cellEx[ci] * u;
				t[o + 1] = cellSy[ci] * (1.0F - u) + cellEy[ci] * u;
				t[o + 2] = (float) (hc >>> 8);
				float fade = Math.min(Math.max(1.0F - (age - 0.5F * len) * (4.0F * INV_LENS[li]), 0.0F), 1.0F);
				fade = fade * (1.0F - fill) + fill;
				int fq = Math.round(fade * 65535.0F);
				t[o + 3] = (float) ((hc & 255) * 65536 + fq);
			}
		}
	}
}
