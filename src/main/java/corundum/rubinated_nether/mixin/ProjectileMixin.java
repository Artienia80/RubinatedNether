package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$passThroughOutsiders(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (RealmIsolation.crosses((Projectile) (Object) this, target)) {
            cir.setReturnValue(false);
        }
    }
}
