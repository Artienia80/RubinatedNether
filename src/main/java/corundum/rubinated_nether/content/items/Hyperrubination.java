package corundum.rubinated_nether.content.items;

import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.RNRarity;
import corundum.rubinated_nether.content.RubinationConverter;
import corundum.rubinated_nether.content.enchantment.RNEnchantments;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;

public final class Hyperrubination {
	private Hyperrubination() {
	}

	private record Plan(Holder<Enchantment> major, Holder<Enchantment> curse, Rubination rubination) {
	}

	public static boolean isHyperrubinated(ItemStack stack) {
		return stack.getOrDefault(RNDataComponents.HYPERRUBINATED.get(), false);
	}

	public static boolean hasReconstitution(ItemStack stack) {
		if (!stack.isDamageableItem()) {
			return false;
		}
		for (Holder<Enchantment> enchantment : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet()) {
			if (enchantment.is(RNEnchantments.RECONSTITUTION)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isEligible(RegistryAccess registries, ItemStack stack) {
		return !stack.isEmpty()
				&& !isHyperrubinated(stack)
				&& RNRarity.RUBINATED_NETHER_RUBY.get().equals(stack.get(DataComponents.RARITY))
				&& plan(registries, stack) != null;
	}

	/** The rubination (rune type) this item was carved with, or null when it is not a hyperrubination candidate. */
	public static Rubination rubinationOf(RegistryAccess registries, ItemStack stack) {
		Plan plan = plan(registries, stack);
		return plan == null ? null : plan.rubination();
	}

	public static ItemStack apply(RegistryAccess registries, ItemStack stack) {
		if (isHyperrubinated(stack)) {
			return ItemStack.EMPTY;
		}
		Plan plan = plan(registries, stack);
		if (plan == null) {
			return ItemStack.EMPTY;
		}

		ItemStack result = stack.copy();
		Holder<Enchantment> reconstitution = result.isDamageableItem()
				? registries.lookupOrThrow(Registries.ENCHANTMENT).get(RNEnchantments.RECONSTITUTION).orElse(null)
				: null;
		EnchantmentHelper.updateEnchantments(result, enchantments -> {
			enchantments.set(plan.major(), enchantments.getLevel(plan.major()) + 1);
			enchantments.set(plan.curse(), enchantments.getLevel(plan.curse()) + 1);
			if (reconstitution != null) {
				enchantments.set(reconstitution, 1);
			}
		});
		result.set(RNDataComponents.HYPERRUBINATED.get(), true);
		return result;
	}

	public static int durabilityPerBlock(ItemStack stack) {
		double perBlock = stack.getMaxDamage() * (RNConfig.altarReconstitutionPercent / 100.0);
		return Math.max(1, (int) Math.ceil(perBlock));
	}

	public static int reconstitute(ServerLevel level, BlockPos altarPos, ItemStack stack) {
		int damage = stack.getDamageValue();
		if (!hasReconstitution(stack) || damage <= 0) {
			return 0;
		}
		int perBlock = durabilityPerBlock(stack);
		int needed = (damage + perBlock - 1) / perBlock;
		int available = RubinationConverter.countRubinatedBlocks(level, altarPos, RubinationConverter.ALTAR_SCAN_RADIUS);
		int consumed = Math.min(needed, available);
		if (consumed <= 0) {
			return 0;
		}
		RubinationConverter.derubinateBlocks(level, altarPos, RubinationConverter.ALTAR_SCAN_RADIUS, consumed);
		stack.setDamageValue(Math.max(0, damage - consumed * perBlock));
		return consumed;
	}

	private static Plan plan(RegistryAccess registries, ItemStack stack) {
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (Rubination rubination : Rubination.carvableValues()) {
			if (!stack.is(rubination.getItemTag())) {
				continue;
			}
			List<EnchantmentInstance> bundle = rubination.getEnchantments(registries);
			if (bundle.size() != 3 || bundle.contains(null)) {
				continue;
			}
			Holder<Enchantment> major = bundle.get(0).enchantment;
			Holder<Enchantment> minor = bundle.get(1).enchantment;
			Holder<Enchantment> curse = bundle.get(2).enchantment;
			if (enchantments.getLevel(major) <= 0 || enchantments.getLevel(minor) <= 0 || enchantments.getLevel(curse) <= 0) {
				continue;
			}
			return new Plan(major, curse, rubination);
		}
		return null;
	}
}
