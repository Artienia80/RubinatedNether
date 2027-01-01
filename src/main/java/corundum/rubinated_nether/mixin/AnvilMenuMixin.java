package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import corundum.rubinated_nether.content.menu.KeyIconSlot;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.utils.StrongboxLock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Predicate;

@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
    @Shadow
    private String itemName;

    @Unique
    private ItemStack rn$keyBeingRenamed = ItemStack.EMPTY;

    @Unique
    private String rn$newName = null;

    @ModifyReturnValue(method = "createInputSlotDefinitions", at = @At("RETURN"))
    private ItemCombinerMenuSlotDefinition rn$onlyKeysForStrongbox(ItemCombinerMenuSlotDefinition original) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemCombinerMenuSlotDefinition.Builder builder = ItemCombinerMenuSlotDefinition.create();
        for (ItemCombinerMenuSlotDefinition.SlotDefinition slot : original.getSlots()) {
            Predicate<ItemStack> mayPlace = slot.slotIndex() != 1 ? slot.mayPlace() : stack -> slot.mayPlace().test(stack)
                    && (!StrongboxLock.isStrongbox(menu.getSlot(0).getItem()) || StrongboxLock.isKey(stack));
            builder.withSlot(slot.slotIndex(), slot.x(), slot.y(), mayPlace);
        }
        ItemCombinerMenuSlotDefinition.SlotDefinition result = original.getResultSlot();
        return builder.withResultSlot(result.slotIndex(), result.x(), result.y()).build();
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void rn$showKeyIcon(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ((KeyIconSlot) menu.getSlot(1)).rn$showKeyIconWhen(() -> StrongboxLock.isStrongbox(menu.getSlot(0).getItem()));
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void rn$captureKey(Player player, ItemStack stack, CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack left = menu.getSlot(0).getItem();
        ItemStack right = menu.getSlot(1).getItem();
        this.rn$keyBeingRenamed = StrongboxLock.isStrongbox(left) && StrongboxLock.isKey(right)
                ? right.copy()
                : ItemStack.EMPTY;
        this.rn$newName = this.itemName == null || this.itemName.isBlank() ? null : this.itemName;

        if (!this.rn$keyBeingRenamed.isEmpty() && StrongboxLock.password(stack) != null && player instanceof ServerPlayer serverPlayer) {
            RNAdvancementAwards.award(serverPlayer, "seal_strongbox", "seal_strongbox");
        }
    }

    @Inject(method = "onTake", at = @At("TAIL"))
    private void rn$returnRenamedKey(Player player, ItemStack stack, CallbackInfo ci) {
        if (this.rn$keyBeingRenamed.isEmpty()) {
            return;
        }
        ItemStack key = this.rn$keyBeingRenamed;
        this.rn$keyBeingRenamed = ItemStack.EMPTY;

        AnvilMenu menu = (AnvilMenu) (Object) this;
        String newName = this.rn$newName;
        this.rn$newName = null;
        menu.getSlot(1).set(StrongboxLock.renamedKey(key, newName));
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
    private int rn$keepOverleveledEnchantments(Enchantment enchantment, Operation<Integer> original, @Local Holder<Enchantment> holder) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        int left = EnchantmentHelper.getEnchantmentsForCrafting(menu.getSlot(0).getItem()).getLevel(holder);
        int right = EnchantmentHelper.getEnchantmentsForCrafting(menu.getSlot(1).getItem()).getLevel(holder);
        return Math.max(original.call(enchantment), Math.max(left, right));
    }
}
