package corundum.rubinated_nether.content.enchantment.custom;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;

public class RavagingCurseEffect implements EnchantmentValueEffect {
    public static final MapCodec<RavagingCurseEffect> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.stable(new RavagingCurseEffect())
    );

    public static float spawnedLoss(int level) {
        return 1.0f - (float) Math.pow(0.5, Math.max(1, level));
    }

    public static float pickedUpLoss(int level) {
        return Math.min(1.0f, 0.25f * Math.max(1, level));
    }

    @Override
    public float process(int level, RandomSource random, float value) {
        float loss = value > 1.0f ? pickedUpLoss(level) : spawnedLoss(level);
        return random.nextFloat() < loss ? 0.0f : value;
    }

    @Override
    public MapCodec<RavagingCurseEffect> codec() {
        return CODEC;
    }
}
