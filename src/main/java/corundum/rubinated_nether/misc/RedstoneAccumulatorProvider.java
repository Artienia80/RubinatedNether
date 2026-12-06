package corundum.rubinated_nether.misc;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.RedstoneAccumulatorBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum RedstoneAccumulatorProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = RubinatedNether.id("redstone_accumulator");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        if (!(state.getBlock() instanceof RedstoneAccumulatorBlock)) {
            return;
        }
        RedstoneAccumulatorBlock.Mode mode = state.getValue(RedstoneAccumulatorBlock.MODE);
        tooltip.add(Component.translatable(
                "jade.rubinated_nether.accumulator.mode",
                Component.translatable("jade.rubinated_nether.accumulator.mode." + mode.getSerializedName())
        ));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
