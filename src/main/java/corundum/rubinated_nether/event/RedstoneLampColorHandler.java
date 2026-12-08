package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.RedstoneLampGlow;
import corundum.rubinated_nether.content.blocks.TarnishingBronzeRedstoneLampBlock;
import corundum.rubinated_nether.content.items.WaxableBlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RedstoneLampColorHandler {
	private static final int ITEM_POWER = 0;

	@SubscribeEvent
	public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register(
				(state, level, pos, tintIndex) -> FastColor.ARGB32.opaque(RedstoneLampGlow.color(state.getValue(TarnishingBronzeRedstoneLampBlock.POWER), false, tintIndex)),
				RNBlocks.BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP.get()
		);
		event.register(
				(state, level, pos, tintIndex) -> FastColor.ARGB32.opaque(RedstoneLampGlow.color(state.getValue(TarnishingBronzeRedstoneLampBlock.POWER), true, tintIndex)),
				RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get()
		);
	}

	@SubscribeEvent
	public static void onItemColors(RegisterColorHandlersEvent.Item event) {
		event.register(
				(stack, tintIndex) -> FastColor.ARGB32.opaque(RedstoneLampGlow.color(ITEM_POWER, false, tintIndex)),
				RNBlocks.BRONZE_REDSTONE_LAMP.get().asItem(),
				RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP.get().asItem(),
				RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP.get().asItem(),
				RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP.get().asItem(),
				waxed(RNBlocks.BRONZE_REDSTONE_LAMP),
				waxed(RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP),
				waxed(RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP),
				waxed(RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP)
		);
		event.register(
				(stack, tintIndex) -> FastColor.ARGB32.opaque(RedstoneLampGlow.color(ITEM_POWER, true, tintIndex)),
				RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get().asItem(),
				waxed(RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP)
		);
	}

	private static Item waxed(DeferredBlock<?> block) {
		return BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(block.get())));
	}
}
