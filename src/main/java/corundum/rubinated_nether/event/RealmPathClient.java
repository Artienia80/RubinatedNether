package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.SextantItem;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmPath;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Optional;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RealmPathClient {
    private static final double OFF_PATH = 64.0;
    private static final int RETRY_TICKS = 40;
    private static long lastCompute;

    public static BlockPos trackedTarget(Player player) {
        if (player == null) {
            return null;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!(stack.getItem() instanceof SextantItem)) {
                continue;
            }
            SextantData data = SextantItem.dataOf(stack);
            if (!data.tracking()) {
                continue;
            }
            Optional<GlobalPos> selected = data.selectedPos();
            if (selected.isPresent() && selected.get().dimension() == player.level().dimension()) {
                return selected.get().pos();
            }
        }
        return null;
    }

    /** True while a sextant tracking a waystone in this dimension is in either hand: only then does the player "know the way". */
    public static boolean isGuided(Player player) {
        if (player == null) {
            return false;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof SextantItem)) {
                continue;
            }
            SextantData data = SextantItem.dataOf(stack);
            Optional<GlobalPos> selected = data.selectedPos();
            if (data.tracking() && selected.isPresent() && selected.get().dimension() == player.level().dimension()) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || !RealmFloat.isClientFloating()) {
            RealmPath.clear();
            return;
        }
        BlockPos target = trackedTarget(player);
        if (target == null) {
            RealmPath.clear();
            return;
        }
        long now = minecraft.level.getGameTime();
        if (!target.equals(RealmPath.target())) {
            compute(player, target, now);
            return;
        }
        if (now - lastCompute < RETRY_TICKS) {
            return;
        }
        double[] ahead = RealmPath.ahead(player.getX(), player.getY(), player.getZ(), 0.0);
        if (ahead != null && ahead[3] > OFF_PATH) {
            compute(player, target, now);
        }
    }

    private static void compute(Player player, BlockPos target, long now) {
        lastCompute = now;
        RealmPath.compute(player.getX(), player.getY(), player.getZ(), target);
    }
}
