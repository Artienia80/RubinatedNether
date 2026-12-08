package corundum.rubinated_nether.content.recipe.JEI;

import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.items.PocketwatchData;
import corundum.rubinated_nether.content.items.PocketwatchItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;

import java.util.ArrayList;
import java.util.List;

public record PrimordialRubinationRecipe(List<ItemStack> inputs, ItemStack output) {

	public static List<PrimordialRubinationRecipe> all() {
		List<ItemStack> gearboxes = new ArrayList<>();
		BuiltInRegistries.ITEM.getTag(RNTags.Items.GEARBOXES).ifPresent(set -> {
			for (var holder : set) {
				Item item = holder.value();
				if (item != Items.AIR) {
					gearboxes.add(new ItemStack(item));
				}
			}
		});

		List<PrimordialRubinationRecipe> recipes = new ArrayList<>();
		recipes.add(new PrimordialRubinationRecipe(List.of(new ItemStack(Items.ENCHANTING_TABLE)), new ItemStack(RNBlocks.RUBINATION_ALTAR.get())));
		recipes.add(new PrimordialRubinationRecipe(List.of(new ItemStack(RNBlocks.CHISELED_SHRINE_STONE_BRICKS.get())), new ItemStack(RNBlocks.RUNESTONE.get())));
		recipes.add(new PrimordialRubinationRecipe(List.of(new ItemStack(Items.LODESTONE)), new ItemStack(RNBlocks.WAYSTONE.get())));
		recipes.add(new PrimordialRubinationRecipe(List.of(new ItemStack(RNBlocks.BRONZE_STRONGBOX.get())), new ItemStack(RNItems.SEXTANT.get())));
		if (!gearboxes.isEmpty()) {
			recipes.add(new PrimordialRubinationRecipe(gearboxes, new ItemStack(RNItems.POCKETWATCH.get())));
		}
		ItemStack broken = new ItemStack(RNItems.POCKETWATCH.get());
		broken.set(RNDataComponents.POCKETWATCH_DATA, PocketwatchData.BROKEN);
		broken.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(PocketwatchItem.BROKEN_MODEL_VALUE));
		recipes.add(new PrimordialRubinationRecipe(List.of(broken), PocketwatchItem.repaired(broken)));
		return recipes;
	}
}
