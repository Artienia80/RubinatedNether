package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public class ChunkMapMixin {

    @Inject(method = "playerIsCloseEnoughForSpawning", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$absentFromWorld(ServerPlayer player, ChunkPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (RealmIsolation.isRealmed(player)) {
            cir.setReturnValue(false);
        }
    }
}
