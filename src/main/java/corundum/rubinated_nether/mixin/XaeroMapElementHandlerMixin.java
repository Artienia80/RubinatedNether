package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmMiniMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World map counterpart: the radar (mobs, players, items), waypoints, tracked players and claim elements are all
 * drawn by this handler. Returning null also means nothing can be hovered or clicked.
 */
@Pseudo
@Mixin(targets = "xaero.map.element.MapElementRenderHandler", remap = false)
public class XaeroMapElementHandlerMixin {

	@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void rubinated_nether$noRealmElements(CallbackInfoReturnable<Object> cir) {
		if (RealmMiniMap.active()) {
			cir.setReturnValue(null);
		}
	}
}
