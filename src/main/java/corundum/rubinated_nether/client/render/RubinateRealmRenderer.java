package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class RubinateRealmRenderer {
	private static final float RADIUS = 10.0F;
	private static final int MAX_ALTARS = 4;
	private static final float STAGE_B_START = 0.6F;
	private static final float OCCUPANCY_START = 0.01F;
	private static final float OCCUPANCY_STAGE_A_END = 0.05F;
	private static final double ESCALATION_EXPONENT = 2.6;
	private static final double FILL_EXPONENT = 3.0;

	private record Event(BlockPos altar, ResourceKey<Level> dimension, long start, int duration) {
	}

	private static final List<Event> ACTIVE = new ArrayList<>();
	private static ShaderInstance shader;
	private static TextureTarget depthCopy;

	private RubinateRealmRenderer() {
	}

	public static void setShader(ShaderInstance instance) {
		shader = instance;
	}

	public static void handle(RubinateRealmPayload payload) {
		ACTIVE.removeIf(event -> event.altar.equals(payload.altar()) && event.dimension.equals(payload.dimension()));
		if (!payload.isCancel()) {
			ACTIVE.add(new Event(payload.altar(), payload.dimension(), payload.startTime(), payload.duration()));
		} else if (ACTIVE.isEmpty()) {
			releaseTarget();
		}
	}

	public static void clear() {
		ACTIVE.clear();
		releaseTarget();
	}

	private static void releaseTarget() {
		if (depthCopy != null) {
			depthCopy.destroyBuffers();
			depthCopy = null;
		}
	}

	public static void render(RenderLevelStageEvent event) {
		if (ACTIVE.isEmpty() || shader == null) return;

		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			clear();
			return;
		}
		if (ShaderHelper.isShaderPackInUse()) return;

		double now = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		ResourceKey<Level> dimension = level.dimension();
		Event primary = null;
		List<BlockPos> altars = new ArrayList<>();

		Iterator<Event> iterator = ACTIVE.iterator();
		while (iterator.hasNext()) {
			Event active = iterator.next();
			if ((now - active.start) / active.duration >= 1.0) {
				iterator.remove();
				continue;
			}
			if (!active.dimension.equals(dimension)) continue;
			if (primary == null) primary = active;
			if (altars.size() < MAX_ALTARS) altars.add(active.altar);
		}
		if (ACTIVE.isEmpty()) {
			releaseTarget();
		}
		if (primary == null) return;

		float progress = (float) Mth.clamp((now - primary.start) / primary.duration, 0.0, 1.0);
		float occupancy;
		float fill = 0.0F;
		if (progress < STAGE_B_START) {
			occupancy = Mth.lerp(progress / STAGE_B_START, OCCUPANCY_START, OCCUPANCY_STAGE_A_END);
		} else {
			double u = (progress - STAGE_B_START) / (1.0F - STAGE_B_START);
			occupancy = (float) (OCCUPANCY_STAGE_A_END + (1.0 - OCCUPANCY_STAGE_A_END) * Math.pow(u, ESCALATION_EXPONENT));
			fill = (float) Math.pow(u, FILL_EXPONENT);
		}

		RenderTarget main = mc.getMainRenderTarget();
		if (depthCopy == null) {
			depthCopy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
			if (main.isStencilEnabled()) {
				depthCopy.enableStencil();
			}
		} else if (depthCopy.width != main.width || depthCopy.height != main.height) {
			depthCopy.resize(main.width, main.height, Minecraft.ON_OSX);
		}
		depthCopy.copyDepthFrom(main);
		main.bindWrite(true);

		Matrix4f invProj = new Matrix4f(event.getProjectionMatrix()).invert();
		Matrix4f invView = new Matrix4f(event.getModelViewMatrix()).invert();
		Vec3 camera = event.getCamera().getPosition();

		shader.setSampler("DepthSampler", depthCopy.getDepthTextureId());
		shader.safeGetUniform("InvProjMat").set(invProj);
		shader.safeGetUniform("InvViewMat").set(invView);
		shader.safeGetUniform("Params").set(occupancy, fill, RADIUS, 0.0F);
		for (int i = 0; i < MAX_ALTARS; i++) {
			String name = "Altar" + i;
			if (i < altars.size()) {
				BlockPos altar = altars.get(i);
				shader.safeGetUniform(name).set(
						(float) (altar.getX() + 0.5 - camera.x),
						(float) (altar.getY() - camera.y),
						(float) (altar.getZ() + 0.5 - camera.z),
						1.0F
				);
			} else {
				shader.safeGetUniform(name).set(0.0F, 0.0F, 0.0F, 0.0F);
			}
		}

		RenderSystem.disableCull();
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.setShader(() -> shader);

		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		builder.addVertex(-1.0F, -1.0F, 0.0F);
		builder.addVertex(1.0F, -1.0F, 0.0F);
		builder.addVertex(1.0F, 1.0F, 0.0F);
		builder.addVertex(-1.0F, 1.0F, 0.0F);
		BufferUploader.drawWithShader(builder.buildOrThrow());

		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.enableCull();
	}
}
