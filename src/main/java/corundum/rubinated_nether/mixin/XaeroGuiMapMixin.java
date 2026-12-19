package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import corundum.rubinated_nether.client.render.RealmMiniMap;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "xaero.map.gui.GuiMap", remap = false)
public class XaeroGuiMapMixin {

	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At(value = "FIELD", target = "Lxaero/map/gui/GuiMap;prevLoadingLeaves:Z", opcode = 181), require = 0, remap = false)
	private void rubinated_nether$realmWorldMap(CallbackInfo ci, @Local(name = "matrix") Matrix4f matrix, @Local(name = "flooredCameraX") int flooredCameraX, @Local(name = "flooredCameraZ") int flooredCameraZ, @Local(name = "leftBorder") double leftBorder, @Local(name = "rightBorder") double rightBorder, @Local(name = "topBorder") double topBorder, @Local(name = "bottomBorder") double bottomBorder) {
		if (!RealmMiniMap.active()) {
			return;
		}
		double width = rightBorder - leftBorder;
		double height = bottomBorder - topBorder;
		double span = Math.max(width, height);
		double pixelsPerBlock = Minecraft.getInstance().getWindow().getWidth() / Math.max(width, 1.0E-6);
		RealmMiniMap.drawWorldMap(matrix, flooredCameraX, flooredCameraZ, span / 2.0, pixelsPerBlock);
	}

	@Inject(method = "drawArrowOnMap", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void rubinated_nether$noRealmArrow(CallbackInfo ci) {
		if (RealmMiniMap.active()) {
			ci.cancel();
		}
	}
}
