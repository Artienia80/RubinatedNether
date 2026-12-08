package corundum.rubinated_nether.content.items;

import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.content.effect.BrazierPowerEffect;
import corundum.rubinated_nether.content.effect.ReapingEffect;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class RubinatedPomegranateItem extends PomegranateItem {
	public RubinatedPomegranateItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	protected void applyEffects(LivingEntity entity) {
		int duration = RNConfig.getRubinatedPomegranateEffectTicks();
		if (!BrazierPowerEffect.isFromBrazier(entity)) {
			entity.addEffect(new MobEffectInstance(RNEffects.BRAZIER_POWER, duration, 0, false, RNConfig.brazierEffectParticles, true));
		}
		MobEffectInstance existing = entity.getEffect(RNEffects.REAPING);
		int reapingDuration = duration;
		if (existing != null && !existing.isInfiniteDuration()) {
			reapingDuration = (int) Math.min(Integer.MAX_VALUE, (long) existing.getDuration() + duration / 2);
		}
		ReapingEffect.refresh(entity, new MobEffectInstance(RNEffects.REAPING, reapingDuration, 0, false, true, true));
	}
}
