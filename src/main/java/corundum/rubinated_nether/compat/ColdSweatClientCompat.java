package corundum.rubinated_nether.compat;

import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.client.gui.Overlays;
import com.momosoftworks.coldsweat.config.ConfigSettings;
import corundum.rubinated_nether.client.render.RealmUiState;
import net.minecraft.Util;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public final class ColdSweatClientCompat {
    private static final long CHANGE_EVERY_MS = 70L;
    private static final long SECRET = ThreadLocalRandom.current().nextLong();
    private static final double MIN_SCRAMBLED = -0.6;
    private static final double MAX_SCRAMBLED = 2.4;

    private ColdSweatClientCompat() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ColdSweatClientCompat::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        if (!RealmUiState.active()) {
            return;
        }
        Random random = new Random(SECRET ^ ((Util.getMillis() / CHANGE_EVERY_MS) * 0x9E3779B97F4A7C15L));
        double scrambled = MIN_SCRAMBLED + (MAX_SCRAMBLED - MIN_SCRAMBLED) * random.nextDouble();
        Overlays.WORLD_TEMP = Temperature.convert(scrambled, Temperature.Units.MC, ConfigSettings.UNITS.get(), true);
    }
}
