package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Better Advancements draws its own advancement screen, where the vanilla widget mixin does not apply. It lets
 * other mods add extra parent lines by listening to its AdvancementDrawConnectionsEvent; this does that for
 * RNAdvancementLinks.extraParents. The event class is looked up by name and used by reflection, so Rubinated
 * Nether needs no compile-time dependency on Better Advancements and nothing happens when it is not installed.
 */
@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RNBetterAdvancementsCompat {
	private static final String MOD_ID = "betteradvancements";
	private static final String EVENT_CLASS = "betteradvancements.neoforge.api.event.AdvancementDrawConnectionsEvent";

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event) {
		if (!ModList.get().isLoaded(MOD_ID)) return;
		try {
			Class<?> eventClass = Class.forName(EVENT_CLASS);
			listen(eventClass, eventClass.getMethod("getAdvancement"), eventClass.getMethod("getExtraConnections"));
			RubinatedNether.LOGGER.info("Better Advancements found: extra advancement parent lines enabled");
		} catch (ReflectiveOperationException | LinkageError e) {
			RubinatedNether.LOGGER.warn("Could not hook into Better Advancements, extra advancement parent lines are unavailable there", e);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T extends Event> void listen(Class<?> eventClass, Method getAdvancement, Method getExtraConnections) {
		NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, (Class<T>) eventClass,
				event -> addExtraParents(event, getAdvancement, getExtraConnections));
	}

	@SuppressWarnings("unchecked")
	private static void addExtraParents(Object event, Method getAdvancement, Method getExtraConnections) {
		try {
			AdvancementNode node = (AdvancementNode) getAdvancement.invoke(event);
			List<ResourceLocation> parents = RNAdvancementLinks.extraParents(node.holder().id());
			if (parents.isEmpty()) return;

			List<AdvancementHolder> connections = (List<AdvancementHolder>) getExtraConnections.invoke(event);
			AdvancementNode root = node;
			while (root.parent() != null) root = root.parent();
			for (ResourceLocation id : parents) {
				AdvancementNode parent = find(root, id);
				if (parent != null && !connections.contains(parent.holder())) {
					connections.add(parent.holder());
				}
			}
		} catch (ReflectiveOperationException e) {
			// Better Advancements changed its API: skip the extra lines rather than breaking its screen
		}
	}

	private static AdvancementNode find(AdvancementNode node, ResourceLocation id) {
		if (node.holder().id().equals(id)) return node;
		for (AdvancementNode child : node.children()) {
			AdvancementNode found = find(child, id);
			if (found != null) return found;
		}
		return null;
	}

	private RNBetterAdvancementsCompat() {}
}
