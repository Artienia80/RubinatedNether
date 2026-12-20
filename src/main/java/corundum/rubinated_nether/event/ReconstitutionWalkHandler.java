package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.items.Hyperrubination;
import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class ReconstitutionWalkHandler {
    private static final double MAX_STEP = 1.5;
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Double> PROGRESS = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        if (!RealmIsolation.isRealmed(player) || !player.isAlive() || player.isSpectator()) {
            LAST_POS.remove(id);
            PROGRESS.remove(id);
            return;
        }
        Vec3 now = player.position();
        Vec3 last = LAST_POS.put(id, now);
        if (last == null) {
            return;
        }
        double step = now.distanceTo(last);
        if (step <= 0 || step > MAX_STEP) {
            return;
        }
        double progress = PROGRESS.getOrDefault(id, 0.0) + step;
        while (progress >= 1.0) {
            ItemStack target = findTarget(player);
            if (target == null) {
                progress -= Math.floor(progress);
                break;
            }
            target.setDamageValue(target.getDamageValue() - 1);
            progress -= 1.0;
        }
        PROGRESS.put(id, progress);
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_POS.remove(event.getEntity().getUUID());
        PROGRESS.remove(event.getEntity().getUUID());
    }

    private static boolean needsRepair(ItemStack stack) {
        return !stack.isEmpty() && stack.isDamaged() && Hyperrubination.hasReconstitution(stack);
    }

    private static ItemStack findTarget(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        ItemStack main = player.getMainHandItem();
        if (needsRepair(main)) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (needsRepair(off)) {
            return off;
        }
        for (int i = inventory.armor.size() - 1; i >= 0; i--) {
            ItemStack armor = inventory.armor.get(i);
            if (needsRepair(armor)) {
                return armor;
            }
        }
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (needsRepair(stack)) {
                return stack;
            }
        }
        return null;
    }
}
