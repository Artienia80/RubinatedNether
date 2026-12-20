package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmCoordScramble;
import corundum.rubinated_nether.client.render.RealmGaugeText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$scrambleWorldGauge(Font font, String text, int x, int y, int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (text == null || !RealmGaugeText.scrambling()) {
            return;
        }
        Component scrambled = RealmCoordScramble.scramble(text);
        int shift = (font.width(text) - font.width(scrambled)) / 2;
        cir.setReturnValue(((GuiGraphics) (Object) this).drawString(font, scrambled, x + shift, y, color, shadow));
    }
}
