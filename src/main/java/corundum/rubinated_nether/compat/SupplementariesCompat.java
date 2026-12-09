package corundum.rubinated_nether.compat;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.blocks.BronzeRodBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Arrays;

public final class SupplementariesCompat {
	private static final String MOONLIGHT_API = "net.mehvahdjukaar.moonlight.api.";

	private static DeferredBlock<BronzeRodBlock> bronzeRod;

	private SupplementariesCompat() {
	}

	public static boolean isLoaded() {
		ModList mods = ModList.get();
		return mods != null && mods.isLoaded("supplementaries") && mods.isLoaded("moonlight");
	}

	public static void init(IEventBus modEventBus) {
		if (!isLoaded()) return;
		DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(RubinatedNether.MODID);
		bronzeRod = blocks.register(
				"bronze_rod",
				() -> new BronzeRodBlock(
						BlockBehaviour.Properties.of()
								.mapColor(MapColor.GOLD)
								.strength(0.25F, 0.0F)
								.sound(SoundType.COPPER)
				)
		);
		blocks.register(modEventBus);
		registerWoodType();
	}

	public static void setup() {
		if (!isLoaded() || bronzeRod == null) return;
		try {
			Class<?> api = Class.forName(MOONLIGHT_API + "item.additional_placements.AdditionalItemPlacementsAPI");
			api.getMethod("registerSimplePlacement", Item.class, Block.class)
					.invoke(null, RNItems.BRONZE_ROD.get(), bronzeRod.get());
		} catch (Throwable t) {
			RubinatedNether.LOGGER.warn("Could not make the bronze rod placeable", t);
		}
	}

	private static void registerWoodType() {
		try {
			Class<?> registry = Class.forName(MOONLIGHT_API + "set.wood.WoodTypeRegistry");
			Object instance = registry.getField("INSTANCE").get(null);
			Object finder = registry.getMethod("addSimpleFinder", String.class, String.class)
					.invoke(instance, RubinatedNether.MODID, "petrified");
			finder = call(finder, "planks", "petrified_flags");
			finder = call(finder, "log", "petrified_snag");
			call(finder, "childItem", "boat", "petrified_boat");
			call(finder, "childItem", "chest_boat", "petrified_chest_boat");
		} catch (Throwable t) {
			RubinatedNether.LOGGER.warn("Could not register the petrified wood type", t);
		}
	}

	private static Object call(Object target, String method, String... args) throws ReflectiveOperationException {
		Class<?>[] types = new Class<?>[args.length];
		Arrays.fill(types, String.class);
		return target.getClass().getMethod(method, types).invoke(target, (Object[]) args);
	}
}
