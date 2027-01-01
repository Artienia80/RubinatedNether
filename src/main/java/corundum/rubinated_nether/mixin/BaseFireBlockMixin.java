package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.ScoricottaFireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BaseFireBlock.class)
public class BaseFireBlockMixin {
	@Inject(method = "getState", at = @At("HEAD"), cancellable = true)
	private static void rubinated_nether$scoricottaFire(BlockGetter level, BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
		if (ScoricottaFireBlock.colorBelow(level, pos) != null) {
			cir.setReturnValue(RNBlocks.SCORICOTTA_FIRE.get().defaultBlockState());
		}
	}
}
