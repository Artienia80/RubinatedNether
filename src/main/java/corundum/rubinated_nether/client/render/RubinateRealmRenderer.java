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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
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
	private static final float CHAOS_TICKS = 100.0F;
	private static final float CHAOS_SURGE = 4.0F;
	private static final double SLOW_TICK_INTERVAL = 60.0;
	private static final double FAST_TICK_INTERVAL = 5.0;
	private static final double FINISHED_THRESHOLD = 0.9;

	private static final class Event {
		private final BlockPos altar;
		private final ResourceKey<Level> dimension;
		private final long start;
		private final int duration;
		private double nextTickAt;
		private boolean tock;

		private Event(BlockPos altar, ResourceKey<Level> dimension, long start, int duration) {
			this.altar = altar;
			this.dimension = dimension;
			this.start = start;
			this.duration = duration;
		}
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
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		Iterator<Event> removal = ACTIVE.iterator();
		while (removal.hasNext()) {
			Event existing = removal.next();
			if (!existing.altar.equals(payload.altar()) || !existing.dimension.equals(payload.dimension())) continue;
			removal.remove();
			if (payload.isCancel() && level != null && existing.dimension.equals(level.dimension())
					&& (level.getGameTime() - existing.start) / (double) existing.duration >= FINISHED_THRESHOLD) {
				playShatter(level.random);
			}
		}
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

	public static void tick() {
		if (ACTIVE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			clear();
			return;
		}
		long gameTime = level.getGameTime();
		ResourceKey<Level> dimension = level.dimension();
		RandomSource random = level.random;

		Iterator<Event> iterator = ACTIVE.iterator();
		while (iterator.hasNext()) {
			Event active = iterator.next();
			double elapsed = gameTime - active.start;
			if (elapsed >= active.duration) {
				iterator.remove();
				if (active.dimension.equals(dimension)) {
					playShatter(random);
				}
				continue;
			}
			if (!active.dimension.equals(dimension) || elapsed < 0.0) continue;

			double chaosStart = active.duration - CHAOS_TICKS;
			if (elapsed >= active.nextTickAt) {
				double interval = tickInterval(elapsed, active.duration, chaosStart);
				playTick(active.tock);
				active.tock = !active.tock;
				active.nextTickAt += interval;
				if (active.nextTickAt <= elapsed) {
					active.nextTickAt = elapsed + interval;
				}
			}
			if (elapsed >= chaosStart) {
				float chaos = Mth.clamp((float) (elapsed - chaosStart) / CHAOS_TICKS, 0.0F, 1.0F);
				playChaos(chaos, random);
			}
		}
		if (ACTIVE.isEmpty()) {
			releaseTarget();
		}
	}

	private static double tickInterval(double elapsed, int duration, double chaosStart) {
		double phaseTwoStart = duration * STAGE_B_START;
		if (elapsed < phaseTwoStart) return SLOW_TICK_INTERVAL;
		if (elapsed >= chaosStart) return FAST_TICK_INTERVAL;
		double u = (elapsed - phaseTwoStart) / (chaosStart - phaseTwoStart);
		return SLOW_TICK_INTERVAL * Math.pow(FAST_TICK_INTERVAL / SLOW_TICK_INTERVAL, u);
	}

	private static void playUi(SoundEvent sound, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
	}

	private static void playTick(boolean tock) {
		playUi(SoundEvents.COMPARATOR_CLICK, tock ? 1.15F : 1.5F, 0.9F);
		playUi(SoundEvents.STONE_BUTTON_CLICK_ON, tock ? 1.6F : 2.0F, 0.35F);
	}

	private static void playChaos(float chaos, RandomSource random) {
		float volume = 0.25F + 0.6F * chaos;
		int bursts = random.nextFloat() < 0.35F + 0.5F * chaos ? 1 + random.nextInt(2) : 0;
		for (int i = 0; i < bursts; i++) {
			float pitch = 0.5F + random.nextFloat() * 1.6F;
			switch (random.nextInt(6)) {
				case 0 -> playUi(SoundEvents.COMPARATOR_CLICK, pitch, volume);
				case 1 -> playUi(SoundEvents.AMETHYST_BLOCK_CHIME, pitch, volume);
				case 2 -> playUi(SoundEvents.ENCHANTMENT_TABLE_USE, pitch, volume * 0.8F);
				case 3 -> playUi(SoundEvents.GLASS_BREAK, 1.2F + random.nextFloat() * 0.8F, volume * 0.5F);
				case 4 -> playUi(SoundEvents.EXPERIENCE_ORB_PICKUP, pitch, volume * 0.6F);
				default -> playUi(SoundEvents.STONE_BUTTON_CLICK_ON, pitch + 0.4F, volume);
			}
		}
	}

	private static void playShatter(RandomSource random) {
		playUi(SoundEvents.GLASS_BREAK, 1.0F, 1.0F);
		playUi(SoundEvents.GLASS_BREAK, 1.35F, 0.8F);
		playUi(SoundEvents.GLASS_BREAK, 0.75F, 0.8F);
		playUi(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4F + random.nextFloat() * 0.3F, 0.9F);
		playUi(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F, 0.7F);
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

		float remaining = (float) (primary.start + primary.duration - now);
		float chaos = Mth.clamp(1.0F - remaining / CHAOS_TICKS, 0.0F, 1.0F);
		float surge = Mth.clamp(chaos * CHAOS_SURGE, 0.0F, 1.0F);
		occupancy = Mth.lerp(surge, occupancy, 1.0F);
		fill = Mth.lerp(surge, fill, 1.0F);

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
		shader.safeGetUniform("Chaos").set(chaos);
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
