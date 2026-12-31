package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.effect.BleedingEffect;
import corundum.rubinated_nether.content.effect.BlessedEffect;
import corundum.rubinated_nether.content.effect.BrazierPowerEffect;
import corundum.rubinated_nether.content.effect.BronzeDiseasedEffect;
import corundum.rubinated_nether.content.effect.ReapingEffect;
import corundum.rubinated_nether.content.effect.RubinousOmenEffect;
import corundum.rubinated_nether.content.effect.TranquilityEffect;
import corundum.rubinated_nether.content.effect.SoulStarvedEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class RNEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, RubinatedNether.MODID);

    public static final Holder<MobEffect>  BRONZE_DISEASED = MOB_EFFECTS.register("bronze_diseased",
            () -> new BronzeDiseasedEffect());

    public static final Holder<MobEffect>  BLESSED = MOB_EFFECTS.register("blessed",
            () -> new BlessedEffect());

    public static final Holder<MobEffect> BRAZIER_POWER = MOB_EFFECTS.register("brazier_power",
            () -> new BrazierPowerEffect());

    public static final Holder<MobEffect> REAPING = MOB_EFFECTS.register("reaping",
            () -> new ReapingEffect());

    public static final Holder<MobEffect> SOUL_STARVED = MOB_EFFECTS.register("soul_starved",
            () -> new SoulStarvedEffect());

    public static final Holder<MobEffect> RUBINOUS_OMEN = MOB_EFFECTS.register("rubinous_omen",
            () -> new RubinousOmenEffect());

    public static final Holder<MobEffect> TRANQUILITY = MOB_EFFECTS.register("tranquility",
            () -> new TranquilityEffect());

    public static final Holder<MobEffect> BLEEDING = MOB_EFFECTS.register("bleeding",
            () -> new BleedingEffect());

    public static void register(IEventBus bus){
        MOB_EFFECTS.register(bus);
    }
}
