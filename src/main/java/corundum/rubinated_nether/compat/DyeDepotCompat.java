package corundum.rubinated_nether.compat;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.data.loading.DatagenModLoader;
import net.neoforged.fml.ModList;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

public final class DyeDepotCompat {
	public static final String MOD_ID = "dye_depot";

	private static final List<String> COLOR_NAMES = List.of(
			"maroon", "rose", "coral", "ginger", "tan", "beige", "amber", "olive",
			"forest", "verdant", "teal", "mint", "aqua", "slate", "navy", "indigo"
	);

	private DyeDepotCompat() {
	}

	public static List<DyeColor> colors() {
		List<DyeColor> colors = new ArrayList<>();
		for (String name : COLOR_NAMES) {
			DyeColor color = DyeColor.byName(name, null);
			if (color != null) {
				colors.add(color);
			}
		}
		return colors;
	}

	public static List<String> registeredColorNames() {
		if (DatagenModLoader.isRunningDataGen()) {
			return COLOR_NAMES;
		}
		return colors().stream().map(DyeColor::getName).toList();
	}

	public static boolean isVanilla(String color) {
		return !COLOR_NAMES.contains(color);
	}

	public static Item dye(String color) {
		return BuiltInRegistries.ITEM.get(id(color, "_dye"));
	}

	public static Block stainedGlass(String color) {
		return BuiltInRegistries.BLOCK.get(id(color, "_stained_glass"));
	}

	private static ResourceLocation id(String color, String suffix) {
		String namespace = isVanilla(color) ? ResourceLocation.DEFAULT_NAMESPACE : MOD_ID;
		return ResourceLocation.fromNamespaceAndPath(namespace, color + suffix);
	}

	public static void registerDatagenStandIns(IEventBus bus) {
		if (!DatagenModLoader.isRunningDataGen() || ModList.get().isLoaded(MOD_ID)) {
			return;
		}
		DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(MOD_ID);
		DeferredRegister.Items items = DeferredRegister.createItems(MOD_ID);
		for (String color : COLOR_NAMES) {
			items.registerSimpleBlockItem(blocks.registerSimpleBlock(color + "_stained_glass", BlockBehaviour.Properties.of()));
			items.registerSimpleItem(color + "_dye");
		}
		blocks.register(bus);
		items.register(bus);
	}
}
