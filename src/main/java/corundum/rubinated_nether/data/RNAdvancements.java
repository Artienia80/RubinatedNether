package corundum.rubinated_nether.data;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.ImpossibleTrigger;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNRarity;
import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.items.MechanicalFuel;
import corundum.rubinated_nether.content.items.MechanicalFuelData;
import corundum.rubinated_nether.content.items.PocketwatchItem;
import corundum.rubinated_nether.content.blocks.BronzeStrongboxBlock;
import corundum.rubinated_nether.content.blocks.GearboxBlock;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.items.RuneCarvingHelper;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.critereon.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class RNAdvancements extends AdvancementProvider {
	public RNAdvancements(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper helper) {
		super(output, registries, helper, List.of(new RNAdvancement()));
	}

	public static class RNAdvancement implements AdvancementGenerator {
		private static ItemStack glintTool(net.minecraft.world.item.Item item) {
			ItemStack stack = new ItemStack(item);
			stack.set(RNDataComponents.MECHANICAL_FUEL.get(), MechanicalFuelData.of(Items.AIR, 0, 1));
			stack.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
			return stack;
		}

		private static void craftedVariants(Advancement.Builder builder, String baseName) {
			for (String waxed : new String[]{"", "waxed_"}) {
				for (String stage : new String[]{"", "discolored_", "corroded_", "tarnished_", "crystallized_"}) {
					String id = waxed + stage + baseName;
					builder.addCriterion(id, RecipeCraftedTrigger.TriggerInstance.craftedItem(RubinatedNether.id(id)));
				}
			}
		}

		@SuppressWarnings("unused")
		@Override
		public void generate(HolderLookup.Provider provider, Consumer<AdvancementHolder> consumer, ExistingFileHelper existingFileHelper) {

			HolderOwner<Structure> structureOwner = new HolderOwner<>() {
				@Override
				public boolean canSerializeIn(HolderOwner<Structure> other) {
					return true;
				}
			};
			Holder<Structure> rubinationShrine = Holder.Reference.createStandAlone(
					structureOwner,
					ResourceKey.create(Registries.STRUCTURE, RubinatedNether.id("rubination_shrine")));
			Holder<Structure> petrifiedTree0 = Holder.Reference.createStandAlone(
					structureOwner,
					ResourceKey.create(Registries.STRUCTURE, RubinatedNether.id("petrified_tree_standing")));
			Holder<Structure> petrifiedTree1 = Holder.Reference.createStandAlone(
					structureOwner,
					ResourceKey.create(Registries.STRUCTURE, RubinatedNether.id("petrified_tree_fallen")));
			Holder<Structure> petrifiedTree2 = Holder.Reference.createStandAlone(
					structureOwner,
					ResourceKey.create(Registries.STRUCTURE, RubinatedNether.id("petrified_tree_chopped")));

			AdvancementHolder rubinatedNetherRoot = Advancement.Builder.advancement()
					.display(RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS.get(),
							Component.translatable("advancements.rubinated_nether.rubinated_nether.title"),
							Component.translatable("advancements.rubinated_nether.rubinated_nether.description"),
							RubinatedNether.id("textures/block/shrine_stone/shrine_stone_bricks.png"),
							AdvancementType.TASK, true, true, false)
					.addCriterion("enter_shrine", PlayerTrigger.TriggerInstance.located(LocationPredicate.Builder.inStructure(rubinationShrine)))
					.save(consumer, RubinatedNether.id("rubinated_nether"), existingFileHelper);

			ItemStack naturalGearbox = new ItemStack(RNBlocks.BRONZE_GEARBOX.get());
			naturalGearbox.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(GearboxBlock.NATURAL, true));

			AdvancementHolder witness = Advancement.Builder.advancement()
					.parent(rubinatedNetherRoot)
					.display(naturalGearbox,
							Component.translatable("advancements.rubinated_nether.witness.title"),
							Component.translatable("advancements.rubinated_nether.witness.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("witness",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("witness"), existingFileHelper);

			ItemStack naturalStrongbox = new ItemStack(RNBlocks.BRONZE_STRONGBOX.get());
			naturalStrongbox.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BronzeStrongboxBlock.NATURAL, true));

			AdvancementHolder windingKey = Advancement.Builder.advancement()
					.parent(witness)
					.display(RNItems.WINDING_KEY.get(),
							Component.translatable("advancements.rubinated_nether.winding_key.title"),
							Component.translatable("advancements.rubinated_nether.winding_key.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("winding_key", InventoryChangeTrigger.TriggerInstance.hasItems(RNItems.WINDING_KEY.get()))
					.save(consumer, RubinatedNether.id("winding_key"), existingFileHelper);

			AdvancementHolder strongbox = Advancement.Builder.advancement()
					.parent(windingKey)
					.display(naturalStrongbox,
							Component.translatable("advancements.rubinated_nether.strongbox.title"),
							Component.translatable("advancements.rubinated_nether.strongbox.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("strongbox",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("strongbox"), existingFileHelper);

			AdvancementHolder cogwheel = Advancement.Builder.advancement()
					.parent(strongbox)
					.display(RNItems.COGWHEEL.get(),
							Component.translatable("advancements.rubinated_nether.cogwheel.title"),
							Component.translatable("advancements.rubinated_nether.cogwheel.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("cogwheel", InventoryChangeTrigger.TriggerInstance.hasItems(RNItems.COGWHEEL.get()))
					.save(consumer, RubinatedNether.id("cogwheel"), existingFileHelper);

			Advancement.Builder constructGearboxBuilder = Advancement.Builder.advancement()
					.parent(cogwheel)
					.display(RNBlocks.BRONZE_GEARBOX.get(),
							Component.translatable("advancements.rubinated_nether.construct_gearbox.title"),
							Component.translatable("advancements.rubinated_nether.construct_gearbox.description"),
							null,
							AdvancementType.GOAL, true, true, false)
					.requirements(AdvancementRequirements.Strategy.OR);
			craftedVariants(constructGearboxBuilder, "bronze_gearbox");
			AdvancementHolder constructGearbox = constructGearboxBuilder.save(consumer, RubinatedNether.id("construct_gearbox"), existingFileHelper);

			Advancement.Builder constructStrongboxBuilder = Advancement.Builder.advancement()
					.parent(cogwheel)
					.display(RNBlocks.BRONZE_STRONGBOX.get(),
							Component.translatable("advancements.rubinated_nether.construct_strongbox.title"),
							Component.translatable("advancements.rubinated_nether.construct_strongbox.description"),
							null,
							AdvancementType.GOAL, true, true, false)
					.requirements(AdvancementRequirements.Strategy.OR);
			craftedVariants(constructStrongboxBuilder, "bronze_strongbox");
			AdvancementHolder constructStrongbox = constructStrongboxBuilder.save(consumer, RubinatedNether.id("construct_strongbox"), existingFileHelper);

			ItemStack sealedStrongboxIcon = new ItemStack(RNBlocks.BRONZE_STRONGBOX.get());
			sealedStrongboxIcon.set(RNDataComponents.STRONGBOX_PASSWORD.get(), "secret");

			ItemStack loadedSealedStrongboxIcon = sealedStrongboxIcon.copy();
			loadedSealedStrongboxIcon.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));

			AdvancementHolder sealStrongbox = Advancement.Builder.advancement()
					.parent(constructStrongbox)
					.display(sealedStrongboxIcon,
							Component.translatable("advancements.rubinated_nether.seal_strongbox.title"),
							Component.translatable("advancements.rubinated_nether.seal_strongbox.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("seal_strongbox",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("seal_strongbox"), existingFileHelper);

			AdvancementHolder carrySealedStrongbox = Advancement.Builder.advancement()
					.parent(sealStrongbox)
					.display(loadedSealedStrongboxIcon,
							Component.translatable("advancements.rubinated_nether.carry_sealed_strongbox.title"),
							Component.translatable("advancements.rubinated_nether.carry_sealed_strongbox.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("carry_sealed_strongbox",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("carry_sealed_strongbox"), existingFileHelper);

			AdvancementHolder carrySealedVase = Advancement.Builder.advancement()
					.parent(carrySealedStrongbox)
					.display(RNBlocks.BRONZE_VASE.get(),
							Component.translatable("advancements.rubinated_nether.carry_sealed_vase.title"),
							Component.translatable("advancements.rubinated_nether.carry_sealed_vase.description"),
							null,
							AdvancementType.CHALLENGE, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("carry_sealed_vase",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("carry_sealed_vase"), existingFileHelper);

			ItemStack drillGlintIcon = glintTool(RNItems.BRONZE_DRILL.get());
			ItemStack jackhammerGlintIcon = glintTool(RNItems.BRONZE_JACKHAMMER.get());
			ItemStack chainsawGlintIcon = glintTool(RNItems.BRONZE_CHAINSAW.get());

			AdvancementHolder summonWave = Advancement.Builder.advancement()
					.parent(constructGearbox)
					.display(RNBlocks.BRONZE_GEARBOX.get(),
							Component.translatable("advancements.rubinated_nether.summon_wave.title"),
							Component.translatable("advancements.rubinated_nether.summon_wave.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("summon_wave",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("summon_wave"), existingFileHelper);

			AdvancementHolder keyBreak = Advancement.Builder.advancement()
					.parent(summonWave)
					.display(RNItems.WINDING_KEY.get(),
							Component.translatable("advancements.rubinated_nether.key_break.title"),
							Component.translatable("advancements.rubinated_nether.key_break.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("key_break",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("key_break"), existingFileHelper);

			AdvancementHolder createDrill = Advancement.Builder.advancement()
					.parent(constructGearbox)
					.display(RNItems.BRONZE_DRILL.get(),
							Component.translatable("advancements.rubinated_nether.create_drill.title"),
							Component.translatable("advancements.rubinated_nether.create_drill.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("create_drill",
							RecipeCraftedTrigger.TriggerInstance.craftedItem(RubinatedNether.id("bronze_drill")))
					.save(consumer, RubinatedNether.id("create_drill"), existingFileHelper);

			AdvancementHolder createJackhammer = Advancement.Builder.advancement()
					.parent(constructGearbox)
					.display(RNItems.BRONZE_JACKHAMMER.get(),
							Component.translatable("advancements.rubinated_nether.create_jackhammer.title"),
							Component.translatable("advancements.rubinated_nether.create_jackhammer.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("create_jackhammer",
							RecipeCraftedTrigger.TriggerInstance.craftedItem(RubinatedNether.id("bronze_jackhammer")))
					.save(consumer, RubinatedNether.id("create_jackhammer"), existingFileHelper);

			AdvancementHolder createChainsaw = Advancement.Builder.advancement()
					.parent(constructGearbox)
					.display(RNItems.BRONZE_CHAINSAW.get(),
							Component.translatable("advancements.rubinated_nether.create_chainsaw.title"),
							Component.translatable("advancements.rubinated_nether.create_chainsaw.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("create_chainsaw",
							RecipeCraftedTrigger.TriggerInstance.craftedItem(RubinatedNether.id("bronze_chainsaw")))
					.save(consumer, RubinatedNether.id("create_chainsaw"), existingFileHelper);

			AdvancementHolder drillEndurance = Advancement.Builder.advancement()
					.parent(createDrill)
					.display(drillGlintIcon,
							Component.translatable("advancements.rubinated_nether.drill_endurance.title"),
							Component.translatable("advancements.rubinated_nether.drill_endurance.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("drill_endurance",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("drill_endurance"), existingFileHelper);

			AdvancementHolder jackhammerObsidian = Advancement.Builder.advancement()
					.parent(createJackhammer)
					.display(jackhammerGlintIcon,
							Component.translatable("advancements.rubinated_nether.jackhammer_obsidian.title"),
							Component.translatable("advancements.rubinated_nether.jackhammer_obsidian.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("jackhammer_obsidian",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("jackhammer_obsidian"), existingFileHelper);

			AdvancementHolder chainsawTimber = Advancement.Builder.advancement()
					.parent(createChainsaw)
					.display(chainsawGlintIcon,
							Component.translatable("advancements.rubinated_nether.chainsaw_timber.title"),
							Component.translatable("advancements.rubinated_nether.chainsaw_timber.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("chainsaw_timber",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("chainsaw_timber"), existingFileHelper);

			AdvancementHolder fuelUp = Advancement.Builder.advancement()
					.parent(jackhammerObsidian)
					.display(RNBlocks.MOLTEN_RUBY_BLOCK.get(),
							Component.translatable("advancements.rubinated_nether.fuel_up.title"),
							Component.translatable("advancements.rubinated_nether.fuel_up.description"),
							null,
							AdvancementType.CHALLENGE, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("fuel_up",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("fuel_up"), existingFileHelper);

			AdvancementHolder bronzeRod = Advancement.Builder.advancement()
					.parent(witness)
					.display(RNItems.BRONZE_ROD.get(),
							Component.translatable("advancements.rubinated_nether.bronze_rod.title"),
							Component.translatable("advancements.rubinated_nether.bronze_rod.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("bronze_rod", InventoryChangeTrigger.TriggerInstance.hasItems(RNItems.BRONZE_ROD.get()))
					.save(consumer, RubinatedNether.id("bronze_rod"), existingFileHelper);

			ItemStack filledBrazierIcon = new ItemStack(RNBlocks.BRAZIER.get());
			filledBrazierIcon.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));

			AdvancementHolder baptiseRod = Advancement.Builder.advancement()
					.parent(bronzeRod)
					.display(filledBrazierIcon,
							Component.translatable("advancements.rubinated_nether.baptise_rod.title"),
							Component.translatable("advancements.rubinated_nether.baptise_rod.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("baptised_rod",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("baptise_rod"), existingFileHelper);

			AdvancementHolder summerVacation = Advancement.Builder.advancement()
					.parent(baptiseRod)
					.display(Items.LAVA_BUCKET,
							Component.translatable("advancements.rubinated_nether.summer_vacation.title"),
							Component.translatable("advancements.rubinated_nether.summer_vacation.description"),
							null,
							AdvancementType.CHALLENGE, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("summer_vacation",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("summer_vacation"), existingFileHelper);

			AdvancementHolder dowsing = Advancement.Builder.advancement()
					.parent(ResourceLocation.withDefaultNamespace("nether/obtain_blaze_rod"))
					.display(RNItems.DOWSING_ICON.get(),
							Component.translatable("advancements.rubinated_nether.dowsing.title"),
							Component.translatable("advancements.rubinated_nether.dowsing.description"),
							null,
							AdvancementType.GOAL, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("dowsing",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("dowsing"), existingFileHelper);

			AdvancementHolder blankSlate = Advancement.Builder.advancement()
					.parent(rubinatedNetherRoot)
					.display(RNItems.RUNE.get(),
							Component.translatable("advancements.rubinated_nether.blank_slate.title"),
							Component.translatable("advancements.rubinated_nether.blank_slate.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("blank_rune",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("blank_slate"), existingFileHelper);

			AdvancementHolder stonecutting = Advancement.Builder.advancement()
					.parent(blankSlate)
					.display(RuneCarvingHelper.withCarving(new ItemStack(RNItems.RUNE.get()), Rubination.SLOTH),
							Component.translatable("advancements.rubinated_nether.stonecutting.title"),
							Component.translatable("advancements.rubinated_nether.stonecutting.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("carved_rune",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("stonecutting"), existingFileHelper);

			AdvancementHolder baptism = Advancement.Builder.advancement()
					.parent(stonecutting)
					.display(RNItems.SLOTH_RUNE.get(),
							Component.translatable("advancements.rubinated_nether.baptism.title"),
							Component.translatable("advancements.rubinated_nether.baptism.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("baptised_rune",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("baptism"), existingFileHelper);

			AdvancementHolder ritualOffering = Advancement.Builder.advancement()
					.parent(baptism)
					.display(RNItems.RITUAL_OFFERING.get(),
							Component.translatable("advancements.rubinated_nether.offer_ritual_offering.title"),
							Component.translatable("advancements.rubinated_nether.offer_ritual_offering.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("impossible",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("offer_ritual_offering"), existingFileHelper);

			AdvancementHolder embodimentOfScarletDevil = Advancement.Builder.advancement()
					.parent(ritualOffering)
					.display(RNBlocks.RUBINATED_SHRINE_STONE_BRICKS.get(),
							Component.translatable("advancements.rubinated_nether.embodiment_of_scarlet_devil.title"),
							Component.translatable("advancements.rubinated_nether.embodiment_of_scarlet_devil.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("impossible",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("embodiment_of_scarlet_devil"), existingFileHelper);

			AdvancementHolder rubinateItem = Advancement.Builder.advancement()
					.parent(embodimentOfScarletDevil)
					.display(RNBlocks.RUBINATION_ALTAR.get(),
							Component.translatable("advancements.rubinated_nether.rubinate_item.title"),
							Component.translatable("advancements.rubinated_nether.rubinate_item.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("impossible",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("rubinate_item"), existingFileHelper);

			AdvancementHolder rubinousOmen = Advancement.Builder.advancement()
					.parent(rubinateItem)
					.display(RNItems.RUBINOUS_OMEN_ICON.get(),
							Component.translatable("advancements.rubinated_nether.rubinous_omen.title"),
							Component.translatable("advancements.rubinated_nether.rubinous_omen.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("rubinous_omen",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("rubinous_omen"), existingFileHelper);

			AdvancementHolder excess = Advancement.Builder.advancement()
					.parent(rubinousOmen)
					.display(RNItems.OVERLOAD_ICON.get(),
							Component.translatable("advancements.rubinated_nether.dont_know_when_to_stop.title"),
							Component.translatable("advancements.rubinated_nether.dont_know_when_to_stop.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("overload", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
					.save(consumer, RubinatedNether.id("dont_know_when_to_stop"), existingFileHelper);

			ItemStack hyperrubinatedIcon = new ItemStack(Items.NETHERITE_SWORD);
			hyperrubinatedIcon.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
			hyperrubinatedIcon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			hyperrubinatedIcon.set(RNDataComponents.HYPERRUBINATED.get(), true);

			AdvancementHolder rubinateRealm = Advancement.Builder.advancement()
					.parent(excess)
					.display(RNBlocks.PRIMORDIAL_RUBINATE.get(),
							Component.translatable("advancements.rubinated_nether.rubinate_realm.title"),
							Component.translatable("advancements.rubinated_nether.rubinate_realm.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("rubinate_realm",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("rubinate_realm"), existingFileHelper);

			AdvancementHolder dragons = Advancement.Builder.advancement()
					.parent(rubinateRealm)
					.display(RNBlocks.PRIMORDIAL_NULL.get(),
							Component.translatable("advancements.rubinated_nether.here_be_dragons.title"),
							Component.translatable("advancements.rubinated_nether.here_be_dragons.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("venture", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
					.save(consumer, RubinatedNether.id("here_be_dragons"), existingFileHelper);

			AdvancementHolder singularity = Advancement.Builder.advancement()
					.parent(dragons)
					.display(RNBlocks.NULL_ABSENCE.get(),
							Component.translatable("advancements.rubinated_nether.singularity.title"),
							Component.translatable("advancements.rubinated_nether.singularity.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("harvest", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
					.save(consumer, RubinatedNether.id("singularity"), existingFileHelper);

			AdvancementHolder reward = Advancement.Builder.advancement()
					.parent(singularity)
					.display(RNBlocks.RUBINATE_ESSENCE.get(),
							Component.translatable("advancements.rubinated_nether.reward.title"),
							Component.translatable("advancements.rubinated_nether.reward.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("reward", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
					.save(consumer, RubinatedNether.id("reward"), existingFileHelper);

			AdvancementHolder hyperrubinatedItem = Advancement.Builder.advancement()
					.parent(reward)
					.display(hyperrubinatedIcon,
							Component.translatable("advancements.rubinated_nether.hyperrubinated_item.title"),
							Component.translatable("advancements.rubinated_nether.hyperrubinated_item.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("hyperrubinated_item",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("hyperrubinated_item"), existingFileHelper);

			AdvancementHolder everythingMustComeToAnEnd = Advancement.Builder.advancement()
					.parent(hyperrubinatedItem)
					.display(RNBlocks.RUBINATION_ALTAR.get(),
							Component.translatable("advancements.rubinated_nether.everything_must_come_to_an_end.title"),
							Component.translatable("advancements.rubinated_nether.everything_must_come_to_an_end.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("everything_must_come_to_an_end",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("everything_must_come_to_an_end"), existingFileHelper);

			AdvancementHolder horizonNotFound = Advancement.Builder.advancement()
					.parent(everythingMustComeToAnEnd)
					.display(RNItems.SEXTANT.get(),
							Component.translatable("advancements.rubinated_nether.horizon_not_found.title"),
							Component.translatable("advancements.rubinated_nether.horizon_not_found.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("horizon_not_found",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("horizon_not_found"), existingFileHelper);

			ItemStack glintSextantIcon = new ItemStack(RNItems.SEXTANT.get());
			glintSextantIcon.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
			glintSextantIcon.set(RNDataComponents.SEXTANT_DATA.get(), new SextantData(List.of(), 0, true));

			AdvancementHolder longOverdueUpgrade = Advancement.Builder.advancement()
					.parent(horizonNotFound)
					.display(RNBlocks.WAYSTONE.get(),
							Component.translatable("advancements.rubinated_nether.long_overdue_upgrade.title"),
							Component.translatable("advancements.rubinated_nether.long_overdue_upgrade.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("long_overdue_upgrade",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("long_overdue_upgrade"), existingFileHelper);

			AdvancementHolder bindOneGetFiveFree = Advancement.Builder.advancement()
					.parent(longOverdueUpgrade)
					.display(RNItems.SEXTANT.get(),
							Component.translatable("advancements.rubinated_nether.bind_1_get_5_free.title"),
							Component.translatable("advancements.rubinated_nether.bind_1_get_5_free.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("bind_1_get_5_free",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("bind_1_get_5_free"), existingFileHelper);

			AdvancementHolder longDistanceMemory = Advancement.Builder.advancement()
					.parent(bindOneGetFiveFree)
					.display(WaystoneBlock.rubinatedStack(),
							Component.translatable("advancements.rubinated_nether.long_distance_memory.title"),
							Component.translatable("advancements.rubinated_nether.long_distance_memory.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("long_distance_memory",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("long_distance_memory"), existingFileHelper);

			AdvancementHolder areWeThereYet = Advancement.Builder.advancement()
					.parent(longDistanceMemory)
					.display(glintSextantIcon,
							Component.translatable("advancements.rubinated_nether.are_we_there_yet.title"),
							Component.translatable("advancements.rubinated_nether.are_we_there_yet.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("are_we_there_yet",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("are_we_there_yet"), existingFileHelper);

			AdvancementHolder arduousJourney = Advancement.Builder.advancement()
					.parent(areWeThereYet)
					.display(RNBlocks.RUBINATE_ESSENCE.get(),
							Component.translatable("advancements.rubinated_nether.arduous_journey.title"),
							Component.translatable("advancements.rubinated_nether.arduous_journey.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("arduous_journey",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("arduous_journey"), existingFileHelper);

			ItemStack chargedWatchIcon = new ItemStack(RNItems.POCKETWATCH.get());
			chargedWatchIcon.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));

			ItemStack overchargedWatchIcon = new ItemStack(RNItems.POCKETWATCH.get());
			overchargedWatchIcon.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());

			ItemStack rewindWatchIcon = new ItemStack(RNItems.POCKETWATCH.get());
			rewindWatchIcon.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(PocketwatchItem.REWIND_MODEL_VALUE));

			ItemStack brokenWatchIcon = new ItemStack(RNItems.POCKETWATCH.get());
			brokenWatchIcon.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(PocketwatchItem.BROKEN_MODEL_VALUE));

			AdvancementHolder craftPocketwatch = Advancement.Builder.advancement()
					.parent(everythingMustComeToAnEnd)
					.display(RNItems.POCKETWATCH.get(),
							Component.translatable("advancements.rubinated_nether.craft_pocketwatch.title"),
							Component.translatable("advancements.rubinated_nether.craft_pocketwatch.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("craft_pocketwatch",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("craft_pocketwatch"), existingFileHelper);

			AdvancementHolder chargePocketwatch = Advancement.Builder.advancement()
					.parent(craftPocketwatch)
					.display(chargedWatchIcon,
							Component.translatable("advancements.rubinated_nether.charge_pocketwatch.title"),
							Component.translatable("advancements.rubinated_nether.charge_pocketwatch.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("charge_pocketwatch",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("charge_pocketwatch"), existingFileHelper);

			AdvancementHolder overchargePocketwatch = Advancement.Builder.advancement()
					.parent(chargePocketwatch)
					.display(overchargedWatchIcon,
							Component.translatable("advancements.rubinated_nether.overcharge_pocketwatch.title"),
							Component.translatable("advancements.rubinated_nether.overcharge_pocketwatch.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("overcharge_pocketwatch",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("overcharge_pocketwatch"), existingFileHelper);

			AdvancementHolder escapeDeath = Advancement.Builder.advancement()
					.parent(overchargePocketwatch)
					.display(rewindWatchIcon,
							Component.translatable("advancements.rubinated_nether.escape_death.title"),
							Component.translatable("advancements.rubinated_nether.escape_death.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("escape_death",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("escape_death"), existingFileHelper);

			AdvancementHolder adriftInTheDiracSea = Advancement.Builder.advancement()
					.parent(escapeDeath)
					.display(brokenWatchIcon,
							Component.translatable("advancements.rubinated_nether.adrift_in_the_dirac_sea.title"),
							Component.translatable("advancements.rubinated_nether.adrift_in_the_dirac_sea.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("adrift_in_the_dirac_sea",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("adrift_in_the_dirac_sea"), existingFileHelper);

			AdvancementHolder repairPocketwatch = Advancement.Builder.advancement()
					.parent(adriftInTheDiracSea)
					.display(RNItems.POCKETWATCH.get(),
							Component.translatable("advancements.rubinated_nether.repair_pocketwatch.title"),
							Component.translatable("advancements.rubinated_nether.repair_pocketwatch.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("repair_pocketwatch",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("repair_pocketwatch"), existingFileHelper);

			AdvancementHolder petrifyingSight = Advancement.Builder.advancement()
					.parent(rubinatedNetherRoot)
					.display(RNBlocks.PETRIFIED_RIND.get(),
							Component.translatable("advancements.rubinated_nether.petrifying_sight.title"),
							Component.translatable("advancements.rubinated_nether.petrifying_sight.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.OR)
					.addCriterion("petrified_tree_standing", PlayerTrigger.TriggerInstance.located(LocationPredicate.Builder.inStructure(petrifiedTree0)))
					.addCriterion("petrified_tree_fallen", PlayerTrigger.TriggerInstance.located(LocationPredicate.Builder.inStructure(petrifiedTree1)))
					.addCriterion("petrified_tree_chopped", PlayerTrigger.TriggerInstance.located(LocationPredicate.Builder.inStructure(petrifiedTree2)))
					.save(consumer, RubinatedNether.id("petrifying_sight"), existingFileHelper);

			AdvancementHolder hardAsRock = Advancement.Builder.advancement()
					.parent(petrifyingSight)
					.display(RNBlocks.PETRIFIED_SNAG.get(),
							Component.translatable("advancements.rubinated_nether.hard_as_rock.title"),
							Component.translatable("advancements.rubinated_nether.hard_as_rock.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("hard_as_rock"), existingFileHelper);

			AdvancementHolder morionTree = Advancement.Builder.advancement()
					.parent(petrifyingSight)
					.display(RNItems.NETHER_MORION.get(),
							Component.translatable("advancements.rubinated_nether.morion_tree.title"),
							Component.translatable("advancements.rubinated_nether.morion_tree.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("morion_tree"), existingFileHelper);

			AdvancementHolder stridersUnemployed = Advancement.Builder.advancement()
					.parent(hardAsRock)
					.display(RNItems.PETRIFIED_BOAT.get(),
							Component.translatable("advancements.rubinated_nether.striders_unemployed.title"),
							Component.translatable("advancements.rubinated_nether.striders_unemployed.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.OR)
					.addCriterion("petrified_boat", InventoryChangeTrigger.TriggerInstance.hasItems(RNItems.PETRIFIED_BOAT.get()))
					.addCriterion("petrified_chest_boat", InventoryChangeTrigger.TriggerInstance.hasItems(RNItems.PETRIFIED_CHEST_BOAT.get()))
					.save(consumer, RubinatedNether.id("striders_unemployed"), existingFileHelper);

			AdvancementHolder bloodshed = Advancement.Builder.advancement()
					.parent(petrifyingSight)
					.display(RNBlocks.BLOOD_BLOSSOM.get(),
							Component.translatable("advancements.rubinated_nether.bloodshed.title"),
							Component.translatable("advancements.rubinated_nether.bloodshed.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("bloodshed"), existingFileHelper);

			ItemStack ripeBlossomIcon = new ItemStack(RNBlocks.BLOOD_BLOSSOM.get());
			ripeBlossomIcon.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));

			AdvancementHolder bloodSweatAndTears = Advancement.Builder.advancement()
					.parent(bloodshed)
					.display(ripeBlossomIcon,
							Component.translatable("advancements.rubinated_nether.blood_sweat_and_tears.title"),
							Component.translatable("advancements.rubinated_nether.blood_sweat_and_tears.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("blood_sweat_and_tears"), existingFileHelper);

			AdvancementHolder pomegranateADay = Advancement.Builder.advancement()
					.parent(bloodSweatAndTears)
					.display(RNItems.POMEGRANATE.get(),
							Component.translatable("advancements.rubinated_nether.pomegranate_a_day.title"),
							Component.translatable("advancements.rubinated_nether.pomegranate_a_day.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("pomegranate_a_day"), existingFileHelper);

			AdvancementHolder veryRedDiet = Advancement.Builder.advancement()
					.parent(pomegranateADay)
					.display(RNItems.RUBINATED_POMEGRANATE.get(),
							Component.translatable("advancements.rubinated_nether.very_red_diet.title"),
							Component.translatable("advancements.rubinated_nether.very_red_diet.description"),
							null,
							AdvancementType.TASK, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger", ConsumeItemTrigger.TriggerInstance.usedItem(RNItems.RUBINATED_POMEGRANATE.get()))
					.save(consumer, RubinatedNether.id("very_red_diet"), existingFileHelper);

			AdvancementHolder doctorsNeedNot = Advancement.Builder.advancement()
					.parent(veryRedDiet)
					.display(RNItems.REAPING_ICON.get(),
							Component.translatable("advancements.rubinated_nether.doctors_need_not.title"),
							Component.translatable("advancements.rubinated_nether.doctors_need_not.description"),
							null,
							AdvancementType.GOAL, true, true, false)
					.requirements(AdvancementRequirements.Strategy.AND)
					.addCriterion("trigger",
							PlayerTrigger.TriggerInstance.located(
									LocationPredicate.Builder.location()
											.setY(MinMaxBounds.Doubles.atMost(-250314))))
					.save(consumer, RubinatedNether.id("doctors_need_not"), existingFileHelper);
		}
	}
}
