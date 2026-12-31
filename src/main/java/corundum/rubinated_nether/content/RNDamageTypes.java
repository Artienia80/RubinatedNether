package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public class RNDamageTypes {

    public static final ResourceKey<DamageType> CHANDELIER = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            RubinatedNether.id("chandelier")
    );

    public static final ResourceKey<DamageType> BRONZE_DISEASED = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            RubinatedNether.id("bronze_diseased")
    );

    public static final ResourceKey<DamageType> BLEEDING = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            RubinatedNether.id("bleeding")
    );

    public static final ResourceKey<DamageType> THORNS_SHOCKWAVE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            RubinatedNether.id("thorns_shockwave")
    );
}