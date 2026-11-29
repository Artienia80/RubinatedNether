package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PrimordialRubinateEssenceBlockEntity extends BlockEntity {
	public PrimordialRubinateEssenceBlockEntity(BlockPos pos, BlockState state) {
		super(RNBlockEntities.PRIMORDIAL_RUBINATE_ESSENCE.get(), pos, state);
	}
}
