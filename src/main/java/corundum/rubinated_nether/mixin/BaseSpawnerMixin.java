package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BaseSpawner.class)
public class BaseSpawnerMixin {

    @Shadow
    private int requiredPlayerRange;

    @Inject(method = "isNearPlayer", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$ignoreRealmed(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (level.players().stream().noneMatch(RealmIsolation::isRealmed)) {
            return;
        }
        double range = (double) this.requiredPlayerRange * this.requiredPlayerRange;
        cir.setReturnValue(level.players().stream().anyMatch(player -> !player.isSpectator() && player.isAlive()
                && !RealmIsolation.isRealmed(player)
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < range));
    }
}
