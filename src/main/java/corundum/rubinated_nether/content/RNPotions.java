package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.neoforge.registries.DeferredRegister;

public class RNPotions {
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(BuiltInRegistries.POTION, RubinatedNether.MODID);

    public static final int TRANQUILITY_DURATION = 12000;

    public static final Holder<Potion> TRANQUILITY = POTIONS.register("tranquility",
            () -> new Potion(
                    new MobEffectInstance(RNEffects.TRANQUILITY, TRANQUILITY_DURATION),
                    new MobEffectInstance(MobEffects.WEAKNESS, TRANQUILITY_DURATION)
            ));
}
