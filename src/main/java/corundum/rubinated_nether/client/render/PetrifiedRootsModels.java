package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.Map;

@EventBusSubscriber(modid = RubinatedNether.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PetrifiedRootsModels {
    private PetrifiedRootsModels() {
    }

    @SubscribeEvent
    public static void modifyBaking(ModelEvent.ModifyBakingResult event) {
        PetrifiedRootsModel.clearMasks();
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (BlockState state : RNBlocks.PETRIFIED_ROOTS.get().getStateDefinition().getPossibleStates()) {
            ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = models.get(key);
            if (original != null) {
                models.put(key, new PetrifiedRootsModel(original));
            }
        }
    }
}
