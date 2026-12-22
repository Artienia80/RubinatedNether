package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.networking.NullSpheresPayload;
import corundum.rubinated_nether.networking.RealmAnchorsPayload;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class RealmAnchors {
    private static final String STORAGE = RubinatedNether.MODID + "_realm_anchors";
    private static final Queue<Op> OPS = new ConcurrentLinkedQueue<>();
    private static final Map<UUID, Long> SENT = new HashMap<>();

    private record Op(ResourceKey<Level> dimension, long pos, boolean add) {
    }

    private RealmAnchors() {
    }

    public static boolean isAnchor(BlockState state) {
        return state.is(RNBlocks.RUBINATION_ALTAR.get()) || state.is(RNBlocks.RUNESTONE.get()) || state.is(RNBlocks.WAYSTONE.get());
    }

    public static void register(Level level, BlockPos pos) {
        if (level instanceof ServerLevel) {
            OPS.add(new Op(level.dimension(), pos.asLong(), true));
        }
    }

    public static void unregister(Level level, BlockPos pos) {
        if (level instanceof ServerLevel) {
            OPS.add(new Op(level.dimension(), pos.asLong(), false));
        }
    }

    public static void sync(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Data data = data(level);
        PacketDistributor.sendToPlayer(player, new NullSpheresPayload(RealmNullSpheres.centres()));
        PacketDistributor.sendToPlayer(player, new RealmAnchorsPayload(data.positions()));
        SENT.put(player.getUUID(), stamp(level, data));
    }

    public static void syncIfChanged(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Long sent = SENT.get(player.getUUID());
        if (sent == null || sent.longValue() != stamp(level, data(level))) {
            sync(player);
        }
    }

    public static long[] positions(ServerLevel level) {
        return data(level).positions();
    }

    public static double nearestDistance(ServerLevel level, double x, double y, double z) {
        double best = Double.MAX_VALUE;
        for (long key : data(level).positions()) {
            double dx = BlockPos.getX(key) + 0.5 - x;
            double dy = BlockPos.getY(key) + 0.5 - y;
            double dz = BlockPos.getZ(key) + 0.5 - z;
            best = Math.min(best, dx * dx + dy * dy + dz * dz);
        }
        return best == Double.MAX_VALUE ? -1.0 : Math.sqrt(best);
    }

    public static void forget(UUID id) {
        SENT.remove(id);
    }

    private static long stamp(ServerLevel level, Data data) {
        return ((long) level.dimension().location().hashCode() << 32) | ((data.version + RealmNullSpheres.revision()) & 0xFFFFFFFFL);
    }

    private static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Data.FACTORY, STORAGE);
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        for (BlockPos pos : chunk.getBlockEntities().keySet()) {
            if (isAnchor(chunk.getBlockState(pos))) {
                OPS.add(new Op(level.dimension(), pos.asLong(), true));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Op op;
        while ((op = OPS.poll()) != null) {
            ServerLevel level = event.getServer().getLevel(op.dimension());
            if (level != null) {
                data(level).apply(op.pos(), op.add());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OPS.clear();
        SENT.clear();
    }

    private static final class Data extends SavedData {
        private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        private final LongOpenHashSet entries = new LongOpenHashSet();
        private int version;
        private long[] cached;

        private int cachedRevision;

        private long[] positions() {
            long[] list = cached;
            int revision = RealmNullSpheres.revision();
            if (list == null || cachedRevision != revision) {
                LongOpenHashSet live = new LongOpenHashSet(entries);
                for (long centre : RealmNullSpheres.centres()) {
                    live.remove(centre);
                }
                list = live.toLongArray();
                cached = list;
                cachedRevision = revision;
            }
            return list;
        }

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            data.entries.addAll(new LongOpenHashSet(tag.getLongArray("anchors")));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLongArray("anchors", entries.toLongArray());
            return tag;
        }

        private void apply(long pos, boolean add) {
            boolean changed = add ? entries.add(pos) : entries.remove(pos);
            if (changed) {
                cached = null;
                version++;
                setDirty();
            }
        }
    }
}
