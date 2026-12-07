package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.BloodBlossomBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class BloodBlossomGrowthHandler {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onLivingDeath(LivingDeathEvent event) {
		if (event.getEntity().level() instanceof ServerLevel level) {
			BloodBlossomBlock.onDeathNear(level, event.getEntity().blockPosition(), event.getSource().getEntity() instanceof ServerPlayer killer ? killer : null);
		}
	}
}
