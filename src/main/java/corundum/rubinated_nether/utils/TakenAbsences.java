package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.networking.TakenAbsencesPayload;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Null Absences that players have taken. They are gone for everyone, saved per dimension. */
@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class TakenAbsences {
    private static final String NAME = "rubinated_nether_taken_absences";

    private TakenAbsences() {
    }

    public static boolean isTaken(ServerLevel level, long cell) {
        return data(level).cells.contains(cell);
    }

    public static void take(ServerLevel level, long cell) {
        Data data = data(level);
        if (!data.cells.add(cell)) return;
        data.setDirty();
        PacketDistributor.sendToPlayersInDimension(level, new TakenAbsencesPayload(data.cells.toLongArray()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }

    private static void sync(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new TakenAbsencesPayload(data(serverPlayer.serverLevel()).cells.toLongArray()));
        }
    }

    private static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Data.FACTORY, NAME);
    }

    private static final class Data extends SavedData {
        private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        private final LongOpenHashSet cells = new LongOpenHashSet();

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            data.cells.addAll(new LongOpenHashSet(tag.getLongArray("cells")));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLongArray("cells", cells.toLongArray());
            return tag;
        }
    }
}
