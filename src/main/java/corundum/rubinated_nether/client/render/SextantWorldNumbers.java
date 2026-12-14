package corundum.rubinated_nether.client.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;

public class SextantWorldNumbers extends SimplePreparableReloadListener<Map<String, Double>> {
	public static final SextantWorldNumbers INSTANCE = new SextantWorldNumbers();

	private static volatile Map<String, Double> custom = Map.of();

	public static Double get(String dimensionId) {
		return custom.get(dimensionId);
	}

	@Override
	protected Map<String, Double> prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<String, Double> result = new HashMap<>();
		for (String namespace : manager.getNamespaces()) {
			ResourceLocation file = ResourceLocation.fromNamespaceAndPath(namespace, "sextant_worlds.json");
			for (Resource resource : manager.getResourceStack(file)) {
				try (BufferedReader reader = resource.openAsReader()) {
					JsonElement root = JsonParser.parseReader(reader);
					if (!root.isJsonObject()) continue;
					JsonObject object = root.getAsJsonObject();
					for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
						JsonElement value = entry.getValue();
						if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) continue;
						double number = value.getAsDouble();
						if (Double.isNaN(number) || Double.isInfinite(number)) continue;
						result.put(entry.getKey(), number);
					}
				} catch (Exception ignored) {
				}
			}
		}
		return result;
	}

	@Override
	protected void apply(Map<String, Double> prepared, ResourceManager manager, ProfilerFiller profiler) {
		custom = Map.copyOf(prepared);
	}
}
