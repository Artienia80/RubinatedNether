package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.render.RealmImmunity;
import corundum.rubinated_nether.client.render.RealmSkip;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {

    @Redirect(method = "doAnimateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;animateTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"), require = 0)
    private void rubinated_nether$skipHiddenBlockEffects(Block block, BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!RealmSkip.world() || RealmImmunity.isBlockImmune(state)
                || BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(RubinatedNether.MODID)) {
            block.animateTick(state, level, pos, random);
        }
    }

    @Redirect(method = "doAnimateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;animateTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"), require = 0)
    private void rubinated_nether$skipHiddenFluidEffects(FluidState fluid, Level level, BlockPos pos, RandomSource random) {
        if (!RealmSkip.world()) {
            fluid.animateTick(level, pos, random);
        }
    }
}
