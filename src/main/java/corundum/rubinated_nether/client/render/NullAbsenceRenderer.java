package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.entities.NullAbsenceBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

public class NullAbsenceRenderer implements BlockEntityRenderer<NullAbsenceBlockEntity> {
	static final ResourceLocation SPRITE = RubinatedNether.id("block/null_absence");

	public NullAbsenceRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(NullAbsenceBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		if (RubinateRealmRenderer.altarItemDrawnByRealm(blockEntity.getBlockPos())) return;
		RubinateEssenceRenderer.draw(poseStack, bufferSource, blockEntity.getBlockPos(), 0.0, blockEntity.getBlockState(), 0L);
	}

	@Override
	public AABB getRenderBoundingBox(NullAbsenceBlockEntity blockEntity) {
		return new AABB(blockEntity.getBlockPos());
	}
}
