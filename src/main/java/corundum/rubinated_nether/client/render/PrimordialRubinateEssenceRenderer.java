package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import corundum.rubinated_nether.content.blocks.entities.PrimordialRubinateEssenceBlockEntity;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.joml.Matrix4f;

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

	public PrimordialRubinateEssenceRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static boolean useFastRendering() {
		return switch (RNConfig.primordialEssenceRendering) {
			case FAST -> true;
			case FANCY -> false;
			default -> Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST;
		};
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
		if (RubinateRealmRenderer.isActive()) return;
		Level level = blockEntity.getLevel();
		BlockPos pos = blockEntity.getBlockPos();
		Block self = blockEntity.getBlockState().getBlock();
		BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();

		Matrix4f pose = poseStack.last().pose();
		RenderType type;
		if (ShaderHelper.isShaderPackInUse()) {
			type = RenderType.endPortal();
		} else if (useFastRendering()) {
			type = RNRenderTypes.PRIMORDIAL_RUBINATE_ESSENCE_GATEWAY;
		} else {
			type = RNRenderTypes.PRIMORDIAL_RUBINATE_ESSENCE;
		}
		VertexConsumer consumer = bufferSource.getBuffer(type);

		for (int f = 0; f < FACES.length; f++) {
			// Faces shared with another essence block are never visible: don't shade them.
			if (level != null && level.getBlockState(neighbor.setWithOffset(pos, DIRECTIONS[f])).is(self)) {
				continue;
			}
			float[] face = FACES[f];
			for (int i = 0; i < 12; i += 3) {
				consumer.addVertex(pose, face[i], face[i + 1], face[i + 2]);
			}
		}
	}
}
