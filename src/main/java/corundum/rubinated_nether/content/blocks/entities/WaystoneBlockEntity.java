package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.RNDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class WaystoneBlockEntity extends BlockEntity {
	@Nullable
	private Component customName;
	@Nullable
	private Item icon;

	public WaystoneBlockEntity(BlockPos pos, BlockState state) {
		super(RNBlockEntities.WAYSTONE.get(), pos, state);
	}

	@Nullable
	public Component getCustomName() {
		return this.customName;
	}

	public void setCustomName(@Nullable Component customName) {
		this.customName = customName;
		this.setChanged();
		if (this.level != null) {
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	@Nullable
	public Item getIcon() {
		return this.icon;
	}

	public void setIcon(@Nullable Item icon) {
		if (this.icon == icon) {
			return;
		}
		this.icon = icon;
		this.setChanged();
		if (this.level != null) {
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	public AABB getRenderBoundingBox() {
		return new AABB(this.worldPosition).expandTowards(0.0, 2.0, 0.0);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (this.customName != null) {
			tag.putString("CustomName", Component.Serializer.toJson(this.customName, registries));
		}
		if (this.icon != null) {
			tag.putString("Icon", BuiltInRegistries.ITEM.getKey(this.icon).toString());
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.customName = null;
		if (tag.contains("CustomName", 8)) {
			try {
				this.customName = Component.Serializer.fromJson(tag.getString("CustomName"), registries);
			} catch (Exception ignored) {
				this.customName = null;
			}
		}
		this.icon = null;
		if (tag.contains("Icon", 8)) {
			ResourceLocation id = ResourceLocation.tryParse(tag.getString("Icon"));
			if (id != null) {
				Item item = BuiltInRegistries.ITEM.get(id);
				this.icon = item == Items.AIR ? null : item;
			}
		}
	}

	@Override
	protected void applyImplicitComponents(BlockEntity.DataComponentInput componentInput) {
		super.applyImplicitComponents(componentInput);
		this.customName = componentInput.get(DataComponents.CUSTOM_NAME);
		this.icon = componentInput.get(RNDataComponents.WAYSTONE_ICON.get());
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(DataComponents.CUSTOM_NAME, this.customName);
		components.set(RNDataComponents.WAYSTONE_ICON.get(), this.icon);
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		super.removeComponentsFromTag(tag);
		tag.remove("CustomName");
		tag.remove("Icon");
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
}
