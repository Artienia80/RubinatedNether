package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNSoundEvents;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import corundum.rubinated_nether.content.blocks.RunestoneBlock;
import corundum.rubinated_nether.content.blocks.RubinateEssenceBlock;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.event.PocketwatchSavePayload;
import corundum.rubinated_nether.content.blocks.entities.RunestoneBlockEntity;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.world.inventory.InventoryMenu;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmField;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import corundum.rubinated_nether.utils.RealmNull;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import corundum.rubinated_nether.event.RealmPathClient;
import corundum.rubinated_nether.utils.RealmPath;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import java.nio.FloatBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RubinateRealmRenderer {
	private static final float RADIUS = 25.0F;
	private static final float OCCLUSION_RADIUS = 25.0F;
	private static final int MAX_ALTARS = 4;
	private static final int RUNESTONE_SCAN_INTERVAL = 10;
	private static final int RUNESTONE_SCAN_MARGIN = 16;
	private static final int MAX_IMMUNE_BLOCKS = 4096;
	private static final float STAGE_B_START = 0.6F;
	private static final float HOLD_PROGRESS = 0.5F;
	private static final float OCCUPANCY_START = 0.01F;
	private static final float OCCUPANCY_FULL_AT = 0.9F;
	private static final double FILL_EXPONENT = 3.0;
	private static final float CHAOS_TICKS = 100.0F;
	private static final double SLOW_TICK_INTERVAL = 60.0;
	private static final double FAST_TICK_INTERVAL = 5.0;
	private static final float TAIL_TICKS = 30.0F;
	private static final int RUNE_BREAKS = 5;
	private static final int BREAKS = 8;
	private static final float BREAK_SPACING = 3.75F;
	private static final int TOTAL_LAYERS = 32;
	private static final double FINISHED_THRESHOLD = 0.9;
	private static final int FORCED_MIN_BLOCK_LIGHT = 12;
	private static final int SCAN_CHUNKS_PER_FRAME = 6;
	private static final int INITIAL_SCAN_CHUNKS_PER_FRAME = 64;
	private static final int IDLE_SCAN_MULTIPLIER = 4;
	private static final float FAR_DEPTH_SCALE = 0.99999F;
	private static final int MODE_POCKETWATCH = 3;
	private static final int POCKETWATCH_BREAKS = 3;
	private static final float POCKETWATCH_BREAK_SPACING = 8.0F;

	private static final class Event {
		private final BlockPos altar;
		private final ResourceKey<Level> dimension;
		private final long start;
		private final int duration;
		private final int mode;
		private final float fixedProgress;
		private double nextTickAt;
		private double nextChaosAt;
		private double rampOrigin;
		private boolean started;
		private int breaks;
		private boolean tock;
		private float startProgress;
		private float[] revealFrozen;
		private boolean intro;
		private boolean silent;

		private Event(BlockPos altar, ResourceKey<Level> dimension, long start, int duration, int mode, float fixedProgress) {
			this.altar = altar;
			this.dimension = dimension;
			this.start = start;
			this.duration = duration;
			this.mode = mode;
			this.fixedProgress = fixedProgress;
		}
	}

	private static final float MENU_FOV = 1.4835298F;
	private static final List<Event> ACTIVE = new ArrayList<>();
	private static boolean menuRealm;
	private static long menuWallNanos;
	private static TextureTarget menuDepth;
	private static int activeVersion;
	private static int cachedActiveVersion = -1;
	private static ClientLevel cachedActiveLevel;
	private static double cachedActiveNow = Double.NaN;
	private static boolean cachedActive;
	private static int scanVersion;
	private static List<Forced> forcedCache;
	private static ClientLevel forcedCacheLevel;
	private static double forcedCacheNow = Double.NaN;
	private static int forcedCacheScan = -1;
	private static final List<BlockPos> forcedCacheAltars = new ArrayList<>();
	private static final int GRID_X = 64;
	private static final int GRID_Y = 36;
	private static VertexBuffer realmGrid;
	private static VertexBuffer realmFlat;
	private static VertexBuffer forcedBuffer;
	private static List<Forced> forcedMeshEntries;
	private static BakedModel forcedMeshModels;
	private static BlockPos forcedMeshOrigin = BlockPos.ZERO;
	private static boolean forcedMeshHasData;
	private static VertexBuffer forcedBoxBuffer;
	private static boolean forcedBoxHasData;
	private static List<Forced> forcedBoxEntries;
	private static BlockPos forcedBoxOrigin = BlockPos.ZERO;
	private static final List<BlockPos> RUNESTONES = new ArrayList<>();
	private static final List<BlockPos> WAYSTONES = new ArrayList<>();
	private static final List<BlockPos> WAYSTONE_PENDING = new ArrayList<>();
	private static final List<BlockPos> IMMUNE_BLOCKS = new ArrayList<>();
	private static final List<BlockPos> IMMUNE_PENDING = new ArrayList<>();
	private static final Reference2IntOpenHashMap<BlockState> IMMUNE_STATES = new Reference2IntOpenHashMap<>();
	private static ShaderInstance shader;
	private static ShaderInstance fabShader;
	private static ShaderInstance fancyShader;
	private static ShaderInstance fastShader;
	private static ShaderInstance fallbackShader;
	private static ShaderInstance upscaleShader;
	private static TextureTarget realmLow;
	private static TextureTarget depthCopy;
	private static TextureTarget depthBefore;
	private static TextureTarget depthTerrain;
	private static TextureTarget depthLate;
	private static final RealmCellData CELLS = new RealmCellData();
	private static int cellTexId = -1;
	private static int cellTexW;
	private static int cellTexH;
	private static FloatBuffer cellUpload;
	private static int cellGeneration = -1;
	private static float cellTime = Float.NaN;
	private static final float CELL_TICKS_PER_DAY = 24000.0F;
	private static final float CELL_REFRESH_TICKS = 0.5F;
	private static float cellProgress = Float.NaN;
	private static float cellCulled = Float.NaN;
	private static float cellOccupancy = Float.NaN;
	private static float cellFill = Float.NaN;
	private static final Matrix4f POST_PROJECTION = new Matrix4f();
	private static final Matrix4f POST_MODEL_VIEW = new Matrix4f();
	private static Vec3 postCamera = Vec3.ZERO;
	private static float postPartial;
	private static boolean postValid;
	private static TextureTarget colorCopy;
	private static boolean colorCopyValid;
	private static long lastRunestoneScan = -1L;
	private static boolean muteApplied;
	private static int ownSounds;
	private static boolean warmed;
	private static boolean hasScanned;
	private static int scanIndex = -1;
	private static final List<ChunkPos> SCAN_QUEUE = new ArrayList<>();
	private static final List<BlockPos> SCAN_PENDING = new ArrayList<>();
	private static final Matrix4f INV_PROJ = new Matrix4f();
	private static final Matrix4f INV_VIEW = new Matrix4f();
	private static final List<BlockPos> DRAW_ALTARS = new ArrayList<>();
	private static final Map<BlockState, CachedQuads> QUAD_CACHE = new HashMap<>();

	private RubinateRealmRenderer() {
	}

	public static void setFabShader(ShaderInstance instance) {
		fabShader = instance;
		shader = null;
		warmed = false;
	}

	public static void setFancyShader(ShaderInstance instance) {
		fancyShader = instance;
		shader = null;
		warmed = false;
	}

	public static void setFastShader(ShaderInstance instance) {
		fastShader = instance;
		shader = null;
		warmed = false;
	}

	public static void setFallbackShader(ShaderInstance instance) {
		fallbackShader = instance;
		shader = null;
		warmed = false;
	}

	public static void setUpscaleShader(ShaderInstance instance) {
		upscaleShader = instance;
	}

	private static void selectShader() {
		ShaderInstance wanted = switch (PrimordialRubinateRenderer.realmMode()) {
			case FALLBACK -> fallbackShader;
			case FAST -> fastShader;
			case FANCY -> fancyShader;
			default -> fabShader;
		};
		if (wanted == null) wanted = fabShader != null ? fabShader : (fancyShader != null ? fancyShader : fastShader);
		if (wanted != shader) {
			shader = wanted;
			warmed = false;
		}
	}

	private static void drawRealmGrid() {
		if (!RealmNullSky.marching()) {
			drawRealmFlat();
			return;
		}
		if (realmGrid == null) {
			realmGrid = buildMesh(GRID_X, GRID_Y);
		}
		drawMesh(realmGrid);
	}

	private static void drawRealmFlat() {
		if (realmFlat == null) {
			realmFlat = buildMesh(1, 1);
		}
		drawMesh(realmFlat);
	}

	private static VertexBuffer buildMesh(int columns, int rows) {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		for (int y = 0; y < rows; y++) {
			float y0 = 2.0F * y / rows - 1.0F;
			float y1 = 2.0F * (y + 1) / rows - 1.0F;
			for (int x = 0; x < columns; x++) {
				float x0 = 2.0F * x / columns - 1.0F;
				float x1 = 2.0F * (x + 1) / columns - 1.0F;
				builder.addVertex(x0, y0, 0.0F);
				builder.addVertex(x1, y0, 0.0F);
				builder.addVertex(x1, y1, 0.0F);
				builder.addVertex(x0, y1, 0.0F);
			}
		}
		VertexBuffer mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
		mesh.bind();
		mesh.upload(builder.buildOrThrow());
		return mesh;
	}

	private static void drawMesh(VertexBuffer mesh) {
		mesh.bind();
		mesh.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
		VertexBuffer.unbind();
	}

	private static void warmUp() {
		if (warmed || shader == null || !ShaderHelper.canDrawRealm()) return;
		warmed = true;
		Minecraft mc = Minecraft.getInstance();
		RenderTarget main = mc.getMainRenderTarget();
		TextureTarget scratch = new TextureTarget(1, 1, true, Minecraft.ON_OSX);
		try {
			scratch.bindWrite(true);
			shader.setSampler("DepthSampler", main.getDepthTextureId());
			shader.setSampler("DepthBefore", main.getDepthTextureId());
			shader.setSampler("DepthTerrain", main.getDepthTextureId());
			shader.setSampler("DepthLate", main.getDepthTextureId());
			RenderSystem.disableCull();
			RenderSystem.disableBlend();
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(GL11.GL_ALWAYS);
			RenderSystem.depthMask(true);
			RenderSystem.setShader(() -> shader);
			drawRealmGrid();
		} finally {
			scratch.destroyBuffers();
			main.bindWrite(true);
			RenderSystem.depthFunc(GL11.GL_LEQUAL);
			RenderSystem.depthMask(true);
			RenderSystem.enableDepthTest();
			RenderSystem.enableCull();
		}
	}

	public static void startPocketwatch() {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		activeVersion++;
		ACTIVE.removeIf(existing -> existing.mode == MODE_POCKETWATCH);
		ACTIVE.add(new Event(BlockPos.ZERO, level.dimension(), level.getGameTime(), PocketwatchSavePayload.REALM_TICKS,
				MODE_POCKETWATCH, HOLD_PROGRESS));
	}

	private static int breaksOf(Event event) {
		return event.mode == MODE_POCKETWATCH ? POCKETWATCH_BREAKS : BREAKS;
	}

	private static float spacingOf(Event event) {
		return event.mode == MODE_POCKETWATCH ? POCKETWATCH_BREAK_SPACING : BREAK_SPACING;
	}

	private static float progressOf(Event event, double now) {
		if (event.mode == MODE_POCKETWATCH) {
			return (float) Mth.clamp((now - event.start) / PocketwatchSavePayload.BREAK_TICK, 0.0, 1.0);
		}
		if (event.mode != RubinateRealmPayload.MODE_RITUAL) return event.fixedProgress;
		double ramp = event.duration - TAIL_TICKS;
		if (ramp <= 0.0) return 1.0F;
		float linear = (float) Mth.clamp((now - event.start) / ramp, 0.0, 1.0);
		return event.startProgress + (1.0F - event.startProgress) * linear;
	}

	public static void handle(RubinateRealmPayload payload) {
		activeVersion++;
		boolean intro = false;
		if (payload.mode() == RubinateRealmPayload.MODE_ENTER) {
			intro = true;
			payload = new RubinateRealmPayload(payload.altar(), payload.dimension(), payload.startTime(), payload.duration(), RubinateRealmPayload.MODE_HOLD, payload.sound());
		}
		if (payload.sound() != RubinateRealmPayload.SOUND_NONE) {
			playTransition(intro || payload.mode() == RubinateRealmPayload.MODE_RITUAL && !payload.isCancel(), payload.sound() == RubinateRealmPayload.SOUND_GRAND);
		}
		if (payload.mode() == RubinateRealmPayload.MODE_RESET) {
			ACTIVE.clear();
			releaseTarget();
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		Event previous = null;
		boolean pocketwatchHandoff = false;
		Iterator<Event> removal = ACTIVE.iterator();
		while (removal.hasNext()) {
			Event existing = removal.next();
			if (existing.mode == MODE_POCKETWATCH) {
				if (payload.mode() == RubinateRealmPayload.MODE_HOLD && !payload.isCancel()) {
					removal.remove();
					pocketwatchHandoff = true;
				}
				continue;
			}
			if (!existing.dimension.equals(payload.dimension())) continue;
			if (!existing.altar.equals(payload.altar()) && existing.mode != RubinateRealmPayload.MODE_HOLD) continue;
			removal.remove();
			previous = existing;
			if (payload.isCancel() && existing.mode == RubinateRealmPayload.MODE_RITUAL && level != null
					&& existing.dimension.equals(level.dimension())
					&& (level.getGameTime() - existing.start) / (double) existing.duration >= FINISHED_THRESHOLD) {
				while (existing.breaks < BREAKS) {
					advanceBreak(existing, level.random);
				}
			}
		}
		if (payload.isCancel()) {
			if (ACTIVE.isEmpty()) releaseTarget();
			return;
		}
		if (payload.mode() == RubinateRealmPayload.MODE_COLLAPSE) {
			if (previous == null || level == null) {
				if (ACTIVE.isEmpty()) releaseTarget();
				return;
			}
			if (previous.mode == RubinateRealmPayload.MODE_COLLAPSE) {
				ACTIVE.add(previous);
				return;
			}
			float progress = isReturning(previous) ? HOLD_PROGRESS : progressOf(previous, level.getGameTime());
			Event collapse = new Event(payload.altar(), payload.dimension(), payload.startTime(), payload.duration(),
					RubinateRealmPayload.MODE_COLLAPSE, progress);
			collapse.silent = payload.sound() != RubinateRealmPayload.SOUND_NONE;
			if (isReturning(previous)) {
				collapse.revealFrozen = new float[realmReveal.length];
				revealAt(level.getGameTime() - previous.start, collapse.revealFrozen, previous.intro);
			} else if (previous.revealFrozen != null) {
				collapse.revealFrozen = previous.revealFrozen;
			}
			ACTIVE.add(collapse);
			return;
		}
		boolean blackHold = payload.mode() == RubinateRealmPayload.MODE_HOLD && (pocketwatchHandoff || (previous != null && previous.mode == RubinateRealmPayload.MODE_RITUAL));
		boolean introHold = intro && !blackHold;
		Event started = new Event(payload.altar(), payload.dimension(), payload.startTime(), payload.duration(),
				payload.mode(), blackHold || introHold ? 1.0F : HOLD_PROGRESS);
		started.intro = introHold;
		if (previous != null && payload.mode() == RubinateRealmPayload.MODE_RITUAL) {
			if (previous.mode == RubinateRealmPayload.MODE_HOLD) {
				started.startProgress = isReturning(previous) ? HOLD_PROGRESS : previous.fixedProgress;
			} else if (previous.mode == RubinateRealmPayload.MODE_RITUAL) {
				started.startProgress = previous.startProgress;
			}
		}
		ACTIVE.add(started);
	}

	private static void advanceBreak(Event event, RandomSource random) {
		event.breaks++;
		if (!event.silent) playBreak(random);
		if (event.mode == RubinateRealmPayload.MODE_RITUAL && event.breaks == BREAKS) {
			spawnCompletionGlyphs(event.altar);
		}
	}

	private static void spawnCompletionGlyphs(BlockPos altar) {
		PocketwatchSaveAnimation.spawnGlyphBurst(new Vec3(altar.getX() + 0.5, altar.getY() + 1.6, altar.getZ() + 0.5));
	}

	public static boolean isWorldBlockEntityHidden(BlockEntity blockEntity) {
		if (blockEntity == null || !isActive()) return false;
		Level level = blockEntity.getLevel();
		return level != null && level.getBlockEntity(blockEntity.getBlockPos()) == blockEntity;
	}

	public static int altarChunkReach(Vec3 position) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return 0;
		double farthest = 0.0;
		for (Event active : ACTIVE) {
			if (active.mode == MODE_POCKETWATCH || !active.dimension.equals(level.dimension())) continue;
			farthest = Math.max(farthest, Math.sqrt(active.altar.distToCenterSqr(position)));
		}
		return farthest <= 0.0 ? 0 : (int) Math.ceil(farthest / 16.0) + 2;
	}

	public static double ticksUntilRealmEnds() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || ACTIVE.isEmpty()) return 0.0;
		double now = level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
		ResourceKey<Level> dimension = level.dimension();
		double remaining = 0.0;
		for (Event event : ACTIVE) {
			if (!event.dimension.equals(dimension) && event.mode != MODE_POCKETWATCH) continue;
			if (event.mode == RubinateRealmPayload.MODE_HOLD) return Double.MAX_VALUE;
			double ramp = event.mode == RubinateRealmPayload.MODE_COLLAPSE ? 0.0 : event.duration - TAIL_TICKS;
			remaining = Math.max(remaining, ramp + (breaksOf(event) - 1) * spacingOf(event) - (now - event.start));
		}
		return remaining;
	}

	private static java.util.Set<BlockPos> drawnNow = new java.util.HashSet<>();
	private static java.util.Set<BlockPos> drawnLast = new java.util.HashSet<>();

	public static boolean altarItemDrawnByRealm(BlockPos pos) {
		return (ShaderHelper.usePostPass() ? drawnLast : drawnNow).contains(pos);
	}

	private static void rotateDrawnItems() {
		java.util.Set<BlockPos> swap = drawnLast;
		drawnLast = drawnNow;
		drawnNow = swap;
		drawnNow.clear();
	}

	private static boolean realmFullyCovers(RenderLevelStageEvent event) {
		if (ACTIVE.isEmpty() || shader == null || !ShaderHelper.usePostPass()) return false;
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return false;
		double now = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Event primary = pickPrimary(level, now, DRAW_ALTARS);
		if (primary == null) return false;
		RealmState state = stateOf(primary, now);
		return state != null && (state == BLACK || (state.broken() <= 0.0F && state.culled() <= 0.0F && state.progress() >= HOLD_PROGRESS));
	}

	public static boolean drawsAltarItem(BlockPos pos, ItemStack stack) {
		if (ACTIVE.isEmpty() || shader == null || !ShaderHelper.canDrawRealm()) return false;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return false;
		double now = level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
		boolean listed = false;
		for (Event event : ACTIVE) {
			if (event.mode == MODE_POCKETWATCH || !event.dimension.equals(level.dimension())) continue;
			if ((now - event.start) / event.duration >= 1.0) continue;
			if (event.altar.equals(pos)) {
				listed = true;
				break;
			}
		}
		return listed && !mc.getItemRenderer().getModel(stack, level, null, (int) pos.asLong()).isCustomRenderer();
	}

	public static List<BlockPos> altarPositions() {
		return DRAW_ALTARS;
	}

	public static List<BlockPos> waystonePositions() {
		return WAYSTONES;
	}

	public static boolean isActive() {
		if (ACTIVE.isEmpty()) return false;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return false;
		double now = level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
		if (cachedActiveVersion == activeVersion && cachedActiveLevel == level && cachedActiveNow == now) {
			return cachedActive;
		}
		boolean result = computeActive(level, now);
		cachedActiveVersion = activeVersion;
		cachedActiveLevel = level;
		cachedActiveNow = now;
		cachedActive = result;
		return result;
	}

	private static boolean computeActive(ClientLevel level, double now) {
		ResourceKey<Level> dimension = level.dimension();
		for (Event event : ACTIVE) {
			if (!event.dimension.equals(dimension) && event.mode != MODE_POCKETWATCH) continue;
			if (runningAt(event, now)) return true;
		}
		return false;
	}

	private static Event drawnPrimary(ClientLevel level, double now) {
		ResourceKey<Level> dimension = level.dimension();
		for (Event active : ACTIVE) {
			if ((now - active.start) / active.duration >= 1.0) continue;
			if (!active.dimension.equals(dimension) && active.mode != MODE_POCKETWATCH) continue;
			return active;
		}
		return null;
	}

	private static int brokenCountOf(Event primary, double now) {
		double primaryRamp = primary.mode == RubinateRealmPayload.MODE_COLLAPSE ? 0.0 : primary.duration - TAIL_TICKS;
		double tail = primary.mode == RubinateRealmPayload.MODE_HOLD || primary.mode == MODE_POCKETWATCH ? -1.0 : now - primary.start - primaryRamp;
		return tail < 0.0 ? 0 : Math.min(breaksOf(primary), (int) (tail / spacingOf(primary)) + 1);
	}

	public static boolean coversSky() {
		if (ACTIVE.isEmpty() || shader == null || ShaderHelper.isShaderPackInUse()) return false;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return false;
		double now = level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
		Event primary = drawnPrimary(level, now);
		return primary != null && (primary.mode == RubinateRealmPayload.MODE_RITUAL || brokenCountOf(primary, now) < breaksOf(primary));
	}
	public static boolean hidesLateLayers() {

		return shader != null && (isActive() || introSphereActive());
	}
	private static boolean introSphereActive() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || ACTIVE.isEmpty()) return false;
		double now = level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
		for (Event event : ACTIVE) {
			if (event.intro && event.dimension.equals(level.dimension()) && now - event.start < INTRO_SPHERE_TICKS) return true;
		}
		return false;
	}
	public static void purgeParticles() {
		RealmImmunity.trackParticles(Minecraft.getInstance().particleEngine);
		if (!isActive()) return;
		for (java.util.Queue<net.minecraft.client.particle.Particle> queue : Minecraft.getInstance().particleEngine.particles.values()) {
			queue.removeIf(particle -> !RealmImmunity.isParticleImmune(particle));
		}
	}
	public static boolean shouldMute(SoundInstance sound) {
		if (ownSounds > 0 || !isActive()) return false;
		return !RealmImmunity.isSoundImmune(sound);
	}
	private static void updateMute() {
		boolean active = isActive();
		if (active && !muteApplied) {
			SoundManager manager = Minecraft.getInstance().getSoundManager();
			for (SoundInstance instance : new ArrayList<>(manager.soundEngine.instanceToChannel.keySet())) {
				if (instance != transitionSound && !RealmImmunity.isSoundImmune(instance)) {
					manager.stop(instance);
				}
			}
		}
		muteApplied = active;
	}
	private static void clearFabulousTargets(boolean translucent, boolean weather, boolean clouds) {
		if (shader == null || !isActive() || ShaderHelper.isShaderPackInUse()) return;
		Minecraft mc = Minecraft.getInstance();
		boolean cleared = false;
		if (translucent && mc.levelRenderer.getTranslucentTarget() != null) {
			mc.levelRenderer.getTranslucentTarget().clear(Minecraft.ON_OSX);
			cleared = true;
		}
		if (weather && mc.levelRenderer.getWeatherTarget() != null) {
			mc.levelRenderer.getWeatherTarget().clear(Minecraft.ON_OSX);
			cleared = true;
		}
		if (clouds && mc.levelRenderer.getCloudsTarget() != null) {
			mc.levelRenderer.getCloudsTarget().clear(Minecraft.ON_OSX);
			cleared = true;
		}
		if (cleared) {
			mc.getMainRenderTarget().bindWrite(true);
		}
	}
	private static void hideLateLayers() {
		if (shader == null || !isActive() || ShaderHelper.isShaderPackInUse()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.levelRenderer.getCloudsTarget() != null) return;
		Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorting savedSorting = RenderSystem.getVertexSorting();
		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		modelView.identity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
		RenderSystem.setShader(GameRenderer::getPositionShader);
		RenderSystem.disableCull();
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		RenderSystem.depthFunc(GL11.GL_ALWAYS);
		RenderSystem.colorMask(false, false, false, false);
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		builder.addVertex(-1.0F, -1.0F, -1.0F);
		builder.addVertex(1.0F, -1.0F, -1.0F);
		builder.addVertex(1.0F, 1.0F, -1.0F);
		builder.addVertex(-1.0F, 1.0F, -1.0F);
		BufferUploader.drawWithShader(builder.buildOrThrow());
		RenderSystem.colorMask(true, true, true, true);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.enableCull();
		RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
		modelView.popMatrix();
		RenderSystem.applyModelViewMatrix();
	}
	public static void clear() {
		activeVersion++;
		scanVersion++;
		ACTIVE.clear();
		muteApplied = false;
		transitionSound = null;
		QUAD_CACHE.clear();
		releaseForcedMesh();
		hasScanned = false;
		scanIndex = -1;
		RUNESTONES.clear();
		WAYSTONES.clear();
		IMMUNE_BLOCKS.clear();
		IMMUNE_STATES.clear();
		lastRunestoneScan = -1L;
		guideRamp = 0.0F;
		guidePhase = 0.0F;
		guideNanos = 0L;
		releaseTarget();
	}
	private static boolean immuneState(BlockState state) {
		int cached = IMMUNE_STATES.getOrDefault(state, -1);
		if (cached < 0) {
			cached = RealmImmunity.isBlockImmune(state) ? 1 : 0;
			IMMUNE_STATES.put(state, cached);
		}
		return cached == 1;
	}
	private static boolean scannable(BlockState state) {
		return state.getBlock() instanceof WaystoneBlock || RealmImmunity.isBlockImmune(state);
	}
	private static void scanChunk(ClientLevel level, ChunkPos chunkPos, Vec3 camera, double reachSq) {
		if (!(level.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) return;
		for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
			if (!(blockEntity instanceof RunestoneBlockEntity)) continue;
			BlockState state = blockEntity.getBlockState();
			if (state.hasProperty(RunestoneBlock.HALF) && state.getValue(RunestoneBlock.HALF) != DoubleBlockHalf.LOWER) continue;
			BlockPos pos = blockEntity.getBlockPos();
			if (pos.distToCenterSqr(camera) <= reachSq) {
				SCAN_PENDING.add(pos);
			}
		}
		LevelChunkSection[] sections = chunk.getSections();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		BlockState lastState = null;
		boolean lastWaystone = false;
		boolean lastMatch = false;
		for (int index = 0; index < sections.length; index++) {
			LevelChunkSection section = sections[index];
			if (IMMUNE_PENDING.size() >= MAX_IMMUNE_BLOCKS) return;
			if (section.hasOnlyAir() || !section.maybeHas(RubinateRealmRenderer::scannable)) continue;
			int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						BlockState scanned = section.getBlockState(x, y, z);
						if (scanned != lastState) {
							lastState = scanned;
							lastWaystone = scanned.getBlock() instanceof WaystoneBlock;
							lastMatch = lastWaystone || immuneState(scanned);
						}
						if (!lastMatch) continue;
						boolean waystone = lastWaystone;
						cursor.set(chunkPos.getMinBlockX() + x, baseY + y, chunkPos.getMinBlockZ() + z);
						if (cursor.distToCenterSqr(camera) > reachSq) continue;
						if (waystone) {
							WAYSTONE_PENDING.add(cursor.immutable());
							continue;
						}
						IMMUNE_PENDING.add(cursor.immutable());
						if (IMMUNE_PENDING.size() >= MAX_IMMUNE_BLOCKS) return;
					}
				}
			}
		}
	}
	private static void refreshRunestones(ClientLevel level, Vec3 camera) {
		if (ACTIVE.isEmpty()) {
			hasScanned = false;
			scanIndex = -1;
			return;
		}
		int reach = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 + RUNESTONE_SCAN_MARGIN;
		double reachSq = (double) reach * reach;
		if (scanIndex < 0) {
			long tick = level.getGameTime();
			if (lastRunestoneScan >= 0L && tick >= lastRunestoneScan && tick - lastRunestoneScan < RUNESTONE_SCAN_INTERVAL * (ACTIVE.isEmpty() ? IDLE_SCAN_MULTIPLIER : 1)) return;
			lastRunestoneScan = tick;
			SCAN_QUEUE.clear();
			SCAN_PENDING.clear();
			WAYSTONE_PENDING.clear();
			IMMUNE_PENDING.clear();
			IMMUNE_STATES.clear();
			int minChunkX = Mth.floor(camera.x - reach) >> 4;
			int maxChunkX = Mth.floor(camera.x + reach) >> 4;
			int minChunkZ = Mth.floor(camera.z - reach) >> 4;
			int maxChunkZ = Mth.floor(camera.z + reach) >> 4;
			for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
				for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
					double nearX = Math.max(Math.max(chunkX * 16.0 - camera.x, camera.x - (chunkX * 16.0 + 16.0)), 0.0);
					double nearZ = Math.max(Math.max(chunkZ * 16.0 - camera.z, camera.z - (chunkZ * 16.0 + 16.0)), 0.0);
					if (nearX * nearX + nearZ * nearZ > reachSq) continue;
					SCAN_QUEUE.add(new ChunkPos(chunkX, chunkZ));
				}
			}
			SCAN_QUEUE.sort(Comparator.comparingDouble(chunkPos -> {
				double dx = chunkPos.getMiddleBlockX() - camera.x;
				double dz = chunkPos.getMiddleBlockZ() - camera.z;
				return dx * dx + dz * dz;
			}));
			scanIndex = 0;
		}
		int end = Math.min(SCAN_QUEUE.size(), scanIndex + (hasScanned ? SCAN_CHUNKS_PER_FRAME : INITIAL_SCAN_CHUNKS_PER_FRAME));
		while (scanIndex < end) {
			scanChunk(level, SCAN_QUEUE.get(scanIndex++), camera, reachSq);
		}
		boolean done = scanIndex >= SCAN_QUEUE.size();
		if (done || !hasScanned) {
			RUNESTONES.clear();
			RUNESTONES.addAll(SCAN_PENDING);
			WAYSTONES.clear();
			WAYSTONES.addAll(WAYSTONE_PENDING);
			IMMUNE_BLOCKS.clear();
			IMMUNE_BLOCKS.addAll(IMMUNE_PENDING);
			scanVersion++;
		}
		if (done) {
			scanIndex = -1;
			hasScanned = true;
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
		if (depthTerrain != null) {
			depthTerrain.destroyBuffers();
			depthTerrain = null;
		}
		if (depthLate != null) {
			depthLate.destroyBuffers();
			depthLate = null;
		}
		if (colorCopy != null) {
			colorCopy.destroyBuffers();
			colorCopy = null;
		}
		colorCopyValid = false;
		if (realmLow != null) {
			realmLow.destroyBuffers();
			realmLow = null;
		}
		if (cellTexId != -1) {
			GlStateManager._deleteTexture(cellTexId);
			cellTexId = -1;
			cellTexW = 0;
			cellTexH = 0;
		}
		if (cellUpload != null) {
			MemoryUtil.memFree(cellUpload);
			cellUpload = null;
		}
		RealmNullSky.release();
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
	private static void copyRealmColor(RenderTarget main) {
		if (colorCopy == null) {
			colorCopy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
		} else if (colorCopy.width != main.width || colorCopy.height != main.height) {
			colorCopy.resize(main.width, main.height, Minecraft.ON_OSX);
		}
		GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
		GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, colorCopy.frameBufferId);
		GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, colorCopy.width, colorCopy.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
		GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		main.bindWrite(true);
		colorCopyValid = true;
	}
	private static void updateSounds(RenderLevelStageEvent event) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			clear();
			return;
		}
		if (ACTIVE.isEmpty()) return;
		double now = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		ResourceKey<Level> dimension = level.dimension();
		RandomSource random = level.random;
		Iterator<Event> iterator = ACTIVE.iterator();
		while (iterator.hasNext()) {
			Event active = iterator.next();
			if (active.mode == RubinateRealmPayload.MODE_HOLD) continue;
			double elapsed = now - active.start;
			if (elapsed >= active.duration) {
				iterator.remove();
				activeVersion++;
				if (active.dimension.equals(dimension) || active.mode == MODE_POCKETWATCH) {
					while (active.breaks < breaksOf(active)) {
						advanceBreak(active, random);
					}
				}
				continue;
			}
			if ((!active.dimension.equals(dimension) && active.mode != MODE_POCKETWATCH) || elapsed < 0.0) continue;
			double rampTicks = active.mode == RubinateRealmPayload.MODE_COLLAPSE ? 0.0 : active.duration - TAIL_TICKS;
			double chaosStart = rampTicks - CHAOS_TICKS;
			if (elapsed >= rampTicks) {
				int due = Math.min(breaksOf(active), (int) ((elapsed - rampTicks) / spacingOf(active)) + 1);
				while (active.breaks < due) {
					advanceBreak(active, random);
				}
				continue;
			}
			if (active.mode == MODE_POCKETWATCH) continue;
			if (!active.started) {
				active.started = true;
				active.nextTickAt = elapsed;
				active.rampOrigin = elapsed;
				active.nextChaosAt = Math.max(elapsed, chaosStart);
			}
			int guard = 0;
			while (elapsed >= active.nextTickAt && guard++ < 4) {
				playTick(active.tock);
				active.tock = !active.tock;
				active.nextTickAt += tickInterval(active.nextTickAt, active.rampOrigin, rampTicks);
			}
			if (active.nextTickAt < elapsed) {
				active.nextTickAt = elapsed;
			}
			if (elapsed >= chaosStart) {
				float chaos = Mth.clamp((float) (elapsed - chaosStart) / CHAOS_TICKS, 0.0F, 1.0F);
				guard = 0;
				while (elapsed >= active.nextChaosAt && guard++ < 6) {
					playChaosClick(chaos, random);
					active.nextChaosAt += Mth.lerp(chaos, 8.0F, 0.6F) * (0.5F + random.nextFloat());
				}
				if (active.nextChaosAt < elapsed) {
					active.nextChaosAt = elapsed;
				}
			}
		}
		if (ACTIVE.isEmpty()) {
			releaseTarget();
		}
	}
	private static void playInstance(SoundInstance instance) {
		ownSounds++;
		try {
			Minecraft.getInstance().getSoundManager().play(instance);
		} finally {
			ownSounds--;
		}
	}
	private static SoundInstance transitionSound;
	private static void playTransition(boolean entering, boolean grand) {
		SoundEvent sound = (entering
				? (grand ? RNSoundEvents.ENTER_GRAND : RNSoundEvents.ENTER_SMALL)
				: (grand ? RNSoundEvents.EXIT_GRAND : RNSoundEvents.EXIT_SMALL)).get();
		if (transitionSound != null) Minecraft.getInstance().getSoundManager().stop(transitionSound);
		transitionSound = SimpleSoundInstance.forUI(sound, 1.0F, 1.0F);
		playInstance(transitionSound);
	}
	private static double tickInterval(double time, double origin, double rampTicks) {
		double rampEnd = rampTicks - CHAOS_TICKS;
		if (time >= rampEnd || rampEnd - origin < 1.0) return FAST_TICK_INTERVAL;
		double u = Mth.clamp((time - origin) / (rampEnd - origin), 0.0, 1.0);
		return SLOW_TICK_INTERVAL * Math.pow(FAST_TICK_INTERVAL / SLOW_TICK_INTERVAL, u);
	}
	static void playUi(SoundEvent sound, float pitch, float volume) {
		ownSounds++;
		try {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
		} finally {
			ownSounds--;
		}
	}
	private static void playTick(boolean tock) {
		playUi(SoundEvents.COMPARATOR_CLICK, tock ? 1.15F : 1.5F, 0.9F);
		playUi(SoundEvents.STONE_BUTTON_CLICK_ON, tock ? 1.6F : 2.0F, 0.35F);
	}
	private static void playChaosClick(float chaos, RandomSource random) {
		float volume = 0.8F * chaos;
		float pitch = 0.6F + random.nextFloat() * 1.8F;
		switch (random.nextInt(4)) {
			case 0 -> playUi(SoundEvents.COMPARATOR_CLICK, pitch, volume);
			case 1 -> playUi(SoundEvents.STONE_BUTTON_CLICK_ON, pitch, volume);
			case 2 -> playUi(SoundEvents.WOODEN_BUTTON_CLICK_ON, pitch, volume);
			default -> playUi(SoundEvents.LEVER_CLICK, pitch, volume);
		}
	}
	public static void playNullGlass(RandomSource random, float volume) {
		playUi(SoundEvents.GLASS_BREAK, 0.5F + random.nextFloat() * 0.6F, volume);
	}
	public static void playSanityGlass(RandomSource random) {
		playUi(SoundEvents.GLASS_BREAK, 1.3F + random.nextFloat() * 0.3F, 0.35F);
	}
	private static void playBreak(RandomSource random) {
		playUi(SoundEvents.GLASS_BREAK, 0.8F + random.nextFloat() * 0.4F, 1.0F);
	}
	public static void render(RenderLevelStageEvent event) {
		RenderLevelStageEvent.Stage stage = event.getStage();
		if (ShaderHelper.isRenderingShadowPass()) return;
		selectShader();
		if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
			rotateDrawnItems();
			warmUp();
			ClientLevel scanLevel = Minecraft.getInstance().level;
			if (scanLevel != null) {
				refreshRunestones(scanLevel, event.getCamera().getPosition());
			}
			updateMute();
			updateSounds(event);
			if (ShaderHelper.usePostPass()) {
				capturePostView(event);
				snapshotTerrain();
			} else if (ACTIVE.isEmpty()) {
				drawWornSky(viewOf(event));
			} else {
				draw(event, false);
			}
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
			if (!ShaderHelper.usePostPass()) snapshotDepth();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
			snapshotLate();
			clearFabulousTargets(true, false, false);
			if (realmFullyCovers(event)) RealmLight.drawBlackout();
			draw(event, true);
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) {
			clearFabulousTargets(false, true, false);
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
			hideLateLayers();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
			clearFabulousTargets(false, true, true);
		}
	}
	public static void snapshotBeforeTranslucent() {
		if (ShaderHelper.isRenderingShadowPass() || !ShaderHelper.usePostPass()) return;
		snapshotDepth();
	}
	private static void snapshotDepth() {
		if (ACTIVE.isEmpty() || shader == null || !ShaderHelper.canDrawRealm()) return;
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		buffers.endBatch(Sheets.translucentCullBlockSheet());
		buffers.endBatch(RenderType.armorEntityGlint());
		buffers.endBatch(RenderType.glint());
		buffers.endBatch(RenderType.glintTranslucent());
		buffers.endBatch(RenderType.entityGlint());
		buffers.endBatch(RenderType.entityGlintDirect());
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		depthBefore = syncTarget(depthBefore, main);
		if (ShaderHelper.usePostPass()) {
			copyDepthKeepingBinding(depthBefore, main);
			return;
		}
		depthBefore.copyDepthFrom(main);
		main.bindWrite(true);
	}
	private static void snapshotTerrain() {
		if (ACTIVE.isEmpty() || shader == null) return;
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		depthTerrain = syncTarget(depthTerrain, main);
		copyDepthKeepingBinding(depthTerrain, main);
	}
	private static void snapshotLate() {
		if (ACTIVE.isEmpty() || shader == null || !ShaderHelper.usePostPass()) return;
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		depthLate = syncTarget(depthLate, main);
		copyDepthKeepingBinding(depthLate, main);
	}
	private static void copyDepthKeepingBinding(TextureTarget destination, RenderTarget source) {
		int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.frameBufferId);
		GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, destination.frameBufferId);
		GlStateManager._glBlitFrameBuffer(0, 0, source.width, source.height, 0, 0, destination.width, destination.height, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
		GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
		GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
	}
	private record View(Matrix4f projection, Matrix4f modelView, Vec3 camera, float partial) {
	}
	private static View viewOf(RenderLevelStageEvent event) {
		return new View(new Matrix4f(event.getProjectionMatrix()), new Matrix4f(event.getModelViewMatrix()),
				event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
	}
	private static void capturePostView(RenderLevelStageEvent event) {
		POST_PROJECTION.set(event.getProjectionMatrix());
		POST_MODEL_VIEW.set(event.getModelViewMatrix());
		postCamera = event.getCamera().getPosition();
		postPartial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		postValid = true;
	}
	private static Event pickPrimary(ClientLevel level, double now, List<BlockPos> altars) {
		ResourceKey<Level> dimension = level.dimension();
		Event primary = null;
		altars.clear();
		for (Event active : ACTIVE) {
			if ((now - active.start) / active.duration >= 1.0) continue;
			if (!active.dimension.equals(dimension) && active.mode != MODE_POCKETWATCH) continue;
			if (primary == null) primary = active;
			if (active.mode != MODE_POCKETWATCH && altars.size() < MAX_ALTARS) altars.add(active.altar);
		}
		return primary;
	}
	public static void renderPost() {
		if (!postValid) return;
		postValid = false;
		if (shader == null || !ShaderHelper.usePostPass()) return;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return;
		RenderTarget main = mc.getMainRenderTarget();
		View view = new View(POST_PROJECTION, POST_MODEL_VIEW, postCamera, postPartial);
		Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorting savedSorting = RenderSystem.getVertexSorting();
		main.bindWrite(true);
		RenderSystem.setProjectionMatrix(view.projection(), savedSorting);
		try {
			if (ACTIVE.isEmpty()) {
				drawWornSky(view);
			} else {
				drawPostRealm(level, view);
			}
		} finally {
			RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
			main.bindWrite(true);
			RenderSystem.colorMask(true, true, true, true);
		}
	}
	private static void drawPostRealm(ClientLevel level, View view) {
		double now = level.getGameTime() + view.partial();
		List<BlockPos> altars = DRAW_ALTARS;
		Event primary = pickPrimary(level, now, altars);
		if (primary == null) return;
		RealmState state = stateOf(primary, now);
		if (state == null) return;
		boolean masked = depthTerrain != null && depthBefore != null && depthLate != null;
		boolean sphere = state.sphere() >= 0.0F;
		drawRealmQuad(view, false, masked, state.progress(), state.culled(), state.broken(), state.occupancy(), state.fill(), sphere ? -1.0F : RADIUS, sphere ? state.sphere() : OCCLUSION_RADIUS);
		if (sphere) {
			drawForced(level, view, altars, false, true, state.sphere());
			return;
		}
		RealmLight.drawAmbient();
		drawForced(level, view, altars, false, true, -1.0F);
		drawPlayers(level, view);
	}
	private static void drawPlayers(ClientLevel level, View view) {
		Minecraft mc = Minecraft.getInstance();
		boolean thirdPerson = mc.gameRenderer.getMainCamera().isDetached();
		net.minecraft.client.renderer.entity.EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
		Vec3 camera = view.camera();
		float partial = view.partial();
		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		modelView.set(view.modelView());
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		mc.gameRenderer.lightTexture().turnOnLightLayer();
		mc.gameRenderer.overlayTexture().setupOverlayColor();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		PoseStack stack = new PoseStack();
		for (Player player : level.players()) {
			if (player == mc.player && !thirdPerson) continue;
			double x = Mth.lerp(partial, player.xOld, player.getX());
			double y = Mth.lerp(partial, player.yOld, player.getY());
			double z = Mth.lerp(partial, player.zOld, player.getZ());
			dispatcher.render(player, x - camera.x, y - camera.y, z - camera.z, Mth.lerp(partial, player.yRotO, player.getYRot()), partial, stack, buffers, dispatcher.getPackedLightCoords(player, partial));
		}
		buffers.endBatch();
		mc.gameRenderer.overlayTexture().teardownOverlayColor();
		mc.gameRenderer.lightTexture().turnOffLightLayer();
		modelView.popMatrix();
		RenderSystem.applyModelViewMatrix();
	}
	private record RealmState(float progress, float culled, float broken, float occupancy, float fill, float sphere) {
	}
	private static final RealmState BLACK = new RealmState(1.0F, TOTAL_LAYERS, 8.0F, 1.0F, 1.0F, -1.0F);
	private static final double BLACK_HOLD_TICKS = 100.0;
	private static final double REVEAL_STAGE_TICKS = 100.0;
	private static final double REVEAL_STAGE_OFFSET = 50.0;
	private static final float[] realmReveal = {1.0F, 1.0F, 1.0F, 1.0F};
	private static final double INTRO_SPHERE_TICKS = 24.0;
	private static final double INTRO_BLACK_TICKS = 30.0;
	private static final double INTRO_STAGE_TICKS = 24.0;
	private static final double INTRO_STAGE_OFFSET = 17.0;
	private static final float INTRO_START_RADIUS = 128.0F;
	private static void revealAt(double elapsed, float[] out, boolean intro) {
		double t = elapsed - (intro ? INTRO_BLACK_TICKS : BLACK_HOLD_TICKS);
		double stage = intro ? INTRO_STAGE_TICKS : REVEAL_STAGE_TICKS;
		double offset = intro ? INTRO_STAGE_OFFSET : REVEAL_STAGE_OFFSET;
		for (int i = 0; i < out.length; i++) {
			float f = (float) Math.max(0.0, Math.min((t - i * offset) / stage, 1.0));
			out[i] = f * f * (3.0F - 2.0F * f);
		}
	}
	private static boolean isReturning(Event event) {
		return event.mode == RubinateRealmPayload.MODE_HOLD && event.fixedProgress >= 1.0F;
	}
	private static RealmState returningState(double elapsed, boolean intro) {
		if (intro && elapsed < INTRO_SPHERE_TICKS) {
			double u = Math.max(0.0, elapsed) / INTRO_SPHERE_TICKS;
			float radius = (float) (INTRO_START_RADIUS * Math.pow(1.0 - u, 1.6));
			return new RealmState(1.0F, TOTAL_LAYERS, 8.0F, 1.0F, 1.0F, radius);
		}
		if (elapsed - (intro ? INTRO_BLACK_TICKS : BLACK_HOLD_TICKS) <= 0.0) return BLACK;
		revealAt(elapsed, realmReveal, intro);
		double reach = Math.min(HOLD_PROGRESS / OCCUPANCY_FULL_AT, 1.0);
		float occupancy = (float) (OCCUPANCY_START * Math.pow(1.0 / OCCUPANCY_START, reach));
		return new RealmState(HOLD_PROGRESS, 0.0F, 0.0F, occupancy, 0.0F, -1.0F);
	}
	private static RealmState stateOf(Event primary, double now) {
		Arrays.fill(realmReveal, 1.0F);
		if (isReturning(primary)) return returningState(now - primary.start, primary.intro);
		float progress = progressOf(primary, now);
		int brokenCount = brokenCountOf(primary, now);
		if (brokenCount >= breaksOf(primary)) return primary.mode == RubinateRealmPayload.MODE_RITUAL ? BLACK : null;
		float culled = Math.round(Math.min(brokenCount, RUNE_BREAKS) * (double) TOTAL_LAYERS / RUNE_BREAKS);
		float fill = 0.0F;
		double reach = Math.min(progress / OCCUPANCY_FULL_AT, 1.0);
		float occupancy = (float) (OCCUPANCY_START * Math.pow(1.0 / OCCUPANCY_START, reach));
		if (progress > STAGE_B_START) {
			double u = Math.min((progress - STAGE_B_START) / (OCCUPANCY_FULL_AT - STAGE_B_START), 1.0);
			fill = (float) Math.pow(u, FILL_EXPONENT);
		}
		float shaderBroken = brokenCount;
		if (primary.mode == MODE_POCKETWATCH) {
			shaderBroken = brokenCount <= 0 ? 0.0F : (brokenCount == 1 ? 6.0F : 7.0F);
		}
		if (primary.revealFrozen != null) System.arraycopy(primary.revealFrozen, 0, realmReveal, 0, realmReveal.length);
		return new RealmState(progress, culled, shaderBroken, occupancy, fill, -1.0F);
	}
	private static final float GUIDE_PERIOD = 8.0F;
	private static float guideRamp;
	private static float guidePhase;
	private static float guideX;
	private static float guideY;
	private static float guideZ = 1.0F;
	private static long guideNanos;
	private static final double GUIDE_AHEAD = 48.0;
	private static final float GUIDE_TURN = 2.5F;
	private static Vec3 guideTarget(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		BlockPos pos = RealmPathClient.trackedTarget(player);
		if (pos == null) return null;
		Vec3 end = Vec3.atCenterOf(pos);
		if (!pos.equals(RealmPath.target())) return end;
		double[] ahead = RealmPath.ahead(player.getX(), player.getY(), player.getZ(), GUIDE_AHEAD);
		if (ahead == null || ahead[4] > 0.5) return end;
		return new Vec3(ahead[0], ahead[1], ahead[2]);
	}
	static Vec3 guideHeading() {
		return new Vec3(guideX, guideY, guideZ);
	}
	static List<double[]> guideRoute() {
		BlockPos pos = RealmPathClient.trackedTarget(Minecraft.getInstance().player);
		return pos != null && pos.equals(RealmPath.target()) ? RealmPath.points() : null;
	}
	private static void applyGuide() {
		long now = System.nanoTime();
		float dt = guideNanos == 0L ? 0.0F : Math.min((now - guideNanos) * 1.0E-9F, 0.1F);
		guideNanos = now;
		Minecraft minecraft = Minecraft.getInstance();
		Vec3 target = guideTarget(minecraft);
		float want = 0.0F;
		if (target != null) {
			Vec3 to = target.subtract(minecraft.gameRenderer.getMainCamera().getPosition());
			double length = to.length();
			if (length > 1.0E-4) {
				float blend = guideRamp <= 0.0F ? 1.0F : 1.0F - (float) Math.exp(-GUIDE_TURN * dt);
				float nx = Mth.lerp(blend, guideX, (float) (to.x / length));
				float ny = Mth.lerp(blend, guideY, (float) (to.y / length));
				float nz = Mth.lerp(blend, guideZ, (float) (to.z / length));
				float norm = Mth.sqrt(nx * nx + ny * ny + nz * nz);
				if (norm > 1.0E-4F) {
					guideX = nx / norm;
					guideY = ny / norm;
					guideZ = nz / norm;
				}
			}
			want = Mth.clamp((float) ((length - 12.0) / 36.0), 0.0F, 1.0F);
		}
		guideRamp += Mth.clamp(want - guideRamp, -dt * 0.5F, dt * 0.5F);
		if (guideRamp > 0.0F) {
			guidePhase = (guidePhase + dt / GUIDE_PERIOD) % 1.0F;
		}
		shader.safeGetUniform("Guide").set(guideX, guideY, guideZ, guideRamp);
		shader.safeGetUniform("GuidePhase").set(guidePhase);
	}
	private static void applyUniforms(float progress, float culled, float shaderBroken, float occupancy, float fill, float radius,
			float occlusionRadius, Matrix4f invProj, Matrix4f invView, float baseTan) {
		shader.safeGetUniform("Progress").set(progress);
		shader.safeGetUniform("Culled").set(culled);
		shader.safeGetUniform("Broken").set(shaderBroken);
		shader.safeGetUniform("Reveal").set(realmReveal[0], realmReveal[1], realmReveal[2], realmReveal[3]);
		shader.safeGetUniform("NullDepth").set(RealmNull.depth(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
		RealmNullSky.apply(shader);
		shader.safeGetUniform("ExtraLite").set(RNConfig.realmLiteExtraRunes ? 1.0F : 0.0F);
		shader.safeGetUniform("BaseTan").set(baseTan);
		applyGuide();
		shader.safeGetUniform("InvProjMat").set(invProj);
		shader.safeGetUniform("InvViewMat").set(invView);
		shader.safeGetUniform("Params").set(occupancy, fill, radius, occlusionRadius);
		applyCells(progress, culled, occupancy, fill, baseTan);
	}
	private static void applyCells(float progress, float culled, float occupancy, float fill, float baseTan) {
		boolean on = false;
		if ((shader == fabShader || shader == fancyShader) && !RNConfig.realmLiteExtraRunes) {
			float pix = 2.0F * baseTan / (float) Math.max(1, Minecraft.getInstance().getWindow().getHeight());
			// Fancy only draws the even layers of each group
			int layers = RealmCellData.layerMask(progress, culled) & (shader == fancyShader ? 0x55555555 : -1);
			if (CELLS.configure(pix, layers)) {
				float time = RenderSystem.getShaderGameTime();
				boolean ready = true;
				// Cells drift by well under a pixel per tick, so refresh at most about twice per tick instead of every
				// frame. Parameter changes are picked up on the next refresh (at most half a tick later). NaN or a
				// day wrap compares as stale and refreshes immediately.
				boolean stale = !(Math.abs(time - cellTime) * CELL_TICKS_PER_DAY < CELL_REFRESH_TICKS);
				if (cellTexId == -1 || cellGeneration != CELLS.generation || stale) {
					CELLS.update(time, progress, culled, occupancy, fill);
					ready = uploadCells();
					if (ready) {
						cellGeneration = CELLS.generation;
						cellTime = time;
						cellProgress = progress;
						cellCulled = culled;
						cellOccupancy = occupancy;
						cellFill = fill;
					}
				}
				on = ready;
			}
		}
		shader.safeGetUniform("CellOn").set(on ? 1.0F : 0.0F);
		if (on) {
			shader.safeGetUniform("CellRows").set((float) CELLS.nrMax);
			shader.setSampler("CellData", cellTexId);
		}
	}
	private static boolean uploadCells() {
		int count = CELLS.width * CELLS.height * 4;
		if (count <= 0 || CELLS.texels.length < count) {
			return false;
		}
		if (cellUpload == null || cellUpload.capacity() < count) {
			if (cellUpload != null) {
				MemoryUtil.memFree(cellUpload);
			}
			cellUpload = MemoryUtil.memAllocFloat(count);
		}
		cellUpload.clear();
		cellUpload.put(CELLS.texels, 0, count);
		cellUpload.flip();
		if (cellTexId == -1) {
			cellTexId = GlStateManager._genTexture();
			cellTexW = 0;
			cellTexH = 0;
		}
		GlStateManager._bindTexture(cellTexId);
		GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
		if (cellTexW != CELLS.width || cellTexH != CELLS.height) {
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, CELLS.width, CELLS.height, 0, GL11.GL_RGBA, GL11.GL_FLOAT, cellUpload);
			cellTexW = CELLS.width;
			cellTexH = CELLS.height;
		} else {
			GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, CELLS.width, CELLS.height, GL11.GL_RGBA, GL11.GL_FLOAT, cellUpload);
		}
		return true;
	}
	private static boolean runningAt(Event event, double now) {
		if (event.mode == RubinateRealmPayload.MODE_HOLD) return !(event.intro && now - event.start < INTRO_SPHERE_TICKS);
		if (event.mode == RubinateRealmPayload.MODE_RITUAL || event.mode == MODE_POCKETWATCH) return now - event.start < event.duration;
		double ramp = event.mode == RubinateRealmPayload.MODE_COLLAPSE ? 0.0 : event.duration - TAIL_TICKS;
		return now - event.start < ramp + (breaksOf(event) - 1) * spacingOf(event);
	}

	public static boolean isWearingPrimordial(Player player) {
		return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(RNBlocks.PRIMORDIAL_RUBINATE.get().asItem());
	}
	public static boolean menuPanoramaActive() {
		return switch (RNConfig.rubinatePanorama) {
			case ALWAYS -> true;
			case ONLY_DURING -> menuRealm;
			case NEVER -> false;
		};
	}
	public static void resetMenu() {
		menuRealm = false;
	}
	/** The realmed menu lasts until the player is actually in the world (loading screens included). */
	public static void tickMenu() {
		if (!menuRealm) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null && mc.screen == null) {
			menuRealm = false;
		}
	}
	public static void enterMenu(ClientLevel level, Player player) {
		if (level == null || menuRealm) return;
		if (isWearingPrimordial(player)) {
			menuRealm = true;
			menuWallNanos = Util.getNanos();
			return;
		}
		if (ACTIVE.isEmpty()) return;
		double now = level.getGameTime() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		for (Event event : ACTIVE) {
			if (!event.dimension.equals(level.dimension()) && event.mode != MODE_POCKETWATCH) continue;
			if (!runningAt(event, now)) continue;
			menuRealm = true;
			menuWallNanos = Util.getNanos();
			return;
		}
	}
	public static boolean drawMenu() {
		if (!menuPanoramaActive()) return false;
		Minecraft mc = Minecraft.getInstance();
		selectShader();
		if (shader == null) return false;
		double elapsed = (Util.getNanos() - menuWallNanos) / 5.0E7;
		if (menuDepth == null) {
			menuDepth = new TextureTarget(1, 1, true, Minecraft.ON_OSX);
			mc.getMainRenderTarget().bindWrite(true);
		}
		mc.renderBuffers().bufferSource().endBatch();
		double seconds = elapsed / 20.0;
		float aspect = (float) mc.getWindow().getWidth() / (float) Math.max(1, mc.getWindow().getHeight());
		Matrix4f projection = new Matrix4f().setPerspective(MENU_FOV, aspect, 0.05F, 10.0F);
		Matrix4f view = new Matrix4f()
				.rotateX((float) Math.toRadians(Math.sin(seconds * 0.04) * 5.0 + 25.0))
				.rotateY((float) Math.toRadians(180.0 - seconds * 4.0));
		RenderSystem.setShaderGameTime((long) Math.floor(elapsed), (float) (elapsed - Math.floor(elapsed)));
		double reach = Math.min(HOLD_PROGRESS / OCCUPANCY_FULL_AT, 1.0);
		float occupancy = (float) (OCCUPANCY_START * Math.pow(1.0 / OCCUPANCY_START, reach));
		shader.setSampler("DepthSampler", menuDepth.getDepthTextureId());
		shader.setSampler("DepthBefore", menuDepth.getDepthTextureId());
		shader.safeGetUniform("Pass").set(0.0F);
		applyUniforms(HOLD_PROGRESS, 0.0F, 0.0F, occupancy, 0.0F, RADIUS, OCCLUSION_RADIUS,
				new Matrix4f(projection).invert(), new Matrix4f(view).invert(), (float) Math.tan(MENU_FOV * 0.5));
		RenderSystem.disableCull();
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_ALWAYS);
		RenderSystem.depthMask(false);
		RenderSystem.setShader(() -> shader);
		drawRealmGrid();
		RenderSystem.depthMask(true);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.enableDepthTest();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.enableCull();
		return true;
	}
	private static void draw(RenderLevelStageEvent event, boolean translucentPass) {
		if (ACTIVE.isEmpty() || shader == null) return;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			clear();
			return;
		}
		if (!ShaderHelper.canDrawRealm() || ShaderHelper.usePostPass()) return;
		double now = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		List<BlockPos> altars = DRAW_ALTARS;
		Event primary = pickPrimary(level, now, altars);
		if (primary == null) return;
		if (translucentPass && depthBefore == null) return;
		RealmState state = stateOf(primary, now);
		if (state == null) return;
		View view = viewOf(event);
		if (!translucentPass) {
			colorCopyValid = false;
		}
		boolean sphere = state.sphere() >= 0.0F;
		drawRealmQuad(view, translucentPass, false, state.progress(), state.culled(), state.broken(), state.occupancy(), state.fill(), sphere ? -1.0F : RADIUS, sphere ? state.sphere() : OCCLUSION_RADIUS);
		if (sphere) {
			drawForced(level, view, altars, translucentPass, false, state.sphere());
			return;
		}
		if (!translucentPass && RADIUS == OCCLUSION_RADIUS) {
			copyRealmColor(mc.getMainRenderTarget());
		}
		drawForced(level, view, altars, translucentPass, false, -1.0F);
	}
	private static void drawWornSky(View view) {
		Minecraft mc = Minecraft.getInstance();
		if (shader == null || mc.level == null || mc.player == null || ShaderHelper.isShaderPackInUse()) return;
		if (!isWearingPrimordial(mc.player)) return;
		double reach = Math.min(HOLD_PROGRESS / OCCUPANCY_FULL_AT, 1.0);
		float occupancy = (float) (OCCUPANCY_START * Math.pow(1.0 / OCCUPANCY_START, reach));
		drawRealmQuad(view, false, false, HOLD_PROGRESS, 0.0F, 0.0F, occupancy, 0.0F, -1.0F, 1.0E8F);
	}
	private static void drawRealmQuad(View view, boolean translucentPass, boolean post, float progress, float culled, float shaderBroken,
			float occupancy, float fill, float radius, float occlusionRadius) {
		Minecraft mc = Minecraft.getInstance();
		RenderTarget main = mc.getMainRenderTarget();
		depthCopy = syncTarget(depthCopy, main);
		depthCopy.copyDepthFrom(main);
		main.bindWrite(true);
		Matrix4f invProj = INV_PROJ.set(view.projection()).invert();
		Matrix4f invView = INV_VIEW.set(view.modelView()).invert();
		int fallback = depthCopy.getDepthTextureId();
		shader.setSampler("DepthSampler", fallback);
		shader.setSampler("DepthBefore", (translucentPass || post ? depthBefore : depthCopy).getDepthTextureId());
		shader.setSampler("DepthTerrain", post ? depthTerrain.getDepthTextureId() : fallback);
		shader.setSampler("DepthLate", post ? depthLate.getDepthTextureId() : fallback);
		shader.setSampler("ColorSampler", (colorCopy != null ? colorCopy : depthCopy).getColorTextureId());
		shader.safeGetUniform("Pass").set(translucentPass ? (colorCopyValid ? 2.0F : 1.0F) : 0.0F);
		shader.safeGetUniform("Post").set(post ? 1.0F : 0.0F);
		applyUniforms(progress, culled, shaderBroken, occupancy, fill, radius, occlusionRadius, invProj, invView,
				(float) Math.tan(Math.toRadians(mc.options.fov().get()) * 0.5));
		RenderSystem.colorMask(true, true, true, true);
		RenderSystem.disableCull();
		RenderSystem.disableBlend();
		if (!translucentPass && !post && radius >= 0.0F && RNConfig.realmRenderScale < 100 && upscaleShader != null) {
			drawRealmScaled(main, fallback, occupancy, fill, radius, occlusionRadius, invProj);
		} else {
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(GL11.GL_ALWAYS);
			RenderSystem.depthMask(true);
			RenderSystem.setShader(() -> shader);
			drawRealmGrid();
		}
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.enableCull();
	}

	/** Shades the realm small, then applies the usual depth rules at full size so world edges stay sharp. */
	private static void drawRealmScaled(RenderTarget main, int depthTexture, float occupancy, float fill, float radius,
			float occlusionRadius, Matrix4f invProj) {
		int scale = Mth.clamp(RNConfig.realmRenderScale, 50, 100);
		int width = Math.max(1, main.width * scale / 100);
		int height = Math.max(1, main.height * scale / 100);
		if (realmLow == null) {
			realmLow = new TextureTarget(width, height, false, Minecraft.ON_OSX);
		} else if (realmLow.width != width || realmLow.height != height) {
			realmLow.resize(width, height, Minecraft.ON_OSX);
		}
		realmLow.setFilterMode(GL11.GL_LINEAR);
		realmLow.bindWrite(true);
		shader.safeGetUniform("Params").set(occupancy, fill, -1.0F, -1.0F);
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.setShader(() -> shader);
		drawRealmGrid();
		main.bindWrite(true);
		upscaleShader.setSampler("DepthSampler", depthTexture);
		upscaleShader.setSampler("LowSampler", realmLow.getColorTextureId());
		upscaleShader.safeGetUniform("InvProjMat").set(invProj);
		upscaleShader.safeGetUniform("Params").set(occupancy, fill, radius, occlusionRadius);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_ALWAYS);
		RenderSystem.depthMask(true);
		RenderSystem.setShader(() -> upscaleShader);
		drawRealmFlat();
	}

	private record Forced(BlockState state, BlockPos pos, int light) {
	}
	private static void addForced(ClientLevel level, List<Forced> out, BlockPos pos, BlockState state, boolean flat) {
		if (state.getRenderShape() != RenderShape.MODEL) return;
		int light;
		if (flat) {
			light = LightTexture.pack(FORCED_MIN_BLOCK_LIGHT, 0);
		} else {
			light = LevelRenderer.getLightColor(level, pos.above());
			light = LightTexture.pack(Math.max(LightTexture.block(light), FORCED_MIN_BLOCK_LIGHT), LightTexture.sky(light));
		}
		out.add(new Forced(state, pos, light));
	}
	private static List<Forced> forcedFor(ClientLevel level, Vec3 camera, List<BlockPos> altars, float partial) {
		double now = level.getGameTime();
		if (forcedCache != null && forcedCacheLevel == level && forcedCacheNow == now
				&& forcedCacheScan == scanVersion && forcedCacheAltars.equals(altars)) {
			return forcedCache;
		}
		List<Forced> entries = collectForced(level, camera, altars);
		if (forcedCache != null && forcedCacheLevel == level && forcedCache.equals(entries)) {
			entries = forcedCache;
		}
		forcedCache = entries;
		forcedCacheLevel = level;
		forcedCacheNow = now;
		forcedCacheScan = scanVersion;
		forcedCacheAltars.clear();
		forcedCacheAltars.addAll(altars);
		return entries;
	}
	private static boolean headHas(long[] head, int size, long key) {
		for (int i = 0; i < size; i++) {
			if (head[i] == key) return true;
		}
		return false;
	}
	private static void collectPosition(ClientLevel level, List<Forced> out, BlockPos pos, boolean flat) {
		BlockState present = level.getBlockState(pos);
		if (!RealmImmunity.isBlockImmune(present)) return;
		if (isSprite(present)) {
			out.add(new Forced(present, pos, LightTexture.FULL_BRIGHT));
			return;
		}
		addForced(level, out, pos, present, flat);
	}
	private static List<Forced> collectForced(ClientLevel level, Vec3 camera, List<BlockPos> altars) {
		long[] head = new long[altars.size() * 2];
		int headSize = 0;
		List<Forced> out = new ArrayList<>(IMMUNE_BLOCKS.size() + head.length + RUNESTONES.size() + WAYSTONES.size());
		BlockState essence = RNBlocks.RUBINATE_ESSENCE.get().defaultBlockState();
		boolean flat = RealmLight.active();
		for (BlockPos altar : altars) {
			for (int i = 0; i < 2; i++) {
				BlockPos pos = i == 0 ? altar : altar.above();
				long key = pos.asLong();
				if (headHas(head, headSize, key)) continue;
				head[headSize++] = key;
				collectPosition(level, out, pos, flat);
			}
		}
		for (BlockPos pos : IMMUNE_BLOCKS) {
			if (headHas(head, headSize, pos.asLong())) continue;
			collectPosition(level, out, pos, flat);
		}
		for (BlockPos base : RUNESTONES) {
			BlockPos top = base.above();
			BlockState state = level.getBlockState(top);
			if (!(state.getBlock() instanceof RunestoneBlock) || state.getValue(RunestoneBlock.HALF) != DoubleBlockHalf.UPPER) continue;
			out.add(new Forced(essence.setValue(RubinateEssenceBlock.KIND, RubinateEssenceBlock.Kind.RUNESTONE_BOTTOM), base, LightTexture.FULL_BRIGHT));
			out.add(new Forced(essence.setValue(RubinateEssenceBlock.KIND, RubinateEssenceBlock.Kind.RUNESTONE_TOP), top, LightTexture.FULL_BRIGHT));
		}
		for (BlockPos base : WAYSTONES) {
			BlockState waystone = level.getBlockState(base);
			if (!(waystone.getBlock() instanceof WaystoneBlock)) continue;
			BlockState shown = corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(base)
					? essence.setValue(RubinateEssenceBlock.KIND, RubinateEssenceBlock.Kind.WAYSTONE_ABSENCE)
					: RubinateEssenceBlock.waystoneState(essence, waystone.getValue(WaystoneBlock.RUBINATED));
			out.add(new Forced(shown, base, LightTexture.FULL_BRIGHT));
		}
		return out;
	}
	private record SidedQuad(BakedQuad quad, Direction cull) {
	}
	private static final float SNAP = 2048.0F;
	private static final float GROW = 0.0008F;
	/**
	 * The altar model is built from several cuboids, so edges meet in T-junctions (one quad's edge spans several
	 * neighbours' edges). Rasterisers leave one-pixel cracks there that the realm background shows through. Snap
	 * positions to a fine grid, then grow every quad slightly inside its own plane so neighbours overlap.
	 */
	private static BakedQuad snapped(BakedQuad quad) {
		int[] vertices = quad.getVertices().clone();
		float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
		float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
		for (int i = 0; i + 2 < vertices.length; i += 8) {
			for (int axis = 0; axis < 3; axis++) {
				float value = Math.round(Float.intBitsToFloat(vertices[i + axis]) * SNAP) / SNAP;
				vertices[i + axis] = Float.floatToRawIntBits(value);
				min[axis] = Math.min(min[axis], value);
				max[axis] = Math.max(max[axis], value);
			}
		}
		for (int i = 0; i + 2 < vertices.length; i += 8) {
			for (int axis = 0; axis < 3; axis++) {
				if (max[axis] - min[axis] < 1.0E-4F) continue; // the axis this quad is flat on
				float value = Float.intBitsToFloat(vertices[i + axis]);
				float mid = (min[axis] + max[axis]) * 0.5F;
				vertices[i + axis] = Float.floatToRawIntBits(value + (value > mid ? GROW : -GROW));
			}
		}
		return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
	}
	private record CachedQuads(BakedModel model, List<SidedQuad> quads) {
	}
	private static List<SidedQuad> quadsFor(BlockState state) {
		BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
		CachedQuads cached = QUAD_CACHE.get(state);
		if (cached != null && cached.model() == model) return cached.quads();
		List<SidedQuad> quads = new ArrayList<>();
		RandomSource random = RandomSource.create(42L);
		Direction[] sides = Direction.values();
		for (int i = 0; i <= sides.length; i++) {
			random.setSeed(42L);
			Direction side = i == sides.length ? null : sides[i];
			for (BakedQuad quad : model.getQuads(state, side, random)) {
				quads.add(new SidedQuad(snapped(quad), side));
			}
		}
		quads.removeIf(sided -> sided.quad().getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()));
		QUAD_CACHE.put(state, new CachedQuads(model, quads));
		return quads;
	}
	private static void releaseForcedMesh() {
		forcedMeshEntries = null;
		forcedMeshModels = null;
		forcedMeshHasData = false;
		forcedBoxEntries = null;
		forcedBoxHasData = false;
		forcedCache = null;
		if (forcedBuffer != null) {
			forcedBuffer.close();
			forcedBuffer = null;
		}
		if (forcedBoxBuffer != null) {
			forcedBoxBuffer.close();
			forcedBoxBuffer = null;
		}
	}
	private static final double ORIGIN_DRIFT_SQ = 48.0 * 48.0;
	private static final Matrix4f OFFSET_VIEW = new Matrix4f();
	private static Matrix4f offsetView(View view, BlockPos origin) {
		Vec3 camera = view.camera();
		return OFFSET_VIEW.set(view.modelView()).translate(
				(float) (origin.getX() - camera.x),
				(float) (origin.getY() - camera.y),
				(float) (origin.getZ() - camera.z));
	}
	private static boolean originStale(BlockPos origin, Vec3 camera) {
		double dx = camera.x - origin.getX();
		double dy = camera.y - origin.getY();
		double dz = camera.z - origin.getZ();
		return dx * dx + dy * dy + dz * dz > ORIGIN_DRIFT_SQ;
	}
	private static boolean uploadForced(ClientLevel level, List<Forced> entries, Vec3 camera) {
		BakedModel models = Minecraft.getInstance().getModelManager().getMissingModel();
		if (forcedMeshEntries == entries && forcedMeshModels == models && !originStale(forcedMeshOrigin, camera)) {
			return forcedMeshHasData;
		}
		BlockPos origin = BlockPos.containing(camera);
		MeshData mesh = buildForced(level, entries, origin);
		forcedMeshEntries = entries;
		forcedMeshModels = models;
		forcedMeshOrigin = origin;
		forcedMeshHasData = mesh != null;
		if (mesh != null) {
			if (forcedBuffer == null) {
				forcedBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
			}
			forcedBuffer.bind();
			forcedBuffer.upload(mesh);
			VertexBuffer.unbind();
		}
		return forcedMeshHasData;
	}
	private static boolean uploadForcedBoxes(List<Forced> entries, Vec3 camera) {
		if (forcedBoxEntries == entries && !originStale(forcedBoxOrigin, camera)) {
			return forcedBoxHasData;
		}
		BlockPos origin = BlockPos.containing(camera);
		MeshData mesh = buildForcedBoxes(entries, origin);
		forcedBoxEntries = entries;
		forcedBoxOrigin = origin;
		forcedBoxHasData = mesh != null;
		if (mesh != null) {
			if (forcedBoxBuffer == null) {
				forcedBoxBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
			}
			forcedBoxBuffer.bind();
			forcedBoxBuffer.upload(mesh);
			VertexBuffer.unbind();
		}
		return forcedBoxHasData;
	}
	private static MeshData buildForced(ClientLevel level, List<Forced> entries, BlockPos origin) {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
		PoseStack stack = new PoseStack();
		Direction[] directions = Direction.values();
		float[] shades = new float[directions.length * 2];
		for (Direction direction : directions) {
			shades[direction.ordinal() * 2] = level.getShade(direction, false);
			shades[direction.ordinal() * 2 + 1] = level.getShade(direction, true);
		}
		Map<BlockPos, BlockState> drawn = new HashMap<>();
		for (Forced forced : entries) {
			if (!isSprite(forced.state())) drawn.put(forced.pos(), forced.state());
		}
		BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
		for (Forced forced : entries) {
			if (isSprite(forced.state())) continue;
			stack.pushPose();
			stack.translate(
					forced.pos().getX() - origin.getX(),
					forced.pos().getY() - origin.getY(),
					forced.pos().getZ() - origin.getZ()
			);
			for (SidedQuad sided : quadsFor(forced.state())) {
				BakedQuad quad = sided.quad();
				if (sided.cull() != null) {
					neighbor.setWithOffset(forced.pos(), sided.cull());
					// A face pressed against another block we also draw is internal: drawing it makes seams.
					if (drawn.containsKey(neighbor) && !Block.shouldRenderFace(forced.state(), level, forced.pos(), sided.cull(), neighbor)) {
						continue;
					}
				}
				float shade = shades[quad.getDirection().ordinal() * 2 + (quad.isShade() ? 1 : 0)];
				builder.putBulkData(stack.last(), quad, shade, shade, shade, 1.0F, forced.light(), OverlayTexture.NO_OVERLAY);
			}
			stack.popPose();
		}
		return builder.build();
	}
	private static boolean isSprite(BlockState state) {
		return state.is(RNBlocks.RUBINATE_ESSENCE.get()) || state.is(RNBlocks.NULL_ABSENCE.get());
	}
	private static void drawEssences(ClientLevel level, View view, List<Forced> entries) {
		Vec3 camera = view.camera();
		BufferBuilder builder = null;
		PoseStack stack = new PoseStack();
		for (Forced forced : entries) {
			if (!isSprite(forced.state())) continue;
			if (builder == null) {
				builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			}
			drawnNow.add(forced.pos().immutable());
			RubinateEssenceRenderer.Frame frame = RubinateEssenceRenderer.frame(forced.state(), level.getGameTime());
			double cx = forced.pos().getX() + 0.5;
			double cz = forced.pos().getZ() + 0.5;
			stack.pushPose();
			stack.translate(cx - camera.x, forced.pos().getY() - camera.y, cz - camera.z);
			stack.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - cx, camera.z - cz)));
			PoseStack.Pose pose = stack.last();
			float half = RubinateEssenceRenderer.HALF_WIDTH;
			builder.addVertex(pose, -half, 0.0F, 0.0F).setUv(frame.u0(), frame.v1()).setColor(-1);
			builder.addVertex(pose, half, 0.0F, 0.0F).setUv(frame.u1(), frame.v1()).setColor(-1);
			builder.addVertex(pose, half, 1.0F, 0.0F).setUv(frame.u1(), frame.v0()).setColor(-1);
			builder.addVertex(pose, -half, 1.0F, 0.0F).setUv(frame.u0(), frame.v0()).setColor(-1);
			stack.popPose();
		}
		if (builder == null) return;
		MeshData mesh = builder.build();
		if (mesh == null) return;
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.disableCull();
		BufferUploader.drawWithShader(mesh);
		RenderSystem.enableCull();
	}
	private static void drawAbsences(View view, List<RealmField.Absence> absences) {
		if (absences.isEmpty()) return;
		Vec3 camera = view.camera();
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(NullAbsenceRenderer.SPRITE);
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		PoseStack stack = new PoseStack();
		float half = RubinateEssenceRenderer.HALF_WIDTH;
		for (RealmField.Absence absence : absences) {
			Vec3 centre = absence.centre();
			boolean nulled = corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(BlockPos.containing(centre));
			double distance = centre.distanceTo(camera);
			if (nulled && distance < 6.0) continue;
			float reveal = RealmAbsences.reveal(absence, camera);
			float size = nulled ? half * (float) Math.max(1.0, distance / 16.0) : half;
			RubinateEssenceRenderer.Frame frame = nulled
					? RubinateEssenceRenderer.frame(RNBlocks.RUBINATE_ESSENCE.get().defaultBlockState().setValue(RubinateEssenceBlock.KIND, RubinateEssenceBlock.Kind.WAYSTONE_ABSENCE), Minecraft.getInstance().level.getGameTime())
					: new RubinateEssenceRenderer.Frame(sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
			stack.pushPose();
			stack.translate(centre.x - camera.x, centre.y - camera.y, centre.z - camera.z);
			stack.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - centre.x, camera.z - centre.z)));
			PoseStack.Pose pose = stack.last();
			builder.addVertex(pose, -size, -size, 0.0F).setUv(frame.u0(), frame.v1()).setColor(1.0F, 1.0F, 1.0F, reveal);
			builder.addVertex(pose, size, -size, 0.0F).setUv(frame.u1(), frame.v1()).setColor(1.0F, 1.0F, 1.0F, reveal);
			builder.addVertex(pose, size, size, 0.0F).setUv(frame.u1(), frame.v0()).setColor(1.0F, 1.0F, 1.0F, reveal);
			builder.addVertex(pose, -size, size, 0.0F).setUv(frame.u0(), frame.v0()).setColor(1.0F, 1.0F, 1.0F, reveal);
			stack.popPose();
		}
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
		RenderSystem.depthFunc(GL11.GL_ALWAYS);
		RenderSystem.depthMask(true);
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		var mesh = builder.build();
		if (mesh != null) BufferUploader.drawWithShader(mesh);
		RenderSystem.disableBlend();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.enableCull();
	}
	private static MeshData buildForcedBoxes(List<Forced> entries, BlockPos origin) {
		LongOpenHashSet occupied = new LongOpenHashSet(entries.size() * 2);
		for (Forced forced : entries) {
			occupied.add(forced.pos().asLong());
		}
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		for (Forced forced : entries) {
			int bx = forced.pos().getX();
			int by = forced.pos().getY();
			int bz = forced.pos().getZ();
			float x0 = bx - origin.getX();
			float y0 = by - origin.getY();
			float z0 = bz - origin.getZ();
			float x1 = x0 + 1.0F;
			float y1 = y0 + 1.0F;
			float z1 = z0 + 1.0F;
			if (!occupied.contains(BlockPos.asLong(bx, by, bz - 1))) {
				builder.addVertex(x0, y0, z0);
				builder.addVertex(x1, y0, z0);
				builder.addVertex(x1, y1, z0);
				builder.addVertex(x0, y1, z0);
			}
			if (!occupied.contains(BlockPos.asLong(bx, by, bz + 1))) {
				builder.addVertex(x0, y0, z1);
				builder.addVertex(x1, y0, z1);
				builder.addVertex(x1, y1, z1);
				builder.addVertex(x0, y1, z1);
			}
			if (!occupied.contains(BlockPos.asLong(bx - 1, by, bz))) {
				builder.addVertex(x0, y0, z0);
				builder.addVertex(x0, y0, z1);
				builder.addVertex(x0, y1, z1);
				builder.addVertex(x0, y1, z0);
			}
			if (!occupied.contains(BlockPos.asLong(bx + 1, by, bz))) {
				builder.addVertex(x1, y0, z0);
				builder.addVertex(x1, y0, z1);
				builder.addVertex(x1, y1, z1);
				builder.addVertex(x1, y1, z0);
			}
			if (!occupied.contains(BlockPos.asLong(bx, by - 1, bz))) {
				builder.addVertex(x0, y0, z0);
				builder.addVertex(x1, y0, z0);
				builder.addVertex(x1, y0, z1);
				builder.addVertex(x0, y0, z1);
			}
			if (!occupied.contains(BlockPos.asLong(bx, by + 1, bz))) {
				builder.addVertex(x0, y1, z0);
				builder.addVertex(x1, y1, z0);
				builder.addVertex(x1, y1, z1);
				builder.addVertex(x0, y1, z1);
			}
		}
		return builder.build();
	}
	private static int forcedLight(ClientLevel level, BlockPos pos) {
		int light = LevelRenderer.getLightColor(level, pos.above());
		if (RealmLight.active()) return LightTexture.pack(FORCED_MIN_BLOCK_LIGHT, 0);
		return LightTexture.pack(Math.max(LightTexture.block(light), FORCED_MIN_BLOCK_LIGHT), LightTexture.sky(light));
	}
	private static void drawAltarItems(ClientLevel level, View view, List<BlockPos> altars) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 camera = view.camera();
		float age = level.getGameTime() + view.partial();
		float bob = Mth.sin(age / 10.0F) * 0.1F + 0.1F;
		PoseStack stack = new PoseStack();
		BufferBuilder builder = null;
		RandomSource random = RandomSource.create(42L);
		Direction[] sides = Direction.values();
		for (BlockPos pos : altars) {
			if (!(level.getBlockEntity(pos) instanceof RubinationAltarBlockEntity altar)) continue;
			ItemStack item = altar.getRitualItem();
			if (item.isEmpty() || !drawsAltarItem(pos, item)) continue;
			BakedModel model = mc.getItemRenderer().getModel(item, level, null, (int) pos.asLong());
			drawnNow.add(pos.immutable());
			if (builder == null) {
				builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
			}
			stack.pushPose();
			stack.translate(pos.getX() + 0.5 - camera.x, pos.getY() + 1.3 + bob - camera.y, pos.getZ() + 0.5 - camera.z);
			stack.mulPose(Axis.YP.rotation(age / 20.0F));
			stack.scale(1.25F, 1.25F, 1.25F);
			model = model.applyTransform(ItemDisplayContext.GROUND, stack, false);
			stack.translate(-0.5F, -0.5F, -0.5F);
			int light = forcedLight(level, pos);
			for (BakedModel pass : model.getRenderPasses(item, false)) {
				for (int i = 0; i <= sides.length; i++) {
					random.setSeed(42L);
					for (BakedQuad quad : pass.getQuads(null, i == sides.length ? null : sides[i], random)) {
						float red = 1.0F;
						float green = 1.0F;
						float blue = 1.0F;
						if (RealmLight.active()) {
							red = RealmLight.ITEM_TINT[0];
							green = RealmLight.ITEM_TINT[1];
							blue = RealmLight.ITEM_TINT[2];
						}
						if (quad.isTinted()) {
							int tint = mc.getItemColors().getColor(item, quad.getTintIndex());
							red *= (float) (tint >> 16 & 255) / 255.0F;
							green *= (float) (tint >> 8 & 255) / 255.0F;
							blue *= (float) (tint & 255) / 255.0F;
						}
						builder.putBulkData(stack.last(), quad, red, green, blue, 1.0F, light, OverlayTexture.NO_OVERLAY);
					}
				}
			}
			stack.popPose();
		}
		if (builder == null) return;
		MeshData mesh = builder.build();
		if (mesh == null) return;
		RenderSystem.setShader(GameRenderer::getRendertypeCutoutShader);
		RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
		mc.gameRenderer.lightTexture().turnOnLightLayer();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		BufferUploader.drawWithShader(mesh);
	}
	private static List<Forced> sphereSource;
	private static int sphereStep = -1;
	private static List<Forced> sphereList = new ArrayList<>();
	private static List<Forced> beyondSphere(List<Forced> entries, Vec3 camera, float radius) {
		int step = (int) (radius / 3.0F);
		if (sphereSource == entries && sphereStep == step) return sphereList;
		double limit = (step + 1) * 3.0;
		double limitSq = limit * limit;
		List<Forced> out = new ArrayList<>();
		for (Forced forced : entries) {
			double dx = forced.pos().getX() + 0.5 - camera.x;
			double dy = forced.pos().getY() + 0.5 - camera.y;
			double dz = forced.pos().getZ() + 0.5 - camera.z;
			if (dx * dx + dy * dy + dz * dz > limitSq) out.add(forced);
		}
		sphereSource = entries;
		sphereStep = step;
		sphereList = out;
		return out;
	}
	private static void drawForced(ClientLevel level, View view, List<BlockPos> altars, boolean translucentPass, boolean post, float sphere) {
		Vec3 camera = view.camera();
		List<Forced> entries = forcedFor(level, camera, altars, view.partial());
		if (sphere >= 0.0F) {
			entries = beyondSphere(entries, camera, sphere);
			List<BlockPos> beyond = new ArrayList<>();
			double limit = ((int) (sphere / 3.0F) + 1) * 3.0;
			for (BlockPos altar : altars) {
				if (altar.distToCenterSqr(camera) > limit * limit) beyond.add(altar);
			}
			altars = beyond;
		}
		List<RealmField.Absence> absences = translucentPass || !RealmFloat.isClientFloating() ? List.of() : RealmAbsences.visible(level, camera);
		if (sphere >= 0.0F) {
			float cleared = sphere;
			absences = absences.stream().filter(absence -> absence.centre().distanceTo(camera) > cleared).toList();
		}
		if (entries.isEmpty() && absences.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorting savedSorting = RenderSystem.getVertexSorting();
		float savedFogStart = RenderSystem.getShaderFogStart();
		float savedFogEnd = RenderSystem.getShaderFogEnd();

		Matrix4f farProjection = new Matrix4f(savedProjection);
		farProjection.m02(farProjection.m03() * FAR_DEPTH_SCALE);
		farProjection.m12(farProjection.m13() * FAR_DEPTH_SCALE);
		farProjection.m22(farProjection.m23() * FAR_DEPTH_SCALE);
		farProjection.m32(farProjection.m33() * FAR_DEPTH_SCALE);

		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		modelView.set(view.modelView());
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.setShaderFogStart(Float.MAX_VALUE);
		RenderSystem.setShaderFogEnd(Float.MAX_VALUE);
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		if (!translucentPass && !post && uploadForcedBoxes(entries, camera)) {
			RenderSystem.setShader(GameRenderer::getPositionShader);
			RenderSystem.disableCull();
			RenderSystem.depthFunc(GL11.GL_ALWAYS);
			RenderSystem.colorMask(false, false, false, false);
			forcedBoxBuffer.bind();
			forcedBoxBuffer.drawWithShader(offsetView(view, forcedBoxOrigin), farProjection, RenderSystem.getShader());
			VertexBuffer.unbind();
			RenderSystem.colorMask(true, true, true, true);
			RenderSystem.enableCull();
		}
		if (!entries.isEmpty() && uploadForced(level, entries, camera)) {
			RenderSystem.setShader(GameRenderer::getRendertypeCutoutShader);
			RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
			mc.gameRenderer.lightTexture().turnOnLightLayer();
			RenderSystem.depthFunc(GL11.GL_LEQUAL);
			if (translucentPass) {
				RenderSystem.enablePolygonOffset();
				RenderSystem.polygonOffset(-1.0F, -1.0F);
			}
			forcedBuffer.bind();
			forcedBuffer.drawWithShader(offsetView(view, forcedMeshOrigin), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
			VertexBuffer.unbind();
			if (translucentPass) {
				RenderSystem.disablePolygonOffset();
			}
		}

		if (!translucentPass) {
			drawAltarItems(level, view, altars);
			drawEssences(level, view, entries);
			drawAbsences(view, absences);
		}

		mc.gameRenderer.lightTexture().turnOffLightLayer();
		RenderSystem.setShaderFogStart(savedFogStart);
		RenderSystem.setShaderFogEnd(savedFogEnd);
		modelView.popMatrix();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.enableCull();
	}
}