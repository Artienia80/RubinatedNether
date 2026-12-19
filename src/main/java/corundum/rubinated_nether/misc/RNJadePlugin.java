package corundum.rubinated_nether.misc;

import corundum.rubinated_nether.content.blocks.PetrifiedRootsBlock;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.blocks.RedstoneAccumulatorBlock;
import corundum.rubinated_nether.content.blocks.RunestoneBlock;
import corundum.rubinated_nether.content.blocks.entities.RunestoneBlockEntity;
import corundum.rubinated_nether.client.render.RealmImmunity;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class RNJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerItemStorage(RunestoneStorageProvider.INSTANCE, RunestoneBlockEntity.class);
        registration.registerItemStorage(RunestoneStorageProvider.INSTANCE, RunestoneBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.addRayTraceCallback((hit, accessor, original) -> {
            if (accessor instanceof BlockAccessor block && RubinateRealmRenderer.isActive()) {
                BlockState state = block.getBlockState();
                boolean shown = RealmImmunity.isBlockImmune(state)
                        || state.getBlock() instanceof WaystoneBlock
                        || state.getBlock() instanceof RunestoneBlock;
                return shown ? accessor : null;
            }
            return accessor;
        });
        registration.registerBlockComponent(RubinatedNameProvider.INSTANCE, Block.class);
        registration.registerBlockIcon(RubinatedNameProvider.INSTANCE, Block.class);
        registration.registerBlockComponent(WaystoneNameProvider.INSTANCE, WaystoneBlock.class);
        registration.registerBlockComponent(PetrifiedRootsProvider.INSTANCE, PetrifiedRootsBlock.class);
        registration.registerBlockIcon(PetrifiedRootsProvider.INSTANCE, PetrifiedRootsBlock.class);
        registration.registerBlockComponent(RedstoneAccumulatorProvider.INSTANCE, RedstoneAccumulatorBlock.class);
        registration.registerItemStorageClient(RunestoneStorageClientProvider.INSTANCE);
    }
}
