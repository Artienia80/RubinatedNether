package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.entities.NullAbsenceBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;

public class NullAbsenceRenderer implements BlockEntityRenderer<NullAbsenceBlockEntity> {
	static final ResourceLocation SPRITE = RubinatedNether.id("block/null_absence");

	public NullAbsenceRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(NullAbsenceBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(SPRITE);
		RubinateEssenceRenderer.Frame frame = new RubinateEssenceRenderer.Frame(sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
		RubinateEssenceRenderer.drawFrame(poseStack, bufferSource, blockEntity.getBlockPos(), 0.0, frame);
	}

	@Override
	public AABB getRenderBoundingBox(NullAbsenceBlockEntity blockEntity) {
		return new AABB(blockEntity.getBlockPos());
	}
}
