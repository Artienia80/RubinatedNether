package corundum.rubinated_nether.content.recipe.JEI;

import net.minecraft.world.item.ItemStack;

/** JEI-only view of a grindstone rule: one {@code stone} alone (stoneCount 1) or with a rubinate essence (stoneCount 2) gives {@code output}. */
public record RuneGrindstoneRecipe(ItemStack stone, int stoneCount, ItemStack output) {
}
