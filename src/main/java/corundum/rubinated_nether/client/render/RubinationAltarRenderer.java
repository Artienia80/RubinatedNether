package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class RubinationAltarRenderer implements BlockEntityRenderer<RubinationAltarBlockEntity> {
	private final ItemRenderer itemRenderer;

	public RubinationAltarRenderer(BlockEntityRendererProvider.Context context) {
		this.itemRenderer = context.getItemRenderer();
	}

	@Override
	public void render(
			RubinationAltarBlockEntity blockEntity,
			float partialTick,
			PoseStack poseStack,
			MultiBufferSource bufferSource,
			int packedLight,
			int packedOverlay
	) {
		Level level = blockEntity.getLevel();
		if (level == null) return;
		if (RubinateEssenceRenderer.seesEssenceAt(blockEntity) && !RubinateRealmRenderer.altarItemDrawnByRealm(blockEntity.getBlockPos().above())) {
			RubinateEssenceRenderer.draw(poseStack, bufferSource, blockEntity.getBlockPos(), 1.0, RNBlocks.RUBINATE_ESSENCE.get().defaultBlockState(), level.getGameTime());
		}
		ItemStack stack = blockEntity.getRitualItem();
		if (stack.isEmpty()) return;
		if (RubinateRealmRenderer.altarItemDrawnByRealm(blockEntity.getBlockPos())) return;

		float age = level.getGameTime() + partialTick;
		float bob = Mth.sin(age / 10.0F) * 0.1F + 0.1F;
		int light = RealmLight.apply(LevelRenderer.getLightColor(level, blockEntity.getBlockPos().above()));

		poseStack.pushPose();
		poseStack.translate(0.5, 1.3 + bob, 0.5);
		poseStack.mulPose(Axis.YP.rotation(age / 20.0F));
		poseStack.scale(1.25F, 1.25F, 1.25F);
		this.itemRenderer.renderStatic(
				stack,
				ItemDisplayContext.GROUND,
				light,
				OverlayTexture.NO_OVERLAY,
				poseStack,
				bufferSource,
				level,
				(int) blockEntity.getBlockPos().asLong()
		);
		poseStack.popPose();
	}
}
