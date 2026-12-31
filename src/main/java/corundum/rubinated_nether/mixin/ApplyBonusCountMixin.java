package corundum.rubinated_nether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import corundum.rubinated_nether.utils.BlessedLoot;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(ApplyBonusCount.class)
public class ApplyBonusCountMixin {
    @WrapOperation(
            method = "run",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/functions/ApplyBonusCount$Formula;calculateNewCount(Lnet/minecraft/util/RandomSource;II)I")
    )
    private int rn$blessedFortune(@Coerce Object formula, RandomSource random, int count, int level, Operation<Integer> original,
                                  @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) LootContext context) {
        int result = original.call(formula, random, count, level);
        if (!stack.isStackable()) return result;

        return BlessedLoot.scale(result, context.getParamOrNull(LootContextParams.THIS_ENTITY), random);
    }
}
