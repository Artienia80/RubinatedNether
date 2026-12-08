package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class RNStats {
    public static final DeferredRegister<ResourceLocation> CUSTOM_STATS =
            DeferredRegister.create(Registries.CUSTOM_STAT, RubinatedNether.MODID);

    public static final Supplier<ResourceLocation> RUBINATE_ITEM =
            CUSTOM_STATS.register("rubinate_item", () -> RubinatedNether.id("rubinate_item"));

    public static final Supplier<ResourceLocation> BAPTISE_ITEM =
            CUSTOM_STATS.register("baptise_item", () -> RubinatedNether.id("baptise_item"));

    public static void bootStrap() {
        Stats.CUSTOM.get(RUBINATE_ITEM.get(), StatFormatter.DEFAULT);
        Stats.CUSTOM.get(BAPTISE_ITEM.get(), StatFormatter.DEFAULT);
    }
}
