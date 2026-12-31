package corundum.rubinated_nether.content.effect;

import corundum.rubinated_nether.content.RNDamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class BleedingEffect extends MobEffect {
    private static final int DAMAGE_INTERVAL = 40;

    public BleedingEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A0303);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(entity.damageSources().source(RNDamageTypes.BLEEDING), 1.0F);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        int interval = DAMAGE_INTERVAL >> amplifier;
        return interval == 0 || duration % interval == 0;
    }
}
