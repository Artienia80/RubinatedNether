package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PrimordialRubinateItemRenderer extends BlockEntityWithoutLevelRenderer {

    public static final PrimordialRubinateItemRenderer INSTANCE = new PrimordialRubinateItemRenderer();

    private PrimordialRubinateItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        PrimordialRubinateEssenceRenderer.renderItem(poseStack, bufferSource);
    }
}
