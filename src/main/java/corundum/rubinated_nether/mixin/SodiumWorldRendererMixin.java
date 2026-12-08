package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public class SodiumWorldRendererMixin {

    @Inject(method = "drawChunkLayer", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void rubinated_nether$skipTerrain(CallbackInfo ci) {
        if (RealmSkip.world()) {
            ci.cancel();
        }
    }
}
