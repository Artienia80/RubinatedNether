package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.client.render.RubinateEssenceRenderer;
import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.RNBlockStateProperties;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNStats;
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
import corundum.rubinated_nether.utils.RealmPresence;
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
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
	/** Players this close to the altar are drawn into the realm when an essence is given, and take part in rituals. */
	public static final double PARTICIPANT_RANGE = 10.0;

	private static final int REALM_BLACK_SHOW_TICKS = 3;
	private static final String KEY_NOT_READY = "message.rubinated_nether.hyperrubination_not_ready";
	private static final int VALIDATE_INTERVAL = 20;

	private static final int CHECK_INTERVAL = 40;
	private static final double SERVER_PLAYER_RANGE = 48.0;
	private static final double PARTICLE_RANGE = 32.0;
	private static final int GLYPH_CHANCE = 80;
	private static final double MIN_RISE = 2.0;
	private static final double MAX_RISE = 4.0;
	private static final double SIDEWAYS_SPREAD = 0.6;

	private boolean ready;

	private RitualState ritualState = RitualState.EMPTY;
	private ItemStack ritualItem = ItemStack.EMPTY;
	private int ritualTicksLeft;
	private final Set<UUID> participants = new HashSet<>();
	private final Set<UUID> essenceOwners = new HashSet<>();
	private final Map<UUID, ServerPlayer> synced = new HashMap<>();
	private boolean creativeRitual;
	private Rubination activeRune = Rubination.EMPTY;
	private BlockPos activeRunestone;

	/** Participants the running ritual drew into the realm; they are released again if it breaks. */
	private final Set<UUID> pulled = new HashSet<>();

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

	private void serverTick(Level level, BlockPos pos, BlockState state) {
		if (this.ritualState == RitualState.RUNNING && level instanceof ServerLevel serverLevel) {
			this.tickRitual(serverLevel, pos, state);
			return;
		}
		if (Math.floorMod(level.getGameTime() + pos.asLong(), (long) CHECK_INTERVAL) != 0L) return;

		BlockPos above = pos.above();
		if (level.getBlockState(above).is(RNBlocks.RUBINATE_ESSENCE.get())) {
			level.removeBlock(above, false);
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(RNBlocks.RUBINATE_ESSENCE.get()));
		}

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
		if (this.ritualTicksLeft == REALM_BLACK_SHOW_TICKS) {
			this.holdParticipantsInRealm(level, pos);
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
			if (player == null || player.level() != level || !RealmPresence.isIn(player)) {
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
		this.endRitualFor(level, RubinateRealmPayload.collapse(pos, level.dimension(), level.getGameTime()));
		this.ritualState = this.ritualItem.isEmpty() ? RitualState.EMPTY : RitualState.COMPLETE;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
		this.activeRune = Rubination.EMPTY;
		this.activeRunestone = null;
		this.syncToClients();
	}

	/** Everyone taking part sees the ritual end; the ones it pulled into the realm are released, the others stay. */
	private void endRitualFor(ServerLevel level, RubinateRealmPayload payload) {
		for (UUID id : this.participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player == null || player.level() != level) continue;
			if (!this.pulled.contains(id) && RealmPresence.isIn(player)) {
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.cancel(this.worldPosition, level.dimension()));
				PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(this.worldPosition, level.dimension(), level.getGameTime()));
			} else {
				PacketDistributor.sendToPlayer(player, payload);
			}
		}
		for (UUID id : this.pulled) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null) RealmPresence.release(player, false);
		}
		this.pulled.clear();
		this.participants.clear();
	}

	// ---- Rubinate Essence (a flame block sits on top of the altar) ----

	/** Keeps the altar's chunk ticking while a ritual runs, so it keeps working while players are far away. */
	private void keepLoaded(ServerLevel level) {
		ChunkPos chunk = new ChunkPos(this.worldPosition);
		level.getChunkSource().addRegionTicket(TicketType.UNKNOWN, chunk, 2, chunk);
	}

	/** Returns the translation key explaining why the essence cannot be placed, or null when it can. */
	@Nullable
	public String essenceRefusal(@Nullable Player giver) {
		if (this.level == null || this.ritualState != RitualState.EMPTY || !this.ritualItem.isEmpty()) return KEY_NOT_READY;
		boolean creative = giver != null && giver.getAbilities().instabuild;
		if (this.level.isClientSide) {
			return creative || this.ready ? null : KEY_NOT_READY;
		}
		if (!creative && !RubinationConverter.hasEnoughRubinatedBlocks(this.level, this.worldPosition)) return KEY_NOT_READY;
		return null;
	}

	/** The essence is personal: only the giver sees it above the altar and is drawn into the realm. */
	public boolean acceptEssence(ServerPlayer giver) {
		if (!(this.level instanceof ServerLevel level)) return false;
		if (this.essenceRefusal(giver) != null) return false;
		if (!this.essenceOwners.add(giver.getUUID())) return false;

		level.playSound(null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.6F);
		this.enterRealm(giver);
		this.syncToClients();
		return true;
	}

	public boolean overload(ServerPlayer player) {
		if (!(this.level instanceof ServerLevel level)) return false;
		if (this.ritualState != RitualState.EMPTY || !this.ritualItem.isEmpty() || player.isSpectator()) return false;
		if (!RubinousOmen.hasOmen(player)) return false;
		if (!player.getAbilities().instabuild && !RubinationConverter.isOverloaded(level, this.worldPosition)) return false;
		boolean added = this.essenceOwners.add(player.getUUID());
		if (!this.enterRealm(player)) {
			if (added) this.essenceOwners.remove(player.getUUID());
			return false;
		}
		level.playSound(null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.5F);
		this.syncToClients();
		return true;
	}

	public boolean ownsEssence(UUID id) {
		return this.essenceOwners.contains(id);
	}

	public boolean enterRealm(ServerPlayer player) {
		if (!this.essenceOwners.contains(player.getUUID()) || this.ritualState != RitualState.EMPTY || player.isSpectator()) return false;
		if (!RealmPresence.enter(player, this.worldPosition)) return false;
		RNAdvancementAwards.award(player, "rubinate_realm", "rubinate_realm");
		return true;
	}

	/** Right click with the essence item: gives the player their own essence above the altar. Returns a refusal key, or null on success. */
	@Nullable
	public String giveEssence(ServerPlayer giver, ItemStack input) {
		String refusal = this.essenceRefusal(giver);
		if (refusal != null) return refusal;
		if (!input.is(RNTags.Items.REALM_INPUT) || !(input.getItem() instanceof BlockItem blockItem)) return KEY_NOT_READY;
		if (!blockItem.getBlock().defaultBlockState().is(RNTags.Blocks.REALM_INPUT)) return KEY_NOT_READY;
		return this.acceptEssence(giver) ? null : KEY_NOT_READY;
	}

	/** Takes the player's own essence back. Players already in the realm stay in it. */
	public ItemStack removeEssence(ServerPlayer player) {
		if (!this.essenceOwners.remove(player.getUUID())) return ItemStack.EMPTY;
		this.syncToClients();
		return new ItemStack(RNBlocks.RUBINATE_ESSENCE.get());
	}

	/** A right click with this item lets a player in the realm out, unless it is an offering (or the ritual is running or done). */
	public boolean letsOut(ItemStack held) {
		if (this.ritualState != RitualState.EMPTY) return false;
		if (held.isEmpty()) return true;
		if (held.is(RNTags.Items.REALM_INPUT) || PocketwatchItem.isBroken(held)) return false;
		return !(this.level instanceof ServerLevel serverLevel && Hyperrubination.isEligible(serverLevel.registryAccess(), held));
	}

	public BeginResult beginHyperrubination(ServerPlayer initiator, ItemStack single) {
		if (!(this.level instanceof ServerLevel level)) return BeginResult.INVALID;
		if (!RubinousOmen.hasOmen(initiator)) return BeginResult.NO_OMEN;
		if (!this.essenceOwners.contains(initiator.getUUID())) return BeginResult.NO_ESSENCE;
		if (this.ritualState != RitualState.EMPTY || !this.ritualItem.isEmpty()) return BeginResult.INVALID;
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

		// Everyone within range is drawn into the realm for the ritual; only the initiator needs the Rubinous Omen
		this.pulled.clear();
		Vec3 center = Vec3.atCenterOf(this.worldPosition);
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || player.distanceToSqr(center) > PARTICIPANT_RANGE * PARTICIPANT_RANGE) continue;
			this.participants.add(player.getUUID());
			if (RealmPresence.enter(player, this.worldPosition, false)) this.pulled.add(player.getUUID());
		}

		this.essenceOwners.remove(initiator.getUUID());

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
		this.pulled.clear();
		level.playSound(null, pos, success ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.5F, success ? 0.7F : 1.0F);
		this.syncToClients();
	}


	private void holdParticipantsInRealm(ServerLevel level, BlockPos pos) {
		for (UUID id : this.participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player == null || player.level() != level || !RealmPresence.isIn(player)) continue;
			PacketDistributor.sendToPlayer(player, RubinateRealmPayload.hold(pos, level.dimension(), level.getGameTime()));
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
		if (this.ritualState == RitualState.RUNNING && level instanceof ServerLevel serverLevel) {
			this.endRitualFor(serverLevel, RubinateRealmPayload.collapse(pos, serverLevel.dimension(), serverLevel.getGameTime()));
		}
		for (int i = 0; i < this.essenceOwners.size(); i++) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(RNBlocks.RUBINATE_ESSENCE.get()));
		}
		this.essenceOwners.clear();
		this.activeRune = Rubination.EMPTY;
		this.activeRunestone = null;
		ItemStack out = this.ritualItem;
		this.ritualItem = ItemStack.EMPTY;
		this.ritualState = RitualState.EMPTY;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
		this.participants.clear();
		this.pulled.clear();
		if (!out.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, out);
		}
	}

	private void resetRitual(ServerLevel level, BlockPos pos, BlockState state) {
		this.endRitualFor(level, RubinateRealmPayload.cancel(pos, level.dimension()));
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
		if (!this.essenceOwners.isEmpty() && level.random.nextInt(6) == 0 && RubinateEssenceRenderer.seesEssenceAt(this)) {
			level.addParticle(RNParticleTypes.RUBY_SPIRIT.get(),
					pos.getX() + 0.25 + level.random.nextDouble() * 0.5,
					pos.getY() + 1.2 + level.random.nextDouble() * 0.6,
					pos.getZ() + 0.25 + level.random.nextDouble() * 0.5,
					0.0, 0.02, 0.0);
		}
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
		this.essenceOwners.clear();
		ListTag owners = tag.getList("EssenceOwners", Tag.TAG_INT_ARRAY);
		for (int i = 0; i < owners.size(); i++) {
			this.essenceOwners.add(NbtUtils.loadUUID(owners.get(i)));
		}
		if (this.ritualState == RitualState.ESSENCE || (this.ritualItem.isEmpty() && this.ritualState != RitualState.EMPTY)) {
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
		tag.put("EssenceOwners", this.ownersTag());
	}

	private ListTag ownersTag() {
		ListTag owners = new ListTag();
		for (UUID id : this.essenceOwners) {
			owners.add(NbtUtils.createUUID(id));
		}
		return owners;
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
		tag.putInt("RitualState", this.ritualState.ordinal());
		if (!this.ritualItem.isEmpty()) {
			tag.put("RitualItem", this.ritualItem.save(registries));
		}
		tag.put("EssenceOwners", this.ownersTag());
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
