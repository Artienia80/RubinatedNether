package corundum.rubinated_nether.compat.vista;

import net.mehvahdjukaar.vista.VistaMod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class VistaClientCompat {
	private VistaClientCompat() {
	}

	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(VistaMod.TV_TILE.get(), RubinatedTvRenderer::new);
	}
}
