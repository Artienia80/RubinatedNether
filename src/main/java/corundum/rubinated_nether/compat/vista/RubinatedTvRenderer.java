package corundum.rubinated_nether.compat.vista;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.render.PrimordialRubinateRenderer;
import corundum.rubinated_nether.client.render.ShaderHelper;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.client.renderer.TvBlockEntityRenderer;
import net.mehvahdjukaar.vista.client.video_source.IVideoSource;
import net.mehvahdjukaar.vista.common.tv.TVBlock;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class RubinatedTvRenderer implements BlockEntityRenderer<TVBlockEntity> {
	private static final float RUBINATE_Z = -0.512F;
	private static final float SCANLINE_Z = -0.516F;
	private static final int SCANLINE_ALPHA = 110;

	private static ResourceLocation scanlineTexture;

	private final TvBlockEntityRenderer delegate;

	public RubinatedTvRenderer(BlockEntityRendererProvider.Context context) {
		this.delegate = new TvBlockEntityRenderer(context);
	}

	@Override
	public int getViewDistance() {
		return this.delegate.getViewDistance();
	}

	@Override
	public boolean shouldRenderOffScreen(TVBlockEntity blockEntity) {
		return this.delegate.shouldRenderOffScreen(blockEntity);
	}

	@Override
	public AABB getRenderBoundingBox(TVBlockEntity blockEntity) {
		return this.delegate.getRenderBoundingBox(blockEntity);
	}

	@Override
	public void render(TVBlockEntity tv, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
		this.delegate.render(tv, partialTick, poseStack, buffer, light, overlay);

		if (ShaderHelper.isRenderingShadowPass()) return;
		if (!VistaRunicCassette.isHyperrubinated(tv.getDisplayedItem())) return;
		if (!tv.isPowered() || !tv.isScreenOn(partialTick)) return;
		if (tv.getVideoSource() == IVideoSource.NO_ENERGY) return;

		Direction dir = tv.getBlockState().getValue(TVBlock.FACING);
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		Vec3 normal = new Vec3(dir.step());
		if (camera.subtract(tv.getBlockPos().getCenter()).dot(normal) <= 0.5) return;

		Vec2i screenSize = tv.getScreenPixelSize();
		Vec2 center = tv.getScreenBlockCenter();
		float w = screenSize.x() / 32.0F;
		float h = screenSize.y() / 32.0F;

		poseStack.pushPose();
		poseStack.translate(0.5, 0.5, 0.5);
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - dir.toYRot()));
		poseStack.translate(-center.x, center.y, 0.0);

		poseStack.pushPose();
		poseStack.translate(0.0, 0.0, RUBINATE_Z);
		PrimordialRubinateRenderer.renderScreen(poseStack, buffer, -w, -h, w, h, overlay);
		poseStack.popPose();

		poseStack.pushPose();
		poseStack.translate(0.0, 0.0, SCANLINE_Z);
		renderScanlines(poseStack, buffer, w, h, screenSize.y());
		poseStack.popPose();

		poseStack.popPose();
	}

	private static void renderScanlines(PoseStack poseStack, MultiBufferSource buffer, float w, float h, int pixelHeight) {
		float flicker = 0.75F + 0.25F * (float) Math.sin(Util.getMillis() / 90.0);
		VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(scanlines()));
		PoseStack.Pose pose = poseStack.last();
		float[][] corners = {{-w, h, 1, 0}, {w, h, 0, 0}, {w, -h, 0, pixelHeight}, {-w, -h, 1, pixelHeight}};
		for (float[] corner : corners) {
			consumer.addVertex(pose, corner[0], corner[1], 0.0F)
					.setColor(1.0F, 1.0F, 1.0F, flicker)
					.setUv(corner[2], corner[3])
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightTexture.FULL_BRIGHT)
					.setNormal(pose, 0.0F, 0.0F, -1.0F);
		}
	}

	private static ResourceLocation scanlines() {
		if (scanlineTexture == null) {
			NativeImage image = new NativeImage(1, 2, false);
			image.setPixelRGBA(0, 0, 0x00000000);
			image.setPixelRGBA(0, 1, SCANLINE_ALPHA << 24);
			DynamicTexture texture = new DynamicTexture(image);
			scanlineTexture = ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "dynamic/tv_scanlines");
			Minecraft.getInstance().getTextureManager().register(scanlineTexture, texture);
		}
		return scanlineTexture;
	}
}
