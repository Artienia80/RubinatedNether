package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmMiniMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The player arrow on the minimap (it and its two shadow passes all go through drawArrow). */
@Pseudo
@Mixin(targets = "xaero.common.minimap.render.MinimapRenderer", remap = false)
public class XaeroMinimapRendererMixin {

	@Inject(method = "drawArrow", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void rubinated_nether$noRealmArrow(CallbackInfo ci) {
		if (RealmMiniMap.active()) {
			ci.cancel();
		}
	}
}
