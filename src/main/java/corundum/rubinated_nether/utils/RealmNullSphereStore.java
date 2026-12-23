package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class RealmNullSphereStore {
    private static final String STORAGE = RubinatedNether.MODID + "_null_spheres";

    private RealmNullSphereStore() {
    }

    public static void add(MinecraftServer server, BlockPos pos) {
        Data data = data(server);
        if (data.entries.add(pos.asLong())) {
            data.setDirty();
            RealmNullSpheres.set(data.entries.toLongArray());
        }
    }

    public static void remove(MinecraftServer server, BlockPos pos) {
        Data data = data(server);
        if (data.entries.remove(pos.asLong())) {
            data.setDirty();
            RealmNullSpheres.set(data.entries.toLongArray());
        }
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data.FACTORY, STORAGE);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        RealmNullSpheres.set(data(event.getServer()).entries.toLongArray());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RealmNullSpheres.set(new long[0]);
    }

    private static final class Data extends SavedData {
        private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        private final LongOpenHashSet entries = new LongOpenHashSet();

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            data.entries.addAll(new LongOpenHashSet(tag.getLongArray("spheres")));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLongArray("spheres", entries.toLongArray());
            return tag;
        }
    }
}
