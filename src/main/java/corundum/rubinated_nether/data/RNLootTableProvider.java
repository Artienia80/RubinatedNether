package corundum.rubinated_nether.data;

import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonWriter;
import corundum.rubinated_nether.compat.DyeDepotCompat;
import corundum.rubinated_nether.content.RNBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.util.GsonHelper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class RNLootTableProvider extends LootTableProvider {
	public RNLootTableProvider(PackOutput output, List<SubProviderEntry> subProviders, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, Set.of(), subProviders, registries);
	}

	@Override
	public CompletableFuture<?> run(CachedOutput output) {
		Set<String> dyeDepotTables = new HashSet<>();
		for (String color : DyeDepotCompat.registeredColorNames()) {
			dyeDepotTables.add(RNBlocks.DYED_SCORICOTTA.get(color).getId().getPath() + ".json");
			dyeDepotTables.add(RNBlocks.STAINED_FROSTED_GLASS.get(color).getId().getPath() + ".json");
		}

		return super.run((path, bytes, hash) -> {
			if (!isDyeDepotTable(path, dyeDepotTables)) {
				output.writeIfNeeded(path, bytes, hash);
				return;
			}
			byte[] conditional = withDyeDepotCondition(bytes);
			output.writeIfNeeded(path, conditional, Hashing.sha1().hashBytes(conditional));
		});
	}

	private static boolean isDyeDepotTable(Path path, Set<String> names) {
		return path.getParent().endsWith("blocks") && names.contains(path.getFileName().toString());
	}

	private static byte[] withDyeDepotCondition(byte[] bytes) throws IOException {
		JsonObject condition = new JsonObject();
		condition.addProperty("type", "neoforge:mod_loaded");
		condition.addProperty("modid", DyeDepotCompat.MOD_ID);
		JsonArray conditions = new JsonArray();
		conditions.add(condition);

		JsonObject table = new JsonObject();
		table.add("neoforge:conditions", conditions);
		JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject()
				.entrySet()
				.forEach(entry -> table.add(entry.getKey(), entry.getValue()));

		ByteArrayOutputStream stream = new ByteArrayOutputStream();
		try (Writer writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8);
				JsonWriter json = new JsonWriter(writer)) {
			json.setIndent("  ");
			GsonHelper.writeValue(json, table, null);
		}
		return stream.toByteArray();
	}
}
