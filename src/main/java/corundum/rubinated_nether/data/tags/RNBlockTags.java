package corundum.rubinated_nether.data.tags;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.compat.DyeDepotCompat;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class RNBlockTags extends BlockTagsProvider {
	public RNBlockTags(
			PackOutput output,
			CompletableFuture<Provider> lookupProvider,
			ExistingFileHelper existingFileHelper
	) {
		super(output, lookupProvider, RubinatedNether.MODID, existingFileHelper);
	}

	@SuppressWarnings("unchecked")
	@Override
	protected void addTags(Provider provider) {
		// Mining tags 
		this.tag(BlockTags.DRAGON_IMMUNE).add(RNBlocks.BLEEDING_OBSIDIAN.get(), RNBlocks.RUBINATE_ESSENCE.get(), RNBlocks.PRIMORDIAL_RUBINATE.get());
		this.tag(BlockTags.WITHER_IMMUNE).add(RNBlocks.RUBINATE_ESSENCE.get(), RNBlocks.PRIMORDIAL_RUBINATE.get());
		this.tag(BlockTags.MINEABLE_WITH_SHOVEL).add(RNBlocks.CINDER.get(), RNBlocks.SOUL_STARVED_SAND.get(), RNBlocks.SUSPICIOUS_CINDER.get());
		this.tag(BlockTags.SOUL_SPEED_BLOCKS).add(RNBlocks.SOUL_STARVED_SAND.get());

		this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
				RNBlocks.PETRIFIED_SNAG.get(),
				RNBlocks.STRIPPED_PETRIFIED_SNAG.get(),
				RNBlocks.PETRIFIED_RIND.get(),
				RNBlocks.STRIPPED_PETRIFIED_RIND.get(),
				RNBlocks.PETRIFIED_ROOTS.get(),
				RNBlocks.PETRIFIED_FLAGS.get(),
				RNBlocks.PETRIFIED_SLAB.get(),
				RNBlocks.PETRIFIED_STAIRS.get(),
				RNBlocks.PETRIFIED_WALL.get(),
				RNBlocks.PETRIFIED_FENCE.get(),
				RNBlocks.PETRIFIED_FENCE_GATE.get(),
				RNBlocks.PETRIFIED_DOOR.get(),
				RNBlocks.PETRIFIED_TRAPDOOR.get(),
				RNBlocks.PETRIFIED_PRESSURE_PLATE.get(),
				RNBlocks.PETRIFIED_BUTTON.get(),
				RNBlocks.PETRIFIED_SIGN.get(),
				RNBlocks.PETRIFIED_WALL_SIGN.get(),
				RNBlocks.PETRIFIED_HANGING_SIGN.get(),
				RNBlocks.PETRIFIED_WALL_HANGING_SIGN.get(),
				RNBlocks.MORION_BLOCK.get(),
				RNBlocks.CHISELED_MORION_BLOCK.get(),
				RNBlocks.MORION_PILLAR.get(),
				RNBlocks.MORION_BRICKS.get(),
				RNBlocks.SMOOTH_MORION.get(),
				RNBlocks.MORION_SLAB.get(),
				RNBlocks.MORION_STAIRS.get(),
				RNBlocks.SMOOTH_MORION_SLAB.get(),
				RNBlocks.SMOOTH_MORION_STAIRS.get(),
				RNBlocks.QUARTZ_TILES.get(),
				RNBlocks.QUARTZ_TILES_STAIRS.get(),
				RNBlocks.QUARTZ_TILES_SLAB.get(),
				RNBlocks.MORION_TILES.get(),
				RNBlocks.MORION_TILES_STAIRS.get(),
				RNBlocks.MORION_TILES_SLAB.get(),
				RNBlocks.CHECKERED_TILES.get(),
				RNBlocks.CHECKERED_TILES_STAIRS.get(),
				RNBlocks.CHECKERED_TILES_SLAB.get(),
				RNBlocks.QUARTZ_MOSAIC.get(),
				RNBlocks.QUARTZ_MOSAIC_STAIRS.get(),
				RNBlocks.QUARTZ_MOSAIC_SLAB.get(),
				RNBlocks.MORION_MOSAIC.get(),
				RNBlocks.MORION_MOSAIC_STAIRS.get(),
				RNBlocks.MORION_MOSAIC_SLAB.get(),
				RNBlocks.CHECKERED_MOSAIC.get(),
				RNBlocks.CHECKERED_MOSAIC_STAIRS.get(),
				RNBlocks.CHECKERED_MOSAIC_SLAB.get(),
				RNBlocks.QUARTZ_BRICKS_SLAB.get(),
				RNBlocks.QUARTZ_BRICKS_STAIRS.get(),
				RNBlocks.MORION_BRICKS_SLAB.get(),
				RNBlocks.MORION_BRICKS_STAIRS.get()
		);
		this.tag(RNTags.Blocks.PETRIFIED_LOGS).add(
				RNBlocks.PETRIFIED_SNAG.get(),
				RNBlocks.STRIPPED_PETRIFIED_SNAG.get(),
				RNBlocks.PETRIFIED_RIND.get(),
				RNBlocks.STRIPPED_PETRIFIED_RIND.get()
		);

		this.tag(BlockTags.MINEABLE_WITH_AXE).add(
				RNBlocks.PETRIFIED_SNAG.get(),
				RNBlocks.STRIPPED_PETRIFIED_SNAG.get(),
				RNBlocks.PETRIFIED_RIND.get(),
				RNBlocks.STRIPPED_PETRIFIED_RIND.get(),
				RNBlocks.PETRIFIED_ROOTS.get()
		);
		this.tag(RNTags.Blocks.PETRIFIED_ROOTS_FILLERS).add(
				Blocks.SAND,
				Blocks.RED_SAND,
				Blocks.GRAVEL,
				Blocks.WHITE_CONCRETE_POWDER,
				Blocks.ORANGE_CONCRETE_POWDER,
				Blocks.MAGENTA_CONCRETE_POWDER,
				Blocks.LIGHT_BLUE_CONCRETE_POWDER,
				Blocks.YELLOW_CONCRETE_POWDER,
				Blocks.LIME_CONCRETE_POWDER,
				Blocks.PINK_CONCRETE_POWDER,
				Blocks.GRAY_CONCRETE_POWDER,
				Blocks.LIGHT_GRAY_CONCRETE_POWDER,
				Blocks.CYAN_CONCRETE_POWDER,
				Blocks.PURPLE_CONCRETE_POWDER,
				Blocks.BLUE_CONCRETE_POWDER,
				Blocks.BROWN_CONCRETE_POWDER,
				Blocks.GREEN_CONCRETE_POWDER,
				Blocks.RED_CONCRETE_POWDER,
				Blocks.BLACK_CONCRETE_POWDER,
				Blocks.SOUL_SAND,
				Blocks.SOUL_SOIL,
				RNBlocks.SOUL_STARVED_SAND.get(),
				RNBlocks.CINDER.get(),
				RNBlocks.SHRINE_STONE_RUBBLE.get()
		);
		this.tag(BlockTags.SLABS).add(RNBlocks.PETRIFIED_SLAB.get(), RNBlocks.MORION_SLAB.get(), RNBlocks.SMOOTH_MORION_SLAB.get(),
				RNBlocks.QUARTZ_TILES_SLAB.get(), RNBlocks.MORION_TILES_SLAB.get(), RNBlocks.CHECKERED_TILES_SLAB.get(), RNBlocks.QUARTZ_MOSAIC_SLAB.get(), RNBlocks.MORION_MOSAIC_SLAB.get(), RNBlocks.CHECKERED_MOSAIC_SLAB.get(),
				RNBlocks.QUARTZ_BRICKS_SLAB.get(), RNBlocks.MORION_BRICKS_SLAB.get());
		this.tag(BlockTags.STAIRS).add(RNBlocks.PETRIFIED_STAIRS.get(), RNBlocks.MORION_STAIRS.get(), RNBlocks.SMOOTH_MORION_STAIRS.get(),
				RNBlocks.QUARTZ_TILES_STAIRS.get(), RNBlocks.MORION_TILES_STAIRS.get(), RNBlocks.CHECKERED_TILES_STAIRS.get(), RNBlocks.QUARTZ_MOSAIC_STAIRS.get(), RNBlocks.MORION_MOSAIC_STAIRS.get(), RNBlocks.CHECKERED_MOSAIC_STAIRS.get(),
				RNBlocks.QUARTZ_BRICKS_STAIRS.get(), RNBlocks.MORION_BRICKS_STAIRS.get());
		this.tag(BlockTags.WALLS).add(RNBlocks.PETRIFIED_WALL.get());
		this.tag(BlockTags.FENCES).add(RNBlocks.PETRIFIED_FENCE.get());
		this.tag(BlockTags.FENCE_GATES).add(RNBlocks.PETRIFIED_FENCE_GATE.get());
		this.tag(BlockTags.DOORS).add(RNBlocks.PETRIFIED_DOOR.get());
		this.tag(BlockTags.TRAPDOORS).add(RNBlocks.PETRIFIED_TRAPDOOR.get());
		this.tag(BlockTags.PRESSURE_PLATES).add(RNBlocks.PETRIFIED_PRESSURE_PLATE.get());
		this.tag(BlockTags.BUTTONS).add(RNBlocks.PETRIFIED_BUTTON.get());
		this.tag(BlockTags.STANDING_SIGNS).add(RNBlocks.PETRIFIED_SIGN.get());
		this.tag(BlockTags.WALL_SIGNS).add(RNBlocks.PETRIFIED_WALL_SIGN.get());
		this.tag(BlockTags.CEILING_HANGING_SIGNS).add(RNBlocks.PETRIFIED_HANGING_SIGN.get());
		this.tag(BlockTags.WALL_HANGING_SIGNS).add(RNBlocks.PETRIFIED_WALL_HANGING_SIGN.get());

		this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
				RNBlocks.NETHER_RUBY_ORE.get(),
				RNBlocks.MOLTEN_RUBY_ORE.get(),
				RNBlocks.RUBINATED_BLACKSTONE.get(),

				RNBlocks.RUBY_BLOCK.get(),
				RNBlocks.PRIMORDIAL_RUBINATE.get(),
				RNBlocks.MOLTEN_RUBY_BLOCK.get(),
				RNBlocks.BLEEDING_OBSIDIAN.get(),

				RNBlocks.DRY_ICE.get(),
				RNBlocks.PUMICE.get(),
				RNBlocks.SCORICOTTA.get(),

				RNBlocks.RUBY_GLASS.get(),
				RNBlocks.RUBY_GLASS_PANE.get(),
				RNBlocks.ORNATE_RUBY_GLASS.get(),
				RNBlocks.ORNATE_RUBY_GLASS_PANE.get(),
				RNBlocks.MOLTEN_RUBY_GLASS.get(),
				RNBlocks.MOLTEN_RUBY_GLASS_PANE.get(),

				RNBlocks.FREEZER.get(),

				RNBlocks.SHRINE_STONE.get(),
				RNBlocks.SHRINE_STONE_STAIRS.get(),
				RNBlocks.SHRINE_STONE_SLAB.get(),
				RNBlocks.SHRINE_STONE_WALL.get(),

				RNBlocks.COBBLED_SHRINE_STONE.get(),
				RNBlocks.COBBLED_SHRINE_STONE_STAIRS.get(),
				RNBlocks.COBBLED_SHRINE_STONE_SLAB.get(),
				RNBlocks.COBBLED_SHRINE_STONE_WALL.get(),

				RNBlocks.POLISHED_SHRINE_STONE.get(),
				RNBlocks.POLISHED_SHRINE_STONE_STAIRS.get(),
				RNBlocks.POLISHED_SHRINE_STONE_SLAB.get(),
				RNBlocks.POLISHED_SHRINE_STONE_WALL.get(),

				RNBlocks.SHRINE_STONE_TILES.get(),
				RNBlocks.SHRINE_STONE_TILES_SLAB.get(),
				RNBlocks.SHRINE_STONE_TILES_STAIRS.get(),
				RNBlocks.SHRINE_STONE_TILES_WALL.get(),

				RNBlocks.SHRINE_STONE_PILLAR.get(),

				RNBlocks.SHRINE_STONE_BRICKS.get(),
				RNBlocks.SHRINE_STONE_BRICKS_STAIRS.get(),
				RNBlocks.SHRINE_STONE_BRICKS_WALL.get(),
				RNBlocks.SHRINE_STONE_BRICKS_SLAB.get(),
				RNBlocks.CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_PILLAR.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_TILES.get(),
				RNBlocks.RUNESTONE.get(),
				RNBlocks.SHRINE_STONE_COFFER.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_COFFER.get(),

				RNBlocks.BRAZIER.get(),
				RNBlocks.RUBINATION_ALTAR.get(),

				RNBlocks.BRONZE_BLOCK.get(),
				RNBlocks.DISCOLORED_BRONZE_BLOCK.get(),
				RNBlocks.CORRODED_BRONZE_BLOCK.get(),
				RNBlocks.TARNISHED_BRONZE_BLOCK.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BLOCK.get(),

				RNBlocks.CHISELED_BRONZE.get(),
				RNBlocks.DISCOLORED_CHISELED_BRONZE.get(),
				RNBlocks.CORRODED_CHISELED_BRONZE.get(),
				RNBlocks.TARNISHED_CHISELED_BRONZE.get(),
				RNBlocks.CRYSTALLIZED_CHISELED_BRONZE.get(),

				RNBlocks.CUT_BRONZE_PILLAR.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.CORRODED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR.get(),

				RNBlocks.CUT_BRONZE_BRICKS.get(),
				RNBlocks.CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.CORRODED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB.get(),

				RNBlocks.BRONZE_BULB.get(),
				RNBlocks.DISCOLORED_BRONZE_BULB.get(),
				RNBlocks.CORRODED_BRONZE_BULB.get(),
				RNBlocks.TARNISHED_BRONZE_BULB.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BULB.get(),
				RNBlocks.BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get(),

				RNBlocks.BRONZE_LANTERN.get(),
				RNBlocks.DISCOLORED_BRONZE_LANTERN.get(),
				RNBlocks.CORRODED_BRONZE_LANTERN.get(),
				RNBlocks.TARNISHED_BRONZE_LANTERN.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LANTERN.get(),

				RNBlocks.BRONZE_CHAIN.get(),
				RNBlocks.DISCOLORED_BRONZE_CHAIN.get(),
				RNBlocks.CORRODED_BRONZE_CHAIN.get(),
				RNBlocks.TARNISHED_BRONZE_CHAIN.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_CHAIN.get(),

				RNBlocks.BRONZE_CHANDELIER.get(),
				RNBlocks.DISCOLORED_BRONZE_CHANDELIER.get(),
				RNBlocks.CORRODED_BRONZE_CHANDELIER.get(),
				RNBlocks.TARNISHED_BRONZE_CHANDELIER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get(),

				RNBlocks.BRONZE_LAMP.get(),
				RNBlocks.DISCOLORED_BRONZE_LAMP.get(),
				RNBlocks.CORRODED_BRONZE_LAMP.get(),
				RNBlocks.TARNISHED_BRONZE_LAMP.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get(),

				RNBlocks.BRONZE_GRATE.get(),
				RNBlocks.DISCOLORED_BRONZE_GRATE.get(),
				RNBlocks.CORRODED_BRONZE_GRATE.get(),
				RNBlocks.TARNISHED_BRONZE_GRATE.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get(),
				RNBlocks.BRONZE_BUTTON.get(),
				RNBlocks.DISCOLORED_BRONZE_BUTTON.get(),
				RNBlocks.CORRODED_BRONZE_BUTTON.get(),
				RNBlocks.TARNISHED_BRONZE_BUTTON.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BUTTON.get(),

				RNBlocks.BRONZE_SPRING.get(),
				RNBlocks.DISCOLORED_BRONZE_SPRING.get(),
				RNBlocks.CORRODED_BRONZE_SPRING.get(),
				RNBlocks.TARNISHED_BRONZE_SPRING.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_SPRING.get(),

				RNBlocks.BRONZE_VENT.get(),
				RNBlocks.DISCOLORED_BRONZE_VENT.get(),
				RNBlocks.CORRODED_BRONZE_VENT.get(),
				RNBlocks.TARNISHED_BRONZE_VENT.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_VENT.get(),

				RNBlocks.BRONZE_VASE.get(),
				RNBlocks.DISCOLORED_BRONZE_VASE.get(),
				RNBlocks.CORRODED_BRONZE_VASE.get(),
				RNBlocks.TARNISHED_BRONZE_VASE.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_VASE.get(),

				RNBlocks.BRONZE_STRONGBOX.get(),
				RNBlocks.DISCOLORED_BRONZE_STRONGBOX.get(),
				RNBlocks.CORRODED_BRONZE_STRONGBOX.get(),
				RNBlocks.TARNISHED_BRONZE_STRONGBOX.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX.get(),

				RNBlocks.BRONZE_GEARBOX.get(),
				RNBlocks.DISCOLORED_BRONZE_GEARBOX.get(),
				RNBlocks.CORRODED_BRONZE_GEARBOX.get(),
				RNBlocks.TARNISHED_BRONZE_GEARBOX.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX.get(),

				RNBlocks.BRONZE_LASER.get(),
				RNBlocks.DISCOLORED_BRONZE_LASER.get(),
				RNBlocks.CORRODED_BRONZE_LASER.get(),
				RNBlocks.TARNISHED_BRONZE_LASER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LASER.get(),
				RNBlocks.BRONZE_HEAD.get(),
				RNBlocks.DISCOLORED_BRONZE_HEAD.get(),
				RNBlocks.CORRODED_BRONZE_HEAD.get(),
				RNBlocks.TARNISHED_BRONZE_HEAD.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get(),

				RNBlocks.BRONZE_WINDER.get(),
				RNBlocks.DISCOLORED_BRONZE_WINDER.get(),
				RNBlocks.CORRODED_BRONZE_WINDER.get(),
				RNBlocks.TARNISHED_BRONZE_WINDER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_WINDER.get(),

				RNBlocks.CRYSTALLIZED_BRONZE_BLIGHT.get()

				);

		this.tag(BlockTags.NEEDS_STONE_TOOL).add(
				RNBlocks.RUBY_GLASS.get(),
				RNBlocks.RUBY_GLASS_PANE.get(),
				RNBlocks.ORNATE_RUBY_GLASS.get(),
				RNBlocks.ORNATE_RUBY_GLASS_PANE.get(),
				RNBlocks.MOLTEN_RUBY_GLASS.get(),
				RNBlocks.MOLTEN_RUBY_GLASS_PANE.get()

		);

		this.tag(BlockTags.FIRE).add(RNBlocks.SCORICOTTA_FIRE.get());
		this.tag(BlockTags.INFINIBURN_OVERWORLD).add(
				RNBlocks.MOLTEN_RUBY_BLOCK.get(),
				RNBlocks.MOLTEN_RUBY_ORE.get(),
				RNBlocks.PUMICE.get(),
				RNBlocks.CINDER.get(),
				RNBlocks.SCORICOTTA.get()
		);
		RNBlocks.DYED_SCORICOTTA.forEach((color, block) -> {
			if (DyeDepotCompat.isVanilla(color)) {
				this.tag(BlockTags.INFINIBURN_OVERWORLD).add(block.get());
			} else {
				this.tag(BlockTags.INFINIBURN_OVERWORLD).addOptional(block.getId());
			}
		});

		this.tag(BlockTags.NEEDS_IRON_TOOL).add(RNBlocks.SCORICOTTA.get());
		RNBlocks.DYED_SCORICOTTA.forEach((color, block) -> {
			if (DyeDepotCompat.isVanilla(color)) {
				this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block.get());
				this.tag(BlockTags.NEEDS_IRON_TOOL).add(block.get());
			} else {
				this.tag(BlockTags.MINEABLE_WITH_PICKAXE).addOptional(block.getId());
				this.tag(BlockTags.NEEDS_IRON_TOOL).addOptional(block.getId());
			}
		});

		this.tag(BlockTags.NEEDS_DIAMOND_TOOL).add(
				RNBlocks.NETHER_RUBY_ORE.get(),
				RNBlocks.MOLTEN_RUBY_ORE.get(),
				RNBlocks.RUBINATED_BLACKSTONE.get(),

				RNBlocks.RUBY_BLOCK.get(),
				RNBlocks.PRIMORDIAL_RUBINATE.get(),
				RNBlocks.MOLTEN_RUBY_BLOCK.get(),
				RNBlocks.BLEEDING_OBSIDIAN.get(),

				RNBlocks.FREEZER.get(),

				RNBlocks.SHRINE_STONE.get(),
				RNBlocks.SHRINE_STONE_STAIRS.get(),
				RNBlocks.SHRINE_STONE_SLAB.get(),
				RNBlocks.SHRINE_STONE_WALL.get(),

				RNBlocks.COBBLED_SHRINE_STONE.get(),
				RNBlocks.COBBLED_SHRINE_STONE_STAIRS.get(),
				RNBlocks.COBBLED_SHRINE_STONE_SLAB.get(),
				RNBlocks.COBBLED_SHRINE_STONE_WALL.get(),

				RNBlocks.POLISHED_SHRINE_STONE.get(),
				RNBlocks.POLISHED_SHRINE_STONE_STAIRS.get(),
				RNBlocks.POLISHED_SHRINE_STONE_SLAB.get(),
				RNBlocks.POLISHED_SHRINE_STONE_WALL.get(),

				RNBlocks.SHRINE_STONE_TILES.get(),
				RNBlocks.SHRINE_STONE_TILES_SLAB.get(),
				RNBlocks.SHRINE_STONE_TILES_STAIRS.get(),
				RNBlocks.SHRINE_STONE_TILES_WALL.get(),

				RNBlocks.SHRINE_STONE_PILLAR.get(),

				RNBlocks.SHRINE_STONE_BRICKS.get(),
				RNBlocks.SHRINE_STONE_BRICKS_STAIRS.get(),
				RNBlocks.SHRINE_STONE_BRICKS_WALL.get(),
				RNBlocks.SHRINE_STONE_BRICKS_SLAB.get(),
				RNBlocks.CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_PILLAR.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_TILES.get(),
				RNBlocks.RUNESTONE.get(),
				RNBlocks.WAYSTONE.get(),
				RNBlocks.SHRINE_STONE_COFFER.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_COFFER.get(),

				RNBlocks.BRAZIER.get(),
				RNBlocks.RUBINATION_ALTAR.get(),

				RNBlocks.BRONZE_BLOCK.get(),
				RNBlocks.DISCOLORED_BRONZE_BLOCK.get(),
				RNBlocks.CORRODED_BRONZE_BLOCK.get(),
				RNBlocks.TARNISHED_BRONZE_BLOCK.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BLOCK.get(),

				RNBlocks.CHISELED_BRONZE.get(),
				RNBlocks.DISCOLORED_CHISELED_BRONZE.get(),
				RNBlocks.CORRODED_CHISELED_BRONZE.get(),
				RNBlocks.TARNISHED_CHISELED_BRONZE.get(),
				RNBlocks.CRYSTALLIZED_CHISELED_BRONZE.get(),

				RNBlocks.CUT_BRONZE_PILLAR.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.CORRODED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR.get(),

				RNBlocks.CUT_BRONZE_BRICKS.get(),
				RNBlocks.CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.CORRODED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB.get(),

				RNBlocks.BRONZE_BULB.get(),
				RNBlocks.DISCOLORED_BRONZE_BULB.get(),
				RNBlocks.CORRODED_BRONZE_BULB.get(),
				RNBlocks.TARNISHED_BRONZE_BULB.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BULB.get(),
				RNBlocks.BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get(),

				RNBlocks.BRONZE_GRATE.get(),
				RNBlocks.DISCOLORED_BRONZE_GRATE.get(),
				RNBlocks.CORRODED_BRONZE_GRATE.get(),
				RNBlocks.TARNISHED_BRONZE_GRATE.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get(),
				RNBlocks.BRONZE_BUTTON.get(),
				RNBlocks.DISCOLORED_BRONZE_BUTTON.get(),
				RNBlocks.CORRODED_BRONZE_BUTTON.get(),
				RNBlocks.TARNISHED_BRONZE_BUTTON.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BUTTON.get(),

				RNBlocks.BRONZE_LANTERN.get(),
				RNBlocks.DISCOLORED_BRONZE_LANTERN.get(),
				RNBlocks.CORRODED_BRONZE_LANTERN.get(),
				RNBlocks.TARNISHED_BRONZE_LANTERN.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LANTERN.get(),

				RNBlocks.BRONZE_CHAIN.get(),
				RNBlocks.DISCOLORED_BRONZE_CHAIN.get(),
				RNBlocks.CORRODED_BRONZE_CHAIN.get(),
				RNBlocks.TARNISHED_BRONZE_CHAIN.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_CHAIN.get(),

				RNBlocks.BRONZE_CHANDELIER.get(),
				RNBlocks.DISCOLORED_BRONZE_CHANDELIER.get(),
				RNBlocks.CORRODED_BRONZE_CHANDELIER.get(),
				RNBlocks.TARNISHED_BRONZE_CHANDELIER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get(),

				RNBlocks.BRONZE_LAMP.get(),
				RNBlocks.DISCOLORED_BRONZE_LAMP.get(),
				RNBlocks.CORRODED_BRONZE_LAMP.get(),
				RNBlocks.TARNISHED_BRONZE_LAMP.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get(),

				RNBlocks.BRONZE_SPRING.get(),
				RNBlocks.DISCOLORED_BRONZE_SPRING.get(),
				RNBlocks.CORRODED_BRONZE_SPRING.get(),
				RNBlocks.TARNISHED_BRONZE_SPRING.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_SPRING.get(),

				RNBlocks.BRONZE_VENT.get(),
				RNBlocks.DISCOLORED_BRONZE_VENT.get(),
				RNBlocks.CORRODED_BRONZE_VENT.get(),
				RNBlocks.TARNISHED_BRONZE_VENT.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_VENT.get(),

				RNBlocks.BRONZE_VASE.get(),
				RNBlocks.DISCOLORED_BRONZE_VASE.get(),
				RNBlocks.CORRODED_BRONZE_VASE.get(),
				RNBlocks.TARNISHED_BRONZE_VASE.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_VASE.get(),

				RNBlocks.BRONZE_STRONGBOX.get(),
				RNBlocks.DISCOLORED_BRONZE_STRONGBOX.get(),
				RNBlocks.CORRODED_BRONZE_STRONGBOX.get(),
				RNBlocks.TARNISHED_BRONZE_STRONGBOX.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX.get(),

				RNBlocks.BRONZE_GEARBOX.get(),
				RNBlocks.DISCOLORED_BRONZE_GEARBOX.get(),
				RNBlocks.CORRODED_BRONZE_GEARBOX.get(),
				RNBlocks.TARNISHED_BRONZE_GEARBOX.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX.get(),

				RNBlocks.BRONZE_LASER.get(),
				RNBlocks.DISCOLORED_BRONZE_LASER.get(),
				RNBlocks.CORRODED_BRONZE_LASER.get(),
				RNBlocks.TARNISHED_BRONZE_LASER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LASER.get(),
				RNBlocks.BRONZE_HEAD.get(),
				RNBlocks.DISCOLORED_BRONZE_HEAD.get(),
				RNBlocks.CORRODED_BRONZE_HEAD.get(),
				RNBlocks.TARNISHED_BRONZE_HEAD.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get(),

				RNBlocks.BRONZE_WINDER.get(),
				RNBlocks.DISCOLORED_BRONZE_WINDER.get(),
				RNBlocks.CORRODED_BRONZE_WINDER.get(),
				RNBlocks.TARNISHED_BRONZE_WINDER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_WINDER.get()
		);

		this.tag(RNTags.Blocks.COLDEST_ICE).add(
				Blocks.BLUE_ICE
		);

		this.tag(RNTags.Blocks.LIT_SOUL_BLOCKS).add(
				Blocks.SOUL_CAMPFIRE,
				Blocks.SOUL_FIRE,
				Blocks.SOUL_LANTERN,
				Blocks.SOUL_TORCH,
				Blocks.SOUL_WALL_TORCH
		);

		this.tag(RNTags.Blocks.REALM_IMMUNE).add(
				RNBlocks.RUBINATION_ALTAR.get(),
				RNBlocks.RUBINATE_ESSENCE.get(),
				RNBlocks.NULL_ABSENCE.get()
		);

		this.tag(RNTags.Blocks.REALM_INPUT).add(RNBlocks.RUBINATE_ESSENCE.get());

		this.tag(RNTags.Blocks.CRYSTALLIZED_BLOCKS).add(
				RNBlocks.CRYSTALLIZED_BRONZE_BLOCK.get(),
				RNBlocks.CRYSTALLIZED_CHISELED_BRONZE.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BULB.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get(),
				RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BUTTON.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_CHAIN.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LANTERN.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_LASER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_WINDER.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_VENT.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_SPRING.get()

		);

		this.tag(BlockTags.SOUL_FIRE_BASE_BLOCKS).addTag(RNTags.Blocks.CRYSTALLIZED_BLOCKS).add(RNBlocks.SOUL_STARVED_SAND.get());
		this.tag(RNTags.Blocks.SOUL_BLOCKS).add(Blocks.SOUL_SAND, Blocks.SOUL_SOIL);
		this.tag(RNTags.Blocks.SOUL_MUSCARI_PLANTABLE).addTag(RNTags.Blocks.SOUL_BLOCKS).add(RNBlocks.SOUL_STARVED_SAND.get());
		this.tag(BlockTags.SMALL_FLOWERS).add(RNBlocks.SOUL_MUSCARI.get());
		this.tag(RNTags.Blocks.PETRIFICATION_CATALYST).add(Blocks.SOUL_FIRE);
		this.tag(RNTags.Blocks.PETRIFIABLE_SNAGS).add(
				Blocks.OAK_LOG,
				Blocks.SPRUCE_LOG,
				Blocks.BIRCH_LOG,
				Blocks.JUNGLE_LOG,
				Blocks.ACACIA_LOG,
				Blocks.DARK_OAK_LOG,
				Blocks.MANGROVE_LOG,
				Blocks.CHERRY_LOG,
				Blocks.CRIMSON_STEM,
				Blocks.WARPED_STEM
		);
		this.tag(RNTags.Blocks.PETRIFIABLE_STRIPPED_SNAGS).add(
				Blocks.STRIPPED_OAK_LOG,
				Blocks.STRIPPED_SPRUCE_LOG,
				Blocks.STRIPPED_BIRCH_LOG,
				Blocks.STRIPPED_JUNGLE_LOG,
				Blocks.STRIPPED_ACACIA_LOG,
				Blocks.STRIPPED_DARK_OAK_LOG,
				Blocks.STRIPPED_MANGROVE_LOG,
				Blocks.STRIPPED_CHERRY_LOG,
				Blocks.STRIPPED_CRIMSON_STEM,
				Blocks.STRIPPED_WARPED_STEM
		);
		this.tag(RNTags.Blocks.PETRIFIABLE_RINDS).add(
				Blocks.OAK_WOOD,
				Blocks.SPRUCE_WOOD,
				Blocks.BIRCH_WOOD,
				Blocks.JUNGLE_WOOD,
				Blocks.ACACIA_WOOD,
				Blocks.DARK_OAK_WOOD,
				Blocks.MANGROVE_WOOD,
				Blocks.CHERRY_WOOD,
				Blocks.CRIMSON_HYPHAE,
				Blocks.WARPED_HYPHAE
		);
		this.tag(RNTags.Blocks.PETRIFIABLE_STRIPPED_RINDS).add(
				Blocks.STRIPPED_OAK_WOOD,
				Blocks.STRIPPED_SPRUCE_WOOD,
				Blocks.STRIPPED_BIRCH_WOOD,
				Blocks.STRIPPED_JUNGLE_WOOD,
				Blocks.STRIPPED_ACACIA_WOOD,
				Blocks.STRIPPED_DARK_OAK_WOOD,
				Blocks.STRIPPED_MANGROVE_WOOD,
				Blocks.STRIPPED_CHERRY_WOOD,
				Blocks.STRIPPED_CRIMSON_HYPHAE,
				Blocks.STRIPPED_WARPED_HYPHAE
		);

		this.tag(RNTags.Blocks.LASER_NO_SIGNAL).add(
				Blocks.TINTED_GLASS
		);

		this.tag(RNTags.Blocks.RUBY_GLASS).add(
				RNBlocks.RUBY_GLASS.get(),
				RNBlocks.MOLTEN_RUBY_GLASS.get(),
				RNBlocks.ORNATE_RUBY_GLASS.get()
		);
		this.tag(RNTags.Blocks.RUBY_GLASS_PANES).add(
				RNBlocks.RUBY_GLASS_PANE.get(),
				RNBlocks.MOLTEN_RUBY_GLASS_PANE.get(),
				RNBlocks.ORNATE_RUBY_GLASS_PANE.get()
		);

		this.tag(RNTags.Blocks.GRATES).add(
				Blocks.COPPER_GRATE,
				Blocks.EXPOSED_COPPER_GRATE,
				Blocks.WEATHERED_COPPER_GRATE,
				Blocks.OXIDIZED_COPPER_GRATE,
				Blocks.WAXED_COPPER_GRATE,
				Blocks.WAXED_EXPOSED_COPPER_GRATE,
				Blocks.WAXED_WEATHERED_COPPER_GRATE,
				Blocks.WAXED_OXIDIZED_COPPER_GRATE,

				RNBlocks.BRONZE_GRATE.get(),
				RNBlocks.DISCOLORED_BRONZE_GRATE.get(),
				RNBlocks.CORRODED_BRONZE_GRATE.get(),
				RNBlocks.TARNISHED_BRONZE_GRATE.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get()
				);

		this.tag(RNTags.Blocks.SPRINGS).add(
				RNBlocks.BRONZE_SPRING.get(),
				RNBlocks.DISCOLORED_BRONZE_SPRING.get(),
				RNBlocks.CORRODED_BRONZE_SPRING.get(),
				RNBlocks.TARNISHED_BRONZE_SPRING.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_SPRING.get()
		);



		this.tag(RNTags.Blocks.LASER_TRANSPARENT).addTag(Tags.Blocks.GLASS_BLOCKS_CHEAP);
		this.tag(RNTags.Blocks.LASER_TRANSPARENT).addTag(Tags.Blocks.GLASS_PANES);
		this.tag(RNTags.Blocks.LASER_TRANSPARENT).addTag(RNTags.Blocks.RUBY_GLASS);
		this.tag(RNTags.Blocks.LASER_TRANSPARENT).addTag(RNTags.Blocks.RUBY_GLASS_PANES);
		this.tag(RNTags.Blocks.LASER_TRANSPARENT).addTag(RNTags.Blocks.GRATES);
		this.tag(RNTags.Blocks.LASER_TRANSPARENT).addTag(RNTags.Blocks.SPRINGS);

		this.tag(RNTags.Blocks.LASER_TRANSPARENT).add(
				Blocks.IRON_BARS
		);

		this.tag(RNTags.Blocks.SILLY_LASER).addTag(RNTags.Blocks.RUBY_GLASS);
		this.tag(RNTags.Blocks.SILLY_LASER).addTag(RNTags.Blocks.RUBY_GLASS_PANES);

		this.tag(RNTags.Blocks.CHAINSAW_NO_SELF_DROP)
				.addTag(net.minecraft.tags.BlockTags.LEAVES)
				.add(
						Blocks.VINE,
						Blocks.GLOW_LICHEN
				);

		this.tag(RNTags.Blocks.SMOKE_PASSTHROUGH).add(
				Blocks.AIR,
				Blocks.WATER,
				Blocks.LAVA,
				Blocks.SHORT_GRASS,
				Blocks.FERN,
				Blocks.DEAD_BUSH,
				Blocks.SEAGRASS,
				Blocks.TALL_SEAGRASS,
				Blocks.FIRE,
				Blocks.SOUL_FIRE,
				Blocks.SNOW,
				Blocks.VINE,
				Blocks.GLOW_LICHEN,
				Blocks.LIGHT,
				Blocks.TALL_GRASS,
				Blocks.LARGE_FERN,
				Blocks.STRUCTURE_VOID,
				Blocks.VOID_AIR,
				Blocks.CAVE_AIR,
				Blocks.BUBBLE_COLUMN,
				Blocks.WARPED_ROOTS,
				Blocks.NETHER_SPROUTS,
				Blocks.CRIMSON_ROOTS,
				Blocks.HANGING_ROOTS,
				Blocks.IRON_BARS
		);

		this.tag(RNTags.Blocks.SMOKE_PASSTHROUGH)
				.addTag(RNTags.Blocks.GRATES);

		// Vent heat sources
		this.tag(RNTags.Blocks.VENT_HOT_LOW).add(
				Blocks.MAGMA_BLOCK,
				Blocks.FIRE,
				Blocks.SOUL_FIRE,
				RNBlocks.MOLTEN_RUBY_ORE.get()
		);

		this.tag(RNTags.Blocks.VENT_HOT_HIGH).add(
				Blocks.LAVA
		);

		this.tag(RNTags.Blocks.VENT_COLD_LOW).add(
				Blocks.SNOW,
				Blocks.SNOW_BLOCK,
				Blocks.POWDER_SNOW,
				Blocks.ICE,
				Blocks.PACKED_ICE,
				Blocks.FROSTED_ICE
		);

		this.tag(RNTags.Blocks.VENT_COLD_HIGH).add(
				Blocks.BLUE_ICE,
				RNBlocks.DRY_ICE.get()
		);

		this.tag(RNTags.Blocks.MINEABLE_WITH_DRILL).addTags(
				BlockTags.MINEABLE_WITH_PICKAXE,
				BlockTags.MINEABLE_WITH_SHOVEL
		);

		this.tag(BlockTags.BUTTONS).add(
				RNBlocks.BRONZE_BUTTON.get(),
				RNBlocks.DISCOLORED_BRONZE_BUTTON.get(),
				RNBlocks.CORRODED_BRONZE_BUTTON.get(),
				RNBlocks.TARNISHED_BRONZE_BUTTON.get(),
				RNBlocks.CRYSTALLIZED_BRONZE_BUTTON.get()
		);

		this.tag(BlockTags.WALLS).add(
				RNBlocks.SHRINE_STONE_WALL.get(),
				RNBlocks.SHRINE_STONE_TILES_WALL.get(),
				RNBlocks.SHRINE_STONE_BRICKS_WALL.get(),
				RNBlocks.POLISHED_SHRINE_STONE_WALL.get()
		);

		this.tag(RNTags.Blocks.OVERLOAD_GLOWING).add(
				RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_TILES.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_PILLAR.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_COFFER.get(),
				RNBlocks.RUBINATION_ALTAR.get(),
				RNBlocks.WAYSTONE.get(),
				RNBlocks.RUNESTONE.get(),
				RNBlocks.BLEEDING_OBSIDIAN.get()

		);

		this.tag(RNTags.Blocks.SHRINE_STONE_BLOCKS).add(
				RNBlocks.SHRINE_STONE.get(),
				RNBlocks.POLISHED_SHRINE_STONE.get(),
				RNBlocks.SHRINE_STONE_TILES.get(),
				RNBlocks.SHRINE_STONE_PILLAR.get(),
				RNBlocks.SHRINE_STONE_BRICKS.get(),
				RNBlocks.CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_BRICKS.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_PILLAR.get(),
				RNBlocks.RUBINATED_SHRINE_STONE_TILES.get(),
				RNBlocks.SHRINE_STONE_STAIRS.get(),
				RNBlocks.SHRINE_STONE_SLAB.get(),
				RNBlocks.SHRINE_STONE_WALL.get(),
				RNBlocks.POLISHED_SHRINE_STONE_STAIRS.get(),
				RNBlocks.POLISHED_SHRINE_STONE_SLAB.get(),
				RNBlocks.POLISHED_SHRINE_STONE_WALL.get(),
				RNBlocks.SHRINE_STONE_TILES_SLAB.get(),
				RNBlocks.SHRINE_STONE_TILES_STAIRS.get(),
				RNBlocks.SHRINE_STONE_TILES_WALL.get(),
				RNBlocks.SHRINE_STONE_BRICKS_STAIRS.get(),
				RNBlocks.SHRINE_STONE_BRICKS_WALL.get(),
				RNBlocks.SHRINE_STONE_BRICKS_SLAB.get(),
				RNBlocks.RUNESTONE.get()
		);

		this.tag(BlockTags.SNIFFER_DIGGABLE_BLOCK).add(
				Blocks.CRIMSON_NYLIUM,
				Blocks.WARPED_NYLIUM
		);
	}
}