package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmUiState;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RubinatedText;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@Mixin(DebugScreenOverlay.class)
public class DebugScreenOverlayMixin {
    private static final char START = '\uE000';
    private static final char END = '\uE001';
    private static final long CHANGE_EVERY_MS = 70L;
    private static final long SECRET = ThreadLocalRandom.current().nextLong();

    private static final String[] LEFT_LABELS = {
            "XYZ:", "Block:", "Chunk:", "Facing:", "Client Light:", "Server Light:", "Biome:",
            "Local Difficulty:", "Client Chunk Cache:", "ServerChunkCache:"
    };
    private static final String[] NUMBER_LINES = {"CH ", "SH ", "E: ", "P: ", "Sounds: "};
    private static final String[] TARGET_LABELS = {"Targeted Block:", "Targeted Fluid:", "Targeted Entity:"};

    @ModifyReturnValue(method = "getGameInformation", at = @At("RETURN"))
    private List<String> rubinated_nether$scrambleLeft(List<String> lines) {
        return rubinated_nether$scramble(lines, true);
    }

    @ModifyReturnValue(method = "getSystemInformation", at = @At("RETURN"))
    private List<String> rubinated_nether$scrambleRight(List<String> lines) {
        return rubinated_nether$scramble(lines, false);
    }

    private static List<String> rubinated_nether$scramble(List<String> lines, boolean left) {
        if (!RealmUiState.active()) {
            return lines;
        }
        long bucket = Util.getMillis() / CHANGE_EVERY_MS;
        List<String> out = new ArrayList<>(lines.size());
        boolean targeted = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.isEmpty()) {
                targeted = false;
                out.add(line);
                continue;
            }
            Random random = new Random(SECRET ^ (bucket * 0x9E3779B97F4A7C15L)
                    ^ ((i * 2L + (left ? 1 : 0)) * 0xC2B2AE3D27D4EB4FL));
            StringBuilder result = new StringBuilder();
            if (left) {
                String label = rubinated_nether$prefix(line, LEFT_LABELS);
                int dimension = line.indexOf(" FC: ");
                if (label != null) {
                    result.append(label);
                    rubinated_nether$scrambleInto(result, line.substring(label.length()), false, random);
                } else if (dimension >= 0) {
                    rubinated_nether$scrambleInto(result, line.substring(0, dimension), false, random);
                    result.append(" FC: ");
                    rubinated_nether$scrambleInto(result, line.substring(dimension + 5), false, random);
                } else if (rubinated_nether$prefix(line, NUMBER_LINES) != null) {
                    rubinated_nether$scrambleInto(result, line, true, random);
                } else {
                    out.add(line);
                    continue;
                }
            } else {
                String label = rubinated_nether$prefix(line, TARGET_LABELS);
                if (label != null) {
                    targeted = true;
                    result.append(label);
                    rubinated_nether$scrambleInto(result, line.substring(label.length()), false, random);
                } else if (targeted) {
                    rubinated_nether$scrambleInto(result, line, false, random);
                } else {
                    out.add(line);
                    continue;
                }
            }
            out.add(result.toString());
        }
        return out;
    }

    private static String rubinated_nether$prefix(String line, String[] labels) {
        for (String label : labels) {
            if (line.startsWith(label)) {
                return label;
            }
        }
        return null;
    }

    private static boolean rubinated_nether$isNumberGlyph(char c) {
        return (c >= '0' && c <= '9') || (c >= '\uE00A' && c <= '\uE01F');
    }

    private static boolean rubinated_nether$isLetterGlyph(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '\u00DE' || c == '\u00FE';
    }

    private static char rubinated_nether$randomLetter(Random random) {
        int pick = random.nextInt(28);
        if (pick < 26) {
            return (char) ('a' + pick);
        }
        return pick == 26 ? '\u00DE' : '\u00FE';
    }

    private static void rubinated_nether$scrambleInto(StringBuilder out, String text, boolean numbersOnly, Random random) {
        String converted = numbersOnly ? RubinatedText.applyNumbers(text) : RubinatedText.applySubs(text);
        boolean open = false;
        for (int i = 0; i < converted.length(); i++) {
            char c = converted.charAt(i);
            if (c == RubinatedText.SPACER_AFTER_1 || c == RubinatedText.SPACER_AFTER_3) {
                continue;
            }
            boolean number = rubinated_nether$isNumberGlyph(c);
            boolean replace = number || (!numbersOnly && rubinated_nether$isLetterGlyph(c));
            if (replace != open) {
                out.append(replace ? START : END);
                open = replace;
            }
            if (!replace) {
                out.append(c);
            } else if (number) {
                RubinatedText.appendBase32Frame(out, random.nextInt(32));
            } else {
                out.append(rubinated_nether$randomLetter(random));
            }
        }
        if (open) {
            out.append(END);
        }
    }

    private static boolean rubinated_nether$isScrambled(String text) {
        return text.indexOf(START) >= 0;
    }

    private static Component rubinated_nether$component(String text) {
        MutableComponent result = Component.empty();
        Style rubin = Style.EMPTY.withFont(RubinatedText.RUBIN_FONT);
        StringBuilder run = new StringBuilder();
        boolean inRubin = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == START || c == END) {
                if (run.length() > 0) {
                    result.append(Component.literal(run.toString()).withStyle(inRubin ? rubin : Style.EMPTY));
                    run.setLength(0);
                }
                inRubin = c == START;
            } else {
                run.append(c);
            }
        }
        if (run.length() > 0) {
            result.append(Component.literal(run.toString()).withStyle(inRubin ? rubin : Style.EMPTY));
        }
        return result;
    }

    @WrapOperation(
            method = "renderLines",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Ljava/lang/String;)I")
    )
    private int rubinated_nether$width(Font font, String text, Operation<Integer> original) {
        if (rubinated_nether$isScrambled(text)) {
            return font.width(rubinated_nether$component(text));
        }
        return original.call(font, text);
    }

    @WrapOperation(
            method = "renderLines",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I")
    )
    private int rubinated_nether$draw(GuiGraphics graphics, Font font, String text, int x, int y, int color, boolean shadow, Operation<Integer> original) {
        if (rubinated_nether$isScrambled(text)) {
            return graphics.drawString(font, rubinated_nether$component(text), x, y, color, shadow);
        }
        return original.call(graphics, font, text, x, y, color, shadow);
    }
}
