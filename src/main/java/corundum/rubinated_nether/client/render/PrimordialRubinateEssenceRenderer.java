package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import corundum.rubinated_nether.content.blocks.entities.PrimordialRubinateEssenceBlockEntity;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class PrimordialRubinateEssenceRenderer implements BlockEntityRenderer<PrimordialRubinateEssenceBlockEntity> {
	// Quads (all counter-clockwise from outside, so back-face culling can stay on).
	private static final float[][] FACES = {
			{0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1},
			{0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0, 0},
			{1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1},
			{0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0},
			{0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1},
			{0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0}
	};
	// Direction each entry of FACES points to (same order).
	private static final Direction[] DIRECTIONS = {
			Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST, Direction.DOWN, Direction.UP
	};

	private static final float GUI_PIX = 0.006F;

	public PrimordialRubinateEssenceRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static boolean useFastRendering() {
		return switch (RNConfig.primordialEssenceRendering) {
			case FAST -> true;
			case FANCY -> false;
			default -> Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST;
		};
	}

	public static void updateFrame() {
		ShaderInstance shader = RNRenderTypes.getPrimordialRubinateEssenceShader();
		if (shader == null) return;
		double fov = Minecraft.getInstance().options.fov().get();
		shader.safeGetUniform("BaseTan").set((float) Math.tan(Math.toRadians(fov) * 0.5));
	}

	@Override
	public int getViewDistance() {
		return 256;
	}

	@Override
	public void render(
			PrimordialRubinateEssenceBlockEntity blockEntity,
			float partialTick,
			PoseStack poseStack,
			MultiBufferSource bufferSource,
			int packedLight,
			int packedOverlay
	) {
		if (RubinateRealmRenderer.isWorldBlockEntityHidden(blockEntity)) return;
		Level level = blockEntity.getLevel();
		BlockPos pos = blockEntity.getBlockPos();
		Block self = blockEntity.getBlockState().getBlock();
		BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();

		Matrix4f pose = poseStack.last().pose();
		VertexConsumer consumer = bufferSource.getBuffer(renderType());

		for (int f = 0; f < FACES.length; f++) {
			// Faces shared with another essence block are never visible: don't shade them.
			if (level != null && level.getBlockState(neighbor.setWithOffset(pos, DIRECTIONS[f])).is(self)) {
				continue;
			}
			addFace(consumer, pose, f);
		}
	}

	private static RenderType renderType() {
		if (ShaderHelper.isShaderPackInUse()) {
			return RenderType.endPortal();
		}
		if (useFastRendering()) {
			return RNRenderTypes.PRIMORDIAL_RUBINATE_ESSENCE_GATEWAY;
		}
		return RNRenderTypes.PRIMORDIAL_RUBINATE_ESSENCE;
	}

	private static void addFace(VertexConsumer consumer, Matrix4f pose, int face) {
		float[] vertices = FACES[face];
		for (int i = 0; i < 12; i += 3) {
			consumer.addVertex(pose, vertices[i], vertices[i + 1], vertices[i + 2]);
		}
	}

	public static void renderItem(PoseStack poseStack, MultiBufferSource bufferSource, ItemDisplayContext displayContext, RenderType forced) {
		Matrix4f pose = poseStack.last().pose();
		RenderType type = forced != null ? forced : renderType();
		VertexConsumer consumer = bufferSource.getBuffer(type);
		for (int f = 0; f < FACES.length; f++) {
			addFace(consumer, pose, f);
		}
		if (forced == null
				&& displayContext == ItemDisplayContext.GUI
				&& type == RNRenderTypes.PRIMORDIAL_RUBINATE_ESSENCE
				&& bufferSource instanceof MultiBufferSource.BufferSource immediate) {
			ShaderInstance shader = RNRenderTypes.getPrimordialRubinateEssenceShader();
			if (shader != null) {
				Vector3f center = pose.transformPosition(0.5F, 0.5F, 0.5F, new Vector3f());
				shader.safeGetUniform("ViewCenter").set(center.x, center.y, center.z);
				shader.safeGetUniform("PixOverride").set(GUI_PIX);
				immediate.endBatch(type);
				shader.safeGetUniform("ViewCenter").set(0.0F, 0.0F, 0.0F);
				shader.safeGetUniform("PixOverride").set(0.0F);
			}
		}
	}
}
