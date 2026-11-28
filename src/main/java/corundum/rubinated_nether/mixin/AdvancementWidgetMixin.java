package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RNAdvancementLinks;
import corundum.rubinated_nether.utils.RNAdvancementProcesses;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.gui.screens.advancements.AdvancementWidgetType;
import corundum.rubinated_nether.utils.RNProcessSeams;
import net.minecraft.client.Minecraft;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(AdvancementWidget.class)
public abstract class AdvancementWidgetMixin {
	@Shadow
	@Final
	private AdvancementTab tab;

	@Shadow
	@Final
	private AdvancementNode advancementNode;

	@Shadow
	@Final
	private int x;

	@Shadow
	@Final
	@Mutable
	private int y;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void rubinated_nether$alignWithChild(CallbackInfo ci) {
		ResourceLocation target = RNAdvancementLinks.alignedChild(this.advancementNode.holder().id());
		if (target == null) return;

		for (AdvancementNode child : this.advancementNode.children()) {
			if (!child.holder().id().equals(target)) continue;
			float childY = child.advancement().display().map(DisplayInfo::getY).orElse(0.0F);
			this.y = Mth.floor(childY * 27.0F);
			return;
		}
	}

	@Inject(method = "drawConnectivity", at = @At("TAIL"))
	private void rubinated_nether$drawExtraParents(GuiGraphics graphics, int originX, int originY, boolean dropShadow, CallbackInfo ci) {
		List<ResourceLocation> extraParents = RNAdvancementLinks.extraParents(this.advancementNode.holder().id());
		if (extraParents.isEmpty()) return;

		for (Map.Entry<AdvancementHolder, AdvancementWidget> entry : this.tab.widgets.entrySet()) {
			if (!extraParents.contains(entry.getKey().id())) continue;
			AdvancementWidget parent = entry.getValue();

			int parentCenterX = originX + parent.getX() + 13;
			int midX = originX + this.x + 2;
			int parentCenterY = originY + parent.getY() + 13;
			int childCenterX = originX + this.x + 13;
			int childCenterY = originY + this.y + 13;
			int color = dropShadow ? -16777216 : -1;

			if (dropShadow) {
				graphics.hLine(midX, parentCenterX, parentCenterY - 1, color);
				graphics.hLine(midX + 1, parentCenterX, parentCenterY, color);
				graphics.hLine(midX, parentCenterX, parentCenterY + 1, color);
				graphics.hLine(childCenterX, midX - 1, childCenterY - 1, color);
				graphics.hLine(childCenterX, midX - 1, childCenterY, color);
				graphics.hLine(childCenterX, midX - 1, childCenterY + 1, color);
				graphics.vLine(midX - 1, childCenterY, parentCenterY, color);
				graphics.vLine(midX + 1, childCenterY, parentCenterY, color);
			} else {
				graphics.hLine(midX, parentCenterX, parentCenterY, color);
				graphics.hLine(childCenterX, midX, childCenterY, color);
				graphics.vLine(midX, childCenterY, parentCenterY, color);
			}
		}
	}

	private static final String FRAME_SPRITE = "Lnet/minecraft/client/gui/screens/advancements/AdvancementWidgetType;frameSprite(Lnet/minecraft/advancements/AdvancementType;)Lnet/minecraft/resources/ResourceLocation;";

	@Redirect(method = "draw", at = @At(value = "INVOKE", target = FRAME_SPRITE))
	private ResourceLocation rubinated_nether$drawFrame(AdvancementWidgetType widgetType, AdvancementType type) {
		return rubinated_nether$processFrame(widgetType, type);
	}

	@Redirect(method = "drawHover", at = @At(value = "INVOKE", target = FRAME_SPRITE))
	private ResourceLocation rubinated_nether$hoverFrame(AdvancementWidgetType widgetType, AdvancementType type) {
		return rubinated_nether$processFrame(widgetType, type);
	}

	@Unique
	private ResourceLocation rubinated_nether$processFrame(AdvancementWidgetType widgetType, AdvancementType type) {
		RNAdvancementProcesses.Process process = RNAdvancementProcesses.get(this.advancementNode.holder().id());
		if (process == null) return widgetType.frameSprite(type);
		return widgetType == AdvancementWidgetType.OBTAINED ? process.obtainedFrame() : process.unobtainedFrame();
	}

	@Unique
	private static final String BLIT_SPRITE = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V";

	@Redirect(method = "draw", at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private void rubinated_nether$blitFrame(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
		rubinated_nether$blit(graphics, sprite, x, y, width, height, true);
	}

	@Redirect(method = "drawHover", at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private void rubinated_nether$blitHoverFrame(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
		rubinated_nether$blit(graphics, sprite, x, y, width, height, false);
	}

	@Unique
	private void rubinated_nether$blit(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height, boolean inTab) {
		ResourceLocation id = this.advancementNode.holder().id();
		RNAdvancementProcesses.Process process = RNAdvancementProcesses.get(id);
		boolean obtained = process != null && sprite.equals(process.obtainedFrame());
		boolean isFrame = obtained || (process != null && sprite.equals(process.unobtainedFrame()));
		if (isFrame) {
			width = RNProcessSeams.frameWidth(process, RNProcessSeams.VANILLA_STRIDE);
		}
		graphics.blitSprite(sprite, x, y, width, height);
		if (inTab && isFrame && RNProcessSeams.joinsPrevious(process, id, x, y, obtained, RNProcessSeams.VANILLA_STRIDE)) {
			RNProcessSeams.paintJoint(graphics, x, y, obtained);
		}
	}

	@Shadow
	@Final
	@Mutable
	private int width;

	@Shadow
	@Final
	@Mutable
	private List<FormattedCharSequence> description;

	/**
	 * Adds "A Journey through Time (2/5)" as the first line of the hover tooltip of every process member. It is
	 * added to the widget's own description lines, so vanilla sizes the tooltip box for it and nothing else
	 * about the tooltip layout changes.
	 */
	@Inject(method = "<init>", at = @At("RETURN"))
	private void rubinated_nether$addProcessLabel(CallbackInfo ci) {
		ResourceLocation id = this.advancementNode.holder().id();
		RNAdvancementProcesses.Process process = RNAdvancementProcesses.get(id);
		if (process == null) return;

		FormattedCharSequence line = process.label(id).getVisualOrderText();

		List<FormattedCharSequence> lines = new ArrayList<>(this.description.size() + 1);
		lines.add(line);
		lines.addAll(this.description);
		this.description = lines;
		// vanilla: width = widest line + 3 + 5 padding
		this.width = Math.max(this.width, Minecraft.getInstance().font.width(line) + 8);
	}
}
