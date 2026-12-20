package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import corundum.rubinated_nether.client.render.RealmUiState;
import corundum.rubinated_nether.compat.RealmScrambleCompat;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Supplementaries altimeter has no item property: its renderer reads the player's Y and picks which part of the
 * depth strip to show. In the realm the strip position sweeps up and down instead, like the other scrambled dials.
 */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.supplementaries.client.renderers.items.AltimeterItemRenderer", remap = false)
public class SupplementariesAltimeterRendererMixin {

    @ModifyReturnValue(method = "calculateDepthIndex", at = @At("RETURN"), require = 0, remap = false)
    private static double rubinated_nether$spinInRealm(double original, ClientLevel level, int textureH) {
        if (!RealmUiState.active()) {
            return original;
        }
        return RealmScrambleCompat.spin(0L) * (textureH - 6);
    }
}
