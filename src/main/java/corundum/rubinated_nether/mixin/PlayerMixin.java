package corundum.rubinated_nether.mixin;

import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.utils.RNConfig;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {

    protected PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean canSwimInFluidType(FluidType type) {
        if (type == NeoForgeMod.LAVA_TYPE.value()
                && RNConfig.brazierPowerLavaSwimming
                && this.hasEffect(RNEffects.BRAZIER_POWER)) {
            return true;
        }
        return super.canSwimInFluidType(type);
    }

    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("HEAD"), cancellable = true)
    private void rubinated_nether$fitInsideBlocks(Pose pose, CallbackInfoReturnable<Boolean> cir) {
        if (RealmFloat.isFloating(this)) {
            cir.setReturnValue(true);
        }
    }
}
