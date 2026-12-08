package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.utils.RNConfig;
import net.irisshaders.iris.api.v0.IrisApi;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

@OnlyIn(Dist.CLIENT)
public final class RealmShaderPackSwitch {
	private static final double MIN_REMAINING_TICKS = 400.0;
	private static final double RESTORE_LEAD_TICKS = 40.0;
	private static boolean disabledByRealm;

	private RealmShaderPackSwitch() {
	}

	public static void tick() {
		if (!ModList.get().isLoaded("iris")) {
			return;
		}
		if (!RNConfig.realmDisableShaderPack) {
			restore();
			return;
		}
		if (!disabledByRealm) {
			if (ShaderHelper.isShaderPackInUse() && RubinateRealmRenderer.isActive() && RubinateRealmRenderer.ticksUntilRealmEnds() > MIN_REMAINING_TICKS) {
				IrisApi.getInstance().getConfig().setShadersEnabledAndApply(false);
				disabledByRealm = true;
			}
			return;
		}
		if (!RubinateRealmRenderer.isActive() || RubinateRealmRenderer.ticksUntilRealmEnds() < RESTORE_LEAD_TICKS) {
			restore();
		}
	}

	public static void restore() {
		if (!disabledByRealm) {
			return;
		}
		disabledByRealm = false;
		IrisApi.getInstance().getConfig().setShadersEnabledAndApply(true);
	}
}
