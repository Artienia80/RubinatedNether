package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import corundum.rubinated_nether.utils.BlessedLoot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantedCountIncreaseFunction.class)
public class EnchantedCountIncreaseFunctionMixin {
    @Shadow
    @Final
    private int limit;

    @ModifyReturnValue(method = "run", at = @At("RETURN"))
    private ItemStack rn$blessedLooting(ItemStack stack, @Local(argsOnly = true) LootContext context) {
        Entity attacker = context.getParamOrNull(LootContextParams.ATTACKING_ENTITY);
        if (!(attacker instanceof LivingEntity living) || stack.isEmpty() || !stack.isStackable()) return stack;

        stack.setCount(BlessedLoot.scale(stack.getCount(), living, context.getRandom()));
        if (this.limit > 0) stack.limitSize(this.limit);
        return stack;
    }
}
