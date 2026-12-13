package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.RNBlockStateProperties;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.content.RNStats;
import net.minecraft.world.effect.MobEffectInstance;
import corundum.rubinated_nether.event.PocketwatchDeathHandler;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.blocks.RubinationAltarBlock;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.content.RubinationConverter;
import corundum.rubinated_nether.content.items.Hyperrubination;
import corundum.rubinated_nether.content.items.PocketwatchItem;
import corundum.rubinated_nether.utils.RNConfig;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import corundum.rubinated_nether.content.RubinousOmen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.util.UUID;

public class RubinationAltarBlockEntity extends BlockEntity implements Nameable {

	public enum RitualState {
		EMPTY,
		RUNNING,
		COMPLETE,
		ESSENCE
	}

	public enum BeginResult {
		STARTED,
		NO_ESSENCE,
		NOT_READY,
		NO_RUNE,
		NO_OMEN,
		INVALID
	}

	public static final int RITUAL_TICKS = 530;
	public static final double PARTICIPANT_RANGE = 16.0;

	private static final double BOUNDARY_RADIUS = 10.0;
	private static final double BOUNDARY_NEAR = 2.0;
	private static final int BOUNDARY_OMEN_TICKS = 2400;
	private static final double BOUNDARY_VIEW_RANGE = 48.0;
	private static final int BOUNDARY_GLYPHS_PER_TICK = 8;
	private static final int REALM_BLACK_TICKS = 30;
	private static final int REALM_BLACK_SHOW_TICKS = 3;
	private static final int REALM_LOCK_GRACE = 3;
	private static final String KEY_NOT_READY = "message.rubinated_nether.hyperrubination_not_ready";
	private static final String KEY_NEEDS_OMEN = "message.rubinated_nether.hyperrubination_needs_omen";
	private static final int VALIDATE_INTERVAL = 20;
	private static final Map<UUID, RealmLock> REALM_LOCKS = new ConcurrentHashMap<>();

	private static final Map<UUID, RealmAnchor> REALM_ANCHORS = new ConcurrentHashMap<>();

	private record RealmLock(ResourceKey<Level> dimension, long until) {
	}

	private record RealmAnchor(ResourceKey<Level> dimension, BlockPos pos) {
	}

	private record Home(RealmAnchor anchor, long due, boolean keepRealm) {
	}

	private static final double STAY_RANGE = 10.0;
	private static final Map<UUID, Home> HOME = new ConcurrentHashMap<>();

	public static void tickHome(ServerPlayer player) {
		Home home = HOME.get(player.getUUID());
		if (home == null || player.level().getGameTime() < home.due()) return;
		HOME.remove(player.getUUID());
		RealmAnchor current = REALM_ANCHORS.get(player.getUUID());
		if (current != null) {
			if (!home.anchor().equals(current)) return;
			if (!home.keepRealm()) {
				REALM_ANCHORS.remove(player.getUUID());
				REALM_LOCKS.remove(player.getUUID());
			}
		}
		PocketwatchDeathHandler.teleportToSpawn(player);
	}

	private Set<UUID> tiedPlayers(ServerLevel level) {
		RealmAnchor mine = this.anchor();
		Set<UUID> tied = new HashSet<>();
		for (ServerPlayer player : level.players()) {
			if (mine.equals(realmOf(player))) tied.add(player.getUUID());
		}
		return tied;
	}

	private static boolean isNearAltar(ServerLevel level, ServerPlayer player) {
		int range = (int) Math.ceil(STAY_RANGE);
		BlockPos center = player.blockPosition();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -range; dx <= range; dx++) {
			for (int dy = -range; dy <= range; dy++) {
				for (int dz = -range; dz <= range; dz++) {
					cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
					if (!level.isLoaded(cursor) || !level.getBlockState(cursor).is(RNBlocks.RUBINATION_ALTAR.get())) continue;
					if (player.distanceToSqr(Vec3.atCenterOf(cursor)) <= STAY_RANGE * STAY_RANGE) return true;
				}
			}
		}
		return false;
	}

	private void sendHome(ServerLevel level, Set<UUID> tied) {
		this.scheduleHome(level, tied, level.getGameTime(), true);
	}

	private void scheduleHome(ServerLevel level, Set<UUID> tied, long due, boolean hold) {
		RealmAnchor anchor = this.anchor();
		double stay = STAY_RANGE * STAY_RANGE;
		for (UUID id : tied) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player == null || player.level() != level) continue;
			if (player.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) <= stay || isNearAltar(level, player)) continue;
			if (hold) {
				REALM_ANCHORS.put(id, anchor);
				REALM_LOCKS.put(id, new RealmLock(level.dimension(), due + RubinateRealmPayload.COLLAPSE_DURATION + REALM_LOCK_GRACE));
			}
			HOME.put(id, new Home(anchor, due, hold));
		}
	}

	private static final Map<UUID, RealmAnchor> FORCED = new ConcurrentHashMap<>();

	public static void resumeRealm(ServerPlayer player) {
		UUID id = player.getUUID();
		RealmLock lock = REALM_LOCKS.get(id);
		RealmAnchor anchor = REALM_ANCHORS.get(id);
		if (lock == null || anchor == null || lock.until() != Long.MAX_VALUE) return;
		if (!lock.dimension().equals(player.level().dimension())) return;
		PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(anchor.pos(), anchor.dimension(), player.level().getGameTime()));
	}

	public static boolean forceEnter(ServerPlayer player) {
		if (isRealmLocked(player)) return false;
		ServerLevel level = player.serverLevel();
		UUID id = player.getUUID();
		RealmAnchor anchor = new RealmAnchor(level.dimension(), player.blockPosition());
		HOME.remove(id);
		FORCED.put(id, anchor);
		REALM_ANCHORS.put(id, anchor);
		REALM_LOCKS.put(id, new RealmLock(level.dimension(), Long.MAX_VALUE));
		PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(anchor.pos(), anchor.dimension(), level.getGameTime()));
		return true;
	}

	public static boolean forceExit(ServerPlayer player) {
		UUID id = player.getUUID();
		RealmAnchor forced = FORCED.remove(id);
		RealmAnchor anchor = REALM_ANCHORS.get(id);
		if (forced == null && !isRealmLocked(player)) return false;
		HOME.remove(id);
		REALM_ANCHORS.remove(id);
		REALM_LOCKS.remove(id);
		RealmAnchor shown = anchor != null ? anchor : forced;
		if (shown != null) {
			PacketDistributor.sendToPlayer(player, RubinateRealmPayload.collapse(shown.pos(), shown.dimension(), player.level().getGameTime()));
		}
		return true;
	}

	public static boolean leaveRealm(ServerPlayer player) {
		if (!isRealmLocked(player)) return false;
		UUID id = player.getUUID();
		RealmAnchor anchor = REALM_ANCHORS.get(id);
		if (anchor != null) {
			RubinationAltarBlockEntity altar = altarAt(player.server, anchor);
			if (altar != null) {
				if (altar.ritualState == RitualState.RUNNING) return false;
				altar.viewers.remove(id);
				altar.returning.remove(id);
			}
		}
		return forceExit(player);
	}

	public static void expel(ServerPlayer player) {
		UUID id = player.getUUID();
		RealmAnchor forced = FORCED.remove(id);
		RealmAnchor anchor = REALM_ANCHORS.get(id);
		if (anchor != null) {
			RubinationAltarBlockEntity altar = altarAt(player.server, anchor);
			if (altar != null) {
				altar.viewers.remove(id);
				altar.returning.remove(id);
			}
		}
		HOME.remove(id);
		REALM_ANCHORS.remove(id);
		REALM_LOCKS.remove(id);
		RealmAnchor shown = anchor != null ? anchor : forced;
		if (shown != null) {
			PacketDistributor.sendToPlayer(player, RubinateRealmPayload.collapse(shown.pos(), shown.dimension(), player.level().getGameTime()));
		}
		PocketwatchDeathHandler.teleportToSpawn(player);
	}

	public static boolean isRealmLocked(Player player) {
		if (REALM_LOCKS.isEmpty()) return false;
		RealmLock lock = REALM_LOCKS.get(player.getUUID());
		if (lock == null) return false;
		Level level = player.level();
		if (level.getGameTime() > lock.until() || !level.dimension().equals(lock.dimension())) {
			if (level.getGameTime() > lock.until()) {
				REALM_LOCKS.remove(player.getUUID(), lock);
				REALM_ANCHORS.remove(player.getUUID());
			}
			return false;
		}
		return true;
	}

	@Nullable
	public static ResourceKey<Level> realmDimensionOf(Player player) {
		if (!isRealmLocked(player)) return null;
		RealmAnchor anchor = REALM_ANCHORS.get(player.getUUID());
		return anchor == null ? null : anchor.dimension();
	}

	@Nullable
	public static Object realmOf(Player player) {
		return isRealmLocked(player) ? REALM_ANCHORS.get(player.getUUID()) : null;
	}

	private RealmAnchor anchor() {
		return new RealmAnchor(this.level.dimension(), this.worldPosition);
	}

	private void claimRealm(UUID id) {
		REALM_ANCHORS.put(id, this.anchor());
	}

	private boolean ownsRealm(UUID id) {
		return this.anchor().equals(REALM_ANCHORS.get(id));
	}

	private void releaseRealm(UUID id) {
		if (REALM_ANCHORS.remove(id, this.anchor())) {
			REALM_LOCKS.remove(id);
		}
	}

	private void releaseRealmLocks() {
		for (UUID id : this.participants) {
			this.releaseRealm(id);
		}
	}

	private static final int CHECK_INTERVAL = 40;
	private static final double SERVER_PLAYER_RANGE = 48.0;
	private static final double PARTICLE_RANGE = 32.0;
	private static final int GLYPH_CHANCE = 80;
	private static final double MIN_RISE = 2.0;
	private static final double MAX_RISE = 4.0;
	private static final double SIDEWAYS_SPREAD = 0.6;

	private boolean ready;
	private boolean boundary;

	private RitualState ritualState = RitualState.EMPTY;
	private ItemStack ritualItem = ItemStack.EMPTY;
	private int ritualTicksLeft;
	private final Set<UUID> participants = new HashSet<>();
	private final Map<UUID, ServerPlayer> synced = new HashMap<>();
	private boolean creativeRitual;
	private Rubination activeRune = Rubination.EMPTY;
	private BlockPos activeRunestone;

	// Essence hold state (server only; rebuilt after load)
	private final Set<UUID> viewers = new HashSet<>();
	/** Players who were inside this realm when they left; they are put back into it when they rejoin. */
	private final Set<UUID> returning = new HashSet<>();
	private boolean holdActive;
	private boolean joinPending;
	private boolean essenceChecked;

	private final List<BlockPos> emitters = new ArrayList<>();
	private int scanCooldown;

	public RubinationAltarBlockEntity(BlockPos pos, BlockState blockState) {
		super(RNBlockEntities.RUBINATION_ALTAR.get(), pos, blockState);
	}

	public static void tick(
		Level level,
		BlockPos pos,
		BlockState state,
		RubinationAltarBlockEntity altarBlockEntity
	) {
		if (level.isClientSide) {
			altarBlockEntity.clientTick(level, pos);
		} else {
			altarBlockEntity.serverTick(level, pos, state);
		}
	}

	private void updateBoundary(ServerLevel level) {
		boolean active = this.ritualState == RitualState.RUNNING || (this.ritualState == RitualState.ESSENCE && this.holdActive);
		boolean show = active && this.boundaryWanted(level);
		if (show != this.boundary) {
			this.boundary = show;
			this.syncToClients();
		}
	}

	private boolean boundaryWanted(ServerLevel level) {
		Vec3 center = Vec3.atCenterOf(this.worldPosition);
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.distanceToSqr(center) <= BOUNDARY_NEAR * BOUNDARY_NEAR) return true;
		}
		RealmAnchor mine = this.anchor();
		for (ServerPlayer player : level.players()) {
			if (!mine.equals(realmOf(player))) continue;
			MobEffectInstance omen = player.getEffect(RNEffects.RUBINOUS_OMEN);
			if (omen != null && !omen.isInfiniteDuration() && omen.getDuration() < BOUNDARY_OMEN_TICKS) return true;
		}
		return false;
	}

	private void spawnBoundary(Level level, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		Player viewer = level.getNearestPlayer(center.x, center.y, center.z, BOUNDARY_VIEW_RANGE, false);
		if (viewer == null) return;
		RandomSource random = level.random;
		for (int i = 0; i < BOUNDARY_GLYPHS_PER_TICK; i++) {
			double theta = random.nextDouble() * Math.PI * 2.0;
			double cosPhi = random.nextDouble() * 2.0 - 1.0;
			double sinPhi = Math.sqrt(1.0 - cosPhi * cosPhi);
			double x = center.x + sinPhi * Math.cos(theta) * BOUNDARY_RADIUS;
			double y = center.y + cosPhi * BOUNDARY_RADIUS;
			double z = center.z + sinPhi * Math.sin(theta) * BOUNDARY_RADIUS;
			level.addParticle(RNParticleTypes.RUBIN_GLYPH.get(), x, y, z,
					(random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.8);
		}
	}

	private void serverTick(Level level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel boundaryLevel && Math.floorMod(level.getGameTime() + pos.asLong(), 10L) == 0L) {
			this.updateBoundary(boundaryLevel);
		}
		if (this.ritualState == RitualState.RUNNING && level instanceof ServerLevel serverLevel) {
			this.tickRitual(serverLevel, pos, state);
			return;
		}
		if (this.ritualState == RitualState.ESSENCE && level instanceof ServerLevel serverLevel) {
			this.tickEssence(serverLevel, pos);
			return;
		}
		if (Math.floorMod(level.getGameTime() + pos.asLong(), (long) CHECK_INTERVAL) != 0L) return;

		if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				SERVER_PLAYER_RANGE, e -> !e.isSpectator()) == null) return;

		int r = RubinationConverter.ALTAR_SCAN_RADIUS;
		if (!level.hasChunksAt(pos.offset(-r, -r, -r), pos.offset(r, r, r))) return;

		boolean nowReady = RubinationConverter.hasEnoughRubinatedBlocks(level, pos);
		if (nowReady != this.ready) {
			this.ready = nowReady;
			this.setChanged();
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
			level.updateNeighbourForOutputSignal(pos, state.getBlock());
		}
	}

	private void tickRitual(ServerLevel level, BlockPos pos, BlockState state) {
		this.syncParticipants(level, pos);
		if (this.ritualItem.isEmpty()) {
			this.resetRitual(level, pos, state);
			return;
		}
		this.ritualTicksLeft--;
		this.keepLoaded(level);
		if (this.ritualTicksLeft > REALM_BLACK_TICKS) {
			RealmLock lock = new RealmLock(level.dimension(), level.getGameTime() + REALM_LOCK_GRACE);
			for (UUID id : this.participants) {
				if (this.ownsRealm(id)) {
					REALM_LOCKS.put(id, lock);
				}
			}
		} else if (this.ritualTicksLeft == REALM_BLACK_TICKS) {
			this.holdParticipantsInRealm(level, pos, false);
		} else if (this.ritualTicksLeft == REALM_BLACK_SHOW_TICKS) {
			this.holdParticipantsInRealm(level, pos, true);
		}
		if (this.ritualTicksLeft > 0 && this.ritualTicksLeft % VALIDATE_INTERVAL == 0 && !this.isRitualStillValid(level, pos)) {
			this.collapseRitual(level, pos);
			return;
		}
		if (this.ritualTicksLeft <= 0) {
			this.completeRitual(level, pos, state);
		} else if (this.ritualTicksLeft % 20 == 0) {
			this.setChanged();
		}
	}

	private void syncParticipants(ServerLevel level, BlockPos pos) {
		long start = level.getGameTime() - (RITUAL_TICKS - this.ritualTicksLeft);
		for (UUID id : this.participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player == null || player.level() != level) {
				this.synced.remove(id);
				continue;
			}
			if (this.synced.get(id) == player) continue;
			this.synced.put(id, player);
			PacketDistributor.sendToPlayer(player, new RubinateRealmPayload(pos, level.dimension(), start, RITUAL_TICKS));
		}
		this.synced.keySet().retainAll(this.participants);
	}

	private boolean isRitualStillValid(ServerLevel level, BlockPos pos) {
		if (!this.creativeRitual && !RubinationConverter.hasEnoughRubinatedBlocks(level, pos)) return false;
		return this.isActiveRunestoneIntact(level);
	}

	private boolean isActiveRunestoneIntact(Level level) {
		if (this.activeRunestone == null || this.activeRune == Rubination.EMPTY) return true;
		BlockState stone = level.getBlockState(this.activeRunestone);
		return stone.is(RNBlocks.RUNESTONE.get())
				&& stone.getValue(RNBlockStateProperties.HAS_RUNE) == this.activeRune;
	}

	@Nullable
	private static BlockPos findRunestone(Level level, BlockPos altarPos, Rubination rune) {
		for (BlockPos offset : RubinationAltarBlock.RUNESTONE_OFFSETS) {
			BlockPos candidate = altarPos.offset(offset);
			BlockState stone = level.getBlockState(candidate);
			if (stone.is(RNBlocks.RUNESTONE.get()) && stone.getValue(RNBlockStateProperties.HAS_RUNE) == rune) {
				return candidate;
			}
		}
		return null;
	}

	/** Winds the running ritual down with the breaking animation; the unchanged item stays on the altar. */
	private void collapseRitual(ServerLevel level, BlockPos pos) {
		Set<UUID> tied = this.tiedPlayers(level);
		this.sendToParticipants(level, RubinateRealmPayload.collapse(pos, level.dimension(), level.getGameTime()));
		this.releaseRealmLocks();
		this.sendHome(level, tied);
		this.participants.clear();
		this.ritualState = this.ritualItem.isEmpty() ? RitualState.EMPTY : RitualState.COMPLETE;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
		this.activeRune = Rubination.EMPTY;
		this.activeRunestone = null;
		this.syncToClients();
	}

	// ---- Rubinate Essence (a flame block sits on top of the altar) ----

	private static boolean isRealmMember(ServerPlayer player) {
		return !player.isSpectator() && RubinousOmen.hasOmen(player);
	}

	private boolean canJoinRealm(ServerPlayer player) {
		return isRealmMember(player)
				&& player.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) <= PARTICIPANT_RANGE * PARTICIPANT_RANGE;
	}

	/** Keeps the altar's chunk ticking while a realm is up, so the wall and the checks keep working far away. */
	private void keepLoaded(ServerLevel level) {
		ChunkPos chunk = new ChunkPos(this.worldPosition);
		level.getChunkSource().addRegionTicket(TicketType.UNKNOWN, chunk, 2, chunk);
	}

	/** Returns the translation key explaining why the essence cannot be placed, or null when it can. */
	public boolean isOmenRefusal(String refusal) {
		return KEY_NEEDS_OMEN.equals(refusal);
	}

	@Nullable
	public String essenceRefusal(@Nullable Player giver) {
		if (this.level == null || this.ritualState != RitualState.EMPTY || !this.ritualItem.isEmpty()) return KEY_NOT_READY;
		boolean creative = giver != null && giver.getAbilities().instabuild;
		if (this.level.isClientSide) {
			return creative || this.ready ? null : KEY_NOT_READY;
		}
		if (giver == null && this.level instanceof ServerLevel serverLevel && !this.hasOmenPlayerAround(serverLevel)) return KEY_NEEDS_OMEN;
		if (!creative && !RubinationConverter.hasEnoughRubinatedBlocks(this.level, this.worldPosition)) return KEY_NOT_READY;
		return null;
	}

	private boolean hasOmenPlayerAround(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (this.canJoinRealm(player)) return true;
		}
		return false;
	}

	/** The flame block has already been placed above the altar; start tracking it. */
	public boolean acceptEssence(@Nullable Player giver) {
		if (!(this.level instanceof ServerLevel level)) return false;
		if (this.essenceRefusal(giver) != null) return false;

		this.ritualState = RitualState.ESSENCE;
		this.creativeRitual = giver != null && giver.getAbilities().instabuild;
		this.viewers.clear();
		this.returning.clear();
		this.holdActive = false;
		this.essenceChecked = false;
		level.playSound(null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.6F);
		this.syncToClients();
		return true;
	}

	/** Right click with the essence item: places the flame above the altar. Returns a refusal key, or null on success. */
	@Nullable
	public String giveEssence(Player giver, ItemStack input) {
		String refusal = this.essenceRefusal(giver);
		if (refusal != null) return refusal;
		if (!input.is(RNTags.Items.REALM_INPUT) || !(input.getItem() instanceof BlockItem blockItem)) return KEY_NOT_READY;
		BlockState inputState = blockItem.getBlock().defaultBlockState();
		if (!inputState.is(RNTags.Blocks.REALM_INPUT)) return KEY_NOT_READY;
		BlockPos above = this.worldPosition.above();
		BlockState aboveState = this.level.getBlockState(above);
		if (!aboveState.isAir() && !aboveState.canBeReplaced()) return KEY_NOT_READY;
		this.level.setBlock(above, inputState, Block.UPDATE_ALL);
		return this.acceptEssence(giver) ? null : KEY_NOT_READY;
	}

	/** Takes the flame back (right click) and collapses the realm. */
	public ItemStack removeEssence() {
		if (this.ritualState != RitualState.ESSENCE || !(this.level instanceof ServerLevel level)) return ItemStack.EMPTY;
		this.stopHold(level, this.worldPosition, true);
		this.ritualState = RitualState.EMPTY;
		this.creativeRitual = false;
		ItemStack returned = new ItemStack(level.getBlockState(this.worldPosition.above()).getBlock());
		level.removeBlock(this.worldPosition.above(), false);
		this.syncToClients();
		return returned;
	}

	public boolean isHoldingEssence() {
		return this.ritualState == RitualState.ESSENCE;
	}

	private void tickEssence(ServerLevel level, BlockPos pos) {
		long time = level.getGameTime();
		BlockPos above = pos.above();

		if (!level.getBlockState(above).is(RNTags.Blocks.REALM_INPUT)) {
			// The flame was destroyed some other way
			this.stopHold(level, pos, true);
			this.ritualState = RitualState.EMPTY;
			this.creativeRitual = false;
			this.syncToClients();
			return;
		}

		if (!this.viewers.isEmpty()) this.keepLoaded(level);

		if (!this.essenceChecked || Math.floorMod(time + pos.asLong(), (long) VALIDATE_INTERVAL) == 0L) {
			this.essenceChecked = true;
			boolean ok = this.creativeRitual || RubinationConverter.hasEnoughRubinatedBlocks(level, pos);
			if (ok && !this.holdActive) {
				this.holdActive = true;
				this.joinPending = true;
				this.viewers.clear();
			} else if (!ok && this.holdActive) {
				this.stopHold(level, pos, true);
			}
		}
		if (!this.holdActive) return;

		Set<UUID> joining = new HashSet<>();
		if (this.joinPending) {
			this.joinPending = false;
			for (ServerPlayer player : level.players()) {
				if (this.canJoinRealm(player)) joining.add(player.getUUID());
			}
			this.absorbRealms(level, joining);
		}
		if (!this.returning.isEmpty()) {
			for (ServerPlayer player : level.players()) {
				UUID id = player.getUUID();
				if (this.viewers.contains(id) || !this.returning.remove(id)) continue;
				if (!isRealmMember(player)) continue;
				this.claimRealm(id);
				this.viewers.add(id);
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(pos, level.dimension(), time));
			}
		}
		for (ServerPlayer player : level.players()) {
			UUID id = player.getUUID();
			if (!this.viewers.contains(id) && joining.contains(id)) {
				this.claimRealm(id);
				this.viewers.add(id);
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(pos, level.dimension(), time));
				RNAdvancementAwards.award(player, "rubinate_realm", "rubinate_realm");
			}
			if (!this.viewers.contains(id)) continue;
			if (!this.ownsRealm(id)) {
				this.viewers.remove(id);
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.cancel(pos, level.dimension()));
			} else if (isRealmMember(player)) {
				REALM_LOCKS.put(id, new RealmLock(level.dimension(), time + REALM_LOCK_GRACE));
			} else {
				this.viewers.remove(id);
				this.releaseRealm(id);
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.collapse(pos, level.dimension(), time));
				this.sendHome(level, Set.of(id));
			}
		}
		this.viewers.removeIf(id -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) return false;
			if (player == null) this.returning.add(id);
			this.releaseRealm(id);
			return true;
		});
	}

	@Nullable
	private static RubinationAltarBlockEntity altarAt(MinecraftServer server, RealmAnchor anchor) {
		ServerLevel level = server.getLevel(anchor.dimension());
		if (level == null || !level.isLoaded(anchor.pos())) return null;
		return level.getBlockEntity(anchor.pos()) instanceof RubinationAltarBlockEntity altar ? altar : null;
	}

	private void absorbRealms(ServerLevel level, Set<UUID> joining) {
		RealmAnchor mine = this.anchor();
		Set<RealmAnchor> sources = new HashSet<>();
		for (ServerPlayer player : level.players()) {
			if (!joining.contains(player.getUUID())) continue;
			RealmAnchor source = REALM_ANCHORS.get(player.getUUID());
			if (source != null && !source.equals(mine) && isRealmLocked(player)) sources.add(source);
		}
		for (RealmAnchor source : sources) {
			RubinationAltarBlockEntity altar = altarAt(level.getServer(), source);
			if (altar == null || altar.ritualState != RitualState.ESSENCE || !altar.holdActive) continue;
			for (ServerPlayer player : level.players()) {
				if (source.equals(realmOf(player))) joining.add(player.getUUID());
			}
			this.returning.addAll(altar.returning);
			altar.extinguish(level);
		}
	}

	private void extinguish(ServerLevel level) {
		for (UUID id : this.viewers) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) {
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.cancel(this.worldPosition, level.dimension()));
			}
		}
		this.viewers.clear();
		this.returning.clear();
		this.holdActive = false;
		this.ritualState = RitualState.EMPTY;
		this.creativeRitual = false;
		BlockPos above = this.worldPosition.above();
		BlockState flame = level.getBlockState(above);
		if (flame.is(RNTags.Blocks.REALM_INPUT)) {
			level.removeBlock(above, false);
		}
		this.syncToClients();
	}

	/** Ends the indefinite realm; with animate the realm players see the breaking animation. */
	private void stopHold(ServerLevel level, BlockPos pos, boolean animate) {
		Set<UUID> tied = animate ? this.tiedPlayers(level) : Set.of();
		for (UUID id : this.viewers) {
			if (!this.ownsRealm(id)) continue;
			this.releaseRealm(id);
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) {
				PacketDistributor.sendToPlayer(player, animate
						? RubinateRealmPayload.collapse(pos, level.dimension(), level.getGameTime())
						: RubinateRealmPayload.cancel(pos, level.dimension()));
			}
		}
		this.viewers.clear();
		this.returning.clear();
		this.holdActive = false;
		this.sendHome(level, tied);
	}

	public BeginResult beginHyperrubination(ServerPlayer initiator, ItemStack single) {
		if (!(this.level instanceof ServerLevel level)) return BeginResult.INVALID;
		if (!RubinousOmen.hasOmen(initiator)) return BeginResult.NO_OMEN;
		if (this.ritualState != RitualState.ESSENCE
				|| !level.getBlockState(this.worldPosition.above()).is(RNTags.Blocks.REALM_INPUT)) return BeginResult.NO_ESSENCE;
		boolean repair = PocketwatchItem.isBroken(single);
		if (single.isEmpty() || (!repair && !Hyperrubination.isEligible(level.registryAccess(), single))) return BeginResult.INVALID;

		boolean creative = initiator.getAbilities().instabuild;
		if (!creative && !RubinationConverter.hasEnoughRubinatedBlocks(level, this.worldPosition)) return BeginResult.NOT_READY;

		Rubination rune = Rubination.EMPTY;
		BlockPos runestone = null;
		if (!creative && !repair && !Hyperrubination.isConversionInput(single)) {
			Rubination needed = Hyperrubination.rubinationOf(level.registryAccess(), single);
			if (needed == null) return BeginResult.INVALID;
			runestone = findRunestone(level, this.worldPosition, needed);
			if (runestone == null) return BeginResult.NO_RUNE;
			rune = needed;
		}

		this.activeRune = rune;
		this.activeRunestone = runestone;
		this.creativeRitual = creative;
		this.ritualItem = single.copyWithCount(1);
		this.ritualState = RitualState.RUNNING;
		this.ritualTicksLeft = RITUAL_TICKS;
		this.synced.clear();
		this.participants.clear();

		// Only players with the Rubinous Omen take part in the ritual
		for (ServerPlayer player : level.players()) {
			if (this.canJoinRealm(player)) {
				this.participants.add(player.getUUID());
				this.claimRealm(player.getUUID());
			}
		}
		for (UUID id : this.viewers) {
			if (this.participants.contains(id) || !this.ownsRealm(id)) continue;
			this.releaseRealm(id);
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) {
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.cancel(this.worldPosition, level.dimension()));
			}
		}
		this.viewers.clear();
		this.holdActive = false;

		// The flame is replaced by the item
		level.removeBlock(this.worldPosition.above(), false);

		this.sendToParticipants(level, new RubinateRealmPayload(this.worldPosition, level.dimension(), level.getGameTime(), RITUAL_TICKS));
		for (UUID id : this.participants) {
			ServerPlayer participant = level.getServer().getPlayerList().getPlayer(id);
			if (participant != null) this.synced.put(id, participant);
		}
		level.playSound(null, this.worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.6F);
		this.syncToClients();
		return BeginResult.STARTED;
	}

	private void completeRitual(ServerLevel level, BlockPos pos, BlockState state) {
		ItemStack result = ItemStack.EMPTY;
		boolean repair = PocketwatchItem.isBroken(this.ritualItem);
		String conversionAward = Hyperrubination.conversionAdvancement(this.ritualItem);
		boolean conversion = Hyperrubination.isConversionInput(this.ritualItem);
		if (this.creativeRitual || RubinationConverter.hasEnoughRubinatedBlocks(level, pos)) {
			result = repair ? PocketwatchItem.repaired(this.ritualItem) : Hyperrubination.apply(level.registryAccess(), this.ritualItem);
		}
		boolean success = !result.isEmpty();
		if (success) {
			this.ritualItem = result;
			if (!repair) {
				for (UUID id : this.participants) {
					ServerPlayer participant = level.getServer().getPlayerList().getPlayer(id);
					if (participant != null) participant.awardStat(RNStats.RUBINATE_ITEM.get());
				}
			}
			if (!repair && !conversion) {
				for (UUID id : this.participants) {
					ServerPlayer participant = level.getServer().getPlayerList().getPlayer(id);
					if (participant != null) RNAdvancementAwards.award(participant, "hyperrubinated_item", "hyperrubinated_item");
				}
			}
			String achievement = repair ? "repair_pocketwatch" : conversionAward;
			if (achievement != null) {
				for (UUID id : this.participants) {
					ServerPlayer participant = level.getServer().getPlayerList().getPlayer(id);
					if (participant != null) RNAdvancementAwards.award(participant, achievement, achievement);
				}
			}
			if (!this.creativeRitual) {
				RubinationConverter.derubinateBlocks(level, pos, RubinationConverter.ALTAR_SCAN_RADIUS, repair ? Math.max(1, RNConfig.altarRubinationCost) : Integer.MAX_VALUE);
				this.ready = false;
				level.updateNeighbourForOutputSignal(pos, state.getBlock());
			}
		}
		this.creativeRitual = false;
		this.activeRune = Rubination.EMPTY;
		this.activeRunestone = null;

		this.ritualState = RitualState.COMPLETE;
		this.ritualTicksLeft = 0;
		this.participants.clear();
		level.playSound(null, pos, success ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.5F, success ? 0.7F : 1.0F);
		this.syncToClients();
	}

	private void holdParticipantsInRealm(ServerLevel level, BlockPos pos, boolean showBlack) {
		for (UUID id : this.participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player == null || player.level() != level || !this.ownsRealm(id) || !isRealmMember(player)) {
				this.releaseRealm(id);
				continue;
			}
			REALM_LOCKS.put(id, new RealmLock(level.dimension(), Long.MAX_VALUE));
			if (showBlack) {
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(pos, level.dimension(), level.getGameTime()));
			}
		}
	}

	private void releaseRemainingRealm(ServerLevel level) {
		RealmAnchor mine = this.anchor();
		for (ServerPlayer player : level.players()) {
			UUID id = player.getUUID();
			RealmLock lock = REALM_LOCKS.get(id);
			if (lock == null || lock.until() != Long.MAX_VALUE || !mine.equals(REALM_ANCHORS.get(id))) continue;
			REALM_ANCHORS.remove(id);
			REALM_LOCKS.remove(id);
			PacketDistributor.sendToPlayer(player, RubinateRealmPayload.collapse(this.worldPosition, level.dimension(), level.getGameTime()));
		}
	}

	public ItemStack collectRitualItem() {
		if (this.ritualState != RitualState.COMPLETE || this.ritualItem.isEmpty()) return ItemStack.EMPTY;
		ItemStack out = this.ritualItem;
		this.ritualItem = ItemStack.EMPTY;
		this.ritualState = RitualState.EMPTY;
		this.syncToClients();
		return out;
	}

	public void dropRitualItem(Level level, BlockPos pos) {
		if (level.isClientSide) return;
		boolean hadEssence = this.ritualState == RitualState.ESSENCE;
		Set<UUID> tied = null;
		if (level instanceof ServerLevel serverLevel) {
			if (this.ritualState == RitualState.RUNNING) {
				tied = this.tiedPlayers(serverLevel);
				this.sendToParticipants(serverLevel, RubinateRealmPayload.collapse(pos, serverLevel.dimension(), serverLevel.getGameTime()));
			} else if (hadEssence) {
				this.stopHold(serverLevel, pos, true);
			}
		}
		if (hadEssence) {
			ItemStack input = new ItemStack(level.getBlockState(pos.above()).getBlock());
			level.removeBlock(pos.above(), false);
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, input);
		}
		this.activeRune = Rubination.EMPTY;
		this.activeRunestone = null;
		ItemStack out = this.ritualItem;
		this.ritualItem = ItemStack.EMPTY;
		this.ritualState = RitualState.EMPTY;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
		this.releaseRealmLocks();
		this.participants.clear();
		if (tied != null && level instanceof ServerLevel serverLevel) {
			this.sendHome(serverLevel, tied);
		}
		if (level instanceof ServerLevel serverLevel) {
			this.releaseRemainingRealm(serverLevel);
		}
		if (!out.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, out);
		}
	}

	private void resetRitual(ServerLevel level, BlockPos pos, BlockState state) {
		Set<UUID> tied = this.tiedPlayers(level);
		this.sendToParticipants(level, RubinateRealmPayload.cancel(pos, level.dimension()));
		this.releaseRealmLocks();
		this.scheduleHome(level, tied, level.getGameTime(), false);
		this.participants.clear();
		this.ritualState = RitualState.EMPTY;
		this.ritualItem = ItemStack.EMPTY;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
		this.activeRune = Rubination.EMPTY;
		this.activeRunestone = null;
		this.syncToClients();
	}

	private void sendToParticipants(ServerLevel level, RubinateRealmPayload payload) {
		for (UUID id : this.participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) {
				PacketDistributor.sendToPlayer(player, payload);
			}
		}
	}

	private void syncToClients() {
		this.setChanged();
		if (this.level != null) {
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
		}
	}

	public RitualState getRitualState() {
		return this.ritualState;
	}

	public ItemStack getRitualItem() {
		return this.ritualItem;
	}

	public boolean isRitualActive() {
		return this.ritualState != RitualState.EMPTY;
	}

	public AABB getRenderBoundingBox() {
		return new AABB(this.worldPosition).expandTowards(0.0, 2.0, 0.0);
	}

	private void clientTick(Level level, BlockPos pos) {
		if (this.boundary) this.spawnBoundary(level, pos);
		if (!this.ready) {
			if (!this.emitters.isEmpty()) this.emitters.clear();
			this.scanCooldown = 0;
			return;
		}

		if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				PARTICLE_RANGE, e -> !e.isSpectator()) == null) return;

		if (--this.scanCooldown <= 0) {
			this.rescanEmitters(level, pos);
			this.scanCooldown = CHECK_INTERVAL;
		}

		RandomSource random = level.random;
		for (BlockPos blockPos : this.emitters) {
			if (random.nextInt(GLYPH_CHANCE) != 0) continue;

			double x = blockPos.getX() + 0.15 + random.nextDouble() * 0.7;
			double y = blockPos.getY() + 1.0;
			double z = blockPos.getZ() + 0.15 + random.nextDouble() * 0.7;

			double dx = (random.nextDouble() - 0.5) * SIDEWAYS_SPREAD;
			double dy = MIN_RISE + random.nextDouble() * (MAX_RISE - MIN_RISE);
			double dz = (random.nextDouble() - 0.5) * SIDEWAYS_SPREAD;

			level.addParticle(RNParticleTypes.RUBIN_GLYPH.get(), x, y, z, dx, dy, dz);
		}
	}

	private void rescanEmitters(Level level, BlockPos center) {
		this.emitters.clear();
		BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
		RubinationConverter.forEachRubinatedBlock(level, center, RubinationConverter.ALTAR_SCAN_RADIUS, pos -> {
			above.setWithOffset(pos, Direction.UP);
			if (!level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN)) {
				this.emitters.add(pos.immutable());
			}
			return true;
		});
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.ready = tag.getBoolean("Ready");
		this.boundary = tag.getBoolean("Boundary");
		this.loadRitual(tag, registries);
		this.synced.clear();
	}

	private void loadRitual(CompoundTag tag, HolderLookup.Provider registries) {
		int ordinal = tag.getInt("RitualState");
		RitualState[] states = RitualState.values();
		this.ritualState = ordinal >= 0 && ordinal < states.length ? states[ordinal] : RitualState.EMPTY;
		this.ritualItem = tag.contains("RitualItem", Tag.TAG_COMPOUND)
				? ItemStack.parse(registries, tag.getCompound("RitualItem")).orElse(ItemStack.EMPTY)
				: ItemStack.EMPTY;
		this.ritualTicksLeft = tag.getInt("RitualTicksLeft");
		this.creativeRitual = tag.getBoolean("CreativeRitual");
		this.activeRune = Rubination.byNameOrEmpty(tag.getString("ActiveRune"));
		this.activeRunestone = tag.contains("ActiveRunestone") ? BlockPos.of(tag.getLong("ActiveRunestone")) : null;
		this.participants.clear();
		ListTag list = tag.getList("Participants", Tag.TAG_INT_ARRAY);
		for (int i = 0; i < list.size(); i++) {
			this.participants.add(NbtUtils.loadUUID(list.get(i)));
		}
		this.returning.clear();
		ListTag realm = tag.getList("RealmViewers", Tag.TAG_INT_ARRAY);
		for (int i = 0; i < realm.size(); i++) {
			this.returning.add(NbtUtils.loadUUID(realm.get(i)));
		}
		if (this.ritualItem.isEmpty() && this.ritualState != RitualState.EMPTY && this.ritualState != RitualState.ESSENCE) {
			this.ritualState = RitualState.EMPTY;
		}
	}

	private void saveRitual(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putInt("RitualState", this.ritualState.ordinal());
		if (!this.ritualItem.isEmpty()) {
			tag.put("RitualItem", this.ritualItem.save(registries));
		}
		tag.putInt("RitualTicksLeft", this.ritualTicksLeft);
		tag.putBoolean("CreativeRitual", this.creativeRitual);
		tag.putString("ActiveRune", this.activeRune.getSerializedName());
		if (this.activeRunestone != null) tag.putLong("ActiveRunestone", this.activeRunestone.asLong());
		ListTag list = new ListTag();
		for (UUID id : this.participants) {
			list.add(NbtUtils.createUUID(id));
		}
		tag.put("Participants", list);
		ListTag realm = new ListTag();
		for (UUID id : this.viewers) {
			realm.add(NbtUtils.createUUID(id));
		}
		for (UUID id : this.returning) {
			if (!this.viewers.contains(id)) realm.add(NbtUtils.createUUID(id));
		}
		tag.put("RealmViewers", realm);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putBoolean("Ready", this.ready);
		this.saveRitual(tag, registries);
	}

	public boolean isReady() {
		return this.ready;
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.putBoolean("Ready", this.ready);
		tag.putBoolean("Boundary", this.boundary);
		tag.putInt("RitualState", this.ritualState.ordinal());
		if (!this.ritualItem.isEmpty()) {
			tag.put("RitualItem", this.ritualItem.save(registries));
		}
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public Component getName() {
		return Component.translatable("gui.rubinated_nether.rubination_altar");
	}
}
