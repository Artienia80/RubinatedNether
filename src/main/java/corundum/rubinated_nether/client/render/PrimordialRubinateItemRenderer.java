package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PrimordialRubinateItemRenderer extends BlockEntityWithoutLevelRenderer {

    public static final PrimordialRubinateItemRenderer INSTANCE = new PrimordialRubinateItemRenderer(false);
    public static final PrimordialRubinateItemRenderer END_GATEWAY_INSTANCE = new PrimordialRubinateItemRenderer(true);

    private final boolean endGateway;

    private PrimordialRubinateItemRenderer(boolean endGateway) {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        this.endGateway = endGateway;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        PrimordialRubinateRenderer.renderItem(poseStack, bufferSource, displayContext,
                this.endGateway ? RenderType.endGateway() : null,
                stack.is(corundum.rubinated_nether.content.RNBlocks.PRIMORDIAL_NULL.get().asItem()), packedLight, packedOverlay);
    }
}
