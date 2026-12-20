package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.SextantItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class SextantGrindstoneHandler {

    private static ItemStack loneSextant(ItemStack top, ItemStack bottom) {
        ItemStack sextant = ItemStack.EMPTY;
        if (top.getItem() instanceof SextantItem && bottom.isEmpty()) {
            sextant = top;
        } else if (bottom.getItem() instanceof SextantItem && top.isEmpty()) {
            sextant = bottom;
        }
        if (sextant.isEmpty() || SextantItem.dataOf(sextant).bound().isEmpty()) {
            return ItemStack.EMPTY;
        }
        return sextant;
    }

    private static ItemStack cleared(ItemStack sextant) {
        ItemStack out = sextant.copy();
        out.setCount(1);
        out.set(RNDataComponents.SEXTANT_DATA, SextantData.EMPTY);
        out.set(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
        out.remove(DataComponents.RARITY);
        return out;
    }

    @SubscribeEvent
    public static void onPlace(GrindstoneEvent.OnPlaceItem e) {
        ItemStack sextant = loneSextant(e.getTopItem(), e.getBottomItem());
        if (sextant.isEmpty()) return;
        e.setOutput(cleared(sextant));
        e.setXp(0);
    }

    @SubscribeEvent
    public static void onTake(GrindstoneEvent.OnTakeItem e) {
        ItemStack sextant = loneSextant(e.getTopItem(), e.getBottomItem());
        if (sextant.isEmpty()) return;
        e.setXp(0);
        ItemStack released = sextant.copy();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> SextantItem.release(server, released));
        }
        ItemStack top = e.getTopItem().copy();
        ItemStack bottom = e.getBottomItem().copy();
        if (!top.isEmpty()) top.shrink(1);
        if (!bottom.isEmpty()) bottom.shrink(1);
        e.setNewTopItem(top);
        e.setNewBottomItem(bottom);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseOnGrindstone(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof SextantItem)) return;
        Level level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof GrindstoneBlock)) return;
        if (SextantItem.dataOf(held).selectedPos().isEmpty()) return;
        if (!level.isClientSide && level.getServer() != null) {
            SextantItem.removeSelected(level.getServer(), held);
            level.playSound(null, event.getPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }
}
