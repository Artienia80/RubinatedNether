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
    public static final float MAX = 20.0F;
    private static final int REFILL_TICKS = 6000;
    private static final int DRAIN_INTERVAL = 10;
    private static final double EDGE_TICKS = 200.0;
    private static final double CORE_TICKS = 50.0;
    private static final double EDGE_DEPTH = 0.01;
    private static final int EXPEL_GRACE_TICKS = 105;
    private static final int HIDDEN = -1;
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    private static final Map<UUID, Integer> INSIDE = new HashMap<>();

    private RealmSanity() {
    }

    public static void tick(ServerPlayer player, boolean realmed) {
        UUID id = player.getUUID();
        float sanity = player.getData(RNAttachments.SANITY);
        if (!realmed) {
            INSIDE.remove(id);
            if (sanity < MAX) {
                player.setData(RNAttachments.SANITY, Math.min(MAX, sanity + 1.0F / REFILL_TICKS));
            }
            if (SENT.remove(id) != null) {
                PacketDistributor.sendToPlayer(player, new RealmSanityPayload(HIDDEN));
            }
            return;
        }
        int inside = INSIDE.merge(id, 1, Integer::sum);
        boolean vulnerable = !player.isCreative() && !player.isSpectator() && !RealmPresence.isExpelling(player);
        if (vulnerable && sanity > 0.0F && player.tickCount % DRAIN_INTERVAL == 0) {
            sanity = Math.max(0.0F, sanity - drain(player));
            player.setData(RNAttachments.SANITY, sanity);
        }
        int points = Mth.ceil(sanity - 0.001F);
        Integer sent = SENT.put(id, points);
        if (sent == null || sent != points) {
            PacketDistributor.sendToPlayer(player, new RealmSanityPayload(points));
        }
        if (vulnerable && points <= 0 && inside > EXPEL_GRACE_TICKS) {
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

    public static void forget(UUID id) {
        SENT.remove(id);
        INSIDE.remove(id);
    }
}
