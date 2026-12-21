package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.RubinateEssenceBlock;
import corundum.rubinated_nether.content.blocks.entities.RubinateEssenceBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

public class RubinateEssenceRenderer implements BlockEntityRenderer<RubinateEssenceBlockEntity> {
	static final ResourceLocation SPRITE = RubinatedNether.id("block/rubinate_essence");
	static final float HALF_WIDTH = 16.0F / 32.0F;

	public RubinateEssenceRenderer(BlockEntityRendererProvider.Context context) {
	}

	record Frame(float u0, float v0, float u1, float v1) {
	}

	static Frame frame(BlockState state, long gameTime) {
		if (state.is(RNBlocks.NULL_ABSENCE.get())) {
			TextureAtlasSprite absence = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(NullAbsenceRenderer.SPRITE);
			return new Frame(absence.getU0(), absence.getV0(), absence.getU1(), absence.getV1());
		}
		RubinateEssenceBlock.Kind kind = state.hasProperty(RubinateEssenceBlock.KIND) ? state.getValue(RubinateEssenceBlock.KIND) : RubinateEssenceBlock.Kind.FLAME;
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(kind.sprite());
		if (!kind.isStrip()) {
			return new Frame(sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
		}
		float height = (sprite.getV1() - sprite.getV0()) / kind.strip();
		float top = sprite.getV0() + height * kind.frameAt(gameTime);
		return new Frame(sprite.getU0(), top, sprite.getU1(), top + height);
	}

	public static boolean seesEssenceAt(RubinationAltarBlockEntity altar) {
		Player player = Minecraft.getInstance().player;
		return player != null && altar.ownsEssence(player.getUUID());
	}

	@Override
	public void render(RubinateEssenceBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		if (RubinateRealmRenderer.altarItemDrawnByRealm(blockEntity.getBlockPos())) return;
		draw(poseStack, bufferSource, blockEntity.getBlockPos(), 0.0, blockEntity.getBlockState(), blockEntity.getLevel() == null ? 0L : blockEntity.getLevel().getGameTime());
	}

	public static void draw(PoseStack poseStack, MultiBufferSource bufferSource, BlockPos pos, double yOffset, BlockState state, long gameTime) {
		drawFrame(poseStack, bufferSource, pos, yOffset, frame(state, gameTime));
	}

	static void drawFrame(PoseStack poseStack, MultiBufferSource bufferSource, BlockPos pos, double yOffset, Frame frame) {
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		float yaw = (float) Math.atan2(camera.x - (pos.getX() + 0.5), camera.z - (pos.getZ() + 0.5));
		VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
		poseStack.pushPose();
		poseStack.translate(0.5, yOffset, 0.5);
		poseStack.mulPose(Axis.YP.rotation(yaw));
		PoseStack.Pose pose = poseStack.last();
		int light = LightTexture.FULL_BRIGHT;
		vertex(consumer, pose, -HALF_WIDTH, 0.0F, frame.u0(), frame.v1(), light);
		vertex(consumer, pose, HALF_WIDTH, 0.0F, frame.u1(), frame.v1(), light);
		vertex(consumer, pose, HALF_WIDTH, 1.0F, frame.u1(), frame.v0(), light);
		vertex(consumer, pose, -HALF_WIDTH, 1.0F, frame.u0(), frame.v0(), light);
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
