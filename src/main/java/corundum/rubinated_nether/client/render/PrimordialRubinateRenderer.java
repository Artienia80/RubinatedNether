package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.entities.PrimordialRubinateBlockEntity;
import corundum.rubinated_nether.utils.RNConfig;
import corundum.rubinated_nether.utils.RNConfig.PrimordialRenderMode;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class PrimordialRubinateRenderer implements BlockEntityRenderer<PrimordialRubinateBlockEntity> {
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
	private static final float PACK_RED = 0.075F;
	private static final float PACK_GREEN = 0.15F;
	private static final float PACK_BLUE = 0.2F;
	private static final float[][] PACK_UV = {{0.0F, 0.0F}, {0.0F, 0.2F}, {0.2F, 0.2F}, {0.2F, 0.0F}};
	private static final BlockPos.MutableBlockPos NEIGHBOR = new BlockPos.MutableBlockPos();

	private static LongOpenHashSet drawnNow = new LongOpenHashSet();
	private static LongOpenHashSet drawnLast = new LongOpenHashSet();

	private static boolean frameValid;
	private static boolean frameRealmActive;
	private static boolean frameCull;
	private static boolean framePack;
	private static RenderType frameType;
	private static double camX;
	private static double camY;
	private static double camZ;

	public PrimordialRubinateRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static PrimordialRenderMode effectiveMode() {
		PrimordialRenderMode mode = RNConfig.primordialRendering;
		if (mode != PrimordialRenderMode.AUTO) return mode;
		return switch (Minecraft.getInstance().options.graphicsMode().get()) {
			case FAST -> PrimordialRenderMode.FAST;
			case FANCY -> PrimordialRenderMode.FANCY;
			default -> PrimordialRenderMode.FAB;
		};
	}

	public static PrimordialRenderMode realmMode() {
		return effectiveMode();
	}

	private static ShaderInstance shaderFor(RenderType type) {
		if (type == RNRenderTypes.PRIMORDIAL_RUBINATE_FAB) return RNRenderTypes.getPrimordialRubinateFabShader();
		if (type == RNRenderTypes.PRIMORDIAL_RUBINATE_FANCY) return RNRenderTypes.getPrimordialRubinateFancyShader();
		if (type == RNRenderTypes.PRIMORDIAL_RUBINATE_FAST) return RNRenderTypes.getPrimordialRubinateFastShader();
		if (type == RNRenderTypes.PRIMORDIAL_NULL_FAB) return RNRenderTypes.getPrimordialNullFabShader();
		if (type == RNRenderTypes.PRIMORDIAL_NULL_FANCY) return RNRenderTypes.getPrimordialNullFancyShader();
		if (type == RNRenderTypes.PRIMORDIAL_NULL_FAST) return RNRenderTypes.getPrimordialNullFastShader();
		return null;
	}

	private static RenderType nullType() {
		return switch (effectiveMode()) {
			case FAST, FALLBACK -> RNRenderTypes.PRIMORDIAL_NULL_FAST;
			case FANCY -> RNRenderTypes.PRIMORDIAL_NULL_FANCY;
			default -> RNRenderTypes.PRIMORDIAL_NULL_FAB;
		};
	}

	public static void updateFrame() {
		Minecraft minecraft = Minecraft.getInstance();
		boolean shaderPack = ShaderHelper.isShaderPackInUse();
		frameRealmActive = RubinateRealmRenderer.isActive();
		frameType = renderType();
		frameCull = !shaderPack;
		framePack = shaderPack;
		Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
		camX = camera.x;
		camY = camera.y;
		camZ = camera.z;
		frameValid = true;

		LongOpenHashSet recycled = drawnLast;
		drawnLast = drawnNow;
		drawnNow = recycled;
		drawnNow.clear();

		float baseTan = (float) Math.tan(Math.toRadians(minecraft.options.fov().get()) * 0.5);
		ShaderInstance fab = RNRenderTypes.getPrimordialRubinateFabShader();
		if (fab != null) fab.safeGetUniform("BaseTan").set(baseTan);
		ShaderInstance fancy = RNRenderTypes.getPrimordialRubinateFancyShader();
		if (fancy != null) fancy.safeGetUniform("BaseTan").set(baseTan);
		ShaderInstance fast = RNRenderTypes.getPrimordialRubinateFastShader();
		if (fast != null) fast.safeGetUniform("BaseTan").set(baseTan);
		for (ShaderInstance shader : new ShaderInstance[]{RNRenderTypes.getPrimordialNullFabShader(),
				RNRenderTypes.getPrimordialNullFancyShader(), RNRenderTypes.getPrimordialNullFastShader()}) {
			if (shader != null) shader.safeGetUniform("BaseTan").set(baseTan);
		}
	}

	@Override
	public int getViewDistance() {
		return 256;
	}

	@Override
	public void render(
			PrimordialRubinateBlockEntity blockEntity,
			float partialTick,
			PoseStack poseStack,
			MultiBufferSource bufferSource,
			int packedLight,
			int packedOverlay
	) {
		if (ShaderHelper.isRenderingShadowPass()) return;
		Level level = blockEntity.getLevel();
		BlockPos pos = blockEntity.getBlockPos();
		boolean realmActive = frameValid ? frameRealmActive : RubinateRealmRenderer.isActive();
		if (realmActive && level != null && level.getBlockEntity(pos) == blockEntity) return;
		if (blockEntity.isRemoved()) return;
		drawnNow.add(pos.asLong());
		Block self = blockEntity.getBlockState().getBlock();

		Matrix4f pose = poseStack.last().pose();
		boolean isNull = blockEntity.getBlockState().is(RNBlocks.PRIMORDIAL_NULL.get()) && !ShaderHelper.isShaderPackInUse();
		VertexConsumer consumer = bufferSource.getBuffer(isNull ? nullType() : frameValid ? frameType : renderType());
		boolean cull = frameValid && frameCull && !cameraInside(pos);
		boolean pack = frameValid ? framePack : ShaderHelper.isShaderPackInUse();
		float progress = pack ? portalProgress() : 0.0F;

		for (int f = 0; f < FACES.length; f++) {
			if (cull && isBackFacing(DIRECTIONS[f], pos)) continue;
			if (level != null && isDrawnNeighbor(level, NEIGHBOR.setWithOffset(pos, DIRECTIONS[f]), self)) {
				continue;
			}
			if (pack) {
				addPackFace(consumer, poseStack.last(), f, LightTexture.FULL_BRIGHT, packedOverlay, progress);
			} else {
				addFace(consumer, pose, f);
			}
		}
	}

	private static boolean isDrawnNeighbor(Level level, BlockPos neighbor, Block self) {
		long key = neighbor.asLong();
		if (drawnNow.contains(key)) return true;
		return drawnLast.contains(key) && level.getBlockState(neighbor).is(self);
	}

	public static void renderScreen(PoseStack poseStack, MultiBufferSource bufferSource, float x0, float y0, float x1, float y1, int overlay) {
		boolean pack = frameValid ? framePack : ShaderHelper.isShaderPackInUse();
		VertexConsumer consumer = bufferSource.getBuffer(frameValid ? frameType : renderType());
		PoseStack.Pose pose = poseStack.last();
		float progress = pack ? portalProgress() : 0.0F;
		float[][] corners = {{x0, y1}, {x1, y1}, {x1, y0}, {x0, y0}};
		for (int i = 0; i < 4; i++) {
			if (pack) {
				consumer.addVertex(pose, corners[i][0], corners[i][1], 0.0F)
						.setColor(PACK_RED, PACK_GREEN, PACK_BLUE, 1.0F)
						.setUv(PACK_UV[i][0] + progress, PACK_UV[i][1] + progress)
						.setOverlay(overlay)
						.setLight(LightTexture.FULL_BRIGHT)
						.setNormal(pose, 0.0F, 0.0F, -1.0F);
			} else {
				consumer.addVertex(pose, corners[i][0], corners[i][1], 0.0F);
			}
		}
	}

	private static boolean cameraInside(BlockPos pos) {
		return camX > pos.getX() && camX < pos.getX() + 1
				&& camY > pos.getY() && camY < pos.getY() + 1
				&& camZ > pos.getZ() && camZ < pos.getZ() + 1;
	}

	private static boolean isBackFacing(Direction direction, BlockPos pos) {
		double cam = direction.getAxis().choose(camX, camY, camZ);
		int min = direction.getAxis().choose(pos.getX(), pos.getY(), pos.getZ());
		return direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? cam <= min + 1 : cam >= min;
	}

	private static RenderType renderType() {
		if (ShaderHelper.isShaderPackInUse()) {
			return packType();
		}
		return modeType();
	}

	private static RenderType packType() {
		return RenderType.entitySolid(TheEndPortalRenderer.END_PORTAL_LOCATION);
	}

	private static float portalProgress() {
		return (Util.getMillis() * 1.0E-5F) % 1.0F;
	}

	private static void addPackFace(VertexConsumer consumer, PoseStack.Pose pose, int face, int light, int overlay, float progress) {
		float[] vertices = FACES[face];
		Direction direction = DIRECTIONS[face];
		float nx = direction.getStepX();
		float ny = direction.getStepY();
		float nz = direction.getStepZ();
		for (int i = 0; i < 4; i++) {
			consumer.addVertex(pose, vertices[i * 3], vertices[i * 3 + 1], vertices[i * 3 + 2])
					.setColor(PACK_RED, PACK_GREEN, PACK_BLUE, 1.0F)
					.setUv(PACK_UV[i][0] + progress, PACK_UV[i][1] + progress)
					.setOverlay(overlay)
					.setLight(light)
					.setNormal(pose, nx, ny, nz);
		}
	}

	private static RenderType modeType() {
		return switch (effectiveMode()) {
			case FAST, FALLBACK -> RNRenderTypes.PRIMORDIAL_RUBINATE_FAST;
			case FANCY -> RNRenderTypes.PRIMORDIAL_RUBINATE_FANCY;
			default -> RNRenderTypes.PRIMORDIAL_RUBINATE_FAB;
		};
	}

	private static void addFace(VertexConsumer consumer, Matrix4f pose, int face) {
		float[] vertices = FACES[face];
		for (int i = 0; i < 12; i += 3) {
			consumer.addVertex(pose, vertices[i], vertices[i + 1], vertices[i + 2]);
		}
	}

	public static void renderInterior(PoseStack poseStack, MultiBufferSource.BufferSource buffers, float[][] quads, Direction[] normals) {
		boolean pack = ShaderHelper.isShaderPackInUse();
		RenderType type = renderType();
		VertexConsumer consumer = buffers.getBuffer(type);
		PoseStack.Pose pose = poseStack.last();
		float progress = pack ? portalProgress() : 0.0F;
		for (int f = 0; f < quads.length; f++) {
			float[] vertices = quads[f];
			for (int i = 0; i < 4; i++) {
				if (pack) {
					consumer.addVertex(pose, vertices[i * 3], vertices[i * 3 + 1], vertices[i * 3 + 2])
							.setColor(PACK_RED, PACK_GREEN, PACK_BLUE, 1.0F)
							.setUv(PACK_UV[i][0] + progress, PACK_UV[i][1] + progress)
							.setOverlay(OverlayTexture.NO_OVERLAY)
							.setLight(LightTexture.FULL_BRIGHT)
							.setNormal(pose, normals[f].getStepX(), normals[f].getStepY(), normals[f].getStepZ());
				} else {
					consumer.addVertex(pose.pose(), vertices[i * 3], vertices[i * 3 + 1], vertices[i * 3 + 2]);
				}
			}
		}
		buffers.endBatch(type);
	}

	public static void renderItem(PoseStack poseStack, MultiBufferSource bufferSource, ItemDisplayContext displayContext, RenderType forced, boolean isNull, int packedLight, int packedOverlay) {
		if (ShaderHelper.isShaderPackInUse() && displayContext != ItemDisplayContext.GUI) {
			VertexConsumer packConsumer = bufferSource.getBuffer(packType());
			float progress = portalProgress();
			for (int f = 0; f < FACES.length; f++) {
				addPackFace(packConsumer, poseStack.last(), f, packedLight, packedOverlay, progress);
			}
			return;
		}
		Matrix4f pose = poseStack.last().pose();
		RenderType type = forced != null ? forced : isNull ? nullType() : modeType();
		VertexConsumer consumer = bufferSource.getBuffer(type);
		for (int f = 0; f < FACES.length; f++) {
			addFace(consumer, pose, f);
		}
		if (forced == null
				&& displayContext == ItemDisplayContext.GUI
				&& bufferSource instanceof MultiBufferSource.BufferSource immediate) {
			ShaderInstance shader = shaderFor(type);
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
