package corundum.rubinated_nether.misc;

import corundum.rubinated_nether.utils.RubinatedText;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.render.RealmImmunity;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import corundum.rubinated_nether.client.render.RubinatedTextRenderer;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNRarity;
import corundum.rubinated_nether.content.blocks.RunestoneBlock;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.items.Rubination;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.TooltipPosition;
import snownee.jade.api.config.IPluginConfig;

public enum RubinatedNameProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = RubinatedNether.id("rubinated_name");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        ItemStack stack = accessor.getPickedResult();
        if (stack == null || stack.isEmpty()) {
            stack = accessor.getBlock().asItem().getDefaultInstance();
        }
        var state = accessor.getBlockState();
        if (state.getBlock() instanceof WaystoneBlock && state.getValue(WaystoneBlock.NULLED)) {
            Component custom = WaystoneBlock.nameAt(accessor.getLevel(), accessor.getPosition());
            String plain = custom != null ? custom.getString() : state.getBlock().getName().getString();
            MutableComponent nulled = RubinatedTextRenderer.useRubinatedLang() ? RubinatedText.applyRubin(plain) : Component.literal(plain);
            tooltip.replace(JadeIds.CORE_OBJECT_NAME, nulled.withStyle(RNRarity.RUBINATED_NETHER_NULLED.get().getStyleModifier()));
            return;
        }
        if (state.getBlock() instanceof WaystoneBlock && WaystoneNameProvider.showsName(accessor)) {
            return;
        }
        boolean realm = RubinateRealmRenderer.isActive();
        if (realm && state.getBlock() instanceof RunestoneBlock) {
            String runestone = tooltip.getMessage(JadeIds.CORE_OBJECT_NAME);
            if (!runestone.isBlank()) {
                tooltip.replace(JadeIds.CORE_OBJECT_NAME, RubinatedText.applyRubin(runestone)
                        .withStyle(RNRarity.RUBINATED_NETHER_RUBY.get().getStyleModifier()));
            }
            return;
        }
        boolean immune = realm && RealmImmunity.isBlockImmune(state);
        if (realm && !immune) {
            return;
        }
        boolean forced = immune && (state.is(RNBlocks.RUBINATION_ALTAR.get())
                || state.is(RNBlocks.RUBINATE_ESSENCE.get())
                || state.getBlock() instanceof RunestoneBlock);
        boolean charged = state.getBlock() instanceof RunestoneBlock
                && state.getValue(RunestoneBlock.HAS_RUNE) != Rubination.EMPTY;
        if (!forced && !charged && !RubinatedTextRenderer.isRubinated(stack)) {
            return;
        }

        String message = tooltip.getMessage(JadeIds.CORE_OBJECT_NAME);
        if (message.isBlank()) {
            return;
        }

        MutableComponent name = Component.literal(message);
        if (RubinatedTextRenderer.useRubinatedLang() && !stack.has(DataComponents.CUSTOM_NAME)) {
            name = RubinatedTextRenderer.restyleWithEnglishName(name, stack);
        }

        Rarity rarity = charged || forced ? RNRarity.RUBINATED_NETHER_RUBY.get() : stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
        name.withStyle(rarity.getStyleModifier());
        tooltip.replace(JadeIds.CORE_OBJECT_NAME, name);
    }

    @Override
    public IElement getIcon(BlockAccessor accessor, IPluginConfig config, IElement currentIcon) {
        if (accessor.getBlock() instanceof WaystoneBlock && accessor.getBlockState().getValue(WaystoneBlock.NULLED)) {
            return RubinateRealmRenderer.isActive()
                    ? RunestoneIconElement.waystoneAbsence()
                    : IElementHelper.get().item(WaystoneBlock.nulledStack(null));
        }
        if (accessor.getBlock() instanceof WaystoneBlock) {
            Item custom = WaystoneBlock.iconAt(accessor.getLevel(), accessor.getPosition());
            if (custom != null && WaystoneNameProvider.visible(accessor)) {
                return IElementHelper.get().item(WaystoneBlock.displayStackOf(accessor.getBlockState().getValue(WaystoneBlock.RUBINATED), null, custom));
            }
        }
        if (RubinateRealmRenderer.isActive() && accessor.getBlock() instanceof RunestoneBlock) {
            return RunestoneIconElement.runestone();
        }
        if (RubinateRealmRenderer.isActive() && accessor.getBlock() instanceof WaystoneBlock) {
            ItemStack essence = RNBlocks.RUBINATE_ESSENCE.get().asItem().getDefaultInstance();
            essence.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
            return IElementHelper.get().item(essence);
        }
        if (accessor.getBlockState().is(Blocks.END_GATEWAY)) {
            return IElementHelper.get().item(RNItems.END_GATEWAY.get().getDefaultInstance());
        }
        return null;
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return TooltipPosition.HEAD - 90;
    }

    @Override
    public boolean isRequired() {
        return true;
    }
}
