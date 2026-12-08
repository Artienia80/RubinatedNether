package corundum.rubinated_nether.content.recipe.JEI;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class PrimordialRubinationCategory implements IRecipeCategory<PrimordialRubinationRecipe> {
	public static final ResourceLocation UID = RubinatedNether.id("primordial_rubination");
	public static final RecipeType<PrimordialRubinationRecipe> RECIPE_TYPE = new RecipeType<>(UID, PrimordialRubinationRecipe.class);

	private static final int SLOT_SIZE = 18;
	private static final int ARROW_WIDTH = 24;
	private static final int GAP = 8;
	private static final int WIDTH = SLOT_SIZE + GAP + ARROW_WIDTH + GAP + SLOT_SIZE;
	private static final int HEIGHT = SLOT_SIZE * 3 + 4;

	private static final int INPUT_X = 0;
	private static final int ARROW_X = SLOT_SIZE + GAP;
	private static final int ESSENCE_Y = 0;
	private static final int ALTAR_Y = 20;
	private static final int ROW_Y = 40;
	private static final int OUTPUT_X = ARROW_X + ARROW_WIDTH + GAP;
	private static final int CENTER_SLOT_X = (WIDTH - SLOT_SIZE) / 2;
	private static final int ARROW_Y = ROW_Y + 1;

	private final IDrawableStatic background;
	private final IDrawable icon;
	private final IDrawable slot;
	private final IDrawableAnimated arrow;

	public PrimordialRubinationCategory(IGuiHelper helper) {
		background = helper.createBlankDrawable(WIDTH, HEIGHT);
		icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(RNBlocks.RUBINATE_ESSENCE.get()));
		slot = helper.getSlotDrawable();
		arrow = helper.createAnimatedRecipeArrow(60);
	}

	@Override
	public RecipeType<PrimordialRubinationRecipe> getRecipeType() {
		return RECIPE_TYPE;
	}

	@Override
	public IDrawable getBackground() {
		return background;
	}

	@Override
	public IDrawable getIcon() {
		return icon;
	}

	@Override
	public int getWidth() {
		return WIDTH;
	}

	@Override
	public int getHeight() {
		return HEIGHT;
	}

	@Override
	public Component getTitle() {
		return Component.translatable("gui." + RubinatedNether.MODID + ".jei.primordial_rubination");
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, PrimordialRubinationRecipe recipe, IFocusGroup focuses) {
		builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X + 1, ROW_Y + 1)
				.addItemStacks(recipe.inputs());

		builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1, ROW_Y + 1)
				.addItemStack(recipe.output());

		builder.addSlot(RecipeIngredientRole.CATALYST, CENTER_SLOT_X + 1, ESSENCE_Y + 1)
				.addItemStack(new ItemStack(RNBlocks.RUBINATE_ESSENCE.get()));

		builder.addSlot(RecipeIngredientRole.CATALYST, CENTER_SLOT_X + 1, ALTAR_Y + 1)
				.addItemStack(new ItemStack(RNBlocks.RUBINATION_ALTAR.get()));
	}

	@Override
	public void draw(PrimordialRubinationRecipe recipe, IRecipeSlotsView slotsView,
	                 GuiGraphics graphics, double mouseX, double mouseY) {
		slot.draw(graphics, CENTER_SLOT_X, ESSENCE_Y);
		slot.draw(graphics, CENTER_SLOT_X, ALTAR_Y);
		slot.draw(graphics, INPUT_X, ROW_Y);
		slot.draw(graphics, OUTPUT_X, ROW_Y);
		arrow.draw(graphics, ARROW_X, ARROW_Y);
	}
}
