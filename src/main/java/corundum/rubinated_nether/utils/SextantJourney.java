package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.SextantItem;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side bookkeeping for the sextant advancement line. When a sextant starts tracking a waystone of the
 * realm's dimension while its holder is inside the realm, the starting position is logged next to the waystone.
 * The journey is over the halfway mark once the player is closer to the waystone than to where they started.
 * Untracking keeps the journey for 30 seconds; tracking the same waystone again within that time continues it,
 * while tracking another waystone starts a new one. Journeys are kept in memory only: logging out or leaving the
 * realm drops them.
 */
@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class SextantJourney {
    private static final String LONG_DISTANCE_MEMORY = "long_distance_memory";
    private static final String ARE_WE_THERE_YET = "are_we_there_yet";
    private static final int CHECK_INTERVAL = 10;
    /** Fraction of the trip that must be done to count as having arrived. */
    private static final double ARRIVAL_PROGRESS = 0.95;
    /** The trip must also have covered at least this many blocks between where tracking began and where the player leaves. */
    private static final double MIN_TRAVEL = 16.0;

    /** How long an untracked journey stays loaded. */
    private static final long GRACE_TICKS = 30 * 20;
    private static final long TRACKING = -1L;

    /** lostAt is the game time tracking was noticed to have stopped, or TRACKING while it is on. */
    private record Journey(GlobalPos waystone, Vec3 origin, boolean halfway, long lostAt) {
        Journey withHalfway() {
            return new Journey(this.waystone, this.origin, true, this.lostAt);
        }

        Journey withLostAt(long time) {
            return new Journey(this.waystone, this.origin, this.halfway, time);
        }

        boolean expired(long now) {
            return this.lostAt != TRACKING && now - this.lostAt > GRACE_TICKS;
        }
    }

    private static final Map<UUID, Journey> JOURNEYS = new ConcurrentHashMap<>();

    private SextantJourney() {
    }

    /** A sextant in the player's hands has just started tracking this waystone (or switched to it). */
    public static void onTracking(ServerPlayer player, GlobalPos waystone) {
        if (!RealmPresence.isIn(player) || waystone.dimension() != player.level().dimension()) {
            JOURNEYS.remove(player.getUUID());
            return;
        }
        RNAdvancementAwards.award(player, LONG_DISTANCE_MEMORY, LONG_DISTANCE_MEMORY);
        long now = player.level().getGameTime();
        Journey kept = JOURNEYS.get(player.getUUID());
        if (kept != null && kept.waystone().equals(waystone) && !kept.expired(now)) {
            JOURNEYS.put(player.getUUID(), kept.withLostAt(TRACKING));
            return;
        }
        JOURNEYS.put(player.getUUID(), new Journey(waystone, player.position(), false, TRACKING));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (JOURNEYS.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        Journey journey = JOURNEYS.get(player.getUUID());
        if (journey == null) {
            return;
        }
        long now = player.level().getGameTime();
        if (!RealmPresence.isIn(player) || journey.expired(now)) {
            JOURNEYS.remove(player.getUUID(), journey);
            return;
        }
        if (!isTracking(player, journey.waystone())) {
            if (journey.lostAt() == TRACKING) {
                JOURNEYS.replace(player.getUUID(), journey, journey.withLostAt(now));
            }
            return;
        }
        if (journey.lostAt() != TRACKING) {
            journey = journey.withLostAt(TRACKING);
            JOURNEYS.put(player.getUUID(), journey);
        }
        if (journey.halfway()) {
            return;
        }
        Vec3 position = player.position();
        Vec3 destination = Vec3.atCenterOf(journey.waystone().pos());
        if (position.distanceToSqr(destination) >= position.distanceToSqr(journey.origin())) {
            return;
        }
        if (!inLeyline(player)) {
            return;
        }
        RNAdvancementAwards.award(player, ARE_WE_THERE_YET, ARE_WE_THERE_YET);
        JOURNEYS.replace(player.getUUID(), journey, journey.withHalfway());
    }

    /**
     * True if the player is finishing a trip right now: more than 95% of the way from where tracking began to the
     * tracked waystone, and at least 16 blocks away from where it began. A journey untracked for under 30 seconds
     * still counts. Ends the journey either way.
     */
    public static boolean arrives(ServerPlayer player) {
        Journey journey = JOURNEYS.remove(player.getUUID());
        if (journey == null || journey.expired(player.level().getGameTime())
                || journey.waystone().dimension() != player.level().dimension()) {
            return false;
        }
        Vec3 position = player.position();
        Vec3 destination = Vec3.atCenterOf(journey.waystone().pos());
        double total = journey.origin().distanceTo(destination);
        if (total < 1.0E-6) {
            return false;
        }
        double progress = 1.0 - position.distanceTo(destination) / total;
        return progress > ARRIVAL_PROGRESS && position.distanceTo(journey.origin()) >= MIN_TRAVEL;
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        JOURNEYS.remove(event.getEntity().getUUID());
    }

    /** Same test the compression uses: any heat at all means the player is inside the leyline network. */
    private static boolean inLeyline(ServerPlayer player) {
        long[] anchors = RealmAnchors.positions(player.serverLevel());
        double heat = RealmLeylines.heat(player.getX(), player.getY(), player.getZ(), anchors);
        return heat > RealmCompression.LEYLINE_MIN_HEAT;
    }

    private static boolean isTracking(ServerPlayer player, GlobalPos waystone) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof SextantItem)) {
                continue;
            }
            SextantData data = SextantItem.dataOf(stack);
            if (data.tracking() && data.selectedPos().filter(waystone::equals).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
