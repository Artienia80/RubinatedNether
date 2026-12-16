package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class RealmClock {
    public static final long DAY = 24000L;
    public static final long BUCKET = 400L;
    private static volatile long ticks;

    private RealmClock() {
    }

    public static void set(long dayTime) {
        ticks = dayTime;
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

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        ticks = event.getServer().overworld().getDayTime();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ticks = event.getServer().overworld().getDayTime();
    }
}
