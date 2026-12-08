package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.content.items.SextantTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ClientSextantTooltip implements ClientTooltipComponent {
	private static final int SLOT = 18;
	private static final int COLUMNS = 3;

	private final List<ItemStack> items;

	public ClientSextantTooltip(SextantTooltip tooltip) {
		this.items = tooltip.items();
	}

	private int rows() {
		return (this.items.size() + COLUMNS - 1) / COLUMNS;
	}

	@Override
	public int getHeight() {
		return this.rows() * SLOT + 4;
	}

	@Override
	public int getWidth(Font font) {
		return Math.min(COLUMNS, this.items.size()) * SLOT;
	}

	@Override
	public void renderImage(Font font, int x, int y, GuiGraphics guiGraphics) {
		for (int i = 0; i < this.items.size(); i++) {
			int sx = x + (i % COLUMNS) * SLOT;
			int sy = y + (i / COLUMNS) * SLOT;
			guiGraphics.fill(sx, sy, sx + SLOT, sy + SLOT, 0xFF373737);
			guiGraphics.fill(sx + 1, sy + 1, sx + SLOT, sy + SLOT, 0xFFFFFFFF);
			guiGraphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xFF8B8B8B);
			guiGraphics.renderItem(this.items.get(i), sx + 1, sy + 1);
		}
	}
}
