package corundum.rubinated_nether.content.enchantment.custom;

import corundum.rubinated_nether.content.enchantment.RNEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.Collection;

@EventBusSubscriber
public class MisfortuneEventHandler {

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player)) return;

        int level = curseLevel(player.level(), event.getTool(), RNEnchantments.MISFORTUNE_CURSE);
        if (level <= 0) return;

        float keep = keepFraction(level);
        reduce(event.getDrops(), keep, player.getRandom(), false);
        event.setDroppedExperience(scale(event.getDroppedExperience(), keep, player.getRandom()));
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player || !(event.getSource().getEntity() instanceof Player player)) return;

        ItemStack weapon = event.getSource().getWeaponItem();
        if (weapon == null) return;

        int level = curseLevel(player.level(), weapon, RNEnchantments.RAVAGING_CURSE);
        if (level <= 0) return;

        reduce(event.getDrops(), keepFraction(level), player.getRandom(), true);
    }

    private static int curseLevel(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack.isEmpty()) return 0;

        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(key)
                .map(stack::getEnchantmentLevel)
                .orElse(0);
    }

    private static float keepFraction(int level) {
        return 1.0f - MisfortuneCurseEffect.failChance(level);
    }

    private static int scale(int amount, float keep, RandomSource random) {
        float exact = amount * keep;
        int whole = (int) exact;
        return random.nextFloat() < exact - whole ? whole + 1 : whole;
    }

    private static void reduce(Collection<ItemEntity> drops, float keep, RandomSource random, boolean skipUnstackable) {
        drops.removeIf(drop -> {
            ItemStack stack = drop.getItem();
            if (stack.has(DataComponents.CONTAINER) || skipUnstackable && stack.getMaxStackSize() == 1) return false;

            int count = scale(stack.getCount(), keep, random);
            if (count <= 0) return true;

            ItemStack reduced = stack.copyWithCount(count);
            drop.setItem(reduced);
            return false;
        });
    }
}
