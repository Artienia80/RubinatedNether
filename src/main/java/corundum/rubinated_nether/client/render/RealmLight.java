package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

@OnlyIn(Dist.CLIENT)
public final class RealmLight {
	public static final int DARK = LightTexture.pack(0, 0);
	public static final int HAND = LightTexture.pack(9, 0);
	public static final float[] ITEM_TINT = {1.0F, 0.9F, 0.92F};
	private static final float[] MULTIPLY = {0.97F, 0.88F, 0.9F};
	private static final float[] ADD = {0.012F, 0.0F, 0.002F};
	private static final float[] BLACK = {0.0F, 0.0F, 0.0F};
	private static final float HAND_DEPTH = 0.8F;
	private static int lastOpen = -1;
	private static final float KEPT_DEPTH = 0.99999F;

	private RealmLight() {
	}

	public static boolean active() {
		return RubinateRealmRenderer.isActive() && ShaderHelper.usePostPass();
	}

	public static int apply(int light) {
		return active() ? DARK : light;
	}

	public static int applyEntity(net.minecraft.world.entity.Entity entity, int light) {
		boolean own = entity == net.minecraft.client.Minecraft.getInstance().player;
		if (active()) return own ? HAND : DARK;
		if (own && RubinateRealmRenderer.isActive()) return openLight(entity, light);
		return light;
	}

	private static int openLight(net.minecraft.world.entity.Entity entity, int light) {
		net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
		if (level == null) return light;
		net.minecraft.core.BlockPos eye = net.minecraft.core.BlockPos.containing(entity.getEyePosition());
		if (level.getBlockState(eye).isSolidRender(level, eye) && lastOpen >= 0) return lastOpen;
		int block = LightTexture.block(light);
		int sky = LightTexture.sky(light);
		net.minecraft.core.BlockPos.MutableBlockPos probe = new net.minecraft.core.BlockPos.MutableBlockPos();
		for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
			int sample = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, probe.setWithOffset(eye, direction));
			block = Math.max(block, LightTexture.block(sample));
			sky = Math.max(sky, LightTexture.sky(sample));
		}
		lastOpen = LightTexture.pack(Math.max(block, LightTexture.block(HAND)), sky);
		return lastOpen;
	}

	public static void drawAmbient() {
		Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorting savedSorting = RenderSystem.getVertexSorting();
		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		modelView.identity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableCull();
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_GREATER);
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
		quad(MULTIPLY);
		RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
		quad(ADD);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
		modelView.popMatrix();
		RenderSystem.applyModelViewMatrix();
	}

	public static void drawBlackout() {
		Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorting savedSorting = RenderSystem.getVertexSorting();
		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		modelView.identity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableCull();
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_LESS);
		RenderSystem.depthMask(false);
		quad(BLACK, HAND_DEPTH);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
		modelView.popMatrix();
		RenderSystem.applyModelViewMatrix();
	}

	private static void quad(float[] color) {
		quad(color, KEPT_DEPTH);
	}

	private static void quad(float[] color, float depth) {
		float z = depth * 2.0F - 1.0F;
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		builder.addVertex(-1.0F, -1.0F, z).setColor(color[0], color[1], color[2], 1.0F);
		builder.addVertex(1.0F, -1.0F, z).setColor(color[0], color[1], color[2], 1.0F);
		builder.addVertex(1.0F, 1.0F, z).setColor(color[0], color[1], color[2], 1.0F);
		builder.addVertex(-1.0F, 1.0F, z).setColor(color[0], color[1], color[2], 1.0F);
		BufferUploader.drawWithShader(builder.buildOrThrow());
	}
}
