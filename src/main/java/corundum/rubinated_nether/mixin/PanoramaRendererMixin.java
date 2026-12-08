package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PanoramaRenderer.class)
public class PanoramaRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$realmPanorama(CallbackInfo ci) {
        if (RubinateRealmRenderer.drawMenu()) {
            ci.cancel();
        }
    }
}
