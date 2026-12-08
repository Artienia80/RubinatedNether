package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

public final class RealmChunkThrottle {
	private static final int MIN_DISTANCE = 2;
	private static final double RESTORE_LEAD_TICKS = 120.0;
	private static int original = -1;
	private static int applied = -1;

	private RealmChunkThrottle() {
	}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (!RNConfig.realmChunkThrottle || mc.level == null || mc.player == null) {
			restore();
			return;
		}
		if (RubinateRealmRenderer.isActive() && RubinateRealmRenderer.ticksUntilRealmEnds() > RESTORE_LEAD_TICKS) {
			if (original < 0) {
				original = mc.options.renderDistance().get();
			}
			int wanted = Math.max(RNConfig.realmChunkThrottleDistance, RubinateRealmRenderer.altarChunkReach(mc.player.position()));
			set(mc, Math.max(MIN_DISTANCE, Math.min(original, wanted)));
		} else {
			restore();
		}
	}

	public static void restore() {
		if (original < 0) return;
		Minecraft mc = Minecraft.getInstance();
		int value = original;
		original = -1;
		applied = -1;
		OptionInstance<Integer> option = mc.options.renderDistance();
		if (option.get() != value) {
			option.set(value);
			if (mc.player != null) {
				mc.options.broadcastOptions();
			}
		}
	}

	private static void set(Minecraft mc, int value) {
		if (applied == value) return;
		applied = value;
		OptionInstance<Integer> option = mc.options.renderDistance();
		if (option.get() != value) {
			option.set(value);
			mc.options.broadcastOptions();
		}
	}
}
