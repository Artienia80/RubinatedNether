package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import corundum.rubinated_nether.client.render.RealmMiniMap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "xaero.common.minimap.render.MinimapFBORenderer", remap = false)
public class XaeroMinimapFBORendererMixin {

	@Inject(method = "renderChunksToFBO", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V", ordinal = 0), require = 0, remap = false)
	private void rubinated_nether$realmMiniMap(CallbackInfo ci, @Local(name = "renderPos") Vec3 renderPos, @Local(name = "xFloored") int xFloored, @Local(name = "zFloored") int zFloored, @Local(name = "radiusBlocks") double radiusBlocks, @Local(name = "halfMaxVisibleLength") double halfMaxVisibleLength) {
		if (RealmMiniMap.active()) {
			RealmMiniMap.draw(renderPos.y, xFloored, zFloored, radiusBlocks);
			RealmMiniMap.drawRunes(renderPos.y, xFloored, zFloored, radiusBlocks, halfMaxVisibleLength / radiusBlocks);
		}
	}

	@Inject(method = "renderMainEntityDot", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void rubinated_nether$noRealmDot(CallbackInfo ci) {
		if (RealmMiniMap.active()) {
			ci.cancel();
		}
	}
}
