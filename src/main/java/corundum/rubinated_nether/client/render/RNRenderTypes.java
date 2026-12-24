package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

public class RNRenderTypes extends RenderType {
	public RNRenderTypes(
			String name,
			VertexFormat format,
			VertexFormat.Mode mode,
			int bufferSize,
			boolean affectsCrumbling,
			boolean sortOnUpload,
			Runnable setupState,
			Runnable clearState
	) {
		super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
	}

	private static ShaderInstance primordialDepthShader;
	private static ShaderInstance primordialFabShader;
	private static ShaderInstance primordialFancyShader;
	private static ShaderInstance primordialFastShader;
	private static VertexBuffer primordialBuffer;

	public static void setPrimordialRubinateDepthShader(ShaderInstance shader) {
		primordialDepthShader = shader;
	}

	public static void setPrimordialRubinateFabShader(ShaderInstance shader) {
		primordialFabShader = shader;
	}

	public static ShaderInstance getPrimordialRubinateFabShader() {
		return primordialFabShader;
	}

	public static void setPrimordialRubinateFancyShader(ShaderInstance shader) {
		primordialFancyShader = shader;
	}

	public static ShaderInstance getPrimordialRubinateFancyShader() {
		return primordialFancyShader;
	}

	public static void setPrimordialRubinateFastShader(ShaderInstance shader) {
		primordialFastShader = shader;
	}

	public static ShaderInstance getPrimordialRubinateFastShader() {
		return primordialFastShader;
	}

	private static final class DepthFirst extends RenderType {
		private final RenderType depthPass;
		private final RenderType colorPass;

		private DepthFirst(String name, RenderType depthPass, RenderType colorPass) {
			super(name, DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, SMALL_BUFFER_SIZE, false, false, () -> {
			}, () -> {
			});
			this.depthPass = depthPass;
			this.colorPass = colorPass;
		}

		@Override
		public void draw(MeshData meshData) {
			if (primordialBuffer == null) {
				primordialBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
			}
			primordialBuffer.bind();
			primordialBuffer.upload(meshData);
			this.depthPass.setupRenderState();
			primordialBuffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
			this.depthPass.clearRenderState();
			this.colorPass.setupRenderState();
			primordialBuffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
			this.colorPass.clearRenderState();
			VertexBuffer.unbind();
		}
	}

	private static final RenderType PRIMORDIAL_DEPTH_PASS = RenderType.create(
			"rubinated_nether:primordial_rubinate_depth",
			DefaultVertexFormat.POSITION,
			VertexFormat.Mode.QUADS,
			SMALL_BUFFER_SIZE,
			false,
			false,
			CompositeState.builder()
					.setShaderState(new ShaderStateShard(() -> primordialDepthShader))
					.setWriteMaskState(DEPTH_WRITE)
					.createCompositeState(false)
	);

	private static RenderType primordialColorPass(String name, java.util.function.Supplier<ShaderInstance> shader) {
		return RenderType.create(
				"rubinated_nether:" + name + "_color",
				DefaultVertexFormat.POSITION,
				VertexFormat.Mode.QUADS,
				SMALL_BUFFER_SIZE,
				false,
				false,
				CompositeState.builder()
						.setShaderState(new ShaderStateShard(shader))
						.setWriteMaskState(COLOR_WRITE)
						.createCompositeState(false)
		);
	}

	public static final RenderType PRIMORDIAL_RUBINATE_FAB = new DepthFirst(
			"rubinated_nether:primordial_rubinate_fab",
			PRIMORDIAL_DEPTH_PASS,
			primordialColorPass("primordial_rubinate_fab", () -> primordialFabShader)
	);

	public static final RenderType PRIMORDIAL_RUBINATE_FANCY = new DepthFirst(
			"rubinated_nether:primordial_rubinate_fancy",
			PRIMORDIAL_DEPTH_PASS,
			primordialColorPass("primordial_rubinate_fancy", () -> primordialFancyShader)
	);

	public static final RenderType PRIMORDIAL_RUBINATE_FAST = new DepthFirst(
			"rubinated_nether:primordial_rubinate_fast",
			PRIMORDIAL_DEPTH_PASS,
			primordialColorPass("primordial_rubinate_fast", () -> primordialFastShader)
	);

	private static ShaderInstance primordialNullFabShader;

	public static void setPrimordialNullFabShader(ShaderInstance shader) {
		primordialNullFabShader = shader;
	}

	public static ShaderInstance getPrimordialNullFabShader() {
		return primordialNullFabShader;
	}

	public static final RenderType PRIMORDIAL_NULL_FAB = new DepthFirst(
			"rubinated_nether:primordial_null_fab",
			PRIMORDIAL_DEPTH_PASS,
			primordialColorPass("primordial_null_fab", () -> primordialNullFabShader)
	);

	private static ShaderInstance primordialNullFancyShader;

	public static void setPrimordialNullFancyShader(ShaderInstance shader) {
		primordialNullFancyShader = shader;
	}

	public static ShaderInstance getPrimordialNullFancyShader() {
		return primordialNullFancyShader;
	}

	public static final RenderType PRIMORDIAL_NULL_FANCY = new DepthFirst(
			"rubinated_nether:primordial_null_fancy",
			PRIMORDIAL_DEPTH_PASS,
			primordialColorPass("primordial_null_fancy", () -> primordialNullFancyShader)
	);

	private static ShaderInstance primordialNullFastShader;

	public static void setPrimordialNullFastShader(ShaderInstance shader) {
		primordialNullFastShader = shader;
	}

	public static ShaderInstance getPrimordialNullFastShader() {
		return primordialNullFastShader;
	}

	public static final RenderType PRIMORDIAL_NULL_FAST = new DepthFirst(
			"rubinated_nether:primordial_null_fast",
			PRIMORDIAL_DEPTH_PASS,
			primordialColorPass("primordial_null_fast", () -> primordialNullFastShader)
	);

	public static final RenderType LASER_BEAM = createRenderType(
			"laser_beam",
			BronzeLaserRenderer.LASER_TEXTURE
	);

	public static final RenderType LASER_BEAM_GRAYSCALE = createRenderType(
			"laser_beam_grayscale",
			BronzeLaserRenderer.LASER_TEXTURE_GREYSCALE
	);

	private static final ResourceLocation RUBINATED_GLINT_ITEM_TEXTURE =
			ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "textures/misc/rubinated_glint_item.png");

	private static final ResourceLocation RUBINATED_GLINT_ENTITY_TEXTURE =
			ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "textures/misc/rubinated_glint_entity.png");

	public static final RenderType RUBINATED_GLINT = RenderType.create(
			"rubinated_nether:rubinated_glint",
			DefaultVertexFormat.POSITION_TEX,
			VertexFormat.Mode.QUADS,
			SMALL_BUFFER_SIZE,
			false,
			false,
			CompositeState.builder()
					.setShaderState(RENDERTYPE_GLINT_SHADER)
					.setTextureState(new TextureStateShard(RUBINATED_GLINT_ITEM_TEXTURE, true, false))
					.setWriteMaskState(COLOR_WRITE)
					.setCullState(NO_CULL)
					.setDepthTestState(EQUAL_DEPTH_TEST)
					.setTransparencyState(GLINT_TRANSPARENCY)
					.setTexturingState(GLINT_TEXTURING)
					.setLayeringState(NO_LAYERING)
					.createCompositeState(false)
	);

	public static final RenderType RUBINATED_ENTITY_GLINT = RenderType.create(
			"rubinated_nether:rubinated_entity_glint",
			DefaultVertexFormat.POSITION_TEX,
			VertexFormat.Mode.QUADS,
			SMALL_BUFFER_SIZE,
			false,
			false,
			CompositeState.builder()
					.setShaderState(RENDERTYPE_ARMOR_ENTITY_GLINT_SHADER)
					.setTextureState(new TextureStateShard(RUBINATED_GLINT_ENTITY_TEXTURE, true, false))
					.setWriteMaskState(COLOR_WRITE)
					.setCullState(NO_CULL)
					.setDepthTestState(EQUAL_DEPTH_TEST)
					.setTransparencyState(GLINT_TRANSPARENCY)
					.setTexturingState(ENTITY_GLINT_TEXTURING)
					.setLayeringState(VIEW_OFFSET_Z_LAYERING)
					.createCompositeState(false)
	);

	public static final RenderType OVERLOAD_GLOW = RenderType.create(
			"rubinated_nether:overload_glow",
			DefaultVertexFormat.NEW_ENTITY,
			VertexFormat.Mode.QUADS,
			1536,
			false,
			true,
			CompositeState.builder()
					.setShaderState(RENDERTYPE_EYES_SHADER)
					.setTextureState(new TextureStateShard(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS, false, false))
					.setTransparencyState(LIGHTNING_TRANSPARENCY)
					.setLayeringState(VIEW_OFFSET_Z_LAYERING)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false)
	);

	private static RenderType createRenderType(String name, ResourceLocation texture) {
		return RenderType.create(
				RubinatedNether.MODID + ":" + name,
				DefaultVertexFormat.BLOCK,
				VertexFormat.Mode.QUADS,
				512,
				false,
				true,
				CompositeState.builder()
						.setShaderState(new ShaderStateShard(GameRenderer::getRendertypeBeaconBeamShader))
						.setTextureState(new TextureStateShard(texture, false, false))
						.setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
						.setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
						.setCullState(RenderStateShard.CULL)
						.setLightmapState(RenderStateShard.NO_LIGHTMAP)
						.setOverlayState(RenderStateShard.NO_OVERLAY)
						.setOutputState(RenderStateShard.MAIN_TARGET)
						.createCompositeState(false)
		);
	}
}