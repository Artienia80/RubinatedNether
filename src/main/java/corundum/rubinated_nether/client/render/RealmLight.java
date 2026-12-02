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
	private static final float[] MULTIPLY = {0.85F, 0.25F, 0.30F};
	private static final float[] ADD = {0.09F, 0.0F, 0.015F};
	private static final float KEPT_DEPTH = 0.99999F;

	private RealmLight() {
	}

	public static boolean active() {
		return RubinateRealmRenderer.isActive() && ShaderHelper.usePostPass();
	}

	public static int apply(int light) {
		return active() ? DARK : light;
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

	private static void quad(float[] color) {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		builder.addVertex(-1.0F, -1.0F, KEPT_DEPTH).setColor(color[0], color[1], color[2], 1.0F);
		builder.addVertex(1.0F, -1.0F, KEPT_DEPTH).setColor(color[0], color[1], color[2], 1.0F);
		builder.addVertex(1.0F, 1.0F, KEPT_DEPTH).setColor(color[0], color[1], color[2], 1.0F);
		builder.addVertex(-1.0F, 1.0F, KEPT_DEPTH).setColor(color[0], color[1], color[2], 1.0F);
		BufferUploader.drawWithShader(builder.buildOrThrow());
	}
}
