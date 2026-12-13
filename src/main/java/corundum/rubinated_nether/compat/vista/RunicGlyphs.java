package corundum.rubinated_nether.compat.vista;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RunicGlyphs {
	private final Map<Integer, boolean[][]> glyphs = new HashMap<>();

	public static RunicGlyphs fromBitmap(BufferedImage image, List<String> rows) {
		RunicGlyphs result = new RunicGlyphs();
		int rowCount = rows.size();
		int colCount = rows.get(0).codePointCount(0, rows.get(0).length());
		int cellW = image.getWidth() / colCount;
		int cellH = image.getHeight() / rowCount;
		for (int r = 0; r < rowCount; r++) {
			int[] points = rows.get(r).codePoints().toArray();
			for (int c = 0; c < points.length; c++) {
				if (points[c] == 0 || result.glyphs.containsKey(points[c])) continue;
				boolean[][] bits = new boolean[cellH][cellW];
				for (int y = 0; y < cellH; y++) {
					for (int x = 0; x < cellW; x++) {
						int argb = image.getRGB(c * cellW + x, r * cellH + y);
						bits[y][x] = (argb >>> 24) != 0;
					}
				}
				result.glyphs.put(points[c], bits);
			}
		}
		return result;
	}

	public boolean[][] get(int codePoint) {
		return glyphs.get(codePoint);
	}
}
