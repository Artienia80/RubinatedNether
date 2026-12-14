package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RNAdvancementLinks;
import corundum.rubinated_nether.utils.RNAdvancementProcesses;
import corundum.rubinated_nether.utils.RNProcessBars;
import corundum.rubinated_nether.utils.RNProcessSeams;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementWidgetType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Better Advancements replaces the vanilla advancement screen with its own widget class, so
 * {@link AdvancementWidgetMixin} never runs when it is installed. This applies the same widget changes to its
 * widget: aligning with a child, advancement process frames (and hiding their seams) and the process tooltip line.
 * The extra parent lines go through Better Advancements' own event instead, see RNBetterAdvancementsCompat.
 * <p>
 * The target is referenced by name, so this does nothing (and needs nothing) when the mod is absent. Every injector
 * is {@code require = 0}, so an incompatible future version just loses the feature instead of crashing the game.
 * Written against Better Advancements for 1.21.1 (widget fields x/y/width/description, refreshHover(), draw(),
 * drawHover()).
 */
@Mixin(targets = "betteradvancements.common.gui.BetterAdvancementWidget", remap = false)
public abstract class BetterAdvancementWidgetMixin {
	@Shadow
	@Final
	private AdvancementNode advancementNode;

	@Shadow
	@Final
	private DisplayInfo displayInfo;

	@Shadow
	protected int y;

	@Shadow
	private int width;

	@Shadow
	private List<FormattedCharSequence> description;

	@Inject(method = "<init>", at = @At("RETURN"), require = 0)
	private void rubinated_nether$alignWithChild(CallbackInfo ci) {
		ResourceLocation target = RNAdvancementLinks.alignedChild(this.advancementNode.holder().id());
		if (target == null) return;
		// Better Advancements lets players (and resource packs) move advancements: leave moved ones alone
		if (this.y != Mth.floor(this.displayInfo.getY() * 27.0F)) return;

		for (AdvancementNode child : this.advancementNode.children()) {
			if (!child.holder().id().equals(target)) continue;
			float childY = child.advancement().display().map(DisplayInfo::getY).orElse(0.0F);
			this.y = Mth.floor(childY * 27.0F);
			return;
		}
	}

	@Unique
	private static final String FRAME_SPRITE = "Lnet/minecraft/client/gui/screens/advancements/AdvancementWidgetType;frameSprite(Lnet/minecraft/advancements/AdvancementType;)Lnet/minecraft/resources/ResourceLocation;";

	@Unique
	private static final String BLIT_SPRITE = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V";

	@Redirect(method = "draw", at = @At(value = "INVOKE", target = FRAME_SPRITE), require = 0)
	private ResourceLocation rubinated_nether$drawFrame(AdvancementWidgetType widgetType, AdvancementType type) {
		return rubinated_nether$processFrame(widgetType, type);
	}

	@Redirect(method = "drawHover", at = @At(value = "INVOKE", target = FRAME_SPRITE), require = 0)
	private ResourceLocation rubinated_nether$hoverFrame(AdvancementWidgetType widgetType, AdvancementType type) {
		return rubinated_nether$processFrame(widgetType, type);
	}

	@Unique
	private ResourceLocation rubinated_nether$processFrame(AdvancementWidgetType widgetType, AdvancementType type) {
		RNAdvancementProcesses.Process process = RNAdvancementProcesses.get(this.advancementNode.holder().id());
		if (process == null) return widgetType.frameSprite(type);
		return widgetType == AdvancementWidgetType.OBTAINED ? process.obtainedFrame() : process.unobtainedFrame();
	}

	@Redirect(method = "draw", at = @At(value = "INVOKE", target = BLIT_SPRITE), require = 0)
	private void rubinated_nether$blitFrame(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
		rubinated_nether$blit(graphics, sprite, x, y, width, height, true);
	}

	@Redirect(method = "drawHover", at = @At(value = "INVOKE", target = BLIT_SPRITE), require = 0)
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
			// Better Advancements places widgets 32px apart (vanilla: 28), so the frame is drawn 4px wider
			width = inTab ? RNProcessSeams.frameWidth(process, RNProcessSeams.BETTER_ADVANCEMENTS_STRIDE) : process.frameWidth();
		}
		if (isFrame) {
			x -= RNProcessSeams.chevronShift(width);
		}
		graphics.blitSprite(sprite, x, y, width, height);
		if (inTab && isFrame && RNProcessSeams.joinsPrevious(process, id, x, y, obtained, RNProcessSeams.BETTER_ADVANCEMENTS_STRIDE)) {
			RNProcessSeams.paintJoint(graphics, x, y, obtained);
		}
	}

	@Shadow
	@Final
	@Mutable
	private String title;

	@Unique
	private boolean rubinated_nether$barPass;

	@Unique
	private int rubinated_nether$barWidth;

	@Inject(method = "refreshHover", at = @At("RETURN"), require = 0)
	private void rubinated_nether$fitProcessBar(CallbackInfo ci) {
		ResourceLocation id = this.advancementNode.holder().id();
		RNAdvancementProcesses.Process process = RNAdvancementProcesses.get(id);
		if (process == null) return;

		if (this.rubinated_nether$barPass) {
			this.description = List.of();
			this.width = this.rubinated_nether$barWidth;
			return;
		}
		int labelWidth = Minecraft.getInstance().font.width(process.label(id));
		this.width = Math.max(this.width, labelWidth + RNProcessBars.TEXT_PADDING);
	}

	@Inject(method = "drawHover(Lnet/minecraft/client/gui/GuiGraphics;IIFIIF)V", at = @At("TAIL"), require = 0)
	private void rubinated_nether$drawProcessBarZoom(GuiGraphics graphics, int scrollX, int scrollY, float fade, int left, int top, float zoom, CallbackInfo ci) {
		rubinated_nether$drawProcessBar(graphics, scrollX, scrollY, fade, left, top, zoom, true);
	}

	@Inject(method = "drawHover(Lnet/minecraft/client/gui/GuiGraphics;IIFII)V", at = @At("TAIL"), require = 0)
	private void rubinated_nether$drawProcessBarNoZoom(GuiGraphics graphics, int scrollX, int scrollY, float fade, int left, int top, CallbackInfo ci) {
		rubinated_nether$drawProcessBar(graphics, scrollX, scrollY, fade, left, top, 1.0F, false);
	}

	@Unique
	private void rubinated_nether$drawProcessBar(GuiGraphics graphics, int scrollX, int scrollY, float fade, int left, int top, float zoom, boolean hasZoom) {
		if (this.rubinated_nether$barPass) return;
		ResourceLocation id = this.advancementNode.holder().id();
		RNAdvancementProcesses.Process process = RNAdvancementProcesses.get(id);
		if (process == null) return;

		Minecraft minecraft = Minecraft.getInstance();
		int screenHeight = minecraft.screen == null ? 0 : minecraft.screen.height;
		int lines = this.description.size();
		boolean flipped = top + (scrollY + this.y) * zoom + lines * RNProcessBars.LINE_HEIGHT + 50 >= screenHeight;
		int shift = Math.round(RNProcessBars.offset(flipped, lines) / zoom);

		String originalTitle = this.title;
		List<FormattedCharSequence> originalDescription = this.description;
		this.rubinated_nether$barWidth = this.width;
		this.title = process.label(id).getString();
		this.rubinated_nether$barPass = true;
		try {
			if (hasZoom) {
				RNProcessBars.invokeHover(this, graphics, scrollX, scrollY - shift, fade, left, top, zoom);
			} else {
				RNProcessBars.invokeHover(this, graphics, scrollX, scrollY - shift, fade, left, top);
			}
		} finally {
			this.rubinated_nether$barPass = false;
			this.title = originalTitle;
			this.description = originalDescription;
		}
	}
}
