package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class SummerVacationHandler {
    private static final String ADVANCEMENT = "summer_vacation";
    private static final int REQUIRED_TICKS = 20 * 60 * 20;
    private static final int SKIP = -1;

    private static final Map<UUID, Integer> PROGRESS = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        UUID id = player.getUUID();
        if (!player.isInLava() || !player.hasEffect(RNEffects.BRAZIER_POWER)) {
            PROGRESS.remove(id);
            return;
        }

        Integer stored = PROGRESS.get(id);
        if (stored == null) {
            stored = isDone(player) ? SKIP : 0;
            PROGRESS.put(id, stored);
        }
        if (stored == SKIP) {
            return;
        }

        int ticks = stored + 1;
        if (ticks > REQUIRED_TICKS) {
            RNAdvancementAwards.award(player, ADVANCEMENT, ADVANCEMENT);
            PROGRESS.put(id, SKIP);
            return;
        }
        PROGRESS.put(id, ticks);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PROGRESS.remove(event.getEntity().getUUID());
    }

    private static boolean isDone(ServerPlayer player) {
        AdvancementHolder holder = player.server.getAdvancements().get(RubinatedNether.id(ADVANCEMENT));
        return holder == null || player.getAdvancements().getOrStartProgress(holder).isDone();
    }
}
