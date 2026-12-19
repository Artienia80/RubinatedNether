package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import corundum.rubinated_nether.client.render.RealmCoordScramble;
import corundum.rubinated_nether.client.render.RealmMiniMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import xaero.map.graphics.MapRenderHelper;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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

	// cursor coordinates at the top of the world map: same rubin scramble as the minimap
	@WrapOperation(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At(value = "INVOKE", target = "Lxaero/map/graphics/MapRenderHelper;drawCenteredStringWithBackground(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIFFFFLcom/mojang/blaze3d/vertex/VertexConsumer;)V"), require = 0, remap = false)
	private void rubinated_nether$scrambleCursorCoords(GuiGraphics guiGraphics, Font font, String text, int x, int y, int color, float r, float g, float b, float a, VertexConsumer background, Operation<Void> original) {
		if (RealmMiniMap.active() && text.startsWith("X: ")) {
			MapRenderHelper.drawCenteredStringWithBackground(guiGraphics, font, RealmCoordScramble.scramble(text), x, y, color, r, g, b, a, background);
			return;
		}
		original.call(guiGraphics, font, text, x, y, color, r, g, b, a, background);
	}

	// hovered biome name ("The Void") also gives the realm away
	@ModifyVariable(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("STORE"), name = "pointedAtBiome", require = 0, remap = false)
	private ResourceKey<Biome> rubinated_nether$hideBiome(ResourceKey<Biome> biome) {
		return RealmMiniMap.active() ? null : biome;
	}
}
