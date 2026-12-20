package corundum.rubinated_nether.misc;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.items.SextantItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.TooltipPosition;
import snownee.jade.api.config.IPluginConfig;

public enum WaystoneNameProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = RubinatedNether.id("waystone_name");

    public static boolean visible(BlockAccessor accessor) {
        if (!RubinateRealmRenderer.isActive()) {
            return true;
        }
        Player player = accessor.getPlayer();
        return player != null && SextantItem.knows(player, GlobalPos.of(accessor.getLevel().dimension(), accessor.getPosition()));
    }

    public static boolean showsName(BlockAccessor accessor) {
        return WaystoneBlock.nameAt(accessor.getLevel(), accessor.getPosition()) != null && visible(accessor);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        Component name = WaystoneBlock.nameAt(accessor.getLevel(), accessor.getPosition());
        if (name == null || !visible(accessor)) {
            return;
        }
        tooltip.replace(JadeIds.CORE_OBJECT_NAME, Component.empty().append(name).withStyle(ChatFormatting.ITALIC));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return TooltipPosition.HEAD - 95;
    }

    @Override
    public boolean isRequired() {
        return true;
    }
}
