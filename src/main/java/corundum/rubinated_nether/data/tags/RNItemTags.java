package corundum.rubinated_nether.data.tags;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class RNItemTags extends ItemTagsProvider {
	public RNItemTags(
			PackOutput output,
			CompletableFuture<Provider> registries,
			CompletableFuture<TagLookup<Block>> blockTags,
			ExistingFileHelper helper
	) {
		super(output, registries, blockTags, RubinatedNether.MODID, helper);
	}

	@Override
	public void addTags(Provider provider) {
		// Soul Muscari works like a Glow Ink Sac: every use of the sac goes through this tag
		this.tag(RNTags.Items.GLOW_INK_SACS).add(Items.GLOW_INK_SAC, RNBlocks.SOUL_MUSCARI.get().asItem());
		this.tag(ItemTags.SMALL_FLOWERS).add(RNBlocks.SOUL_MUSCARI.get().asItem());

		this.tag(RNTags.Items.RUNES).add(
				RNItems.RUNE.asItem(),
				RNItems.GREED_RUNE.asItem(),
				RNItems.WRATH_RUNE.asItem(),
				RNItems.SLOTH_RUNE.asItem(),
				RNItems.GLUTTONY_RUNE.asItem(),
				RNItems.ENVY_RUNE.asItem(),
				RNItems.VAINGLORY_RUNE.asItem(),
				RNItems.PRIDE_RUNE.asItem(),
				RNItems.ACEDIA_RUNE.asItem(),
				RNItems.LUXURIA_RUNE.asItem(),
				RNItems.INSIDIAE_RUNE.asItem(),
				RNItems.SUPERBIA_RUNE.asItem(),
				RNItems.TRISTIA_RUNE.asItem(),
				RNItems.STUDIOSE_RUNE.asItem(),
				RNItems.ARDENTER_RUNE.asItem(),
				RNItems.NIMIS_RUNE.asItem(),
				RNItems.IRA_RUNE.asItem(),
				RNItems.INVIDIA_RUNE.asItem(),
				RNItems.GULA_RUNE.asItem(),
				RNItems.IGNAVIA_RUNE.asItem(),
				RNItems.KENODOXIA_RUNE.asItem(),
				RNItems.PHILARGYRIA_RUNE.asItem()
		);

		this.tag(RNTags.Items.CONCRETE_POWDER).add(
				Items.WHITE_CONCRETE_POWDER,
				Items.ORANGE_CONCRETE_POWDER,
				Items.MAGENTA_CONCRETE_POWDER,
				Items.LIGHT_BLUE_CONCRETE_POWDER,
				Items.YELLOW_CONCRETE_POWDER,
				Items.LIME_CONCRETE_POWDER,
				Items.PINK_CONCRETE_POWDER,
				Items.GRAY_CONCRETE_POWDER,
				Items.LIGHT_GRAY_CONCRETE_POWDER,
				Items.CYAN_CONCRETE_POWDER,
				Items.PURPLE_CONCRETE_POWDER,
				Items.BLUE_CONCRETE_POWDER,
				Items.BROWN_CONCRETE_POWDER,
				Items.GREEN_CONCRETE_POWDER,
				Items.RED_CONCRETE_POWDER,
				Items.BLACK_CONCRETE_POWDER
		);

		this.tag(RNTags.Items.SHRINE_RUBBLE_CANDIDATE)
				.add(Items.GRAVEL, Items.SAND, Items.RED_SAND)
				.addTag(RNTags.Items.CONCRETE_POWDER);

		this.tag(RNTags.Items.PROCESSING_TO_SHRINE_RUBBLE).add(
				RNBlocks.SHRINE_STONE.asItem(),
				RNBlocks.COBBLED_SHRINE_STONE.asItem()
		);

		this.tag(RNTags.Items.WAX).add(Items.HONEYCOMB);

		this.tag(RNTags.Items.RUBINATION_RUNES).addTag(RNTags.Items.RUNES);


		this.tag(RNTags.Items.RUBINATION_TOOL).addTag(Tags.Items.MINING_TOOL_TOOLS);

		this.tag(RNTags.Items.RUBINATION_ARMOR).addTag(Tags.Items.ARMORS);
		this.tag(RNTags.Items.RUBINATION_BOW).addTag(Tags.Items.TOOLS_BOW);
		this.tag(RNTags.Items.RUBINATION_CROSSBOW).addTag(Tags.Items.TOOLS_CROSSBOW);
		this.tag(RNTags.Items.RUBINATION_TRIDENT).add(Items.TRIDENT);
		this.tag(RNTags.Items.RUBINATION_MACE).add(Items.MACE);

		this.tag(RNTags.Items.RUBINATION_TOOL).addTags(ItemTags.AXES);
		this.tag(RNTags.Items.RUBINATION_TOOL).add(
				Items.WOODEN_SHOVEL,
				Items.WOODEN_HOE,

				Items.STONE_SHOVEL,
				Items.STONE_HOE,

				Items.IRON_SHOVEL,
				Items.IRON_HOE,

				Items.GOLDEN_SHOVEL,
				Items.GOLDEN_HOE,

				Items.DIAMOND_SHOVEL,
				Items.DIAMOND_HOE,

				Items.NETHERITE_SHOVEL,
				Items.NETHERITE_HOE
		);

		this.tag(RNTags.Items.RUBINATION_WEAPON).addTags(ItemTags.AXES);
		this.tag(RNTags.Items.RUBINATION_WEAPON).add(
				Items.WOODEN_SWORD,
				Items.STONE_SWORD,
				Items.GOLDEN_SWORD,
				Items.IRON_SWORD,
				Items.DIAMOND_SWORD,
				Items.NETHERITE_SWORD
		);

		this.tag(RNTags.Items.RUBINATABLE)
				.addTag(RNTags.Items.RUBINATION_TOOL)
				.addTag(RNTags.Items.RUBINATION_ARMOR)
				.addTag(RNTags.Items.RUBINATION_WEAPON)
				.addTag(RNTags.Items.RUBINATION_BOW)
				.addTag(RNTags.Items.RUBINATION_CROSSBOW)
				.addTag(RNTags.Items.RUBINATION_TRIDENT)
				.addTag(RNTags.Items.RUBINATION_MACE);

		this.tag(RNTags.Items.SMALL_BRAZIER_FUEL).add(
				RNItems.MOLTEN_RUBY_NUGGET.asItem()
		);

		this.tag(RNTags.Items.STANDARD_BRAZIER_FUEL).add(
				RNItems.MOLTEN_RUBY.asItem()
		);

		this.tag(RNTags.Items.GREAT_BRAZIER_FUEL).add(
				RNBlocks.MOLTEN_RUBY_BLOCK.asItem(),
				RNItems.MOLTEN_RUBY_BUCKET.asItem()
		);

		this.tag(RNTags.Items.OFFERING_BRAZIER_ITEM).add(
				RNItems.BRONZE_ROD.asItem()
		);

		this.tag(RNTags.Items.ALTAR_OFFERING_ITEM).add(
				RNItems.RITUAL_OFFERING.asItem()
		);

		this.tag(ItemTags.TRIM_MATERIALS)
				.add(
						RNItems.BRONZE_SCRAP.asItem(),
						RNBlocks.CRYSTALLIZED_BRONZE_BLIGHT.asItem(),
						RNItems.RUBY.asItem());

		this.tag(ItemTags.BEACON_PAYMENT_ITEMS).add(RNItems.RUBY.asItem());

		this.tag(ItemTags.create(ResourceLocation.withDefaultNamespace("music_discs"))).add(
				RNItems.MUSIC_DISC_SHIMMER.asItem(),
				RNItems.MUSIC_DISC_SINNER.asItem(),
				RNItems.MUSIC_DISC_SINNER_MUSIC_BOX.asItem());

		this.tag(ItemTags.TRIM_TEMPLATES)
				.add(
						RNItems.GREED_RUNE.asItem(),
						RNItems.GLUTTONY_RUNE.asItem(),
						RNItems.SLOTH_RUNE.asItem(),
						RNItems.WRATH_RUNE.asItem(),
						RNItems.ENVY_RUNE.asItem(),
						RNItems.VAINGLORY_RUNE.asItem(),
						RNItems.PRIDE_RUNE.asItem(),
						RNItems.ACEDIA_RUNE.asItem(),
						RNItems.LUXURIA_RUNE.asItem(),
						RNItems.INSIDIAE_RUNE.asItem(),
						RNItems.SUPERBIA_RUNE.asItem(),
						RNItems.TRISTIA_RUNE.asItem(),
						RNItems.STUDIOSE_RUNE.asItem(),
						RNItems.ARDENTER_RUNE.asItem(),
						RNItems.NIMIS_RUNE.asItem(),
						RNItems.IRA_RUNE.asItem(),
						RNItems.INVIDIA_RUNE.asItem(),
						RNItems.GULA_RUNE.asItem(),
						RNItems.IGNAVIA_RUNE.asItem(),
						RNItems.KENODOXIA_RUNE.asItem(),
						RNItems.PHILARGYRIA_RUNE.asItem()
				);

		this.tag(RNTags.Items.PETRIFIED_AXES)
				.addTag(ItemTags.AXES)
				.add(RNItems.BRONZE_CHAINSAW.asItem());

		this.tag(RNTags.Items.GEARBOXES).add(
				RNBlocks.BRONZE_GEARBOX.asItem(),
				RNBlocks.DISCOLORED_BRONZE_GEARBOX.asItem(),
				RNBlocks.CORRODED_BRONZE_GEARBOX.asItem(),
				RNBlocks.TARNISHED_BRONZE_GEARBOX.asItem(),
				RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX.asItem()
		)
		// Waxed variants are standalone items registered by registerGearbox, so they must be listed too;
		// a waxed gearbox is functionally identical, so it should satisfy every gearbox recipe.
		.addOptional(RubinatedNether.id("waxed_bronze_gearbox"))
		.addOptional(RubinatedNether.id("waxed_discolored_bronze_gearbox"))
		.addOptional(RubinatedNether.id("waxed_corroded_bronze_gearbox"))
		.addOptional(RubinatedNether.id("waxed_tarnished_bronze_gearbox"))
		.addOptional(RubinatedNether.id("waxed_crystallized_bronze_gearbox"));

		this.tag(RNTags.Items.SHRINE_STONE_CANDIDATE).add(
				Items.STONE,
				Items.DEEPSLATE,
				Items.BLACKSTONE,
				Items.ANDESITE,
				Items.DIORITE,
				Items.GRANITE,
				Items.TUFF
		);

		this.tag(RNTags.Items.SHRINE_STONE_STAIRS_CANDIDATE).add(
				Items.STONE_STAIRS,
				Items.BLACKSTONE_STAIRS,
				Items.ANDESITE_STAIRS,
				Items.DIORITE_STAIRS,
				Items.GRANITE_STAIRS,
				Items.TUFF_STAIRS
		);

		this.tag(RNTags.Items.SHRINE_STONE_SLAB_CANDIDATE).add(
				Items.STONE_SLAB,
				Items.BLACKSTONE_SLAB,
				Items.ANDESITE_SLAB,
				Items.DIORITE_SLAB,
				Items.GRANITE_SLAB,
				Items.TUFF_SLAB
		);

		this.tag(RNTags.Items.SHRINE_STONE_WALL_CANDIDATE).add(
				Items.BLACKSTONE_WALL,
				Items.ANDESITE_WALL,
				Items.DIORITE_WALL,
				Items.GRANITE_WALL,
				Items.TUFF_WALL
		);

		this.tag(RNTags.Items.COBBLED_SHRINE_STONE_CANDIDATE).add(
				Items.COBBLESTONE,
				Items.COBBLED_DEEPSLATE
		);

		this.tag(RNTags.Items.COBBLED_SHRINE_STONE_STAIRS_CANDIDATE).add(
				Items.COBBLESTONE_STAIRS,
				Items.COBBLED_DEEPSLATE_STAIRS
		);

		this.tag(RNTags.Items.COBBLED_SHRINE_STONE_SLAB_CANDIDATE).add(
				Items.COBBLESTONE_SLAB,
				Items.COBBLED_DEEPSLATE_SLAB
		);

		this.tag(RNTags.Items.COBBLED_SHRINE_STONE_WALL_CANDIDATE).add(
				Items.COBBLESTONE_WALL,
				Items.COBBLED_DEEPSLATE_WALL
		);

		this.tag(RNTags.Items.POLISHED_SHRINE_STONE_CANDIDATE).add(
				Items.SMOOTH_STONE,
				Items.POLISHED_DEEPSLATE,
				Items.POLISHED_BLACKSTONE,
				Items.POLISHED_ANDESITE,
				Items.POLISHED_DIORITE,
				Items.POLISHED_GRANITE,
				Items.POLISHED_TUFF
		);

		this.tag(RNTags.Items.POLISHED_SHRINE_STONE_STAIRS_CANDIDATE).add(
				Items.POLISHED_DEEPSLATE_STAIRS,
				Items.POLISHED_BLACKSTONE_STAIRS,
				Items.POLISHED_ANDESITE_STAIRS,
				Items.POLISHED_DIORITE_STAIRS,
				Items.POLISHED_GRANITE_STAIRS,
				Items.POLISHED_TUFF_STAIRS
		);

		this.tag(RNTags.Items.POLISHED_SHRINE_STONE_SLAB_CANDIDATE).add(
				Items.SMOOTH_STONE_SLAB,
				Items.POLISHED_DEEPSLATE_SLAB,
				Items.POLISHED_BLACKSTONE_SLAB,
				Items.POLISHED_ANDESITE_SLAB,
				Items.POLISHED_DIORITE_SLAB,
				Items.POLISHED_GRANITE_SLAB,
				Items.POLISHED_TUFF_SLAB
		);

		this.tag(RNTags.Items.POLISHED_SHRINE_STONE_WALL_CANDIDATE).add(
				Items.POLISHED_DEEPSLATE_WALL,
				Items.POLISHED_BLACKSTONE_WALL,
				Items.POLISHED_TUFF_WALL
		);

		// No vanilla blocks, this is for modcompat
		this.tag(RNTags.Items.SHRINE_STONE_PILLAR_CANDIDATE);

		this.tag(RNTags.Items.CHISELED_SHRINE_STONE_BRICKS_CANDIDATE).add(
				Items.CHISELED_STONE_BRICKS,
				Items.CHISELED_DEEPSLATE,
				Items.CHISELED_POLISHED_BLACKSTONE,
				Items.CHISELED_TUFF,
				Items.CHISELED_TUFF_BRICKS
		);

		this.tag(RNTags.Items.SHRINE_STONE_BRICKS_CANDIDATE).add(
				Items.STONE_BRICKS,
				Items.MOSSY_STONE_BRICKS,
				Items.CRACKED_STONE_BRICKS,
				Items.DEEPSLATE_BRICKS,
				Items.CRACKED_DEEPSLATE_BRICKS,
				Items.POLISHED_BLACKSTONE_BRICKS,
				Items.CRACKED_POLISHED_BLACKSTONE_BRICKS,
				Items.TUFF_BRICKS
		);

		this.tag(RNTags.Items.SHRINE_STONE_BRICKS_STAIRS_CANDIDATE).add(
				Items.STONE_BRICK_STAIRS,
				Items.MOSSY_STONE_BRICK_STAIRS,
				Items.DEEPSLATE_BRICK_STAIRS,
				Items.POLISHED_BLACKSTONE_BRICK_STAIRS,
				Items.TUFF_BRICK_STAIRS
		);

		this.tag(RNTags.Items.SHRINE_STONE_BRICKS_SLAB_CANDIDATE).add(
				Items.STONE_BRICK_SLAB,
				Items.MOSSY_STONE_BRICK_SLAB,
				Items.DEEPSLATE_BRICK_SLAB,
				Items.POLISHED_BLACKSTONE_BRICK_SLAB,
				Items.TUFF_BRICK_SLAB
		);

		this.tag(RNTags.Items.SHRINE_STONE_BRICKS_WALL_CANDIDATE).add(
				Items.STONE_BRICK_WALL,
				Items.MOSSY_STONE_BRICK_WALL,
				Items.DEEPSLATE_BRICK_WALL,
				Items.POLISHED_BLACKSTONE_BRICK_WALL,
				Items.TUFF_BRICK_WALL
		);

		this.tag(RNTags.Items.SHRINE_STONE_TILES_CANDIDATE).add(
				Items.DEEPSLATE_TILES,
				Items.CRACKED_DEEPSLATE_TILES
		);

		this.tag(RNTags.Items.SHRINE_STONE_TILES_STAIRS_CANDIDATE).add(
				Items.DEEPSLATE_TILE_STAIRS
		);

		this.tag(RNTags.Items.SHRINE_STONE_TILES_SLAB_CANDIDATE).add(
				Items.DEEPSLATE_TILE_SLAB
		);

		this.tag(RNTags.Items.SHRINE_STONE_TILES_WALL_CANDIDATE).add(
				Items.DEEPSLATE_TILE_WALL
		);

		this.tag(RNTags.Items.VASES).add(
				RNBlocks.BRONZE_VASE.asItem(),
				RNBlocks.DISCOLORED_BRONZE_VASE.asItem(),
				RNBlocks.CORRODED_BRONZE_VASE.asItem(),
				RNBlocks.TARNISHED_BRONZE_VASE.asItem(),
				RNBlocks.CRYSTALLIZED_BRONZE_VASE.asItem()
		)
		// Waxed variants are standalone items registered by registerWaxableBlock, so they must be listed too;
		// the vase engraving recipe matches its base against this tag.
		.addOptional(RubinatedNether.id("waxed_bronze_vase"))
		.addOptional(RubinatedNether.id("waxed_discolored_bronze_vase"))
		.addOptional(RubinatedNether.id("waxed_corroded_bronze_vase"))
		.addOptional(RubinatedNether.id("waxed_tarnished_bronze_vase"))
		.addOptional(RubinatedNether.id("waxed_crystallized_bronze_vase"));
		this.tag(RNTags.Items.VASE_ENGRAVING_MATERIALS)
				.addTag(ItemTags.TRIM_MATERIALS)
				.add(
						RNItems.BRONZE_SCRAP.asItem(),
						RNBlocks.CRYSTALLIZED_BRONZE_BLIGHT.asItem(),
						RNItems.RUBY.asItem(),
						RNItems.MOLTEN_RUBY.asItem()
				);

		this.tag(ItemTags.create(ResourceLocation.withDefaultNamespace("skulls")))
				.add(
						RNBlocks.BRONZE_HEAD.asItem(),
						RNBlocks.DISCOLORED_BRONZE_HEAD.asItem(),
						RNBlocks.CORRODED_BRONZE_HEAD.asItem(),
						RNBlocks.TARNISHED_BRONZE_HEAD.asItem(),
						RNBlocks.CRYSTALLIZED_BRONZE_HEAD.asItem()
				)
				.addOptional(RubinatedNether.id("waxed_bronze_head"))
				.addOptional(RubinatedNether.id("waxed_discolored_bronze_head"))
				.addOptional(RubinatedNether.id("waxed_corroded_bronze_head"))
				.addOptional(RubinatedNether.id("waxed_tarnished_bronze_head"))
				.addOptional(RubinatedNether.id("waxed_crystallized_bronze_head"));

		this.tag(RNTags.Items.PETRIFIED_SNAGS).add(
				RNBlocks.PETRIFIED_SNAG.asItem(),
				RNBlocks.STRIPPED_PETRIFIED_SNAG.asItem(),
				RNBlocks.PETRIFIED_RIND.asItem(),
				RNBlocks.STRIPPED_PETRIFIED_RIND.asItem()
		);
		this.tag(ItemTags.SLABS).add(RNBlocks.PETRIFIED_SLAB.asItem(), RNBlocks.MORION_SLAB.asItem(), RNBlocks.SMOOTH_MORION_SLAB.asItem(),
				RNBlocks.QUARTZ_TILES_SLAB.asItem(), RNBlocks.MORION_TILES_SLAB.asItem(), RNBlocks.CHECKERED_TILES_SLAB.asItem(), RNBlocks.QUARTZ_MOSAIC_SLAB.asItem(), RNBlocks.MORION_MOSAIC_SLAB.asItem(), RNBlocks.CHECKERED_MOSAIC_SLAB.asItem(),
				RNBlocks.QUARTZ_BRICKS_SLAB.asItem(), RNBlocks.MORION_BRICKS_SLAB.asItem());
		this.tag(ItemTags.STAIRS).add(RNBlocks.PETRIFIED_STAIRS.asItem(), RNBlocks.MORION_STAIRS.asItem(), RNBlocks.SMOOTH_MORION_STAIRS.asItem(),
				RNBlocks.QUARTZ_TILES_STAIRS.asItem(), RNBlocks.MORION_TILES_STAIRS.asItem(), RNBlocks.CHECKERED_TILES_STAIRS.asItem(), RNBlocks.QUARTZ_MOSAIC_STAIRS.asItem(), RNBlocks.MORION_MOSAIC_STAIRS.asItem(), RNBlocks.CHECKERED_MOSAIC_STAIRS.asItem(),
				RNBlocks.QUARTZ_BRICKS_STAIRS.asItem(), RNBlocks.MORION_BRICKS_STAIRS.asItem());
		this.tag(ItemTags.WALLS).add(RNBlocks.PETRIFIED_WALL.asItem());
		this.tag(ItemTags.FENCES).add(RNBlocks.PETRIFIED_FENCE.asItem());
		this.tag(ItemTags.FENCE_GATES).add(RNBlocks.PETRIFIED_FENCE_GATE.asItem());
		this.tag(ItemTags.DOORS).add(RNBlocks.PETRIFIED_DOOR.asItem());
		this.tag(ItemTags.TRAPDOORS).add(RNBlocks.PETRIFIED_TRAPDOOR.asItem());
		this.tag(ItemTags.BUTTONS).add(RNBlocks.PETRIFIED_BUTTON.asItem());
		this.tag(ItemTags.STONE_TOOL_MATERIALS).add(RNBlocks.PETRIFIED_FLAGS.asItem());
		this.tag(ItemTags.SIGNS).add(RNBlocks.PETRIFIED_SIGN_ITEM.get());
		this.tag(ItemTags.HANGING_SIGNS).add(RNBlocks.PETRIFIED_HANGING_SIGN_ITEM.get());
		this.tag(ItemTags.BOATS).add(RNItems.PETRIFIED_BOAT.get());
		this.tag(ItemTags.CHEST_BOATS).add(RNItems.PETRIFIED_CHEST_BOAT.get());

		this.tag(RNTags.Items.REALM_INPUT).add(RNBlocks.RUBINATE_ESSENCE.get().asItem());

		this.tag(RNTags.Items.DOWSING_RODS).add(
				Items.BLAZE_ROD,
				Items.BREEZE_ROD
		);


	}

}