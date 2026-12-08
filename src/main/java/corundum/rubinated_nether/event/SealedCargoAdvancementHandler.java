package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.BronzeVaseBlock;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.utils.StrongboxLock;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Awards "Special Delivery" (carrying a sealed Strongbox with items inside) and "Matryoshka" (carrying a Vase that
 * holds 9 such Strongboxes). Both are checked against the inventory once a second, so every way of getting hold of
 * the item counts (breaking the block, picking it up, taking it out of a chest, ...). Nothing is scanned once both
 * advancements are done.
 */
@EventBusSubscriber(modid = RubinatedNether.MODID)
public class SealedCargoAdvancementHandler {
	private static final int CHECK_INTERVAL = 20;
	private static final int VASE_STRONGBOXES = 9;

	private static final String CARRY_STRONGBOX = "carry_sealed_strongbox";
	private static final String CARRY_VASE = "carry_sealed_vase";

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % CHECK_INTERVAL != 0) {
			return;
		}

		boolean needsStrongbox = !isDone(player, CARRY_STRONGBOX);
		boolean needsVase = !isDone(player, CARRY_VASE);
		if (!needsStrongbox && !needsVase) {
			return;
		}

		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			if (needsStrongbox && isSealedWithItems(stack)) {
				RNAdvancementAwards.award(player, CARRY_STRONGBOX, CARRY_STRONGBOX);
				needsStrongbox = false;
			}
			if (needsVase && isVaseOfSealedStrongboxes(stack)) {
				RNAdvancementAwards.award(player, CARRY_VASE, CARRY_VASE);
				needsVase = false;
			}
			if (!needsStrongbox && !needsVase) {
				return;
			}
		}
	}

	private static boolean isDone(ServerPlayer player, String advancement) {
		AdvancementHolder holder = player.server.getAdvancements().get(RubinatedNether.id(advancement));
		return holder == null || player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	private static boolean isSealedWithItems(ItemStack stack) {
		return StrongboxLock.isStrongbox(stack)
				&& StrongboxLock.password(stack) != null
				&& stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().anyMatch(item -> !item.isEmpty());
	}

	private static boolean isVaseOfSealedStrongboxes(ItemStack stack) {
		return Block.byItem(stack.getItem()) instanceof BronzeVaseBlock
				&& stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream()
				.filter(SealedCargoAdvancementHandler::isSealedWithItems)
				.count() >= VASE_STRONGBOXES;
	}
}
