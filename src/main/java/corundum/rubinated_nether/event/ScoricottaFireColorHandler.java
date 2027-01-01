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
	private static final float CORE_DYE = 0.5F;

	public static int flameColor(DyeColor color) {
		return FastColor.ARGB32.opaque(color.getTextureDiffuseColor());
	}

	public static int coreColor(DyeColor color) {
		return FastColor.ARGB32.lerp(CORE_DYE, -1, flameColor(color));
	}

	@SubscribeEvent
	public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register(
				(state, level, pos, tintIndex) -> {
					DyeColor color = level == null || pos == null ? null : ScoricottaFireBlock.colorBelow(level, pos);
					if (color == null) {
						return -1;
					}
					return tintIndex == 1 ? coreColor(color) : flameColor(color);
				},
				RNBlocks.SCORICOTTA_FIRE.get()
		);
	}
}
