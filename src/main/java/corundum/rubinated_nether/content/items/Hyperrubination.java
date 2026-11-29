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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.Map;

public final class Hyperrubination {
	private static final Map<ResourceKey<Enchantment>, ResourceKey<Enchantment>> INVERSES = Map.ofEntries(
			Map.entry(Enchantments.UNBREAKING, RNEnchantments.FRAGILITY_CURSE),
			Map.entry(Enchantments.FORTUNE, RNEnchantments.MISFORTUNE_CURSE),
			Map.entry(Enchantments.EFFICIENCY, RNEnchantments.DEFICIENCY_CURSE),
			Map.entry(Enchantments.LOOTING, RNEnchantments.RAVAGING_CURSE),
			Map.entry(Enchantments.SHARPNESS, RNEnchantments.BLUNTNESS_CURSE),
			Map.entry(Enchantments.THORNS, RNEnchantments.LEECHING_CURSE),
			Map.entry(Enchantments.PROTECTION, RNEnchantments.EXPOSURE_CURSE),
			Map.entry(Enchantments.PUNCH, RNEnchantments.HOOKING_CURSE),
			Map.entry(Enchantments.POWER, RNEnchantments.DULLNESS_CURSE),
			Map.entry(Enchantments.MULTISHOT, RNEnchantments.CROOKED_SHOT_CURSE),
			Map.entry(Enchantments.QUICK_CHARGE, RNEnchantments.SLOW_CHARGE_CURSE),
			Map.entry(Enchantments.RIPTIDE, RNEnchantments.RECOIL_CURSE),
			Map.entry(Enchantments.IMPALING, RNEnchantments.BLUNTNESS_CURSE),
			Map.entry(Enchantments.WIND_BURST, RNEnchantments.SINKING_CURSE),
			Map.entry(Enchantments.DENSITY, RNEnchantments.BUOYANCY_CURSE)
	);

	private Hyperrubination() {
	}

	private record Plan(Holder<Enchantment> major, Holder<Enchantment> minor, Holder<Enchantment> curse, Holder<Enchantment> minorCurse) {
	}

	public static boolean isHyperrubinated(ItemStack stack) {
		return stack.getOrDefault(RNDataComponents.HYPERRUBINATED.get(), false);
	}

	public static boolean hasReconstitution(ItemStack stack) {
		return isHyperrubinated(stack) && stack.isDamageableItem();
	}

	public static boolean isEligible(RegistryAccess registries, ItemStack stack) {
		return !stack.isEmpty()
				&& !isHyperrubinated(stack)
				&& RNRarity.RUBINATED_NETHER_RUBY.get().equals(stack.get(DataComponents.RARITY))
				&& plan(registries, stack) != null;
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
		EnchantmentHelper.updateEnchantments(result, enchantments -> {
			int majorLevel = enchantments.getLevel(plan.major());
			int curseLevel = enchantments.getLevel(plan.curse());
			int minorCurseLevel = enchantments.getLevel(plan.minorCurse());
			enchantments.set(plan.major(), majorLevel + 1);
			enchantments.set(plan.curse(), curseLevel + 1);
			enchantments.set(plan.minor(), 0);
			enchantments.set(plan.minorCurse(), Math.max(1, minorCurseLevel));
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
		var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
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
			ResourceKey<Enchantment> minorKey = minor.unwrapKey().orElse(null);
			ResourceKey<Enchantment> inverseKey = minorKey == null ? null : INVERSES.get(minorKey);
			if (inverseKey == null) {
				continue;
			}
			Holder<Enchantment> minorCurse = lookup.get(inverseKey).orElse(null);
			if (minorCurse == null) {
				continue;
			}
			return new Plan(major, minor, curse, minorCurse);
		}
		return null;
	}
}
