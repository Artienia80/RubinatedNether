package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class TranquilityHandler {
    private static final double MIN_VISIBILITY = 0.07D;

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.hasEffect(RNEffects.TRANQUILITY)) {
            return;
        }

        double current = event.getVisibilityModifier();
        if (current <= MIN_VISIBILITY) {
            return;
        }
        event.modifyVisibility(MIN_VISIBILITY / current);
    }
}
