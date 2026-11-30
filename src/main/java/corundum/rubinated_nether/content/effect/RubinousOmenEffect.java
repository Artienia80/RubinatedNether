package corundum.rubinated_nether.content.effect;

import corundum.rubinated_nether.content.RNParticleTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

public class RubinousOmenEffect extends MobEffect {
    public RubinousOmenEffect() {
        super(MobEffectCategory.NEUTRAL, 0xC52425);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return RNParticleTypes.RUBINOUS_OMEN_SPIRIT.get();
    }
}
