package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmIsolation;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Shadow
    protected boolean wasTouchingWater;
    @Shadow
    protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;
    @Shadow
    protected Object2DoubleMap<FluidType> forgeFluidTypeHeight;

    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$hideFromOutsiders(ServerPlayer viewer, CallbackInfoReturnable<Boolean> cir) {
        if (RealmIsolation.isHiddenFrom((Entity) (Object) this, viewer)) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 rubinated_nether$floatThroughBlocks(Vec3 movement) {
        Entity self = (Entity) (Object) this;
        if (movement.lengthSqr() > 0.0 && RealmFloat.isFloating(self)) {
            return RealmFloat.collideWithAltars(self, movement);
        }
        return movement;
    }

    @Inject(method = "isSilent", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$silent(CallbackInfoReturnable<Boolean> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$ignoreTriggers(CallbackInfoReturnable<Boolean> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "checkInsideBlocks", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noBlockContact(CallbackInfo ci) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "getBlockSpeedFactor", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noBlockDrag(CallbackInfoReturnable<Float> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            cir.setReturnValue(1.0F);
        }
    }

    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noFluids(CallbackInfoReturnable<Boolean> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            this.wasTouchingWater = false;
            this.fluidHeight.clear();
            this.forgeFluidTypeHeight.clear();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$noCrossPush(Entity other, CallbackInfo ci) {
        if (RealmIsolation.crosses((Entity) (Object) this, other)) {
            ci.cancel();
        }
    }

    @Inject(method = "getPistonPushReaction", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$pistonsIgnoreRealmed(CallbackInfoReturnable<PushReaction> cir) {
        if (RealmIsolation.isRealmed((Entity) (Object) this)) {
            cir.setReturnValue(PushReaction.IGNORE);
        }
    }

    @Inject(method = "getEyeInFluidType", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$noEyeFluidType(CallbackInfoReturnable<FluidType> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            cir.setReturnValue(NeoForgeMod.EMPTY_TYPE.value());
        }
    }

    @Inject(method = "pick", at = @At("HEAD"), cancellable = true, require = 0)
    private void rubinated_nether$pickRealmBlocks(double hitDistance, float partialTicks, boolean hitFluids, CallbackInfoReturnable<HitResult> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            cir.setReturnValue(RealmFloat.pick((Entity) (Object) this, hitDistance, partialTicks));
        }
    }

    @Inject(method = "isEyeInFluid", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$noEyeFluid(TagKey<Fluid> tag, CallbackInfoReturnable<Boolean> cir) {
        if (RealmFloat.isFloating((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
