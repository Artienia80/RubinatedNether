package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.utils.RubinatedText;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public final class RealmCoordScramble {
	private static final long CHANGE_EVERY_MS = 70L;
	private static final long SECRET = ThreadLocalRandom.current().nextLong();

	private RealmCoordScramble() {
	}

	private static boolean isNumberGlyph(char c) {
		return (c >= '0' && c <= '9') || (c >= '\uE00A' && c <= '\uE01F');
	}

	private static void flush(MutableComponent result, StringBuilder run, boolean rubin) {
		if (run.length() > 0) {
			result.append(Component.literal(run.toString()).withStyle(rubin ? Style.EMPTY.withFont(RubinatedText.RUBIN_FONT) : Style.EMPTY));
			run.setLength(0);
		}
	}

	public static Component scramble(String text) {
		Random random = new Random(SECRET ^ ((Util.getMillis() / CHANGE_EVERY_MS) * 0x9E3779B97F4A7C15L));
		String converted = RubinatedText.applyNumbers(text);
		MutableComponent result = Component.empty();
		StringBuilder run = new StringBuilder();
		boolean rubin = false;
		for (int i = 0; i < converted.length(); i++) {
			char c = converted.charAt(i);
			if (c == RubinatedText.SPACER_AFTER_1 || c == RubinatedText.SPACER_AFTER_3) {
				continue;
			}
			boolean number = isNumberGlyph(c);
			if (number != rubin) {
				flush(result, run, rubin);
				rubin = number;
			}
			if (number) {
				RubinatedText.appendBase32Frame(run, random.nextInt(32));
			} else {
				run.append(c);
			}
		}
		flush(result, run, rubin);
		return result;
	}
}
