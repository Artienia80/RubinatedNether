package corundum.rubinated_nether.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class DyeDepotCompat {
	public static final String MOD_ID = "dye_depot";

	private static final int VANILLA_DYE_COUNT = 16;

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

	public static boolean isVanilla(DyeColor color) {
		return color.ordinal() < VANILLA_DYE_COUNT;
	}

	@Nullable
	public static Block stainedGlass(DyeColor color) {
		String path = color.getName() + "_stained_glass";
		for (String namespace : new String[]{ResourceLocation.DEFAULT_NAMESPACE, MOD_ID}) {
			ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, path);
			if (BuiltInRegistries.BLOCK.containsKey(id)) {
				return BuiltInRegistries.BLOCK.get(id);
			}
		}
		return null;
	}
}
