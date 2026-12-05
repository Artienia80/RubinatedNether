package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.EntitySelector$MobCanWearArmorEntitySelector")
public abstract class MobCanWearArmorEntitySelectorMixin {
    @Inject(method = "test(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$skipRealmed(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (RealmIsolation.isRealmed(entity)) {
            cir.setReturnValue(false);
        }
    }
}
