package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.ChatFormatting;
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

		/** Tooltip line such as "A Journey through Time (2/5)" for one of this process's advancements. */
		public MutableComponent label(ResourceLocation advancementId) {
			return Component.translatable(
					"advancement_process.rubinated_nether.progress",
					Component.translatable(translationKey),
					indexOf(advancementId) + 1,
					members.size()
			).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC);
		}
	}

	private static final Map<ResourceLocation, Process> BY_ADVANCEMENT = new HashMap<>();

	public static final Process PATH = register(frame("path", List.of(
			"blank_slate",
			"stonecutting",
			"baptism",
			"offer_ritual_offering",
			"rubinate_item"
	)));

	public static final Process FATE = register(frame("fate", List.of(
			"rubinous_omen",
			"fighter",
			"reward",
			"rubinate_realm",
			"hyperrubinated_item"
	)));

	public static final Process LEGACY = register(frame("legacy", List.of(
			"craft_pocketwatch",
			"charge_pocketwatch",
			"overcharge_pocketwatch",
			"escape_death",
			"repair_pocketwatch"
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
