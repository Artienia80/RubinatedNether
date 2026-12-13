package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.utils.RubyLensHelper;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class HeadRangeView {
	private HeadRangeView() {
	}

	public static boolean visible() {
		return RubyLensHelper.isWearing(Minecraft.getInstance().player);
	}
}
