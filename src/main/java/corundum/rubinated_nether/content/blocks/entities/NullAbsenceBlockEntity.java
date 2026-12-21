package corundum.rubinated_nether.content.blocks.entities;

import corundum.rubinated_nether.content.RNBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class NullAbsenceBlockEntity extends BlockEntity {
	public NullAbsenceBlockEntity(BlockPos pos, BlockState state) {
		super(RNBlockEntities.NULL_ABSENCE.get(), pos, state);
	}
}
