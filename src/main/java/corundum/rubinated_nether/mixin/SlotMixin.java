package corundum.rubinated_nether.mixin;

import com.mojang.datafixers.util.Pair;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.menu.KeyIconSlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

@Mixin(Slot.class)
public class SlotMixin implements KeyIconSlot {
    @Unique
    private BooleanSupplier rn$keyIconCondition;

    @Override
    public void rn$showKeyIconWhen(BooleanSupplier condition) {
        this.rn$keyIconCondition = condition;
    }

    @Inject(method = "getNoItemIcon", at = @At("HEAD"), cancellable = true)
    private void rn$keyIcon(CallbackInfoReturnable<Pair<ResourceLocation, ResourceLocation>> cir) {
        if (this.rn$keyIconCondition != null && this.rn$keyIconCondition.getAsBoolean()) {
            cir.setReturnValue(Pair.of(InventoryMenu.BLOCK_ATLAS, RubinatedNether.id("item/empty_slot_key")));
        }
    }
}
