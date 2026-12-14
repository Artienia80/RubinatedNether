package corundum.rubinated_nether.content.items;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record SextantTooltip(List<ItemStack> items, SextantData data) implements TooltipComponent {
}
