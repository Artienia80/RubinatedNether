package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.misc.RNAttachments;
import corundum.rubinated_nether.networking.RealmSanityPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RealmSanity {
    private static final int OUTSIDE_RECOVERY_TICKS = 6000;
    private static final int INSIDE_RECOVERY_TICKS = 1200;
    private static final int DRAIN_INTERVAL = 10;
    private static final double EDGE_TICKS = 200.0;
    private static final double CORE_TICKS = 50.0;
    private static final double EDGE_DEPTH = 0.01;
    private static final int EXPEL_GRACE_TICKS = 105;
    private static final Map<UUID, RealmSanityPayload> SENT = new HashMap<>();
    private static final Map<UUID, Integer> INSIDE = new HashMap<>();
    private static final Map<UUID, Float> STRAIN = new HashMap<>();

    private RealmSanity() {
    }

    public static void tick(ServerPlayer player, boolean realmed) {
        UUID id = player.getUUID();
        RealmSanityState sanity = player.getData(RNAttachments.SANITY);
        if (!realmed) {
            INSIDE.remove(id);
            if (sanity.full() < RealmSanityState.ICONS) {
                player.setData(RNAttachments.SANITY, sanity.recoverOutside(OUTSIDE_RECOVERY_TICKS));
            }
            if (SENT.remove(id) != null) {
                PacketDistributor.sendToPlayer(player, RealmSanityPayload.HIDDEN);
            }
            return;
        }
        int inside = INSIDE.merge(id, 1, Integer::sum);
        sanity = sanity.recoverInside(INSIDE_RECOVERY_TICKS);
        boolean vulnerable = !player.isCreative() && !player.isSpectator() && !RealmPresence.isExpelling(player);
        if (vulnerable && !sanity.isSpent() && player.tickCount % DRAIN_INTERVAL == 0) {
            float strain = STRAIN.getOrDefault(id, 0.0F) + drain(player);
            if (strain >= 0.999F) {
                strain = Math.max(0.0F, strain - 1.0F);
                sanity = sanity.damaged();
            }
            STRAIN.put(id, strain);
        }
        player.setData(RNAttachments.SANITY, sanity);
        RealmSanityPayload current = new RealmSanityPayload(sanity.full(), sanity.empty());
        if (!current.equals(SENT.put(id, current))) {
            PacketDistributor.sendToPlayer(player, current);
        }
        if (vulnerable && sanity.isSpent() && inside > EXPEL_GRACE_TICKS) {
            RealmPresence.expel(player);
        }
    }

    private static float drain(ServerPlayer player) {
        double depth = RealmField.coreDepth(player.getX(), player.getY(), player.getZ(),
                RealmAnchors.positions(player.serverLevel()));
        if (depth < EDGE_DEPTH) {
            return 0.0F;
        }
        double t = Mth.clamp((depth - EDGE_DEPTH) / (1.0 - EDGE_DEPTH), 0.0, 1.0);
        return (float) (DRAIN_INTERVAL / Mth.lerp(t, EDGE_TICKS, CORE_TICKS));
    }

    public static int set(ServerPlayer player, int value) {
        RealmSanityState state = RealmSanityState.of(value);
        STRAIN.remove(player.getUUID());
        player.setData(RNAttachments.SANITY, state);
        return state.value();
    }

    public static void forget(UUID id) {
        SENT.remove(id);
        INSIDE.remove(id);
        STRAIN.remove(id);
    }
}
