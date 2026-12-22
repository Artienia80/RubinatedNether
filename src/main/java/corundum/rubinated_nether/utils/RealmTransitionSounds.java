package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.time.LocalDate;
import java.time.Month;

public final class RealmTransitionSounds {
    private static final String ENTERED_TAG = "rubinated_nether_heard_realm_enter";
    private static final String EXITED_TAG = "rubinated_nether_heard_realm_exit";
    private static final float GRAND_CHANCE = 0.05F;

    private RealmTransitionSounds() {
    }

    public static int enter(ServerPlayer player) {
        return roll(player, ENTERED_TAG);
    }

    public static int exit(ServerPlayer player) {
        return roll(player, EXITED_TAG);
    }

    private static int roll(ServerPlayer player, String key) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        boolean first = !persisted.getBoolean(key);
        persisted.putBoolean(key, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        LocalDate today = LocalDate.now();
        boolean halloween = today.getMonth() == Month.OCTOBER && today.getDayOfMonth() == 31;
        boolean grand = first || halloween || player.getRandom().nextFloat() < GRAND_CHANCE;
        return grand ? RubinateRealmPayload.SOUND_GRAND : RubinateRealmPayload.SOUND_SMALL;
    }
}
