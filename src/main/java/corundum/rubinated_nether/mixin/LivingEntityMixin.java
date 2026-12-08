package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmIsolation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$floatTravel(Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (RealmFloat.isFloating(self) && !self.isFallFlying()) {
            RealmFloat.travel(self, input);
            ci.cancel();
        }
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noCrossAttacks(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (RealmIsolation.crosses((LivingEntity) (Object) this, target)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$noCrossEffects(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (source != null && !RealmIsolation.isOwnEffect(effect) && RealmIsolation.crosses(source, (LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
