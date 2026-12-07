package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class PetrifiedTreeAdvancementHandler {
	@SubscribeEvent
	public static void onBreak(BlockEvent.BreakEvent event) {
		if (event.getPlayer() instanceof ServerPlayer player
				&& event.getState().is(RNBlocks.PETRIFIED_SNAG.get())
				&& player.getMainHandItem().is(ItemTags.PICKAXES)) {
			RNAdvancementAwards.award(player, "hard_as_rock", "trigger");
		}
	}

	@SubscribeEvent
	public static void onDrops(BlockDropsEvent event) {
		if (!(event.getBreaker() instanceof ServerPlayer player) || !event.getState().is(RNBlocks.PETRIFIED_SNAG.get())) {
			return;
		}
		for (ItemEntity drop : event.getDrops()) {
			if (drop.getItem().is(RNItems.NETHER_MORION.get())) {
				RNAdvancementAwards.award(player, "morion_tree", "trigger");
				return;
			}
		}
	}
}
