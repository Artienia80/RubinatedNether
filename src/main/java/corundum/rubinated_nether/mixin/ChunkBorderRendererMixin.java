package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmUiState;
import com.mojang.blaze3d.vertex.PoseStack;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.debug.ChunkBorderRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkBorderRenderer.class)
public class ChunkBorderRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$hideInRealm(PoseStack poseStack, MultiBufferSource buffer, double camX, double camY, double camZ, CallbackInfo ci) {
        if (RealmUiState.active()) {
            ci.cancel();
        }
    }
}
