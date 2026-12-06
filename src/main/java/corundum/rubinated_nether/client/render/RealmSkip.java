package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.utils.RNConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class RealmSkip {
	private RealmSkip() {
	}

	public static boolean world() {
		return RNConfig.realmSkipWorldDrawing && !ShaderHelper.isShaderPackInUse() && RubinateRealmRenderer.isActive();
	}
}
