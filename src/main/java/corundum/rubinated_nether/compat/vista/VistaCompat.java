package corundum.rubinated_nether.compat.vista;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VistaCompat {
	private static final String ASSETS = "/assets/" + RubinatedNether.MODID + "/";
	private static final List<String> TAPES = List.of("rubinate_runes");
	private static final String PACK_META = "{\"pack\":{\"pack_format\":34,\"description\":\"Rubinated Nether runic tapes\"}}";
	private static final SecureRandom RANDOM = new SecureRandom();

	private VistaCompat() {
	}

	public static boolean isLoaded() {
		ModList mods = ModList.get();
		return mods != null && mods.isLoaded("vista");
	}

	public static void addPack(AddPackFindersEvent event) {
		if (!isLoaded() || event.getPackType() != PackType.CLIENT_RESOURCES) return;
		Path root = FMLPaths.GAMEDIR.get().resolve(RubinatedNether.MODID).resolve("generated_tapes");
		try {
			Files.createDirectories(root);
			Files.writeString(root.resolve("pack.mcmeta"), PACK_META, StandardCharsets.UTF_8);
		} catch (IOException e) {
			RubinatedNether.LOGGER.warn("Could not prepare the runic tape pack", e);
			return;
		}
		event.addRepositorySource(consumer -> {
			Pack pack = Pack.readMetaAndCreate(
					new PackLocationInfo(
							"builtin/runic_tapes",
							Component.translatable("resourcepack.rubinated_nether.runic_tapes"),
							PackSource.BUILT_IN,
							Optional.empty()
					),
					new Pack.ResourcesSupplier() {
						@Override
						public PackResources openPrimary(PackLocationInfo location) {
							generate(root);
							return new PathPackResources(location, root);
						}

						@Override
						public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
							generate(root);
							return new PathPackResources(location, root);
						}
					},
					PackType.CLIENT_RESOURCES,
					new PackSelectionConfig(true, Pack.Position.TOP, false)
			);
			if (pack != null) consumer.accept(pack);
		});
	}

	private static synchronized void generate(Path root) {
		try {
			RunicGlyphs glyphs = loadGlyphs();
			Path directory = root.resolve("assets").resolve(RubinatedNether.MODID).resolve("textures").resolve("cassette_tape");
			Files.createDirectories(directory);
			for (String name : TAPES) {
				JsonObject json = readJson(ASSETS + "runic_tapes/" + name + ".json");
				RunicTapeSpec spec = new RunicTapeSpec(
						name,
						json.get("text").getAsString(),
						json.get("columns").getAsInt(),
						json.get("frames").getAsInt(),
						json.get("frame_time").getAsInt(),
						color(json.get("background").getAsString()),
						color(json.get("foreground").getAsString()),
						json.get("density").getAsFloat()
				);
				long seed = json.has("seed") ? json.get("seed").getAsLong() : RANDOM.nextLong();
				BufferedImage image = RunicTapeGenerator.render(spec, glyphs, seed);
				Path png = directory.resolve(name + ".png");
				ImageIO.write(image, "png", png.toFile());
				Files.writeString(
						directory.resolve(name + ".png.mcmeta"),
						"{\"animation\":{\"frametime\":" + spec.frameTime() + "}}",
						StandardCharsets.UTF_8
				);
			}
		} catch (Exception e) {
			RubinatedNether.LOGGER.warn("Could not generate the runic tapes", e);
		}
	}

	private static RunicGlyphs loadGlyphs() throws IOException {
		JsonObject font = readJson(ASSETS + "font/rubin.json");
		List<String> rows = new ArrayList<>();
		String file = null;
		for (JsonElement element : font.getAsJsonArray("providers")) {
			JsonObject provider = element.getAsJsonObject();
			if (!"bitmap".equals(provider.get("type").getAsString())) continue;
			file = provider.get("file").getAsString();
			JsonArray chars = provider.getAsJsonArray("chars");
			for (JsonElement row : chars) rows.add(row.getAsString());
			break;
		}
		if (file == null) throw new IOException("No bitmap provider in the rune font");
		String path = file.substring(file.indexOf(':') + 1);
		try (InputStream stream = VistaCompat.class.getResourceAsStream(ASSETS + "textures/" + path)) {
			if (stream == null) throw new IOException("Missing rune font texture " + path);
			return RunicGlyphs.fromBitmap(ImageIO.read(stream), rows);
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream stream = VistaCompat.class.getResourceAsStream(resource)) {
			if (stream == null) throw new IOException("Missing resource " + resource);
			try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(reader).getAsJsonObject();
			}
		}
	}

	private static int color(String hex) {
		return Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16);
	}
}
