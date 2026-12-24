package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RNAdvancementProcesses {
	public record Process(ResourceLocation id, String translationKey, List<ResourceLocation> members,
						  ResourceLocation obtainedFrame, ResourceLocation unobtainedFrame, int frameWidth) {
		public Process {
			members = List.copyOf(members);
		}

		/** Zero-based position of an advancement inside this process, or -1. */
		public int indexOf(ResourceLocation advancementId) {
			return members.indexOf(advancementId);
		}

		public MutableComponent label(ResourceLocation advancementId) {
			return Component.translatable(
					"advancement_process.rubinated_nether.progress",
					Component.translatable(translationKey),
					indexOf(advancementId) + 1,
					members.size()
			);
		}
	}

	private static final Map<ResourceLocation, Process> BY_ADVANCEMENT = new HashMap<>();

	public static final Process PATH = register(frame("path", List.of(
			"blank_slate",
			"stonecutting",
			"baptism",
			"offer_ritual_offering",
			"embodiment_of_scarlet_devil",
			"rubinate_item"
	)));

	public static final Process FATE = register(frame("fate", List.of(
			"rubinous_omen",
			"dont_know_when_to_stop",
			"rubinate_realm",
			"here_be_dragons",
			"singularity",
			"reward",
			"hyperrubinated_item",
			"everything_must_come_to_an_end"
	)));

	public static final Process LEGACY = register(frame("legacy", List.of(
			"craft_pocketwatch",
			"charge_pocketwatch",
			"overcharge_pocketwatch",
			"escape_death",
			"adrift_in_the_dirac_sea",
			"repair_pocketwatch"
	)));

	public static final Process VOYAGE = register(frame("voyage", List.of(
			"horizon_not_found",
			"long_overdue_upgrade",
			"bind_1_get_5_free",
			"long_distance_memory",
			"are_we_there_yet",
			"arduous_journey"
	)));

	private static Process frame(String name, List<String> members) {
		return new Process(
				RubinatedNether.id(name),
				"advancement_process.rubinated_nether." + name,
				members.stream().map(RubinatedNether::id).toList(),
				RubinatedNether.id("advancements/pocketwatch/obtained"),
				RubinatedNether.id("advancements/pocketwatch/unobtained"),
				33
		);
	}

	private static Process register(Process process) {
		for (ResourceLocation member : process.members()) {
			BY_ADVANCEMENT.put(member, process);
		}
		return process;
	}

		@Nullable
	public static Process get(ResourceLocation advancementId) {
		return BY_ADVANCEMENT.get(advancementId);
	}

	private RNAdvancementProcesses() {}
}
