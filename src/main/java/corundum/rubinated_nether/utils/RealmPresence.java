package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.content.items.PocketwatchItem;
import corundum.rubinated_nether.event.PocketwatchDeathHandler;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who is in the realm. Being in the realm is purely individual: there are no separate realms (apart from one
 * per dimension), nothing ties a player to an altar or an essence, and nothing but the player's own actions
 * ends it. A player leaves by right clicking an altar, right clicking a waystone with a bound sextant, or
 * venturing into a null zone (which sends them to spawn). Dying also ends it.
 */
public final class RealmPresence {
    private static final String TAG = "rubinated_nether_realm";
    /** Where players trapped by the pocketwatch were stored before the realm became individual. */
    private static final String LEGACY_TAG = "rubinated_nether_pocketwatch_realm";

    private record Entry(ResourceKey<Level> dimension, BlockPos origin) {
    }

    private static final Map<UUID, Entry> PRESENT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ENTERED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LEFT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> EXPELLING = new ConcurrentHashMap<>();
    private static final long ENTER_LOCK_TICKS = 105L;
    private static final long LEAVE_LOCK_TICKS = 45L;

    private RealmPresence() {
    }

    public static boolean isIn(Player player) {
        if (PRESENT.isEmpty()) return false;
        Entry entry = PRESENT.get(player.getUUID());
        if (entry == null) return false;
        if (entry.dimension().equals(player.level().dimension())) return true;
        if (player instanceof ServerPlayer serverPlayer) {
            // Left the dimension the realm was entered in
            PRESENT.remove(player.getUUID(), entry);
            clearTag(serverPlayer);
            PacketDistributor.sendToPlayer(serverPlayer, RubinateRealmPayload.cancel(entry.origin(), entry.dimension())
                    .withSound(RealmTransitionSounds.exit(serverPlayer)));
        }
        return false;
    }

    @Nullable
    public static ResourceKey<Level> dimensionOf(Player player) {
        if (!isIn(player)) return null;
        Entry entry = PRESENT.get(player.getUUID());
        return entry == null ? null : entry.dimension();
    }

    /** Puts the player into the realm; origin is where the realm visuals are centred. False if already inside. */
    public static boolean enter(ServerPlayer player, BlockPos origin) {
        return enter(player, origin, true);
    }

    /** With announce false the caller is already playing its own realm animation (the hyperrubination ritual). */
    public static boolean enter(ServerPlayer player, BlockPos origin, boolean announce) {
        return enter(player, origin, announce, false, true);
    }

    /** Ignores the cooldown after leaving; for admin commands. */
    public static boolean forceEnter(ServerPlayer player, BlockPos origin) {
        return enter(player, origin, true, true, true);
    }

    public static boolean commandEnter(ServerPlayer player, BlockPos origin) {
        return enter(player, origin, true, true, false);
    }

    public static boolean commandExit(ServerPlayer player) {
        return release(player, true, false);
    }

    private static boolean enter(ServerPlayer player, BlockPos origin, boolean announce, boolean force, boolean audible) {
        if (!player.isAlive() || isIn(player)) return false;
        ServerLevel level = player.serverLevel();
        if (!force && announce) {
            Long left = LEFT.get(player.getUUID());
            if (left != null && level.getGameTime() - left < LEAVE_LOCK_TICKS) return false;
        }
        Entry entry = new Entry(level.dimension(), origin.immutable());
        PRESENT.put(player.getUUID(), entry);
        save(player, entry);
        if (announce) {
            ENTERED.put(player.getUUID(), level.getGameTime());
            PacketDistributor.sendToPlayer(player, RubinateRealmPayload.enter(entry.origin(), entry.dimension(), level.getGameTime(),
                    audible ? RealmTransitionSounds.enter(player) : RubinateRealmPayload.SOUND_NONE));
        }
        return true;
    }

    /** The player leaves on their own; they are released where they stand. */
    public static boolean leave(ServerPlayer player) {
        Long entered = ENTERED.get(player.getUUID());
        if (entered != null && player.level().getGameTime() - entered < ENTER_LOCK_TICKS) return false;
        return release(player, true);
    }

    /** Releases the player; with animate they see the realm break. False if they were not inside. */
    public static boolean release(ServerPlayer player, boolean animate) {
        return release(player, animate, true);
    }

    private static boolean release(ServerPlayer player, boolean animate, boolean audible) {
        if (!isIn(player)) return false;
        Entry entry = PRESENT.remove(player.getUUID());
        EXPELLING.remove(player.getUUID());
        ENTERED.remove(player.getUUID());
        clearTag(player);
        if (animate) LEFT.put(player.getUUID(), player.level().getGameTime());
        if (entry != null && animate) {
            PacketDistributor.sendToPlayer(player, RubinateRealmPayload.exit(entry.origin(), entry.dimension(), player.level().getGameTime(),
                    audible ? RealmTransitionSounds.exit(player) : RubinateRealmPayload.SOUND_NONE));
        }
        return true;
    }

    public static void expel(ServerPlayer player) {
        if (!isIn(player) || isExpelling(player)) return;
        Entry entry = PRESENT.get(player.getUUID());
        long now = player.level().getGameTime();
        EXPELLING.put(player.getUUID(), now + RubinateRealmPayload.COLLAPSE_DURATION);
        PacketDistributor.sendToPlayer(player, RubinateRealmPayload.exit(entry.origin(), entry.dimension(), now, RealmTransitionSounds.exit(player)));
    }

    public static boolean isExpelling(Player player) {
        return EXPELLING.containsKey(player.getUUID());
    }

    public static void tickExpel(ServerPlayer player) {
        Long due = EXPELLING.get(player.getUUID());
        if (due == null || player.level().getGameTime() < due) return;
        EXPELLING.remove(player.getUUID());
        if (!player.isAlive() || !release(player, false)) return;
        LEFT.put(player.getUUID(), player.level().getGameTime());
        PocketwatchDeathHandler.teleportToSpawn(player);
        if (player.getInventory().contains(PocketwatchItem::isBroken)) {
            RNAdvancementAwards.award(player, "adrift_in_the_dirac_sea", "adrift_in_the_dirac_sea");
        }
    }

    /** Dying ends it; also used when the player entity is replaced. */
    public static void clear(Player player) {
        PRESENT.remove(player.getUUID());
        EXPELLING.remove(player.getUUID());
        ENTERED.remove(player.getUUID());
        LEFT.remove(player.getUUID());
        if (player instanceof ServerPlayer serverPlayer) clearTag(serverPlayer);
    }

    /** Logging out keeps the saved tag, so the player is put back into the realm when they rejoin. */
    public static void forget(Player player) {
        PRESENT.remove(player.getUUID());
        EXPELLING.remove(player.getUUID());
        ENTERED.remove(player.getUUID());
        LEFT.remove(player.getUUID());
    }

    public static void resume(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        String key = data.contains(TAG, Tag.TAG_COMPOUND) ? TAG : LEGACY_TAG;
        if (!data.contains(key, Tag.TAG_COMPOUND)) return;
        CompoundTag tag = data.getCompound(key);
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dim"));
        if (dimension == null || !player.level().dimension().location().equals(dimension)) {
            clearTag(player);
            return;
        }
        ServerLevel level = player.serverLevel();
        Entry entry = new Entry(level.dimension(), BlockPos.of(tag.getLong("Pos")));
        PRESENT.put(player.getUUID(), entry);
        save(player, entry);
        PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(entry.origin(), entry.dimension(), level.getGameTime()));
    }

    private static void save(ServerPlayer player, Entry entry) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Pos", entry.origin().asLong());
        tag.putString("Dim", entry.dimension().location().toString());
        player.getPersistentData().remove(LEGACY_TAG);
        player.getPersistentData().put(TAG, tag);
    }

    private static void clearTag(ServerPlayer player) {
        player.getPersistentData().remove(TAG);
        player.getPersistentData().remove(LEGACY_TAG);
    }
}
