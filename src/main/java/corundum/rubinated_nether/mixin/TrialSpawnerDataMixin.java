package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.UUID;

@Mixin(TrialSpawnerData.class)
public class TrialSpawnerDataMixin {

    @Redirect(method = "tryDetectPlayers", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/trialspawner/PlayerDetector;detect(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/entity/trialspawner/PlayerDetector$EntitySelector;Lnet/minecraft/core/BlockPos;DZ)Ljava/util/List;"), require = 0)
    private List<UUID> rubinated_nether$ignoreRealmed(PlayerDetector detector, ServerLevel level, PlayerDetector.EntitySelector selector, BlockPos pos, double range, boolean lineOfSight) {
        return detector.detect(level, selector, pos, range, lineOfSight).stream()
                .filter(id -> !RealmIsolation.isRealmed(level.getPlayerByUUID(id)))
                .toList();
    }
}
