package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Inject(method = "getFluidInCamera", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noFluidFog(CallbackInfoReturnable<FogType> cir) {
        if (RealmFloat.isClientFloating()) {
            cir.setReturnValue(FogType.NONE);
        }
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noCameraClip(float maxZoom, CallbackInfoReturnable<Float> cir) {
        if (RealmFloat.isClientFloating()) {
            cir.setReturnValue(maxZoom);
        }
    }
}
