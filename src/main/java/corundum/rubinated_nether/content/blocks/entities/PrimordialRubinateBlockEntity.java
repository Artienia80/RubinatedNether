package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PrimordialRubinateBlockEntity extends BlockEntity {
	public PrimordialRubinateBlockEntity(BlockPos pos, BlockState state) {
		super(RNBlockEntities.PRIMORDIAL_RUBINATE.get(), pos, state);
	}
}
