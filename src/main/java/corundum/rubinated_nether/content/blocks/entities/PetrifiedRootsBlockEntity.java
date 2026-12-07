package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.blocks.PetrifiedRootsBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

public class PetrifiedRootsBlockEntity extends BlockEntity {
	public static final ModelProperty<BlockState> CONTAINED_MODEL = new ModelProperty<>();

	private BlockState contained = Blocks.AIR.defaultBlockState();

	public PetrifiedRootsBlockEntity(BlockPos pos, BlockState state) {
		super(RNBlockEntities.PETRIFIED_ROOTS.get(), pos, state);
	}

	public BlockState getContained() {
		if (this.contained.isAir() && this.getBlockState().getValue(PetrifiedRootsBlock.FILLED)) {
			return Blocks.SOUL_SAND.defaultBlockState();
		}
		return this.contained;
	}

	public void setContained(BlockState contained) {
		this.contained = contained;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (!this.contained.isAir()) {
			tag.put("Contained", NbtUtils.writeBlockState(this.contained));
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.contained = tag.contains("Contained", Tag.TAG_COMPOUND)
				? NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("Contained"))
				: Blocks.AIR.defaultBlockState();
		if (this.level != null && this.level.isClientSide) {
			this.requestModelDataUpdate();
		}
	}

	@Override
	public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookupProvider) {
		super.onDataPacket(net, pkt, lookupProvider);
		if (this.level != null && this.level.isClientSide) {
			this.requestModelDataUpdate();
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (this.level != null && this.level.isClientSide) {
			this.requestModelDataUpdate();
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public ModelData getModelData() {
		return ModelData.builder().with(CONTAINED_MODEL, this.getContained()).build();
	}
}
