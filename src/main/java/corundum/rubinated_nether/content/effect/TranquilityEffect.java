package corundum.rubinated_nether.content.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class TranquilityEffect extends MobEffect {
    public static final int COLOR = 0x2CCFE0;

    public TranquilityEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}
