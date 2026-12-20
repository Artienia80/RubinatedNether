package corundum.rubinated_nether.compat;

import com.momosoftworks.coldsweat.api.event.common.temperautre.TemperatureChangedEvent;
import com.momosoftworks.coldsweat.api.util.Temperature;
import corundum.rubinated_nether.utils.RealmIsolation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

public final class ColdSweatCompat {
    public static final double REALM_TEMPERATURE_CELSIUS = 14.0;

    private ColdSweatCompat() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ColdSweatCompat::onTemperatureChanged);
    }

    private static void onTemperatureChanged(TemperatureChangedEvent event) {
        if (event.getTrait() == Temperature.Trait.WORLD && RealmIsolation.isRealmed(event.getEntity())) {
            event.setTemperature(Temperature.convert(REALM_TEMPERATURE_CELSIUS, Temperature.Units.C, Temperature.Units.MC, true));
        }
    }
}
