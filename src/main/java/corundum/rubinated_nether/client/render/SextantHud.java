package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.SextantItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

public final class SextantHud {
	private static final ResourceLocation HEX = RubinatedNether.id("textures/gui/sextant_hex.png");
	private static final int HEX_W = 26;
	private static final int HEX_H = 24;
	private static final int OFFHAND_W = 29;
	private static final int HALF_HOTBAR = 91;

	private SextantHud() {
	}

	public static void render(GuiGraphics graphics) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.options.hideGui || player.isSpectator()) {
			return;
		}
		ItemStack sextant = held(player);
		if (sextant.isEmpty()) {
			return;
		}
		SextantData data = SextantItem.dataOf(sextant);
		if (data.selectedPos().isEmpty()) {
			return;
		}
		BundleContents contents = sextant.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
		int selected = data.selected();
		int mid = graphics.guiWidth() / 2;
		int x = player.getMainArm() == HumanoidArm.RIGHT ? mid - HALF_HOTBAR - OFFHAND_W - HEX_W : mid + HALF_HOTBAR + OFFHAND_W;
		int y = graphics.guiHeight() - 23;
		graphics.blit(HEX, x, y, 0, 0.0F, 0.0F, HEX_W, HEX_H, HEX_W, HEX_H);
		if (selected >= 0 && selected < contents.size()) {
			graphics.renderItem(contents.getItemUnsafe(selected), x + HEX_W / 2 - 8, y + HEX_H / 2 - 8);
		}
	}

	private static ItemStack held(Player player) {
		if (player.getMainHandItem().getItem() instanceof SextantItem) {
			return player.getMainHandItem();
		}
		if (player.getOffhandItem().getItem() instanceof SextantItem) {
			return player.getOffhandItem();
		}
		return ItemStack.EMPTY;
	}
}
