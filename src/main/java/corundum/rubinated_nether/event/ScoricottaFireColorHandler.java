package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.ScoricottaFireBlock;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.DyeColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class ScoricottaFireColorHandler {
	@SubscribeEvent
	public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register(
				(state, level, pos, tintIndex) -> {
					DyeColor color = level == null || pos == null ? null : ScoricottaFireBlock.colorBelow(level, pos);
					return color == null ? -1 : FastColor.ARGB32.opaque(color.getTextureDiffuseColor());
				},
				RNBlocks.SCORICOTTA_FIRE.get()
		);
	}
}
