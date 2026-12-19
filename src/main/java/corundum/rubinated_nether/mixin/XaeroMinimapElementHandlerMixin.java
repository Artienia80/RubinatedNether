package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.client.render.RealmMiniMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every minimap element (entity radar, waypoints, tracked players, third party elements) is drawn through this
 * handler, so skipping it in the realm removes all of them at once. The in-world handler (waypoint labels in the 3D
 * view) extends this class and calls super.render, so it is skipped here on purpose: this is about the maps only.
 */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.element.render.MinimapElementRendererHandler", remap = false)
public class XaeroMinimapElementHandlerMixin {

	@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void rubinated_nether$noRealmElements(CallbackInfo ci) {
		if (RealmMiniMap.active() && !((Object) this).getClass().getName().endsWith("MinimapElementWorldRendererHandler")) {
			ci.cancel();
		}
	}
}
