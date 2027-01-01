package corundum.rubinated_nether.content.blocks;

import corundum.rubinated_nether.content.RNBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class ScoricottaFireBlock extends FireBlock {
	public ScoricottaFireBlock(Properties properties) {
		super(properties);
	}

	@Nullable
	public static DyeColor colorBelow(BlockGetter level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		for (var entry : RNBlocks.DYED_SCORICOTTA.entrySet()) {
			if (below.is(entry.getValue().get())) {
				return DyeColor.byName(entry.getKey(), null);
			}
		}
		return null;
	}
}
