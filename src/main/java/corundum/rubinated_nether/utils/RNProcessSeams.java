package corundum.rubinated_nether.utils;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared by the vanilla advancement widget mixin and the Better Advancements one: hides the joint between two
 * neighbouring stages of an advancement process that have the same status. Lives outside the mixins because
 * mixin classes cannot have static initialisers (static maps/arrays).
 */
public final class RNProcessSeams {
	/** Distance between neighbouring widgets in the vanilla advancement screen (display x * 28). */
	public static final int VANILLA_STRIDE = 28;
	/** Distance between neighbouring widgets in Better Advancements (display x * 32). */
	public static final int BETTER_ADVANCEMENTS_STRIDE = 32;

	private record Drawn(int x, int y, boolean obtained) {}

	private static final Map<ResourceLocation, Drawn> LAST_DRAWN = new HashMap<>();

	/**
	 * Width a process frame has to be drawn at so that its point overlaps the next stage's notch exactly. The
	 * frame sprites are nine-slices (see their .mcmeta), so they stretch to any width without distortion.
	 */
	public static int frameWidth(RNAdvancementProcesses.Process process, int stride) {
		return process.frameWidth() + stride - VANILLA_STRIDE;
	}

	/**
	 * How far a process frame has to be drawn to the left so the item icon sits in the middle of the chevron.
	 * The icon is placed for a plain 26px frame (16px item, 5px in), but the chevron is not centred in its 33px
	 * sprite: its left edge runs from column 1 (top and bottom) to column 4 (the notch), its right edge from
	 * column 30 to 33 (the point), so its middle is 16.5px in, 3.5px right of the icon's middle at 13px. The
	 * stretched middle of a wider frame moves the point (but not the notch) by the extra width, so half of
	 * that is added.
	 */
	public static int chevronShift(int frameWidth) {
		return (int) Math.round(3.5 + (frameWidth - 33) / 2.0);
	}

	/**
	 * Records that stage {@code id} was just drawn at screen position (x, y) and returns whether the previous
	 * stage of the process was drawn directly to its left (same row, one widget away) with the same status.
	 * Both screens draw a parent before its children, so the previous stage has already been recorded this frame.
	 */
	public static boolean joinsPrevious(RNAdvancementProcesses.Process process, ResourceLocation id, int x, int y, boolean obtained, int stride) {
		LAST_DRAWN.put(id, new Drawn(x, y, obtained));
		int index = process.indexOf(id);
		if (index <= 0) return false;
		Drawn previous = LAST_DRAWN.get(process.members().get(index - 1));
		return previous != null && previous.obtained == obtained && previous.y == y && previous.x + stride == x;
	}

	/**
	 * Paints over the joint between this stage (frame drawn at x, y) and the previous one: the previous stage's
	 * shadow edge, the shared outline and this stage's highlight edge become plain fill, so both chevrons read as
	 * one continuous piece. Colours are the ones used by the two sprites.
	 */
	public static void paintJoint(GuiGraphics graphics, int x, int y, boolean obtained) {
		int highlight = obtained ? 0xFFDBA213 : 0xFFFFFFFF;
		int fill = obtained ? 0xFFAA7E0F : 0xFFC6C6C6;
		int shadow = obtained ? 0xFF493606 : 0xFF555555;

		graphics.fill(x, y + 2, x + 1, y + 3, highlight);
		graphics.fill(x, y + 23, x + 1, y + 24, shadow);
		for (int row = 3; row <= 22; row++) {
			int s = outlineColumn(row);
			graphics.fill(x + s - 1, y + row, x + s + 2, y + row + 1, fill);
		}
	}

	/**
	 * Column of the chevron's left outline in sprite row {@code row} (rows 1..24 of the frame sprites). The
	 * previous stage's right outline is on the same pixel, because the frame is drawn one stride + 5 wide.
	 */
	public static int outlineColumn(int row) {
		int m = Math.min(row, 25 - row);
		if (m <= 2) return 0;
		if (m >= 12) return 4;
		return (m - 3) / 3 + 1;
	}

	private RNProcessSeams() {}
}
