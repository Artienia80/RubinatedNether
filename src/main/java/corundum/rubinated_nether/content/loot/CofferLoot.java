package corundum.rubinated_nether.content.loot;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNRarity;
import corundum.rubinated_nether.content.items.Rubination;
import net.minecraft.Util;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public final class CofferLoot extends SimpleJsonResourceReloadListener {
	private static volatile Map<ResourceLocation, JsonObject> tables = Map.of();

	private CofferLoot() {
		super(new Gson(), "coffer_loot");
	}

	@SubscribeEvent
	public static void addReloadListener(AddReloadListenerEvent event) {
		event.addListener(new CofferLoot());
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
		Map<ResourceLocation, JsonObject> loaded = new HashMap<>();
		files.forEach((id, json) -> {
			if (json.isJsonObject()) {
				loaded.put(id, json.getAsJsonObject());
			}
		});
		tables = Map.copyOf(loaded);
	}

	public static Optional<JsonObject> get(ResourceLocation id) {
		return Optional.ofNullable(tables.get(id));
	}

	public static void fill(JsonObject table, NonNullList<ItemStack> items, ToIntFunction<ItemStack> limit, LootContext context) {
		List<ItemStack> loot = new ArrayList<>();
		Map<String, String> variables = variables(table, Map.of(), context.getRandom());
		for (JsonElement element : GsonHelper.getAsJsonArray(table, "steps")) {
			JsonObject step = element.getAsJsonObject();
			try {
				run(step, variables, loot, context);
			} catch (RuntimeException exception) {
				RubinatedNether.LOGGER.error("Invalid coffer loot step {}", step, exception);
			}
		}
		place(items, loot, limit, context.getRandom());
	}

	private static void run(JsonObject step, Map<String, String> outer, List<ItemStack> loot, LootContext context) {
		RandomSource random = context.getRandom();
		Map<String, String> variables = variables(step, outer, random);
		switch (GsonHelper.getAsString(step, "type")) {
			case "pool" -> roll(step, step.get("pool"), variables, loot, context);
			case "pick" -> {
				List<JsonObject> choices = objects(step, "choices");
				Util.shuffle(choices, random);
				JsonArray picks = GsonHelper.getAsJsonArray(step, "picks");
				for (int index = 0; index < Math.min(picks.size(), choices.size()); index++) {
					JsonObject choice = choices.get(index);
					if (random.nextFloat() < picks.get(index).getAsFloat() * GsonHelper.getAsFloat(choice, "chance", 1.0F)) {
						roll(step, choice.get("pool"), variables(choice, variables, random), loot, context);
					}
				}
			}
			case "at_least" -> atLeast(step, variables, loot, context);
			default -> throw new IllegalArgumentException("Unknown step type");
		}
	}

	private static void atLeast(JsonObject step, Map<String, String> variables, List<ItemStack> loot, LootContext context) {
		RandomSource random = context.getRandom();
		List<JsonObject> hits = new ArrayList<>();
		List<JsonObject> misses = new ArrayList<>();
		for (JsonObject choice : objects(step, "choices")) {
			(random.nextFloat() < GsonHelper.getAsFloat(choice, "chance") ? hits : misses).add(choice);
		}
		boolean weighted = GsonHelper.getAsBoolean(step, "weighted_fill", false);
		while (hits.size() < GsonHelper.getAsInt(step, "minimum") && !misses.isEmpty()) {
			hits.add(take(misses, weighted, random));
		}
		Util.shuffle(hits, random);

		if (step.has("require_one_of")) {
			List<String> required = new ArrayList<>();
			step.getAsJsonArray("require_one_of").forEach(id -> required.add(id.getAsString()));
			JsonObject first = null;
			for (String id : required) {
				first = first != null ? first : find(hits, id);
			}
			if (first == null) {
				first = find(misses, required.getFirst());
			}
			if (first != null) {
				hits.remove(first);
				hits.addFirst(first);
			}
		}

		for (JsonObject choice : hits) {
			JsonElement pool = choice.get("pool");
			if (choice.has("pool_if")) {
				JsonObject override = choice.getAsJsonObject("pool_if");
				if (find(hits, GsonHelper.getAsString(override, "present")) != null) {
					pool = override.get("pool");
				}
			}
			roll(step, pool, variables(choice, variables, random), loot, context);
		}
	}

	private static JsonObject take(List<JsonObject> choices, boolean weighted, RandomSource random) {
		if (!weighted) {
			return choices.remove(random.nextInt(choices.size()));
		}
		float total = 0.0F;
		for (JsonObject choice : choices) {
			total += GsonHelper.getAsFloat(choice, "chance");
		}
		float roll = random.nextFloat() * total;
		for (int index = 0; index < choices.size(); index++) {
			roll -= GsonHelper.getAsFloat(choices.get(index), "chance");
			if (roll < 0.0F) {
				return choices.remove(index);
			}
		}
		return choices.removeLast();
	}

	private static JsonObject find(List<JsonObject> choices, String id) {
		for (JsonObject choice : choices) {
			if (id.equals(GsonHelper.getAsString(choice, "id", ""))) {
				return choice;
			}
		}
		return null;
	}

	private static List<JsonObject> objects(JsonObject parent, String name) {
		List<JsonObject> objects = new ArrayList<>();
		GsonHelper.getAsJsonArray(parent, name).forEach(element -> objects.add(element.getAsJsonObject()));
		return objects;
	}

	private static Map<String, String> variables(JsonObject owner, Map<String, String> outer, RandomSource random) {
		if (!owner.has("variables")) {
			return outer;
		}
		Map<String, String> variables = new HashMap<>(outer);
		for (Map.Entry<String, JsonElement> entry : owner.getAsJsonObject("variables").entrySet()) {
			JsonObject variable = entry.getValue().getAsJsonObject();
			String excluded = variables.get(GsonHelper.getAsString(variable, "exclude", ""));
			String suffix = GsonHelper.getAsString(variable, "if_item", "");
			List<String> values = new ArrayList<>();
			for (JsonElement element : GsonHelper.getAsJsonArray(variable, "from")) {
				String value = element.getAsString();
				if (!value.equals(excluded) && (suffix.isEmpty() || BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(value + suffix)))) {
					values.add(value);
				}
			}
			if (!values.isEmpty()) {
				variables.put(entry.getKey(), values.get(random.nextInt(values.size())));
			}
		}
		return variables;
	}

	private static JsonElement substitute(JsonElement element, Map<String, String> variables) {
		if (element.isJsonObject()) {
			JsonObject copy = new JsonObject();
			element.getAsJsonObject().entrySet().forEach(entry -> copy.add(entry.getKey(), substitute(entry.getValue(), variables)));
			return copy;
		}
		if (element.isJsonArray()) {
			JsonArray copy = new JsonArray();
			element.getAsJsonArray().forEach(child -> copy.add(substitute(child, variables)));
			return copy;
		}
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			return element;
		}
		String text = element.getAsString();
		for (Map.Entry<String, String> variable : variables.entrySet()) {
			String value = variable.getValue();
			text = text.replace("${" + variable.getKey() + "}", value)
					.replace("${" + variable.getKey() + ".path}", value.substring(value.indexOf(':') + 1));
		}
		return new JsonPrimitive(text);
	}

	private static void roll(JsonObject step, JsonElement json, Map<String, String> variables, List<ItemStack> loot, LootContext context) {
		RegistryAccess registries = context.getLevel().registryAccess();
		LootPool pool = LootPool.CODEC
				.parse(registries.createSerializationContext(JsonOps.INSTANCE), substitute(json, variables))
				.getOrThrow();
		pool.addRandomItems(stack -> {
			if (step.has("rubinate")) {
				rubinate(stack, step.getAsJsonObject("rubinate"), registries, context.getRandom());
			}
			loot.add(stack);
		}, context);
	}

	private static void rubinate(ItemStack stack, JsonObject settings, RegistryAccess registries, RandomSource random) {
		if (random.nextFloat() >= GsonHelper.getAsFloat(settings, "chance")) {
			return;
		}
		List<List<EnchantmentInstance>> options = new ArrayList<>();
		for (JsonElement name : GsonHelper.getAsJsonArray(settings, "rubinations")) {
			Rubination rubination = Rubination.byNameOrEmpty(name.getAsString());
			if (rubination == Rubination.EMPTY || !stack.is(rubination.getItemTag())) {
				continue;
			}
			List<EnchantmentInstance> enchantments = rubination.getEnchantments(registries).stream().filter(Objects::nonNull).toList();
			if (!enchantments.isEmpty()) {
				options.add(enchantments);
			}
		}
		if (options.isEmpty()) {
			return;
		}
		for (EnchantmentInstance enchantment : options.get(random.nextInt(options.size()))) {
			stack.enchant(enchantment.enchantment, enchantment.level);
		}
		stack.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
	}

	private static void place(NonNullList<ItemStack> items, List<ItemStack> loot, ToIntFunction<ItemStack> limit, RandomSource random) {
		List<Integer> slots = new ArrayList<>();
		for (int slot = 0; slot < items.size(); slot++) {
			if (items.get(slot).isEmpty()) {
				slots.add(slot);
			}
		}
		Util.shuffle(slots, random);

		for (ItemStack stack : loot) {
			if (stack.isEmpty() || slots.isEmpty()) {
				continue;
			}
			stack.setCount(Math.min(stack.getCount(), limit.applyAsInt(stack)));
			items.set(slots.removeLast(), stack);
		}
	}
}
