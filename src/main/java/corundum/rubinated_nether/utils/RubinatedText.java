package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.math.BigInteger;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Side-safe half of the Rubinated text system.
 * <p>
 * This class (and everything it imports) exists on both the client and the dedicated server, so it may be
 * referenced from common code and from common mixins.
 * Anything that needs client classes lives in {@code client.render.RubinatedTextRenderer}, which installs
 * a hook here via {@link #setClientCheck(BooleanSupplier)}. On a dedicated server no hook is installed,
 * so {@link #useRubinatedLang()} simply returns false.
 */
public final class RubinatedText {
    public static final ResourceLocation RUBIN_FONT = RubinatedNether.id("rubin");

    private static volatile BooleanSupplier clientCheck = null;

    private RubinatedText() {}

    /** Called by the client only. The supplier answers "should Rubinated lang be shown right now?" */
    public static void setClientCheck(BooleanSupplier check) {
        clientCheck = check;
    }

    public static boolean useRubinatedLang() {
        if (!RNConfig.rubinatedLanguage) return false;
        BooleanSupplier check = clientCheck;
        if (check == null) return false; // dedicated server / client not set up yet
        try {
            return check.getAsBoolean();
        } catch (Exception e) {
            return true;
        }
    }

    private static final BigInteger THIRTY_TWO = BigInteger.valueOf(32);

    private static final Pattern NUMBER = Pattern.compile("(?<![%\\d])(?<!\\d\\.)(?>\\d+(?:,\\d{3})*)(?!\\.\\d)(?![\\d\\uE0F2\\uE0F3])");

    private static final int MAX_NUMBER_DIGITS = 60;

    public static char base32Glyph(int digit) {
        return digit < 10 ? (char) ('0' + digit) : (char) (0xE00A + digit - 10);
    }

    public static final char SPACER_AFTER_1 = '\uE0F2';
    public static final char SPACER_AFTER_3 = '\uE0F3';

    public static void appendBase32Frame(StringBuilder out, int digit) {
        out.append(base32Glyph(digit));
        if (digit == 1) {
            out.append(SPACER_AFTER_1);
        } else if (digit == 3) {
            out.append(SPACER_AFTER_3);
        }
    }

    public static String toBase32(BigInteger value) {
        if (value.signum() == 0) return "0";
        StringBuilder out = new StringBuilder();
        while (value.signum() > 0) {
            BigInteger[] quotientAndRemainder = value.divideAndRemainder(THIRTY_TWO);
            appendBase32Frame(out, quotientAndRemainder[1].intValue());
            value = quotientAndRemainder[0];
        }
        return out.toString();
    }

    public static String applyNumbers(String text) {
        Matcher matcher = NUMBER.matcher(text);
        StringBuilder result = null;
        int last = 0;
        while (matcher.find()) {
            String digits = matcher.group().replace(",", "");
            if (digits.length() > MAX_NUMBER_DIGITS) continue;
            if (result == null) result = new StringBuilder();
            result.append(text, last, matcher.start()).append(toBase32(new BigInteger(digits)));
            last = matcher.end();
        }
        if (result == null) return text;
        return result.append(text, last, text.length()).toString();
    }

    public static String applySubs(String text) {
        return applyNumbers(text)
                .replace("TH", "\u00DE")
                .replace("Th", "\u00DE")
                .replace("th", "\u00FE");
    }

    public static MutableComponent applyRubin(Component component) {
        MutableComponent result = Component.empty();
        component.visit((style, text) -> {
            result.append(Component.literal(applySubs(text)).withStyle(style.withFont(RUBIN_FONT)));
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }

    public static MutableComponent applyRubin(String text) {
        return Component.literal(applySubs(text)).withStyle(Style.EMPTY.withFont(RUBIN_FONT));
    }
}
