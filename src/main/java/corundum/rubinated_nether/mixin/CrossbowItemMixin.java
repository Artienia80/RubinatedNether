package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.CrossbowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrossbowItem.class)
public class CrossbowItemMixin {

    @ModifyReturnValue(method = "getChargeDuration", at = @At("RETURN"))
    private static int rn$keepOverleveledQuickChargeLoadable(int duration) {
        return duration > 0 ? duration : duration == 0 ? 3 : 1;
    }
}
