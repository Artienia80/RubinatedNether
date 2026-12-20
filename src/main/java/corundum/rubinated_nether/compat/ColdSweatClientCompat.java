package corundum.rubinated_nether.compat;

import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.client.gui.Overlays;
import com.momosoftworks.coldsweat.config.ConfigSettings;
import com.momosoftworks.coldsweat.config.enums.WaterEffectSetting;
import corundum.rubinated_nether.client.render.RealmUiState;
import net.minecraft.Util;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public final class ColdSweatClientCompat {
    private static final long CHANGE_EVERY_MS = 70L;
    private static final long SECRET = ThreadLocalRandom.current().nextLong();
    private static final double MIN_SCRAMBLED = -0.6;
    private static final double MAX_SCRAMBLED = 2.4;
    private static WaterEffectSetting stashedWaterSetting;

    private ColdSweatClientCompat() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ColdSweatClientCompat::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, RenderGuiEvent.Pre.class, event -> hideWater());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, RenderGuiEvent.Pre.class, event -> restoreWater());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, ClientTickEvent.Pre.class, event -> hideWater());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, ClientTickEvent.Post.class, event -> restoreWater());
    }

    private static void hideWater() {
        if (stashedWaterSetting != null || !RealmUiState.active()) {
            return;
        }
        WaterEffectSetting current = ConfigSettings.WATER_EFFECT_SETTING.get();
        if (current == WaterEffectSetting.OFF) {
            return;
        }
        stashedWaterSetting = current;
        ConfigSettings.WATER_EFFECT_SETTING.set(WaterEffectSetting.OFF);
    }

    private static void restoreWater() {
        if (stashedWaterSetting == null) {
            return;
        }
        ConfigSettings.WATER_EFFECT_SETTING.set(stashedWaterSetting);
        stashedWaterSetting = null;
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
