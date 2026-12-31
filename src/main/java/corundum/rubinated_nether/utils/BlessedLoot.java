package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.content.RNEffects;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class BlessedLoot {
    private static final float FULL_CHANCE_TICKS = 384000.0f;

    private BlessedLoot() {
    }

    public static int scale(int count, Entity entity, RandomSource random) {
        if (count <= 0 || !(entity instanceof LivingEntity living)) return count;

        MobEffectInstance blessed = living.getEffect(RNEffects.BLESSED);
        if (blessed == null) return count;

        float chance = blessed.isInfiniteDuration() ? 1.0f : Math.min(1.0f, blessed.getDuration() / FULL_CHANCE_TICKS);
        float exact = count * (1.0f + chance);
        int whole = Mth.floor(exact);
        return random.nextFloat() < exact - whole ? whole + 1 : whole;
    }
}
