package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmIsolation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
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

    @WrapOperation(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterMagicAbsorb(FF)F"))
    private float rubinated_nether$raiseProtectionCap(float damage, float protection, Operation<Float> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        Holder<Enchantment> enchantment = self.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION);
        int overLevels = 0;
        for (ItemStack armor : self.getArmorSlots()) {
            overLevels += Math.max(0, EnchantmentHelper.getItemEnchantmentLevel(enchantment, armor) - 5);
        }
        float cap = 20.0F + overLevels * 0.3125F;
        if (overLevels == 0 || protection <= 20.0F) {
            return original.call(damage, protection);
        }
        return damage * (1.0F - Math.min(protection, cap) / 25.0F);
    }
}
