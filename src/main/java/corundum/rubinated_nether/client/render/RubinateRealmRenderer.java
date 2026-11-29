package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.content.blocks.RunestoneBlock;
import corundum.rubinated_nether.content.blocks.entities.RunestoneBlockEntity;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public final class RubinateRealmRenderer {
	private static final float RADIUS = 25.0F;
	private static final float OCCLUSION_RADIUS = 25.0F;
	private static final int MAX_ALTARS = 4;
	private static final int RUNESTONE_MATRICES = 4;
	private static final int MAX_RUNESTONES = RUNESTONE_MATRICES * 4;
	private static final int RUNESTONE_SCAN_INTERVAL = 10;
	private static final int RUNESTONE_SCAN_MARGIN = 16;
	private static final float STAGE_B_START = 0.6F;
	private static final float OCCUPANCY_START = 0.01F;
	private static final float OCCUPANCY_STAGE_A_END = 0.05F;
	private static final double ESCALATION_EXPONENT = 2.6;
	private static final double FILL_EXPONENT = 3.0;

	private record Event(BlockPos altar, ResourceKey<Level> dimension, long start, int duration) {
	}

	private static final List<Event> ACTIVE = new ArrayList<>();
	private static final List<BlockPos> RUNESTONES = new ArrayList<>();
	private static ShaderInstance shader;
	private static TextureTarget depthCopy;
	private static TextureTarget depthBefore;
	private static long lastRunestoneScan = -1L;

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
		RUNESTONES.clear();
		lastRunestoneScan = -1L;
		releaseTarget();
	}

	private static void refreshRunestones(ClientLevel level, Vec3 camera) {
		long tick = level.getGameTime();
		if (lastRunestoneScan >= 0L && tick >= lastRunestoneScan && tick - lastRunestoneScan < RUNESTONE_SCAN_INTERVAL) return;
		lastRunestoneScan = tick;
		RUNESTONES.clear();

		int reach = (int) Math.ceil(OCCLUSION_RADIUS) + RUNESTONE_SCAN_MARGIN;
		double reachSq = (double) reach * reach;
		int minChunkX = Mth.floor(camera.x - reach) >> 4;
		int maxChunkX = Mth.floor(camera.x + reach) >> 4;
		int minChunkZ = Mth.floor(camera.z - reach) >> 4;
		int maxChunkZ = Mth.floor(camera.z + reach) >> 4;
		for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
			for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
				if (!(level.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					if (!(blockEntity instanceof RunestoneBlockEntity)) continue;
					BlockState state = blockEntity.getBlockState();
					if (state.hasProperty(RunestoneBlock.HALF) && state.getValue(RunestoneBlock.HALF) != DoubleBlockHalf.LOWER) continue;
					BlockPos pos = blockEntity.getBlockPos();
					if (pos.distToCenterSqr(camera) <= reachSq) {
						RUNESTONES.add(pos);
					}
				}
			}
		}
	}

	private static void uploadRunestones(Vec3 camera) {
		List<BlockPos> nearby = new ArrayList<>(RUNESTONES);
		if (nearby.size() > MAX_RUNESTONES) {
			nearby.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(camera)));
		}
		float[][] data = new float[RUNESTONE_MATRICES][16];
		int count = Math.min(nearby.size(), MAX_RUNESTONES);
		for (int i = 0; i < count; i++) {
			BlockPos pos = nearby.get(i);
			float[] matrix = data[i / 4];
			int offset = (i % 4) * 4;
			matrix[offset] = (float) (pos.getX() + 0.5 - camera.x);
			matrix[offset + 1] = (float) (pos.getY() - camera.y);
			matrix[offset + 2] = (float) (pos.getZ() + 0.5 - camera.z);
			matrix[offset + 3] = 1.0F;
		}
		for (int i = 0; i < RUNESTONE_MATRICES; i++) {
			shader.safeGetUniform("Runes" + i).set(new Matrix4f().set(data[i]));
		}
	}

	private static void releaseTarget() {
		if (depthCopy != null) {
			depthCopy.destroyBuffers();
			depthCopy = null;
		}
		if (depthBefore != null) {
			depthBefore.destroyBuffers();
			depthBefore = null;
		}
	}

	private static TextureTarget syncTarget(TextureTarget target, RenderTarget main) {
		if (target == null) {
			target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
			if (main.isStencilEnabled()) {
				target.enableStencil();
			}
		} else if (target.width != main.width || target.height != main.height) {
			target.resize(main.width, main.height, Minecraft.ON_OSX);
		}
		return target;
	}

	public static void render(RenderLevelStageEvent event) {
		RenderLevelStageEvent.Stage stage = event.getStage();
		if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
			draw(event, false);
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
			snapshotDepth();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
			draw(event, true);
		}
	}

	private static void snapshotDepth() {
		if (ACTIVE.isEmpty() || shader == null || ShaderHelper.isShaderPackInUse()) return;
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		depthBefore = syncTarget(depthBefore, main);
		depthBefore.copyDepthFrom(main);
		main.bindWrite(true);
	}

	private static void draw(RenderLevelStageEvent event, boolean translucentPass) {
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
		if (translucentPass && depthBefore == null) return;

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
		depthCopy = syncTarget(depthCopy, main);
		depthCopy.copyDepthFrom(main);
		main.bindWrite(true);

		Matrix4f invProj = new Matrix4f(event.getProjectionMatrix()).invert();
		Matrix4f invView = new Matrix4f(event.getModelViewMatrix()).invert();
		Vec3 camera = event.getCamera().getPosition();

		shader.setSampler("DepthSampler", depthCopy.getDepthTextureId());
		shader.setSampler("DepthBefore", (translucentPass ? depthBefore : depthCopy).getDepthTextureId());
		shader.safeGetUniform("Pass").set(translucentPass ? 1.0F : 0.0F);
		shader.safeGetUniform("InvProjMat").set(invProj);
		shader.safeGetUniform("InvViewMat").set(invView);
		shader.safeGetUniform("Params").set(occupancy, fill, RADIUS, OCCLUSION_RADIUS);
		refreshRunestones(level, camera);
		uploadRunestones(camera);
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
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_ALWAYS);
		RenderSystem.depthMask(true);
		RenderSystem.setShader(() -> shader);

		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		builder.addVertex(-1.0F, -1.0F, 0.0F);
		builder.addVertex(1.0F, -1.0F, 0.0F);
		builder.addVertex(1.0F, 1.0F, 0.0F);
		builder.addVertex(-1.0F, 1.0F, 0.0F);
		BufferUploader.drawWithShader(builder.buildOrThrow());

		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.enableCull();
	}
}
