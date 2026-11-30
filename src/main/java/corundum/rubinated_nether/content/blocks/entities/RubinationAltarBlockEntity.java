package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.content.RubinationConverter;
import corundum.rubinated_nether.content.items.Hyperrubination;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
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
		COMPLETE
	}

	public static final int RITUAL_TICKS = 530;
	public static final double PARTICIPANT_RANGE = 16.0;

	private static final int REALM_UNLOCK_TICKS = 4;
	private static final int REALM_LOCK_GRACE = 3;
	private static final Map<UUID, RealmLock> REALM_LOCKS = new ConcurrentHashMap<>();

	private record RealmLock(ResourceKey<Level> dimension, long until) {
	}

	public static boolean isRealmLocked(Player player) {
		RealmLock lock = REALM_LOCKS.get(player.getUUID());
		if (lock == null) return false;
		Level level = player.level();
		if (level.getGameTime() > lock.until() || !level.dimension().equals(lock.dimension())) {
			if (level.getGameTime() > lock.until()) REALM_LOCKS.remove(player.getUUID(), lock);
			return false;
		}
		return true;
	}

	private void releaseRealmLocks() {
		for (UUID id : this.participants) {
			REALM_LOCKS.remove(id);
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

	private RitualState ritualState = RitualState.EMPTY;
	private ItemStack ritualItem = ItemStack.EMPTY;
	private int ritualTicksLeft;
	private final Set<UUID> participants = new HashSet<>();
	private boolean resyncPending;
	private boolean creativeRitual;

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

		if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				SERVER_PLAYER_RANGE, e -> !e.isSpectator()) == null) return;

		int r = RubinationConverter.ALTAR_SCAN_RADIUS;
		if (!level.hasChunksAt(pos.offset(-r, -r, -r), pos.offset(r, r, r))) return;

		boolean nowReady = RubinationConverter.hasEnoughRubinatedBlocks(level, pos);
		if (nowReady) {
			for (ServerPlayer player : ((ServerLevel) level).players()) {
				if (!player.isSpectator() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= SERVER_PLAYER_RANGE * SERVER_PLAYER_RANGE) {
					RNAdvancementAwards.award(player, "ready", "ready");
				}
			}
		}
		if (nowReady != this.ready) {
			this.ready = nowReady;
			this.setChanged();
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
			level.updateNeighbourForOutputSignal(pos, state.getBlock());
		}
	}

	private void tickRitual(ServerLevel level, BlockPos pos, BlockState state) {
		if (this.resyncPending) {
			this.resyncPending = false;
			long start = level.getGameTime() - (RITUAL_TICKS - this.ritualTicksLeft);
			this.sendToParticipants(level, new RubinateRealmPayload(pos, level.dimension(), start, RITUAL_TICKS));
		}
		if (this.ritualItem.isEmpty()) {
			this.resetRitual(level, pos, state);
			return;
		}
		this.ritualTicksLeft--;
		if (this.ritualTicksLeft > REALM_UNLOCK_TICKS) {
			RealmLock lock = new RealmLock(level.dimension(), level.getGameTime() + REALM_LOCK_GRACE);
			for (UUID id : this.participants) {
				REALM_LOCKS.put(id, lock);
			}
		} else {
			this.releaseRealmLocks();
		}
		if (this.ritualTicksLeft <= 0) {
			this.completeRitual(level, pos, state);
		} else if (this.ritualTicksLeft % 20 == 0) {
			this.setChanged();
		}
	}

	public boolean beginHyperrubination(ServerPlayer initiator, ItemStack single) {
		if (!(this.level instanceof ServerLevel level)) return false;
		if (this.ritualState != RitualState.EMPTY || !this.ritualItem.isEmpty()) return false;
		if (single.isEmpty() || !Hyperrubination.isEligible(level.registryAccess(), single)) return false;
		boolean creative = initiator.getAbilities().instabuild;
		if (!creative && !RubinationConverter.hasEnoughRubinatedBlocks(level, this.worldPosition)) return false;

		this.creativeRitual = creative;
		this.ritualItem = single.copyWithCount(1);
		this.ritualState = RitualState.RUNNING;
		this.ritualTicksLeft = RITUAL_TICKS;
		this.resyncPending = false;
		this.participants.clear();

		double cx = this.worldPosition.getX() + 0.5;
		double cy = this.worldPosition.getY() + 0.5;
		double cz = this.worldPosition.getZ() + 0.5;
		for (ServerPlayer player : level.players()) {
			if (player == initiator || player.distanceToSqr(cx, cy, cz) <= PARTICIPANT_RANGE * PARTICIPANT_RANGE) {
				this.participants.add(player.getUUID());
			}
		}

		this.sendToParticipants(level, new RubinateRealmPayload(this.worldPosition, level.dimension(), level.getGameTime(), RITUAL_TICKS));
		level.playSound(null, this.worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.6F);
		this.syncToClients();
		return true;
	}

	private void completeRitual(ServerLevel level, BlockPos pos, BlockState state) {
		ItemStack result = ItemStack.EMPTY;
		if (this.creativeRitual || RubinationConverter.hasEnoughRubinatedBlocks(level, pos)) {
			result = Hyperrubination.apply(level.registryAccess(), this.ritualItem);
		}
		boolean success = !result.isEmpty();
		if (success) {
			this.ritualItem = result;
			if (!this.creativeRitual) {
				RubinationConverter.derubinateBlocks(level, pos, RubinationConverter.ALTAR_SCAN_RADIUS, Integer.MAX_VALUE);
				this.ready = false;
				level.updateNeighbourForOutputSignal(pos, state.getBlock());
			}
		}
		this.creativeRitual = false;

		this.ritualState = RitualState.COMPLETE;
		this.ritualTicksLeft = 0;
		this.sendToParticipants(level, RubinateRealmPayload.cancel(pos, level.dimension()));
		this.releaseRealmLocks();
		this.participants.clear();
		level.playSound(null, pos, success ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.5F, success ? 0.7F : 1.0F);
		this.syncToClients();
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
			this.sendToParticipants(serverLevel, RubinateRealmPayload.cancel(pos, serverLevel.dimension()));
		}
		ItemStack out = this.ritualItem;
		this.ritualItem = ItemStack.EMPTY;
		this.ritualState = RitualState.EMPTY;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
		this.releaseRealmLocks();
		this.participants.clear();
		if (!out.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, out);
		}
	}

	private void resetRitual(ServerLevel level, BlockPos pos, BlockState state) {
		this.sendToParticipants(level, RubinateRealmPayload.cancel(pos, level.dimension()));
		this.releaseRealmLocks();
		this.participants.clear();
		this.ritualState = RitualState.EMPTY;
		this.ritualItem = ItemStack.EMPTY;
		this.ritualTicksLeft = 0;
		this.creativeRitual = false;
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
		this.resyncPending = this.ritualState == RitualState.RUNNING;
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
		this.participants.clear();
		ListTag list = tag.getList("Participants", Tag.TAG_INT_ARRAY);
		for (int i = 0; i < list.size(); i++) {
			this.participants.add(NbtUtils.loadUUID(list.get(i)));
		}
		if (this.ritualItem.isEmpty() && this.ritualState != RitualState.EMPTY) {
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
		ListTag list = new ListTag();
		for (UUID id : this.participants) {
			list.add(NbtUtils.createUUID(id));
		}
		tag.put("Participants", list);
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
