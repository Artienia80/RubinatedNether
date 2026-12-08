package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.content.blocks.SoulMuscariBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** A soul-starved entity that dies on (or near) soul ground leaves a Soul Muscari behind. */
@EventBusSubscriber(modid = RubinatedNether.MODID)
public class SoulMuscariGrowthHandler {
	// LOWEST + not receiving cancelled events: totems and other death-savers run first, so a saved entity grows nothing
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onLivingDeath(LivingDeathEvent event) {
		LivingEntity entity = event.getEntity();
		if (!(entity.level() instanceof ServerLevel level) || !entity.hasEffect(RNEffects.SOUL_STARVED)) {
			return;
		}
		SoulMuscariBlock.tryGrowNear(level, entity.blockPosition());
	}
}
