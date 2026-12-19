package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmUiState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public class GuiMixin {
    @WrapOperation(
            method = "renderCrosshair",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;showDebugScreen()Z"
            )
    )
    private boolean rubinated_nether$noAxesInRealm(DebugScreenOverlay overlay, Operation<Boolean> original) {
        return !RealmUiState.active() && original.call(overlay);
    }
}
