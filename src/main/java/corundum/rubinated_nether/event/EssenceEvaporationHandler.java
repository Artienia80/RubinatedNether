package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.utils.RealmPresence;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class EssenceEvaporationHandler {
    private EssenceEvaporationHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) evaporate(player);
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) evaporate(player);
    }

    @SubscribeEvent
    public static void onItemSpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof ItemEntity entity)) return;
        if (entity.getOwner() instanceof ServerPlayer thrower && thrower.isCreative()) return;

        ItemStack stack = entity.getItem().copy();
        if (!scrub(stack)) return;
        if (stack.isEmpty()) {
            event.setCanceled(true);
        } else {
            entity.setItem(stack);
        }
    }

    private static void evaporate(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive() || RealmPresence.isIn(player)) return;

        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (scrub(stack)) {
                inventory.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack);
                inventory.setChanged();
            }
        }

        AbstractContainerMenu menu = player.containerMenu;
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (scrub(stack)) slot.set(stack.isEmpty() ? ItemStack.EMPTY : stack);
        }

        ItemStack carried = menu.getCarried();
        if (scrub(carried)) menu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
    }

    private static boolean scrub(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(RNBlocks.RUBINATE_ESSENCE.get().asItem()) || stack.is(RNBlocks.NULL_ABSENCE.get().asItem())) {
            stack.setCount(0);
            return true;
        }

        boolean changed = false;

        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null) {
            List<ItemStack> items = new ArrayList<>(container.stream().toList());
            if (scrub(items)) {
                stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
                changed = true;
            }
        }

        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            List<ItemStack> items = new ArrayList<>();
            bundle.itemsCopy().forEach(items::add);
            if (scrub(items)) {
                items.removeIf(ItemStack::isEmpty);
                stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items));
                changed = true;
            }
        }

        return changed;
    }

    private static boolean scrub(List<ItemStack> items) {
        boolean changed = false;
        for (ItemStack item : items) {
            changed |= scrub(item);
        }
        return changed;
    }
}
