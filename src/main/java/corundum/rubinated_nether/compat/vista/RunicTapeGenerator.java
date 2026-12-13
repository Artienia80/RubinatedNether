package corundum.rubinated_nether.compat.vista;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

public final class RunicTapeGenerator {
	private static final int CELL = 8;
	private static final float VISIBLE_SPAN = 0.75F;
	private static final float FADE_START = 0.5F;

	private RunicTapeGenerator() {
	}

	private static final class Cell {
		int x;
		int y;
		boolean[][] bits;
		boolean[][] ring;
		int length;
		int offset;
		boolean[] active;
		float[] brightness;
		long[] haloSeed;
	}

	public static BufferedImage render(RunicTapeSpec spec, RunicGlyphs glyphs, long seed) {
		int[] points = spec.text().codePoints().toArray();
		int columns = spec.columns();
		int rows = (points.length + columns - 1) / columns;
		int width = columns * CELL;
		int height = rows * CELL;
		int frames = spec.frames();
		SplittableRandom random = new SplittableRandom(seed);
		List<Integer> lengths = cycleLengths(frames);
		List<Cell> cells = new ArrayList<>();
		for (int i = 0; i < points.length; i++) {
			boolean[][] bits = glyphs.get(points[i]);
			if (bits == null) continue;
			Cell cell = new Cell();
			cell.x = (i % columns) * CELL;
			cell.y = (i / columns) * CELL;
			cell.bits = bits;
			cell.ring = ring(bits);
			cell.length = lengths.get(random.nextInt(lengths.size()));
			cell.offset = random.nextInt(cell.length);
			int cycles = frames / cell.length;
			cell.active = new boolean[cycles];
			cell.brightness = new float[cycles];
			cell.haloSeed = new long[cycles];
			for (int c = 0; c < cycles; c++) {
				cell.active[c] = random.nextDouble() < spec.density();
				cell.brightness[c] = 0.55F + 0.45F * (float) random.nextDouble();
				cell.haloSeed[c] = random.nextLong();
			}
			cells.add(cell);
		}
		BufferedImage out = new BufferedImage(width, height * frames, BufferedImage.TYPE_INT_ARGB);
		float[] plane = new float[width * height];
		int[] pixels = new int[width * height];
		for (int t = 0; t < frames; t++) {
			java.util.Arrays.fill(plane, 0.0F);
			for (Cell cell : cells) {
				int a = t + cell.offset;
				int cycle = (a / cell.length) % cell.active.length;
				if (!cell.active[cycle]) continue;
				float age = a % cell.length;
				float len = cell.length;
				if (age >= VISIBLE_SPAN * len) continue;
				float fade = clamp(1.0F - (age - FADE_START * len) * (4.0F / len));
				if (fade <= 0.0F) continue;
				stamp(plane, width, height, cell, cycle, fade);
			}
			for (int i = 0; i < plane.length; i++) {
				pixels[i] = mix(spec.background(), spec.foreground(), plane[i]);
			}
			out.setRGB(0, t * height, width, height, pixels, 0, width);
		}
		return out;
	}

	private static void stamp(float[] plane, int width, int height, Cell cell, int cycle, float fade) {
		for (int gy = -1; gy <= CELL; gy++) {
			for (int gx = -1; gx <= CELL; gx++) {
				int px = cell.x + gx;
				int py = cell.y + gy;
				if (px < 0 || py < 0 || px >= width || py >= height) continue;
				float v;
				if (inside(gx, gy) && cell.bits[gy][gx]) {
					v = cell.brightness[cycle] * fade;
				} else if (cell.ring[gy + 1][gx + 1]) {
					v = (0.08F + 0.18F * unit(cell.haloSeed[cycle], gx, gy)) * fade;
				} else {
					continue;
				}
				int index = py * width + px;
				if (v > plane[index]) plane[index] = v;
			}
		}
	}

	private static boolean inside(int x, int y) {
		return x >= 0 && y >= 0 && x < CELL && y < CELL;
	}

	private static boolean[][] ring(boolean[][] bits) {
		boolean[][] ring = new boolean[CELL + 2][CELL + 2];
		for (int gy = -1; gy <= CELL; gy++) {
			for (int gx = -1; gx <= CELL; gx++) {
				if (inside(gx, gy) && bits[gy][gx]) continue;
				boolean near = false;
				for (int dy = -1; dy <= 1 && !near; dy++) {
					for (int dx = -1; dx <= 1; dx++) {
						int nx = gx + dx;
						int ny = gy + dy;
						if (inside(nx, ny) && bits[ny][nx]) {
							near = true;
							break;
						}
					}
				}
				ring[gy + 1][gx + 1] = near;
			}
		}
		return ring;
	}

	private static List<Integer> cycleLengths(int frames) {
		List<Integer> lengths = new ArrayList<>();
		for (int d = 1; d <= frames / 2; d++) {
			if (frames % d == 0 && d >= Math.max(8, frames / 10)) lengths.add(d);
		}
		if (lengths.isEmpty()) lengths.add(frames);
		return lengths;
	}

	private static float clamp(float v) {
		return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
	}

	private static float unit(long seed, int a, int b) {
		long z = seed + a * 0x9E3779B97F4A7C15L + b * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		z ^= z >>> 31;
		return (z >>> 40) / (float) (1 << 24);
	}

	private static int mix(int from, int to, float t) {
		int r = channel(from >> 16, to >> 16, t);
		int g = channel(from >> 8, to >> 8, t);
		int b = channel(from, to, t);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private static int channel(int from, int to, float t) {
		int f = from & 0xFF;
		int o = to & 0xFF;
		return Math.round(f + (o - f) * t);
	}
}
