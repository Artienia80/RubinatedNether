package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.SextantTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ClientSextantTooltip implements ClientTooltipComponent {
	private static final int SLOTS = 6;
	private static final int PAD = 2;

	private static final int HEX_W = 26;
	private static final int HEX_H = 24;
	private static final int HEX_TOP = 16;
	private static final int HEX_STEPS = (HEX_W - HEX_TOP) / 2;

	private static final int PITCH_X = (HEX_W + HEX_TOP) / 2;
	private static final int PITCH_Y = HEX_H / 2;
	private static final int[][] OFFSETS = {
			{0, -HEX_H},
			{PITCH_X, -PITCH_Y},
			{PITCH_X, PITCH_Y},
			{0, HEX_H},
			{-PITCH_X, PITCH_Y},
			{-PITCH_X, -PITCH_Y}
	};

	private static final int RING_WIDTH = 2 * PITCH_X + HEX_W;
	private static final int RING_HEIGHT = 3 * HEX_H;
	private static final int NAME_Y = PAD;
	private static final int RING_TOP = NAME_Y + 12;
	private static final int COORD_Y = RING_TOP + RING_HEIGHT + 3;

	private static final int DARK = 0xFF373737;
	private static final int DARK_MID = 0xFF5F5F5F;
	private static final int FACE = 0xFF8B8B8B;
	private static final int LIGHT_MID = 0xFFC6C6C6;
	private static final int LIGHT = 0xFFFFFFFF;

	private static final int[][] HEX = buildHex();

	private final List<ItemStack> items;
	private final int selected;
	private final boolean lit;
	private final Component name;
	private final Component coordinates;

	public ClientSextantTooltip(SextantTooltip tooltip) {
		this.items = tooltip.items();
		SextantData data = tooltip.data();
		this.selected = Math.max(0, Math.min(data.selected(), SLOTS - 1));
		this.lit = !data.bound().isEmpty();
		if (this.selected < this.items.size()) {
			this.name = this.items.get(this.selected).getHoverName();
		} else {
			this.name = Component.empty();
		}
		if (this.selected < data.bound().size()) {
			GlobalPos pos = data.bound().get(this.selected);
			this.coordinates = Component.literal("X: " + pos.pos().getX() + "  Y: " + pos.pos().getY() + "  Z: " + pos.pos().getZ() + "  W: " + formatWorld(worldNumber(pos)));
		} else {
			this.coordinates = Component.empty();
		}
	}

	private static final Map<String, Integer> FIXED_WORLDS = Map.ofEntries(
			Map.entry("aether:the_aether", 2),
			Map.entry("undergarden:undergarden", -2),
			Map.entry("ad_astra:mercury", 61),
			Map.entry("ad_astra:mercury_orbit", -61),
			Map.entry("ad_astra:venus", 62),
			Map.entry("ad_astra:venus_orbit", -62),
			Map.entry("ad_astra:earth_orbit", -63),
			Map.entry("ad_astra:moon", 631),
			Map.entry("ad_astra:moon_orbit", -631),
			Map.entry("ad_astra:mars", 64),
			Map.entry("ad_astra:mars_orbit", -64),
			Map.entry("ad_astra:glacio", 601),
			Map.entry("ad_astra:glacio_orbit", -601),
			Map.entry("adastraplanets:phobos", 641),
			Map.entry("adastraplanets:deimos", 642),
			Map.entry("adastraplanets:jupiter", 65),
			Map.entry("adastraplanets:io", 651),
			Map.entry("adastraplanets:europa", 652),
			Map.entry("adastraplanets:ganymede", 653),
			Map.entry("adastraplanets:callisto", 654),
			Map.entry("adastraplanets:saturn", 66),
			Map.entry("adastraplanets:titan", 661),
			Map.entry("adastraplanets:enceladus", 662),
			Map.entry("adastraplanets:rhea", 663),
			Map.entry("adastraplanets:iapetus", 664),
			Map.entry("adastraplanets:uranus", 67),
			Map.entry("adastraplanets:miranda", 671),
			Map.entry("adastraplanets:titania", 672),
			Map.entry("adastraplanets:oberon", 673),
			Map.entry("adastraplanets:neptune", 68),
			Map.entry("adastraplanets:triton", 681),
			Map.entry("adastraplanets:pluto", 690),
			Map.entry("adastraplanets:charon", 691),
			Map.entry("adastraplanets:eris", 692),
			Map.entry("adastraplanets:dysnomia", 693),
			Map.entry("deeperdarker:otherside", -999)
	);

	private static final int[] WORLD_POOL = buildWorldPool();

	private static int[] buildWorldPool() {
		List<Integer> pool = new ArrayList<>();
		for (int v = -100; v <= 100; v++) {
			if (v >= -2 && v <= 2) continue;
			if (Math.abs(v) >= 60 && Math.abs(v) <= 69) continue;
			pool.add(v);
		}
		return pool.stream().mapToInt(Integer::intValue).toArray();
	}

	private static String formatWorld(double value) {
		if (value == Math.rint(value) && Math.abs(value) < 1.0e15) {
			return Long.toString((long) value);
		}
		return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
	}

	private static double worldNumber(GlobalPos pos) {
		String id = pos.dimension().location().toString();
		Double custom = SextantWorldNumbers.get(id);
		if (custom != null) return custom;
		if (pos.dimension().equals(Level.OVERWORLD)) return 0;
		if (pos.dimension().equals(Level.NETHER)) return -1;
		if (pos.dimension().equals(Level.END)) return 1;
		Integer fixed = FIXED_WORLDS.get(id);
		if (fixed != null) return fixed;
		return WORLD_POOL[Math.floorMod(id.hashCode(), WORLD_POOL.length)];
	}

	@Override
	public int getHeight() {
		return this.showCoordinates() ? COORD_Y + 9 + PAD : RING_TOP + RING_HEIGHT + PAD;
	}

	private boolean showCoordinates() {
		return Screen.hasShiftDown() && !this.coordinates.getString().isEmpty();
	}

	@Override
	public int getWidth(Font font) {
		return Math.max(RING_WIDTH, Math.max(font.width(this.name), this.showCoordinates() ? font.width(this.coordinates) : 0));
	}

	@Override
	public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource bufferSource) {
		int width = this.getWidth(font);
		this.drawCentered(font, this.name, x, width, y + NAME_Y, 0xFFFFFFFF, matrix, bufferSource);
		if (this.showCoordinates()) {
			this.drawCentered(font, this.coordinates, x, width, y + COORD_Y, 0xFFAAAAAA, matrix, bufferSource);
		}
	}

	private void drawCentered(Font font, Component text, int x, int width, int y, int color, Matrix4f matrix, MultiBufferSource.BufferSource bufferSource) {
		int tx = x + (width - font.width(text)) / 2;
		font.drawInBatch(text, tx, y, color, true, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, 15728880);
	}

	@Override
	public void renderImage(Font font, int x, int y, GuiGraphics guiGraphics) {
		int cx = x + this.getWidth(font) / 2;
		int cy = y + RING_TOP + RING_HEIGHT / 2;
		for (int i = 0; i < SLOTS; i++) {
			this.drawHex(guiGraphics, cx + OFFSETS[i][0], cy + OFFSETS[i][1], this.lit && i != this.selected);
		}
		for (int i = 0; i < this.items.size() && i < SLOTS; i++) {
			guiGraphics.renderItem(this.items.get(i), cx + OFFSETS[i][0] - 8, cy + OFFSETS[i][1] - 8);
		}
	}

	private void drawHex(GuiGraphics g, int cx, int cy, boolean dim) {
		int left = cx - HEX_W / 2;
		int top = cy - HEX_H / 2;
		for (int row = 0; row < HEX_H; row++) {
			int[] line = HEX[row];
			int col = 0;
			while (col < HEX_W) {
				int color = line[col];
				int end = col + 1;
				while (end < HEX_W && line[end] == color) end++;
				if (color != 0) g.fill(left + col, top + row, left + end, top + row + 1, dim ? darken(color) : color);
				col = end;
			}
		}
	}

	private static int darken(int color) {
		int r = (color >> 16 & 0xFF) / 2;
		int g = (color >> 8 & 0xFF) / 2;
		int b = (color & 0xFF) / 2;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private static boolean insideHex(int col, int row) {
		if (col < 0 || col >= HEX_W || row < 0 || row >= HEX_H) return false;
		int steps = Math.min(row, HEX_H - 1 - row) / 2;
		int inset = HEX_STEPS - steps;
		return col >= inset && col < HEX_W - inset;
	}

	private static int[][] buildHex() {
		int[][] tex = new int[HEX_H][HEX_W];
		for (int row = 0; row < HEX_H; row++) {
			for (int col = 0; col < HEX_W; col++) {
				if (!insideHex(col, row)) continue;
				boolean border = !insideHex(col - 1, row) || !insideHex(col + 1, row)
						|| !insideHex(col, row - 1) || !insideHex(col, row + 1);
				if (!border) {
					tex[row][col] = FACE;
				} else if (row == 0) {
					tex[row][col] = DARK;
				} else if (row == HEX_H - 1) {
					tex[row][col] = LIGHT;
				} else if (col < HEX_W / 2) {
					tex[row][col] = row < HEX_H / 2 ? DARK : DARK_MID;
				} else {
					tex[row][col] = row < HEX_H / 2 ? LIGHT_MID : LIGHT;
				}
			}
		}
		return tex;
	}
}
