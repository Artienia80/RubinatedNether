package corundum.rubinated_nether.compat.vista;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNDataComponents;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.common.cassette.CassetteItem;
import net.mehvahdjukaar.vista.common.cassette.CassetteTape;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class VistaRunicCassette {
	public static final ResourceKey<CassetteTape> RUNES = ResourceKey.create(
			VistaMod.CASSETTE_TAPE_REGISTRY_KEY,
			ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "rubinate_runes")
	);

	private VistaRunicCassette() {
	}

	public static boolean isRunic(ItemStack stack) {
		if (!(stack.getItem() instanceof CassetteItem)) return false;
		Holder<CassetteTape> tape = stack.get(VistaMod.CASSETTE_TAPE_COMPONENT.get());
		return tape != null && tape.is(RUNES);
	}

	public static boolean isHyperrubinated(ItemStack stack) {
		return isRunic(stack) && stack.getOrDefault(RNDataComponents.HYPERRUBINATED.get(), false);
	}

	public static ItemStack hyperrubinated(ItemStack stack) {
		if (!isRunic(stack) || isHyperrubinated(stack)) return ItemStack.EMPTY;
		ItemStack result = stack.copyWithCount(1);
		result.set(RNDataComponents.HYPERRUBINATED.get(), true);
		result.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return result;
	}
}
