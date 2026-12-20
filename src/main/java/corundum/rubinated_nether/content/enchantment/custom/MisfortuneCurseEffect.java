package corundum.rubinated_nether.content.enchantment.custom;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;

public class MisfortuneCurseEffect implements EnchantmentValueEffect {
    public static final MapCodec<MisfortuneCurseEffect> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.stable(new MisfortuneCurseEffect())
    );

    public static float failChance(int level) {
        return 1.0f - (float) Math.pow(0.5, Math.max(1, level));
    }

    @Override
    public float process(int level, RandomSource random, float value) {
        return random.nextFloat() < failChance(level) ? 0.0f : value;
    }

    @Override
    public MapCodec<MisfortuneCurseEffect> codec() {
        return CODEC;
    }
}