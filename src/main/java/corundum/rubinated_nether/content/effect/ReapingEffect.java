package corundum.rubinated_nether.content.effect;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.event.ReapingHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class ReapingEffect extends MobEffect {
    public static final ResourceLocation BONUS_HEALTH_ID = RubinatedNether.id("reaping_bonus_health");
    private static final int SOUL_STARVED_RELIEF_INTERVAL = 200;

    public ReapingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xB3122B);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % SOUL_STARVED_RELIEF_INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (ReapingHandler.lowerSoulStarved(entity) && entity.level() instanceof ServerLevel level) {
            level.sendParticles(RNParticleTypes.RUBY_SPIRIT.get(), entity.getX(), entity.getY(0.5), entity.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
        }
        return true;
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributeMap) {
        super.removeAttributeModifiers(attributeMap);
        AttributeInstance maxHealth = attributeMap.getInstance(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.removeModifier(BONUS_HEALTH_ID);
        }
    }

    public static void refresh(LivingEntity entity, MobEffectInstance instance) {
        AttributeInstance maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier bonus = maxHealth == null ? null : maxHealth.getModifier(BONUS_HEALTH_ID);
        float health = entity.getHealth();
        entity.addEffect(instance);
        if (bonus != null && maxHealth.getModifier(BONUS_HEALTH_ID) == null) {
            maxHealth.addPermanentModifier(bonus);
            entity.setHealth(health);
        }
    }
}
