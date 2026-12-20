package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmGaugeText {
    private static final ResourceLocation WORLD_TEMP_LAYER = ResourceLocation.fromNamespaceAndPath("cold_sweat", "world_temp");
    private static boolean scrambling;

    private RealmGaugeText() {
    }

    public static boolean scrambling() {
        return scrambling;
    }

    @SubscribeEvent
    public static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        scrambling = WORLD_TEMP_LAYER.equals(event.getName()) && RealmUiState.active();
    }

    @SubscribeEvent
    public static void onLayerPost(RenderGuiLayerEvent.Post event) {
        if (WORLD_TEMP_LAYER.equals(event.getName())) {
            scrambling = false;
        }
    }
}
