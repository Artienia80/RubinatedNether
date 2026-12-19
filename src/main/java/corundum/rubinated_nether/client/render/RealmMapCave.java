package corundum.rubinated_nether.client.render;

import net.minecraft.client.Minecraft;
import xaero.map.WorldMapSession;

import java.lang.reflect.Method;

public final class RealmMapCave {
	private static boolean resolved;
	private static Object manager;
	private static Method getEffective;
	private static Object option;

	private RealmMapCave() {
	}

	public static boolean active() {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			return false;
		}
		WorldMapSession session = WorldMapSession.getForPlayer(player);
		return session != null && session.getMapProcessor() != null && session.getMapProcessor().getCurrentCaveLayer() != Integer.MAX_VALUE;
	}

	public static double level(double playerY) {
		int start = manualStart();
		if (start == Integer.MAX_VALUE || start == Integer.MIN_VALUE) {
			return playerY;
		}
		var level = Minecraft.getInstance().level;
		if (level == null) {
			return start;
		}
		return Math.max(level.getMinBuildHeight(), Math.min(level.getMaxBuildHeight() - 1, start));
	}

	private static void resolve() {
		resolved = true;
		try {
			Object channel = Class.forName("xaero.map.WorldMap").getField("INSTANCE").get(null);
			Object configs = channel.getClass().getMethod("getConfigs").invoke(channel);
			manager = configs.getClass().getMethod("getPrimaryClientConfigManager").invoke(configs);
			option = Class.forName("xaero.map.config.primary.option.WorldMapPrimaryClientConfigOptions").getField("CAVE_MODE_START").get(null);
			for (Method m : manager.getClass().getMethods()) {
				if (m.getName().equals("getEffective") && m.getParameterCount() == 1) {
					getEffective = m;
					break;
				}
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			getEffective = null;
		}
	}

	private static int manualStart() {
		if (!resolved) {
			resolve();
		}
		if (getEffective == null) {
			return Integer.MAX_VALUE;
		}
		try {
			Object value = getEffective.invoke(manager, option);
			return value instanceof Integer i ? i : Integer.MAX_VALUE;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return Integer.MAX_VALUE;
		}
	}
}
