package corundum.rubinated_nether.misc;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.PetrifiedRootsBlock;
import corundum.rubinated_nether.content.blocks.entities.PetrifiedRootsBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.TooltipPosition;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

public enum PetrifiedRootsProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = RubinatedNether.id("petrified_roots");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        if (!state.getValue(PetrifiedRootsBlock.FILLED) || !(accessor.getBlockEntity() instanceof PetrifiedRootsBlockEntity roots)) {
            return;
        }
        BlockState contained = roots.getContained();
        if (contained.isAir()) {
            return;
        }
        Component name = state.getValue(PetrifiedRootsBlock.STRIPPED)
                ? contained.getBlock().getName()
                : Component.translatable("block.rubinated_nether.petrified_roots.rooted", contained.getBlock().getName());
        tooltip.replace(JadeIds.CORE_OBJECT_NAME, name);
    }

    @Override
    public IElement getIcon(BlockAccessor accessor, IPluginConfig config, IElement currentIcon) {
        if (!accessor.getBlockState().getValue(PetrifiedRootsBlock.FILLED) || !(accessor.getBlockEntity() instanceof PetrifiedRootsBlockEntity roots)) {
            return null;
        }
        BlockState contained = roots.getContained();
        if (contained.isAir()) {
            return null;
        }
        return IElementHelper.get().item(new ItemStack(contained.getBlock()));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return TooltipPosition.HEAD - 80;
    }
}
