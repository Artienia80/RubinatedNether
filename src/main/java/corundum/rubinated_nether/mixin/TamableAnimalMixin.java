package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TamableAnimal.class)
public abstract class TamableAnimalMixin {
    @Inject(method = "getOwner", at = @At("RETURN"), cancellable = true, require = 0)
    private void rubinated_nether$ownerInOtherRealm(CallbackInfoReturnable<LivingEntity> cir) {
        LivingEntity owner = cir.getReturnValue();
        if (owner != null && RealmIsolation.crosses((Entity) (Object) this, owner)) {
            cir.setReturnValue(null);
        }
    }
}
