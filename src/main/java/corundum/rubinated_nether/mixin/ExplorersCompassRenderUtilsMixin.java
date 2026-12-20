package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import corundum.rubinated_nether.client.render.RealmCoordScramble;
import corundum.rubinated_nether.client.render.RealmUiState;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.chaosthedude.explorerscompass.util.RenderUtils", remap = false)
public class ExplorersCompassRenderUtilsMixin {
    @Unique
    private static String rubinated_nether$label = "";
    @Unique
    private static boolean rubinated_nether$scramble;

    @Inject(method = "drawConfiguredStringOnHUD", at = @At("HEAD"), require = 0, remap = false)
    private static void rubinated_nether$track(GuiGraphics graphics, String string, int xOffset, int yOffset, int color, int line, CallbackInfo ci) {
        if (line % 3 == 0) {
            rubinated_nether$label = string;
            rubinated_nether$scramble = false;
            return;
        }
        rubinated_nether$scramble = RealmUiState.active()
                && (rubinated_nether$label.equals(I18n.get("string.explorerscompass.coordinates"))
                || rubinated_nether$label.equals(I18n.get("string.explorerscompass.distance")));
    }

    @WrapOperation(method = "drawStringLeft", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"), require = 0, remap = false)
    private static int rubinated_nether$left(GuiGraphics graphics, Font font, String string, int x, int y, int color, boolean shadow, Operation<Integer> original) {
        if (!rubinated_nether$scramble) {
            return original.call(graphics, font, string, x, y, color, shadow);
        }
        return graphics.drawString(font, RealmCoordScramble.scramble(string), x, y, color, shadow);
    }

    @WrapOperation(method = "drawStringRight", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"), require = 0, remap = false)
    private static int rubinated_nether$right(GuiGraphics graphics, Font font, String string, int x, int y, int color, boolean shadow, Operation<Integer> original) {
        if (!rubinated_nether$scramble) {
            return original.call(graphics, font, string, x, y, color, shadow);
        }
        Component scrambled = RealmCoordScramble.scramble(string);
        return graphics.drawString(font, scrambled, x + font.width(string) - font.width(scrambled), y, color, shadow);
    }
}
