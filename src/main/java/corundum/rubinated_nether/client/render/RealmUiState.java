package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.utils.RealmFloat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmUiState {
	private static final int IDLE_TICKS = 3;
	private static boolean latched;
	private static int idle;

	private RealmUiState() {
	}

	public static boolean active() {
		return latched || RealmFloat.isClientFloating();
	}

	@SubscribeEvent
	public static void onTick(ClientTickEvent.Post event) {
		if (RealmFloat.isClientFloating()) {
			latched = true;
			idle = 0;
			return;
		}
		if (!latched) {
			return;
		}
		if (RubinateRealmRenderer.isActive()) {
			idle = 0;
			return;
		}
		if (++idle >= IDLE_TICKS) {
			latched = false;
			idle = 0;
		}
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		latched = false;
		idle = 0;
	}
}
