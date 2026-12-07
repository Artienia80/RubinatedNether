package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RubinousOmen;
import corundum.rubinated_nether.content.blocks.entities.RubinateEssenceBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

public class RubinateEssenceRenderer implements BlockEntityRenderer<RubinateEssenceBlockEntity> {
	static final ResourceLocation SPRITE = RubinatedNether.id("block/rubinate_essence");
	static final float HALF_WIDTH = 16.0F / 32.0F;

	public RubinateEssenceRenderer(BlockEntityRendererProvider.Context context) {
	}

	public static boolean seesEssence() {
		Player player = Minecraft.getInstance().player;
		return player != null && RubinousOmen.hasOmen(player);
	}

	@Override
	public void render(RubinateEssenceBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		if (!seesEssence()) return;
		if (RubinateRealmRenderer.altarItemDrawnByRealm(blockEntity.getBlockPos())) return;
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		BlockPos pos = blockEntity.getBlockPos();
		float yaw = (float) Math.atan2(camera.x - (pos.getX() + 0.5), camera.z - (pos.getZ() + 0.5));
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(SPRITE);
		VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
		poseStack.pushPose();
		poseStack.translate(0.5, 0.0, 0.5);
		poseStack.mulPose(Axis.YP.rotation(yaw));
		PoseStack.Pose pose = poseStack.last();
		int light = LightTexture.FULL_BRIGHT;
		vertex(consumer, pose, -HALF_WIDTH, 0.0F, sprite.getU0(), sprite.getV1(), light);
		vertex(consumer, pose, HALF_WIDTH, 0.0F, sprite.getU1(), sprite.getV1(), light);
		vertex(consumer, pose, HALF_WIDTH, 1.0F, sprite.getU1(), sprite.getV0(), light);
		vertex(consumer, pose, -HALF_WIDTH, 1.0F, sprite.getU0(), sprite.getV0(), light);
		poseStack.popPose();
	}

	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox(RubinateEssenceBlockEntity blockEntity) {
		return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos());
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
		consumer.addVertex(pose, x, y, 0.0F)
				.setColor(-1)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0.0F, 0.0F, 1.0F);
	}
}
