package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.Fluid;

/**
 * Custom Tags definition
 */
public final class RNTags {

	public static final class Blocks {

		public static final TagKey<Block> RUBY_GLASS = createTag(Registries.BLOCK, "ruby_glass");

		public static final TagKey<Block> RUBY_GLASS_PANES = createTag(Registries.BLOCK, "ruby_glass_panes");

		public static final TagKey<Block> LASER_TRANSPARENT = createTag(Registries.BLOCK, "laser_transparent");

		public static final TagKey<Block> LASER_NO_SIGNAL = createTag(Registries.BLOCK, "laser_no_signal");

		public static final TagKey<Block> COLDEST_ICE = createTag(Registries.BLOCK, "coldest_ice");

		public static final TagKey<Block> LIT_SOUL_BLOCKS = createTag(Registries.BLOCK, "lit_soul_blocks");

		public static final TagKey<Block> CRYSTALLIZED_BLOCKS = createTag(Registries.BLOCK, "crystallized_blocks");


		public static final TagKey<Block> SILLY_LASER = createTag(Registries.BLOCK, "silly_laser");

		public static final TagKey<Block> MINEABLE_WITH_DRILL = createTag(Registries.BLOCK, "mineable_with_drill");

		public static final TagKey<Block> SHRINE_STONE_BLOCKS = createTag(Registries.BLOCK, "shrine_stone_blocks");

		public static final TagKey<Block> GRATES = createTag(Registries.BLOCK, "grates");

		public static final TagKey<Block> SPRINGS = createTag(Registries.BLOCK, "springs");
		public static final TagKey<Block> OVERLOAD_GLOWING = createTag(Registries.BLOCK, "overload_glowing");

		/** Blocks that only drop themselves to shears / silk touch. The chainsaw breaks these like an axe unless it has Dampening. */
		public static final TagKey<Block> CHAINSAW_NO_SELF_DROP = createTag(Registries.BLOCK, "chainsaw_no_self_drop");

		public static final TagKey<Block> SMOKE_PASSTHROUGH = createTag(Registries.BLOCK, "smoke_passthrough");

		/** Heat sources behind a vent: magma, fire, molten ruby ore. Low damage. */
		public static final TagKey<Block> VENT_HOT_LOW = createTag(Registries.BLOCK, "vent_hot_low");

		/** Lava directly behind a vent. High damage. */
		public static final TagKey<Block> VENT_HOT_HIGH = createTag(Registries.BLOCK, "vent_hot_high");

		/** Snow and ordinary ice behind a vent. Low damage. */
		public static final TagKey<Block> VENT_COLD_LOW = createTag(Registries.BLOCK, "vent_cold_low");

		/** Blue ice and dry ice behind a vent. High damage. */
		public static final TagKey<Block> VENT_COLD_HIGH = createTag(Registries.BLOCK, "vent_cold_high");

		public static final TagKey<Block> SOUL_BLOCKS = createTag(Registries.BLOCK, "soul_blocks");

		public static final TagKey<Block> PETRIFIED_ROOTS_FILLERS = createTag(Registries.BLOCK, "petrified_roots_fillers");

		/** Ground Soul Muscari can survive on, generate on and be grown on. */
		public static final TagKey<Block> SOUL_MUSCARI_PLANTABLE = createTag(Registries.BLOCK, "soul_muscari_plantable");

		public static final TagKey<Block> PETRIFICATION_CATALYST = createTag(Registries.BLOCK, "petrification_catalyst");

		public static final TagKey<Block> PETRIFIABLE_SNAGS = createTag(Registries.BLOCK, "petrifiable_snags");

		public static final TagKey<Block> PETRIFIABLE_STRIPPED_SNAGS = createTag(Registries.BLOCK, "petrifiable_stripped_snags");

		public static final TagKey<Block> PETRIFIABLE_RINDS = createTag(Registries.BLOCK, "petrifiable_rinds");

		public static final TagKey<Block> PETRIFIABLE_STRIPPED_RINDS = createTag(Registries.BLOCK, "petrifiable_stripped_rinds");

		/** Petrified snags and rinds, stripped or not. Deliberately kept out of minecraft:logs; the chainsaw treats these as trunks. */
		public static final TagKey<Block> PETRIFIED_LOGS = createTag(Registries.BLOCK, "petrified_logs");

		public static final TagKey<Block> REALM_IMMUNE = createTag(Registries.BLOCK, "realm_immune");

		public static final TagKey<Block> REALM_INPUT = createTag(Registries.BLOCK, "realm_input");


	}

	public static final class Items {

		public static final TagKey<Item> WAX = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "wax"));

		public static final TagKey<Item> CONCRETE_POWDER = createTag(Registries.ITEM, "concrete_powder");

		public static final TagKey<Item> PETRIFIED_SNAGS = createTag(Registries.ITEM, "petrified_snags");

		/** Tools that harvest Petrified logs for Nether Morion: all vanilla axes plus the chainsaw. */
		public static final TagKey<Item> PETRIFIED_AXES = createTag(Registries.ITEM, "petrified_axes");

		public static final TagKey<Item> RUBIES = createTag(Registries.ITEM, "rubies");

		/** Anything that works like a Glow Ink Sac (glowing signs, glow item frames, ...). */
		public static final TagKey<Item> GLOW_INK_SACS = createTag(Registries.ITEM, "glow_ink_sacs");

		public static final TagKey<Item> RUBY_GLASS = createTag(Registries.ITEM, "ruby_glass_tag");

		public static final TagKey<Item> RUBY_GLASS_PANES = createTag(Registries.ITEM, "ruby_glass_pane_tag");

		public static final TagKey<Item> RUBY_SHARDS = createTag(Registries.ITEM, "ruby_shard_tag");

		public static final TagKey<Item> LOW_RUBY = createTag(Registries.ITEM, "low_ruby");

		public static final TagKey<Item> RUNES = createTag(Registries.ITEM, "runes");

		public static final TagKey<Item> RUBINATION_TOOL = createTag(Registries.ITEM, "rubination_tool");
		public static final TagKey<Item> RUBINATION_WEAPON = createTag(Registries.ITEM, "rubination_weapon");
		public static final TagKey<Item> RUBINATION_ARMOR = createTag(Registries.ITEM, "rubination_armor");
		public static final TagKey<Item> RUBINATION_BOW = createTag(Registries.ITEM, "rubination_bow");
		public static final TagKey<Item> RUBINATION_CROSSBOW = createTag(Registries.ITEM, "rubination_crossbow");
		public static final TagKey<Item> RUBINATION_TRIDENT = createTag(Registries.ITEM, "rubination_trident");
		public static final TagKey<Item> RUBINATION_MACE = createTag(Registries.ITEM, "rubination_mace");

		public static final TagKey<Item> RUBINATABLE = createTag(Registries.ITEM, "rubinatable");

		public static final TagKey<Item> SMALL_BRAZIER_FUEL = createTag(Registries.ITEM, "small_brazier_fuel");
		public static final TagKey<Item> STANDARD_BRAZIER_FUEL = createTag(Registries.ITEM, "standard_brazier_fuel");
		public static final TagKey<Item> GREAT_BRAZIER_FUEL = createTag(Registries.ITEM, "great_brazier_fuel");
		public static final TagKey<Item> OFFERING_BRAZIER_ITEM = createTag(Registries.ITEM, "offering_brazier_item");

		public static final TagKey<Item> ALTAR_OFFERING_ITEM = createTag(Registries.ITEM, "altar_offering_item");

		public static final TagKey<Item> SHRINE_RUBBLE_CANDIDATE = createTag(Registries.ITEM, "shrine_rubble_candidate");

		public static final TagKey<Item> PROCESSING_TO_SHRINE_RUBBLE = createTag(Registries.ITEM, "processing/to_shrine_rubble");

		public static final TagKey<Item> SHRINE_STONE_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_candidate");
		public static final TagKey<Item> SHRINE_STONE_STAIRS_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_stairs_candidate");
		public static final TagKey<Item> SHRINE_STONE_SLAB_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_slab_candidate");
		public static final TagKey<Item> SHRINE_STONE_WALL_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_wall_candidate");

		public static final TagKey<Item> COBBLED_SHRINE_STONE_CANDIDATE = createTag(Registries.ITEM, "cobbled_shrine_stone_candidate");
		public static final TagKey<Item> COBBLED_SHRINE_STONE_STAIRS_CANDIDATE = createTag(Registries.ITEM, "cobbled_shrine_stone_stairs_candidate");
		public static final TagKey<Item> COBBLED_SHRINE_STONE_SLAB_CANDIDATE = createTag(Registries.ITEM, "cobbled_shrine_stone_slab_candidate");
		public static final TagKey<Item> COBBLED_SHRINE_STONE_WALL_CANDIDATE = createTag(Registries.ITEM, "cobbled_shrine_stone_wall_candidate");

		public static final TagKey<Item> POLISHED_SHRINE_STONE_CANDIDATE = createTag(Registries.ITEM, "polished_shrine_stone_candidate");
		public static final TagKey<Item> POLISHED_SHRINE_STONE_STAIRS_CANDIDATE = createTag(Registries.ITEM, "polished_shrine_stone_stairs_candidate");
		public static final TagKey<Item> POLISHED_SHRINE_STONE_SLAB_CANDIDATE = createTag(Registries.ITEM, "polished_shrine_stone_slab_candidate");
		public static final TagKey<Item> POLISHED_SHRINE_STONE_WALL_CANDIDATE = createTag(Registries.ITEM, "polished_shrine_stone_wall_candidate");

		public static final TagKey<Item> SHRINE_STONE_PILLAR_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_pillar_candidate");

		public static final TagKey<Item> CHISELED_SHRINE_STONE_BRICKS_CANDIDATE = createTag(Registries.ITEM, "chiseled_shrine_stone_bricks_candidate");

		public static final TagKey<Item> SHRINE_STONE_BRICKS_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_bricks_candidate");
		public static final TagKey<Item> SHRINE_STONE_BRICKS_STAIRS_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_bricks_stairs_candidate");
		public static final TagKey<Item> SHRINE_STONE_BRICKS_SLAB_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_bricks_slab_candidate");
		public static final TagKey<Item> SHRINE_STONE_BRICKS_WALL_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_bricks_wall_candidate");

		public static final TagKey<Item> SHRINE_STONE_TILES_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_tiles_candidate");
		public static final TagKey<Item> SHRINE_STONE_TILES_STAIRS_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_tiles_stairs_candidate");
		public static final TagKey<Item> SHRINE_STONE_TILES_SLAB_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_tiles_slab_candidate");
		public static final TagKey<Item> SHRINE_STONE_TILES_WALL_CANDIDATE = createTag(Registries.ITEM, "shrine_stone_tiles_wall_candidate");

		public static final TagKey<Item> RUBINATION_RUNES = createTag(Registries.ITEM, "rubination_runes");
		public static final TagKey<Item> VASES = createTag(Registries.ITEM, "vases");
		public static final TagKey<Item> VASE_ENGRAVING_MATERIALS = createTag(Registries.ITEM, "vase_engraving_materials");

		public static final TagKey<Item> GEARBOXES = createTag(Registries.ITEM, "gearboxes");

		public static final TagKey<Item> DOWSING_RODS = createTag(Registries.ITEM, "dowsing_rods");

		public static final TagKey<Item> REALM_INPUT = createTag(Registries.ITEM, "realm_input");


	}

	public static final class EntityTypes {
		public static final TagKey<EntityType<?>> NOT_AFFECTED_BY_VENTS = createTag(Registries.ENTITY_TYPE, "not_affected_by_vents");
		public static final TagKey<EntityType<?>> SOUL_STARVED_SAND_IMMUNE = createTag(Registries.ENTITY_TYPE, "soul_starved_sand_immune");
		public static final TagKey<EntityType<?>> REALM_IMMUNE = createTag(Registries.ENTITY_TYPE, "realm_immune");
	}

	public static final class Particles {
		public static final TagKey<ParticleType<?>> REALM_IMMUNE = createTag(Registries.PARTICLE_TYPE, "realm_immune");
	}

	public static final class Sounds {
		public static final TagKey<SoundEvent> REALM_IMMUNE = createTag(Registries.SOUND_EVENT, "realm_immune");
	}

	public static final class Enchantments {
		public static final TagKey<Enchantment> RUBINATED_CURSES = createTag(Registries.ENCHANTMENT, "rubinated_curses");
	}

	public static final class Dimensions {
		public static final TagKey<DimensionType> COLD_DIMENSION = createTag(Registries.DIMENSION_TYPE, "cold_dimension");
	}

	public static final class Fluids {
		public static final TagKey<Fluid> COLDEST_FLUID = createTag(Registries.FLUID, "coldest_fluid");
	}

	private static <T> TagKey<T> createTag(ResourceKey<? extends Registry<T>> registry, String str) {
		return TagKey.create(registry, RubinatedNether.id(str));
	}
}