package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.networking.RealmClockPayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class RealmClock {
    public static final long DAY = 24000L;
    public static final long BUCKET = 400L;
    private static final String DATA = "rubinated_nether_realm_clock";
    private static volatile long ticks;
    private static long lastGameTime;
    private static long lastDayTime;

    private RealmClock() {
    }

    public static void set(long value) {
        ticks = value;
    }

    public static long ticks() {
        return ticks;
    }

    public static long raw() {
        return Math.floorDiv(ticks, BUCKET);
    }

    public static long bucket() {
        return RealmLeylines.frame().bucket;
    }

    public static double days(long bucket) {
        return (bucket * BUCKET + BUCKET * 0.5) / DAY;
    }

    public static long offset(ServerLevel overworld) {
        return data(overworld).offset;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        ServerLevel overworld = event.getServer().overworld();
        lastGameTime = overworld.getGameTime();
        lastDayTime = overworld.getDayTime();
        ticks = lastGameTime + data(overworld).offset;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long gameTime = overworld.getGameTime();
        long dayTime = overworld.getDayTime();
        long expected = overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) ? gameTime - lastGameTime : 0L;
        long skipped = dayTime - lastDayTime - expected;
        lastGameTime = gameTime;
        lastDayTime = dayTime;
        Offset data = data(overworld);
        if (skipped > 1L) {
            data.offset += skipped;
            data.setDirty();
            PacketDistributor.sendToAllPlayers(new RealmClockPayload(data.offset));
        }
        ticks = gameTime + data.offset;
    }

    private static Offset data(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(
                () -> {
                    Offset created = new Offset(overworld.getDayTime() - overworld.getGameTime());
                    created.setDirty();
                    return created;
                },
                (tag, registries) -> new Offset(tag.getLong("offset"))), DATA);
    }

    private static final class Offset extends SavedData {
        private long offset;

        private Offset(long offset) {
            this.offset = offset;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLong("offset", offset);
            return tag;
        }
    }
}
