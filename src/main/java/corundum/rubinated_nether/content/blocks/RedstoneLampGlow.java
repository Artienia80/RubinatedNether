package corundum.rubinated_nether.content.blocks;

import net.minecraft.util.Mth;

public final class RedstoneLampGlow {
	private static final int[] AMBER = {0xFFF7D2, 0xFAD58D, 0xE7AA5D, 0xD38E51, 0xB56F3A, 0x915127, 0x7F4621};
	private static final int[] TEAL = {0xC2FFE5, 0x7FEED2, 0x00D6BA, 0x00B8A0, 0x009480, 0x006F61, 0x006154};
	private static final int[] OFF = {0x5F3315, 0x73411F, 0x864E29};

	private RedstoneLampGlow() {
	}

	public static int color(int power, boolean crystallized, int layer) {
		int index = Mth.clamp(layer, 0, 2);

		if (power <= 0)
			return OFF[index];

		int[] ladder = crystallized ? TEAL : AMBER;
		float position = Mth.clamp(position(Math.min(power, 15)) - index, 1.0F, 7.0F);
		int low = (int) position;

		if (low >= 7)
			return ladder[6];

		return blend(ladder[low - 1], ladder[low], position - low);
	}

	private static float position(int power) {
		if (power >= 12)
			return 3.0F + (15 - power) / 3.0F;
		if (power >= 8)
			return 4.0F + (12 - power) / 4.0F;
		if (power >= 4)
			return 5.0F + (8 - power) / 4.0F;
		return 6.0F + (4 - power) / 3.0F;
	}

	private static int blend(int from, int to, float fraction) {
		int red = channel(from >> 16, to >> 16, fraction);
		int green = channel(from >> 8, to >> 8, fraction);
		int blue = channel(from, to, fraction);
		return (red << 16) | (green << 8) | blue;
	}

	private static int channel(int from, int to, float fraction) {
		return Math.round(Mth.lerp(fraction, from & 0xFF, to & 0xFF));
	}
}
