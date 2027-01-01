package corundum.rubinated_nether.data.sub_providers;

import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.tags.ItemTags;
import net.minecraft.advancements.critereon.ItemPredicate;
import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.blocks.BronzeHeadBlock;
import corundum.rubinated_nether.content.blocks.PetrifiedRootsBlock;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.RNRarity;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import corundum.rubinated_nether.content.blocks.TarnishingBronze;
import corundum.rubinated_nether.content.items.WaxableBlockItem;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.Set;

public class RNBlockLoot extends BlockLootSubProvider {
	public RNBlockLoot(HolderLookup.Provider lookupProvider) {
		super(Set.of(), FeatureFlags.DEFAULT_FLAGS, lookupProvider);
	}

	@Override
	protected Iterable<Block> getKnownBlocks() {
		return RNBlocks.BLOCKS.getEntries()
			.stream()
			.map(block -> (Block) block.value())
			.toList();
	}

	@Override
	protected void generate() {
		this.petrifiedLogDrops(RNBlocks.PETRIFIED_SNAG.get());
		this.petrifiedLogDrops(RNBlocks.STRIPPED_PETRIFIED_SNAG.get());
		this.petrifiedLogDrops(RNBlocks.PETRIFIED_RIND.get());
		this.petrifiedLogDrops(RNBlocks.STRIPPED_PETRIFIED_RIND.get());
		this.add(
				RNBlocks.PETRIFIED_ROOTS.get(),
				LootTable.lootTable().withPool(
						this.petrifiedLogPool(RNBlocks.PETRIFIED_ROOTS.get()).when(
								LootItemBlockStatePropertyCondition.hasBlockStateProperties(RNBlocks.PETRIFIED_ROOTS.get())
										.setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(PetrifiedRootsBlock.STRIPPED, false))
						)
				)
		);
		this.dropSelf(RNBlocks.PETRIFIED_FLAGS.get());
		this.dropSelf(RNBlocks.PETRIFIED_STAIRS.get());
		this.dropSelf(RNBlocks.PETRIFIED_WALL.get());
		this.dropSelf(RNBlocks.PETRIFIED_FENCE.get());
		this.dropSelf(RNBlocks.PETRIFIED_FENCE_GATE.get());
		this.dropSelf(RNBlocks.PETRIFIED_TRAPDOOR.get());
		this.dropSelf(RNBlocks.PETRIFIED_PRESSURE_PLATE.get());
		this.dropSelf(RNBlocks.PETRIFIED_BUTTON.get());
		this.add(RNBlocks.PETRIFIED_SLAB.get(), this::createSlabItemTable);
		this.add(RNBlocks.PETRIFIED_DOOR.get(), this::createDoorTable);
		this.dropSelf(RNBlocks.PETRIFIED_SIGN.get());
		this.dropSelf(RNBlocks.PETRIFIED_WALL_SIGN.get());
		this.dropSelf(RNBlocks.PETRIFIED_HANGING_SIGN.get());
		this.dropSelf(RNBlocks.PETRIFIED_WALL_HANGING_SIGN.get());
		this.dropSelf(RNBlocks.MORION_BLOCK.get());
		this.dropSelf(RNBlocks.CHISELED_MORION_BLOCK.get());
		this.dropSelf(RNBlocks.MORION_PILLAR.get());
		this.dropSelf(RNBlocks.MORION_BRICKS.get());
		this.dropSelf(RNBlocks.SMOOTH_MORION.get());
		this.add(RNBlocks.MORION_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.MORION_STAIRS.get());
		this.add(RNBlocks.SMOOTH_MORION_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.SMOOTH_MORION_STAIRS.get());
		this.dropSelf(RNBlocks.QUARTZ_TILES.get());
		this.dropSelf(RNBlocks.QUARTZ_TILES_STAIRS.get());
		this.add(RNBlocks.QUARTZ_TILES_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.MORION_TILES.get());
		this.dropSelf(RNBlocks.MORION_TILES_STAIRS.get());
		this.add(RNBlocks.MORION_TILES_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.CHECKERED_TILES.get());
		this.dropSelf(RNBlocks.CHECKERED_TILES_STAIRS.get());
		this.add(RNBlocks.CHECKERED_TILES_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.QUARTZ_MOSAIC.get());
		this.dropSelf(RNBlocks.QUARTZ_MOSAIC_STAIRS.get());
		this.add(RNBlocks.QUARTZ_MOSAIC_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.MORION_MOSAIC.get());
		this.dropSelf(RNBlocks.MORION_MOSAIC_STAIRS.get());
		this.add(RNBlocks.MORION_MOSAIC_SLAB.get(), this::createSlabItemTable);
		this.add(RNBlocks.QUARTZ_BRICKS_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.QUARTZ_BRICKS_STAIRS.get());
		this.add(RNBlocks.MORION_BRICKS_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.MORION_BRICKS_STAIRS.get());
		this.dropSelf(RNBlocks.CHECKERED_MOSAIC.get());
		this.dropSelf(RNBlocks.CHECKERED_MOSAIC_STAIRS.get());
		this.add(RNBlocks.CHECKERED_MOSAIC_SLAB.get(), this::createSlabItemTable);
		this.dropSelf(RNBlocks.REDSTONE_ACCUMULATOR.get());
		this.dropSelf(RNBlocks.MOONPHASE_DETECTOR.get());

		this.dropSelf(RNBlocks.RUBY_BLOCK.get());
		this.add(RNBlocks.PRIMORDIAL_RUBINATE.get(), noDrop());
		this.add(RNBlocks.PRIMORDIAL_NULL.get(), noDrop());
		this.dropSelf(RNBlocks.MOLTEN_RUBY_BLOCK.get());
		this.dropSelf(RNBlocks.BLEEDING_OBSIDIAN.get());

		this.add(
				RNBlocks.MOLTEN_RUBY_CAULDRON.get(),
				(block) -> {
					return LootTable.lootTable()
							.withPool(
									LootPool.lootPool()
											.add(LootItem.lootTableItem(net.minecraft.world.level.block.Blocks.CAULDRON))
							);
				}
		);

		this.waxableDrop(RNBlocks.BRONZE_LANTERN);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_LANTERN);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_LANTERN);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_LANTERN);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_LANTERN);

		this.waxableDrop(RNBlocks.BRONZE_CHAIN);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_CHAIN);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_CHAIN);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_CHAIN);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_CHAIN);

		this.waxableDrop(RNBlocks.BRONZE_SPRING);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_SPRING);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_SPRING);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_SPRING);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_SPRING);

		this.dropSelf(RNBlocks.BRONZE_CHANDELIER.get());
        this.dropSelf(RNBlocks.DISCOLORED_BRONZE_CHANDELIER.get());
        this.dropSelf(RNBlocks.CORRODED_BRONZE_CHANDELIER.get());
        this.dropSelf(RNBlocks.TARNISHED_BRONZE_CHANDELIER.get());
        this.dropSelf(RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get());

		this.dropSelf(RNBlocks.SOUL_MUSCARI.get());
		this.add(
				RNBlocks.BLOOD_BLOSSOM.get(),
				block -> LootTable.lootTable().withPool(
						LootPool.lootPool()
								.setRolls(ConstantValue.exactly(1.0F))
								.when(HAS_SHEARS.or(this.hasSilkTouch()))
								.add(LootItem.lootTableItem(block))
				)
		);
		this.dropSelf(RNBlocks.PUMICE.get());
		this.dropSelf(RNBlocks.SCORICOTTA.get());
		RNBlocks.DYED_SCORICOTTA.values().forEach(block -> this.dropSelf(block.get()));
		this.dropSelf(RNBlocks.CINDER.get());
		this.add(RNBlocks.SOUL_STARVED_SAND.get(), (block) -> this.createSingleItemTableWithSilkTouch(block, Blocks.SOUL_SAND));

		this.add(
				RNBlocks.SHRINE_STONE.get(),
				(block) -> LootTable.lootTable()
						.withPool(
								LootPool.lootPool()
										.when(this.hasSilkTouch())
										.add(LootItem.lootTableItem(RNBlocks.SHRINE_STONE))
						)
						.withPool(
								applyExplosionCondition(
										RNBlocks.SHRINE_STONE,
										LootPool.lootPool()
												.when(this.hasSilkTouch().invert())
												.add(LootItem.lootTableItem(RNBlocks.COBBLED_SHRINE_STONE))
								)
						)
		);
		this.dropSelf(RNBlocks.SHRINE_STONE_STAIRS.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_SLAB.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_WALL.get());

		this.add(
				RNBlocks.COBBLED_SHRINE_STONE.get(),
				(block) -> LootTable.lootTable()
						.withPool(
								LootPool.lootPool()
										.when(this.hasSilkTouch())
										.add(LootItem.lootTableItem(RNBlocks.COBBLED_SHRINE_STONE))
						)
						.withPool(
								applyExplosionCondition(
										RNBlocks.COBBLED_SHRINE_STONE,
										LootPool.lootPool()
												.when(this.hasSilkTouch().invert())
												.add(LootItem.lootTableItem(RNBlocks.SHRINE_STONE_RUBBLE))
								)
						)
		);
		this.dropSelf(RNBlocks.COBBLED_SHRINE_STONE_STAIRS.get());
		this.dropSelf(RNBlocks.COBBLED_SHRINE_STONE_SLAB.get());
		this.dropSelf(RNBlocks.COBBLED_SHRINE_STONE_WALL.get());

		this.dropSelf(RNBlocks.POLISHED_SHRINE_STONE.get());
		this.dropSelf(RNBlocks.POLISHED_SHRINE_STONE_STAIRS.get());
		this.dropSelf(RNBlocks.POLISHED_SHRINE_STONE_SLAB.get());
		this.dropSelf(RNBlocks.POLISHED_SHRINE_STONE_WALL.get());

		this.dropSelf(RNBlocks.SHRINE_STONE_TILES.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_TILES_SLAB.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_TILES_STAIRS.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_TILES_WALL.get());

		this.dropSelf(RNBlocks.SHRINE_STONE_RUBBLE.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_RUBBLE_SLAB.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_RUBBLE_STAIRS.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_RUBBLE_WALL.get());
		this.add(RNBlocks.SUSPICIOUS_SHRINE_STONE_RUBBLE.get(), noDrop());
		this.add(RNBlocks.SUSPICIOUS_CINDER.get(), noDrop());
		this.add(RNBlocks.RUBINATE_ESSENCE.get(), noDrop());
		this.dropSelf(RNBlocks.NULL_ABSENCE.get());

		this.dropSelf(RNBlocks.SHRINE_STONE_PILLAR.get());

		this.dropSelf(RNBlocks.SHRINE_STONE_BRICKS.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_BRICKS_SLAB.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_BRICKS_STAIRS.get());
		this.dropSelf(RNBlocks.SHRINE_STONE_BRICKS_WALL.get());

		this.dropSelf(RNBlocks.CHISELED_SHRINE_STONE_BRICKS.get());
		this.dropSelf(RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS.get());
		this.dropSelf(RNBlocks.RUBINATED_SHRINE_STONE_COFFER.get());
		this.dropSelf(RNBlocks.RUBINATED_SHRINE_STONE_BRICKS.get());
		this.dropSelf(RNBlocks.RUBINATED_SHRINE_STONE_PILLAR.get());
		this.dropSelf(RNBlocks.RUBINATED_SHRINE_STONE_TILES.get());

		this.add(RNBlocks.RUNESTONE.get(), this.createDoorTable(RNBlocks.RUNESTONE.get()));
		this.dropSelf(RNBlocks.SHRINE_STONE_COFFER.get());

		this.dropWhenSilkTouch(RNBlocks.FROSTED_GLASS.get());
		RNBlocks.STAINED_FROSTED_GLASS.values().forEach(block -> this.dropWhenSilkTouch(block.get()));
		this.dropWhenSilkTouch(RNBlocks.RUBY_GLASS.get());
		this.dropWhenSilkTouch(RNBlocks.RUBY_GLASS_PANE.get());
		this.dropWhenSilkTouch(RNBlocks.ORNATE_RUBY_GLASS.get());
		this.dropWhenSilkTouch(RNBlocks.ORNATE_RUBY_GLASS_PANE.get());
		this.dropWhenSilkTouch(RNBlocks.MOLTEN_RUBY_GLASS.get());
		this.dropWhenSilkTouch(RNBlocks.MOLTEN_RUBY_GLASS_PANE.get());

		this.dropWhenSilkTouch(RNBlocks.DRY_ICE.get());

		this.dropSelf(RNBlocks.FREEZER.get());
		this.dropSelf(RNBlocks.BRAZIER.get());
		this.dropSelf(RNBlocks.RUBINATION_ALTAR.get());
		this.waystoneDrop();
		this.strongboxDrop(RNBlocks.BRONZE_STRONGBOX);
		this.strongboxDrop(RNBlocks.DISCOLORED_BRONZE_STRONGBOX);
		this.strongboxDrop(RNBlocks.CORRODED_BRONZE_STRONGBOX);
		this.strongboxDrop(RNBlocks.TARNISHED_BRONZE_STRONGBOX);
		this.strongboxDrop(RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX);

		this.dropSelf(RNBlocks.SHRINE_STONE_COFFER.get());

		this.waxableDrop(RNBlocks.BRONZE_BLOCK);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_BLOCK);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_BLOCK);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_BLOCK);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_BLOCK);

		this.waxableDrop(RNBlocks.CHISELED_BRONZE);
		this.waxableDrop(RNBlocks.DISCOLORED_CHISELED_BRONZE);
		this.waxableDrop(RNBlocks.CORRODED_CHISELED_BRONZE);
		this.waxableDrop(RNBlocks.TARNISHED_CHISELED_BRONZE);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_CHISELED_BRONZE);

		this.waxableDrop(RNBlocks.BRONZE_BULB);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_BULB);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_BULB);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_BULB);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_BULB);

		this.waxableDrop(RNBlocks.BRONZE_REDSTONE_LAMP);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP);

		this.waxableDrop(RNBlocks.CUT_BRONZE_PILLAR);
		this.waxableDrop(RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR);
		this.waxableDrop(RNBlocks.CORRODED_CUT_BRONZE_PILLAR);
		this.waxableDrop(RNBlocks.TARNISHED_CUT_BRONZE_PILLAR);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR);

		this.waxableDrop(RNBlocks.CUT_BRONZE_BRICKS);
		this.waxableDrop(RNBlocks.CUT_BRONZE_BRICKS_STAIRS);
		this.waxableDrop(RNBlocks.CUT_BRONZE_BRICKS_SLAB);
		this.waxableDrop(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS);
		this.waxableDrop(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS);
		this.waxableDrop(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB);
		this.waxableDrop(RNBlocks.CORRODED_CUT_BRONZE_BRICKS);
		this.waxableDrop(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS);
		this.waxableDrop(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB);
		this.waxableDrop(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS);
		this.waxableDrop(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS);
		this.waxableDrop(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB);

		this.waxableDrop(RNBlocks.BRONZE_GRATE);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_GRATE);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_GRATE);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_GRATE);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_GRATE);
		this.waxableDrop(RNBlocks.BRONZE_BUTTON);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_BUTTON);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_BUTTON);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_BUTTON);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_BUTTON);

		this.waxableDrop(RNBlocks.BRONZE_LAMP);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_LAMP);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_LAMP);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_LAMP);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_LAMP);

		this.waxableDrop(RNBlocks.BRONZE_LASER);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_LASER);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_LASER);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_LASER);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_LASER);

		this.waxableDrop(RNBlocks.BRONZE_WINDER);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_WINDER);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_WINDER);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_WINDER);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_WINDER);

        this.gearboxDrop(RNBlocks.BRONZE_GEARBOX);
        this.gearboxDrop(RNBlocks.DISCOLORED_BRONZE_GEARBOX);
        this.gearboxDrop(RNBlocks.CORRODED_BRONZE_GEARBOX);
        this.gearboxDrop(RNBlocks.TARNISHED_BRONZE_GEARBOX);
        this.gearboxDrop(RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX);

		this.waxableDrop(RNBlocks.BRONZE_VENT);
		this.waxableDrop(RNBlocks.DISCOLORED_BRONZE_VENT);
		this.waxableDrop(RNBlocks.CORRODED_BRONZE_VENT);
		this.waxableDrop(RNBlocks.TARNISHED_BRONZE_VENT);
		this.waxableDrop(RNBlocks.CRYSTALLIZED_BRONZE_VENT);

		this.add(RNBlocks.BRONZE_VASE.get(), (block) -> LootTable.lootTable());
		this.add(RNBlocks.DISCOLORED_BRONZE_VASE.get(), (block) -> LootTable.lootTable());
		this.add(RNBlocks.CORRODED_BRONZE_VASE.get(), (block) -> LootTable.lootTable());
		this.add(RNBlocks.TARNISHED_BRONZE_VASE.get(), (block) -> LootTable.lootTable());
		this.add(RNBlocks.CRYSTALLIZED_BRONZE_VASE.get(), (block) -> LootTable.lootTable());

		this.headDrop(RNBlocks.BRONZE_HEAD);
		this.headDrop(RNBlocks.DISCOLORED_BRONZE_HEAD);
		this.headDrop(RNBlocks.CORRODED_BRONZE_HEAD);
		this.headDrop(RNBlocks.TARNISHED_BRONZE_HEAD);
		this.headDrop(RNBlocks.CRYSTALLIZED_BRONZE_HEAD);

		this.dropSelf(RNBlocks.CRYSTALLIZED_BRONZE_BLIGHT.get());

		this.add(
				RNBlocks.MOLTEN_RUBY_ORE.get(),
				(block) -> {
					return LootTable.lootTable()
							.withPool(
									LootPool.lootPool()
											.when(this.hasSilkTouch())
											.add(LootItem.lootTableItem(RNBlocks.MOLTEN_RUBY_ORE))
							)
							.withPool(
									applyExplosionCondition(
											RNBlocks.MOLTEN_RUBY_ORE,
											LootPool.lootPool()
													.when(this.hasSilkTouch().invert())
													.add(
															LootItem.lootTableItem(RNItems.MOLTEN_RUBY_NUGGET)
																	.apply(
																			SetItemCountFunction.setCount(UniformGenerator.between(3, 9))
																	)
																	.apply(
																			ApplyBonusCount.addOreBonusCount(
																					registries
																							.lookupOrThrow(Registries.ENCHANTMENT)
																							.getOrThrow(Enchantments.FORTUNE)
																			)
																	)
													)
									)
							);
				}
		);
		this.add(
			RNBlocks.NETHER_RUBY_ORE.get(),
			(block) -> this.createOreDrop(block, RNItems.RUBY.get())
		);
		this.dropOther(
			RNBlocks.RUBINATED_BLACKSTONE.get(),
			RNItems.RUBY_SHARD.get()
		);

		this.add(
			RNBlocks.RUBINATED_BLACKSTONE.get(),
			(block) -> {
				return LootTable.lootTable()
					.withPool(
						LootPool.lootPool()
							.when(this.hasSilkTouch())
							.add(LootItem.lootTableItem(RNBlocks.RUBINATED_BLACKSTONE))
					)
					.withPool(RubinatedBlackstonePool());
			}
		);
	}

	private void petrifiedLogDrops(Block block) {
		this.add(block, LootTable.lootTable().withPool(this.petrifiedLogPool(block)));
	}

	private LootPool.Builder petrifiedLogPool(Block block) {
		return LootPool.lootPool().add(
				AlternativesEntry.alternatives(
						LootItem.lootTableItem(block)
								.when(this.hasSilkTouch()),
						LootItem.lootTableItem(block)
								.when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(ItemTags.PICKAXES)))
								.when(ExplosionCondition.survivesExplosion()),
						this.applyExplosionDecay(
								block,
								LootItem.lootTableItem(RNItems.NETHER_MORION.get())
										.when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(RNTags.Items.PETRIFIED_AXES)))
										.apply(ApplyBonusCount.addOreBonusCount(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE)))
						)
				)
		);
	}

	private LootPool.Builder RubinatedBlackstonePool() {
		// My internal "never-nester" is screaming right now
		// Forced to pick between going off the edge of the screen, or 20 layers of nesting :anguish:
		return applyExplosionCondition(
			RNBlocks.RUBINATED_BLACKSTONE,
			LootPool.lootPool()
				.when(this.hasSilkTouch().invert())
				.add(
					LootItem.lootTableItem(RNItems.RUBY_SHARD)
						.apply(
							SetItemCountFunction.setCount(UniformGenerator.between(2, 5))
						)
						.apply(
							ApplyBonusCount.addOreBonusCount(
								registries
									.lookupOrThrow(Registries.ENCHANTMENT)
									.getOrThrow(Enchantments.FORTUNE)
							)
						)
				)
		);
	}

	private void gearboxDrop(DeferredBlock<?> block) {
		var waxedCondition = LootItemBlockStatePropertyCondition
				.hasBlockStateProperties(block.get())
				.setProperties(
						StatePropertiesPredicate.Builder
								.properties()
								.hasProperty(TarnishingBronze.WAXED, true)
				);

		var waxedItem = BuiltInRegistries.ITEM.get(
				RubinatedNether.id(WaxableBlockItem.getWaxableItem(block))
		);

		add(
				block.get(),
				LootTable.lootTable()
						.withPool(
								LootPool.lootPool()
										.when(this.hasSilkTouch())
										.when(waxedCondition)
										.add(LootItem.lootTableItem(waxedItem))
						)
						.withPool(
								LootPool.lootPool()
										.when(this.hasSilkTouch())
										.when(waxedCondition.invert())
										.add(LootItem.lootTableItem(block))
						)
						.withPool(
								LootPool.lootPool()
										.when(this.hasSilkTouch().invert())
										.add(LootItem.lootTableItem(RNItems.COGWHEEL.get())
												.apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 4.0F))))
						)
						.withPool(
								LootPool.lootPool()
										.when(this.hasSilkTouch().invert())
										.add(LootItem.lootTableItem(RNItems.WINDING_KEY.get())
												.apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F))))
						)
		);
	}

	private void headDrop(DeferredBlock<?> block) {
		var waxedCondition = LootItemBlockStatePropertyCondition
				.hasBlockStateProperties(block.get())
				.setProperties(
						StatePropertiesPredicate.Builder
								.properties()
								.hasProperty(TarnishingBronze.WAXED, true)
				);

		var keylessCondition = LootItemBlockStatePropertyCondition
				.hasBlockStateProperties(block.get())
				.setProperties(
						StatePropertiesPredicate.Builder
								.properties()
								.hasProperty(BronzeHeadBlock.KEYED, false)
				);

		var waxedItem = BuiltInRegistries.ITEM.get(
				RubinatedNether.id(WaxableBlockItem.getWaxableItem(block))
		);

		add(
				block.get(),
				LootTable.lootTable()
						.withPool(
								LootPool.lootPool()
										.when(waxedCondition)
										.add(LootItem.lootTableItem(waxedItem)
												.apply(CopyBlockState.copyState(block.get()).copy(BronzeHeadBlock.KEYED).when(keylessCondition)))
						)
						.withPool(
								LootPool.lootPool()
										.when(waxedCondition.invert())
										.add(LootItem.lootTableItem(block)
												.apply(CopyBlockState.copyState(block.get()).copy(BronzeHeadBlock.KEYED).when(keylessCondition)))
						)
		);
	}

	private void waxableDrop(DeferredBlock<?> block) {
		var waxedCondition = LootItemBlockStatePropertyCondition
				.hasBlockStateProperties(block.get())
				.setProperties(
						StatePropertiesPredicate.Builder
								.properties()
								.hasProperty(TarnishingBronze.WAXED, true)
				);

		var waxedItem = BuiltInRegistries.ITEM.get(
				RubinatedNether.id(WaxableBlockItem.getWaxableItem(block))
		);

		var fn = LootTable.lootTable()
				.withPool(
						LootPool.lootPool()
								.when(waxedCondition)
								.add(LootItem.lootTableItem(waxedItem))
				)
				.withPool(
						LootPool.lootPool()
								.when(waxedCondition.invert())
								.add(LootItem.lootTableItem(block))
				);

		add(
				block.get(),
				fn
		);
	}

	private void waystoneDrop() {
		var rubinated = LootItemBlockStatePropertyCondition
				.hasBlockStateProperties(RNBlocks.WAYSTONE.get())
				.setProperties(
						StatePropertiesPredicate.Builder
								.properties()
								.hasProperty(WaystoneBlock.RUBINATED, true)
				);

		add(
				RNBlocks.WAYSTONE.get(),
				LootTable.lootTable()
						.withPool(
								this.applyExplosionCondition(
										RNBlocks.WAYSTONE.get(),
										LootPool.lootPool()
												.setRolls(ConstantValue.exactly(1.0F))
												.add(LootItem.lootTableItem(RNBlocks.WAYSTONE.get())
														.apply(CopyBlockState.copyState(RNBlocks.WAYSTONE.get()).copy(WaystoneBlock.RUBINATED))
														.apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY).include(DataComponents.CUSTOM_NAME).include(RNDataComponents.WAYSTONE_ICON.get()))
														.apply(SetComponentsFunction.setComponent(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get()).when(rubinated))
														.apply(SetComponentsFunction.setComponent(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(WaystoneBlock.RUBINATED_MODEL_VALUE)).when(rubinated)))
								)
						)
		);
	}

	private void strongboxDrop(DeferredBlock<?> block) {
		var waxedCondition = LootItemBlockStatePropertyCondition
				.hasBlockStateProperties(block.get())
				.setProperties(
						StatePropertiesPredicate.Builder
								.properties()
								.hasProperty(TarnishingBronze.WAXED, true)
				);

		var waxedItem = BuiltInRegistries.ITEM.get(
				RubinatedNether.id(WaxableBlockItem.getWaxableItem(block))
		);

		var keepPassword = CopyComponentsFunction
				.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
				.include(DataComponents.CUSTOM_NAME)
				.include(DataComponents.CONTAINER)
				.include(RNDataComponents.STRONGBOX_PASSWORD.get());

		add(
				block.get(),
				LootTable.lootTable()
						.withPool(
								LootPool.lootPool()
										.when(waxedCondition)
										.add(LootItem.lootTableItem(waxedItem).apply(keepPassword))
						)
						.withPool(
								LootPool.lootPool()
										.when(waxedCondition.invert())
										.add(LootItem.lootTableItem(block).apply(keepPassword))
						)
		);
	}
}
