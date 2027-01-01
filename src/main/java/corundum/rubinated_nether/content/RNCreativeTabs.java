package corundum.rubinated_nether.content;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.items.RuneCarvingHelper;
import corundum.rubinated_nether.content.items.WaxableBlockItem;
import corundum.rubinated_nether.utils.RNConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import corundum.rubinated_nether.content.blocks.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
public class RNCreativeTabs {
	public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(
			Registries.CREATIVE_MODE_TAB,
			RubinatedNether.MODID
	);
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> RN_GENERAL_TAB = CREATIVE_MODE_TABS.register(
			"rubinated_nether_general_tab",
			() -> CreativeModeTab.builder()
					.title(net.minecraft.network.chat.Component.translatable("itemGroup.rubinated_nether_general"))
					.withTabsBefore(CreativeModeTabs.COMBAT)
					.icon(() -> RNItems.RUBY_ICON.get().getDefaultInstance())
					.displayItems((parameters, output) -> {
						boolean showItems = RNConfig.tabDisplay != RNConfig.TabDisplay.VANILLA_ONLY;
						// Ruby + molten ruby (items keep the VANILLA_ONLY gate)
						addItems(output, RNBlocks.RUBY_BLOCK);
						if (showItems) addItems(output, RNItems.RUBY, RNItems.RUBY_SHARD);
						addItems(output, RNBlocks.MOLTEN_RUBY_BLOCK);
						if (showItems) addItems(output, RNItems.MOLTEN_RUBY, RNItems.MOLTEN_RUBY_NUGGET);
						if (showItems) addItems(output, RNItems.POMEGRANATE, RNItems.RUBINATED_POMEGRANATE);
						// Ore, obsidian, pumice, cinder
						addItems(output, RNBlocks.MOLTEN_RUBY_ORE, RNBlocks.BLEEDING_OBSIDIAN, RNBlocks.PUMICE, RNBlocks.CINDER, RNBlocks.SCORICOTTA);
						addItems(output, dyedScoricotta().toArray(new ItemLike[0]));
						addItems(output, RNBlocks.SOUL_STARVED_SAND, RNBlocks.SUSPICIOUS_CINDER, RNBlocks.BLOOD_BLOSSOM);
						// Ruby glass, then panes in the same order
						addItems(
								output,
								RNBlocks.RUBY_GLASS,
								RNBlocks.MOLTEN_RUBY_GLASS,
								RNBlocks.ORNATE_RUBY_GLASS,
								RNBlocks.RUBY_GLASS_PANE,
								RNBlocks.MOLTEN_RUBY_GLASS_PANE,
								RNBlocks.ORNATE_RUBY_GLASS_PANE
						);
						// Brazier
						addItems(output, RNBlocks.BRAZIER);
						// Freezer and ice
						addItems(output, RNBlocks.FREEZER, RNItems.POWDER_SNOW, RNItems.FROSTED_ICE, RNBlocks.DRY_ICE, RNBlocks.FROSTED_GLASS);
						addItems(output, stainedFrostedGlass().toArray(new ItemLike[0]));
						// Coffer
						addItems(output, RNBlocks.SHRINE_STONE_COFFER, RNBlocks.RUBINATED_SHRINE_STONE_COFFER);
						// Shrine stone family
						addItems(
								output,
								RNBlocks.SHRINE_STONE,
								RNBlocks.SHRINE_STONE_STAIRS,
								RNBlocks.SHRINE_STONE_SLAB,
								RNBlocks.SHRINE_STONE_WALL,
								RNBlocks.COBBLED_SHRINE_STONE,
								RNBlocks.COBBLED_SHRINE_STONE_STAIRS,
								RNBlocks.COBBLED_SHRINE_STONE_SLAB,
								RNBlocks.COBBLED_SHRINE_STONE_WALL,
								RNBlocks.POLISHED_SHRINE_STONE,
								RNBlocks.POLISHED_SHRINE_STONE_STAIRS,
								RNBlocks.POLISHED_SHRINE_STONE_SLAB,
								RNBlocks.POLISHED_SHRINE_STONE_WALL,
								RNBlocks.SHRINE_STONE_BRICKS,
								RNBlocks.SHRINE_STONE_BRICKS_STAIRS,
								RNBlocks.SHRINE_STONE_BRICKS_SLAB,
								RNBlocks.SHRINE_STONE_BRICKS_WALL,
								RNBlocks.SHRINE_STONE_TILES,
								RNBlocks.SHRINE_STONE_TILES_STAIRS,
								RNBlocks.SHRINE_STONE_TILES_SLAB,
								RNBlocks.SHRINE_STONE_TILES_WALL,
								RNBlocks.SHRINE_STONE_PILLAR,
								RNBlocks.CHISELED_SHRINE_STONE_BRICKS,
								RNBlocks.RUBINATED_SHRINE_STONE_BRICKS,
								RNBlocks.RUBINATED_SHRINE_STONE_TILES,
								RNBlocks.RUBINATED_SHRINE_STONE_PILLAR,
								RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS,
								RNBlocks.SHRINE_STONE_RUBBLE,
								RNBlocks.SHRINE_STONE_RUBBLE_STAIRS,
								RNBlocks.SHRINE_STONE_RUBBLE_SLAB,
								RNBlocks.SHRINE_STONE_RUBBLE_WALL,
								RNBlocks.SUSPICIOUS_SHRINE_STONE_RUBBLE
						);
						addItems(
								output,
								RNBlocks.PETRIFIED_SNAG,
								RNBlocks.STRIPPED_PETRIFIED_SNAG,
								RNBlocks.PETRIFIED_RIND,
								RNBlocks.STRIPPED_PETRIFIED_RIND,
								RNBlocks.PETRIFIED_ROOTS,
								RNBlocks.PETRIFIED_FLAGS,
								RNBlocks.PETRIFIED_STAIRS,
								RNBlocks.PETRIFIED_SLAB,
								RNBlocks.PETRIFIED_WALL,
								RNBlocks.PETRIFIED_FENCE,
								RNBlocks.PETRIFIED_FENCE_GATE,
								RNBlocks.PETRIFIED_DOOR,
								RNBlocks.PETRIFIED_TRAPDOOR,
								RNBlocks.PETRIFIED_PRESSURE_PLATE,
								RNBlocks.PETRIFIED_BUTTON,
								RNBlocks.PETRIFIED_SIGN_ITEM,
								RNBlocks.PETRIFIED_HANGING_SIGN_ITEM,
								RNItems.PETRIFIED_BOAT,
								RNItems.PETRIFIED_CHEST_BOAT
						);
						// Quartz, then morion, then checkered
						for (var block : quartzBlocks()) {
							output.accept(block.get());
						}
						addItems(output, RNItems.NETHER_MORION);
						for (var block : morionBlocks()) {
							output.accept(block.get());
						}
						for (var block : checkeredBlocks()) {
							output.accept(block.get());
						}
						addItems(
								output,
								RNBlocks.REDSTONE_ACCUMULATOR,
								RNBlocks.MOONPHASE_DETECTOR
						);
						// Bronze materials
						addItems(
								output,
								RNItems.BRONZE_ROD,
								RNItems.WINDING_KEY,
								RNItems.COGWHEEL,
								RNItems.BRONZE_POWDER,
								RNItems.BRONZE_SCRAP,
								RNItems.BRONZE_SHOT,
								RNItems.CRYSTALLIZED_BRONZE_SHOT,
								RNBlocks.CRYSTALLIZED_BRONZE_BLIGHT
						);
						// Mechanical tools, music box, ruby lens
						addItems(
								output,
								RNItems.BRONZE_DRILL,
								RNItems.BRONZE_JACKHAMMER,
								RNItems.BRONZE_CHAINSAW,
								RNItems.POCKETWATCH,
								RNItems.MUSIC_BOX,
								RNItems.SEXTANT,
								RNItems.RUBY_LENS
						);
						addItems(
								output,
								RNBlocks.BRONZE_HEAD,
								RNBlocks.DISCOLORED_BRONZE_HEAD,
								RNBlocks.CORRODED_BRONZE_HEAD,
								RNBlocks.TARNISHED_BRONZE_HEAD,
								RNBlocks.CRYSTALLIZED_BRONZE_HEAD
						);
						output.accept(getWaxed(RNBlocks.BRONZE_HEAD));
						output.accept(getWaxed(RNBlocks.DISCOLORED_BRONZE_HEAD));
						output.accept(getWaxed(RNBlocks.CORRODED_BRONZE_HEAD));
						output.accept(getWaxed(RNBlocks.TARNISHED_BRONZE_HEAD));
						output.accept(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_HEAD));
						// Discs, banner pattern
						addItems(output, RNItems.MUSIC_DISC_SHIMMER, RNItems.MUSIC_DISC_SINNER, RNItems.MUSIC_DISC_SINNER_MUSIC_BOX, RNItems.COGS_BANNER_PATTERN.get());
						// Spawn eggs
						addItems(
								output,
								RNItems.BRONZE_SPAWN_EGG,
								RNItems.DISCOLORED_BRONZE_SPAWN_EGG,
								RNItems.CORRODED_BRONZE_SPAWN_EGG,
								RNItems.TARNISHED_BRONZE_SPAWN_EGG,
								RNItems.CRYSTALLIZED_BRONZE_SPAWN_EGG,
								RNItems.WAXED_BRONZE_SPAWN_EGG,
								RNItems.WAXED_DISCOLORED_BRONZE_SPAWN_EGG,
								RNItems.WAXED_CORRODED_BRONZE_SPAWN_EGG,
								RNItems.WAXED_TARNISHED_BRONZE_SPAWN_EGG,
								RNItems.WAXED_CRYSTALLIZED_BRONZE_SPAWN_EGG
						);
						// Legacy (gray italic tooltip added in RNClientSubscriber)
						addItems(output, RNBlocks.NETHER_RUBY_ORE, RNBlocks.RUBINATED_BLACKSTONE);
					})
					.build()
	);
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> RN_RUBINATION_TAB = CREATIVE_MODE_TABS.register(
			"rubinated_nether_rubination_tab",
			() -> CreativeModeTab.builder()
					.title(net.minecraft.network.chat.Component.translatable("itemGroup.rubinated_nether_rubination"))
					.withTabsBefore(RN_GENERAL_TAB.getId())
					.icon(() -> RNBlocks.RUBINATION_ALTAR.get().asItem().getDefaultInstance())
					.displayItems((parameters, output) -> {
						// Altar, runestone and offering
						addItems(
								output,
								RNBlocks.RUBINATION_ALTAR,
								RNBlocks.RUNESTONE,
								RNBlocks.WAYSTONE
						);
						addItems(
								output,
								RNItems.RITUAL_OFFERING,
								RNBlocks.RUBINATE_ESSENCE,
								RNBlocks.NULL_ABSENCE,
								RNItems.RUNE
						);
						// Carved runes (blank rune carved with each rubination)
						for (Rubination rubination : Rubination.values()) {
							if (rubination == Rubination.EMPTY) continue;
							output.accept(RuneCarvingHelper.withCarving(new ItemStack(RNItems.RUNE.get()), rubination));
						}
						// Rubinated runes
						addItems(
								output,
								RNItems.SLOTH_RUNE,
								RNItems.GLUTTONY_RUNE,
								RNItems.GREED_RUNE,
								RNItems.VAINGLORY_RUNE,
								RNItems.WRATH_RUNE,
								RNItems.ENVY_RUNE,
								RNItems.PRIDE_RUNE,
								RNItems.ACEDIA_RUNE,
								RNItems.LUXURIA_RUNE,
								RNItems.INSIDIAE_RUNE,
								RNItems.SUPERBIA_RUNE,
								RNItems.TRISTIA_RUNE,
								RNItems.STUDIOSE_RUNE,
								RNItems.ARDENTER_RUNE,
								RNItems.NIMIS_RUNE,
								RNItems.IRA_RUNE,
								RNItems.INVIDIA_RUNE,
								RNItems.GULA_RUNE,
								RNItems.IGNAVIA_RUNE,
								RNItems.KENODOXIA_RUNE,
								RNItems.PHILARGYRIA_RUNE
						);
					})
					.build()
	);
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> RN_BRONZE_TAB = CREATIVE_MODE_TABS.register(
			"rubinated_nether_bronze_tab",
			() -> CreativeModeTab.builder()
					.title(net.minecraft.network.chat.Component.translatable("itemGroup.rubinated_nether_bronze"))
					.withTabsBefore(RN_RUBINATION_TAB.getId())
					.icon(() -> RNBlocks.BRONZE_GEARBOX.get().asItem().getDefaultInstance())
					.displayItems((parameters, output) -> {
						// One stage at a time: all unwaxed blocks of a stage, then the next stage; waxed blocks follow in the same order
						List<ItemLike[]> stages = List.of(
								new ItemLike[]{
										RNBlocks.BRONZE_BLOCK,
										RNBlocks.CHISELED_BRONZE,
										RNBlocks.CUT_BRONZE_BRICKS,
										RNBlocks.CUT_BRONZE_BRICKS_STAIRS,
										RNBlocks.CUT_BRONZE_BRICKS_SLAB,
										RNBlocks.CUT_BRONZE_PILLAR,
										RNBlocks.BRONZE_CHAIN,
										RNBlocks.BRONZE_LANTERN,
										RNBlocks.BRONZE_CHANDELIER,
										RNBlocks.BRONZE_LAMP,
										RNBlocks.BRONZE_BULB,
										RNBlocks.BRONZE_REDSTONE_LAMP,
										RNBlocks.BRONZE_GRATE,
										RNBlocks.BRONZE_SPRING,
										RNBlocks.BRONZE_VENT,
										RNBlocks.BRONZE_WINDER,
										RNBlocks.BRONZE_BUTTON,
										RNBlocks.BRONZE_LASER,
										RNBlocks.BRONZE_VASE,
										RNBlocks.BRONZE_STRONGBOX,
										RNBlocks.BRONZE_GEARBOX
								},
								new ItemLike[]{
										RNBlocks.DISCOLORED_BRONZE_BLOCK,
										RNBlocks.DISCOLORED_CHISELED_BRONZE,
										RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS,
										RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS,
										RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB,
										RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR,
										RNBlocks.DISCOLORED_BRONZE_CHAIN,
										RNBlocks.DISCOLORED_BRONZE_LANTERN,
										RNBlocks.DISCOLORED_BRONZE_CHANDELIER,
										RNBlocks.DISCOLORED_BRONZE_LAMP,
										RNBlocks.DISCOLORED_BRONZE_BULB,
										RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP,
										RNBlocks.DISCOLORED_BRONZE_GRATE,
										RNBlocks.DISCOLORED_BRONZE_SPRING,
										RNBlocks.DISCOLORED_BRONZE_VENT,
										RNBlocks.DISCOLORED_BRONZE_WINDER,
										RNBlocks.DISCOLORED_BRONZE_BUTTON,
										RNBlocks.DISCOLORED_BRONZE_LASER,
										RNBlocks.DISCOLORED_BRONZE_VASE,
										RNBlocks.DISCOLORED_BRONZE_STRONGBOX,
										RNBlocks.DISCOLORED_BRONZE_GEARBOX
								},
								new ItemLike[]{
										RNBlocks.CORRODED_BRONZE_BLOCK,
										RNBlocks.CORRODED_CHISELED_BRONZE,
										RNBlocks.CORRODED_CUT_BRONZE_BRICKS,
										RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS,
										RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB,
										RNBlocks.CORRODED_CUT_BRONZE_PILLAR,
										RNBlocks.CORRODED_BRONZE_CHAIN,
										RNBlocks.CORRODED_BRONZE_LANTERN,
										RNBlocks.CORRODED_BRONZE_CHANDELIER,
										RNBlocks.CORRODED_BRONZE_LAMP,
										RNBlocks.CORRODED_BRONZE_BULB,
										RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP,
										RNBlocks.CORRODED_BRONZE_GRATE,
										RNBlocks.CORRODED_BRONZE_SPRING,
										RNBlocks.CORRODED_BRONZE_VENT,
										RNBlocks.CORRODED_BRONZE_WINDER,
										RNBlocks.CORRODED_BRONZE_BUTTON,
										RNBlocks.CORRODED_BRONZE_LASER,
										RNBlocks.CORRODED_BRONZE_VASE,
										RNBlocks.CORRODED_BRONZE_STRONGBOX,
										RNBlocks.CORRODED_BRONZE_GEARBOX
								},
								new ItemLike[]{
										RNBlocks.TARNISHED_BRONZE_BLOCK,
										RNBlocks.TARNISHED_CHISELED_BRONZE,
										RNBlocks.TARNISHED_CUT_BRONZE_BRICKS,
										RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS,
										RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB,
										RNBlocks.TARNISHED_CUT_BRONZE_PILLAR,
										RNBlocks.TARNISHED_BRONZE_CHAIN,
										RNBlocks.TARNISHED_BRONZE_LANTERN,
										RNBlocks.TARNISHED_BRONZE_CHANDELIER,
										RNBlocks.TARNISHED_BRONZE_LAMP,
										RNBlocks.TARNISHED_BRONZE_BULB,
										RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP,
										RNBlocks.TARNISHED_BRONZE_GRATE,
										RNBlocks.TARNISHED_BRONZE_SPRING,
										RNBlocks.TARNISHED_BRONZE_VENT,
										RNBlocks.TARNISHED_BRONZE_WINDER,
										RNBlocks.TARNISHED_BRONZE_BUTTON,
										RNBlocks.TARNISHED_BRONZE_LASER,
										RNBlocks.TARNISHED_BRONZE_VASE,
										RNBlocks.TARNISHED_BRONZE_STRONGBOX,
										RNBlocks.TARNISHED_BRONZE_GEARBOX
								},
								new ItemLike[]{
										RNBlocks.CRYSTALLIZED_BRONZE_BLOCK,
										RNBlocks.CRYSTALLIZED_CHISELED_BRONZE,
										RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS,
										RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS,
										RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB,
										RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR,
										RNBlocks.CRYSTALLIZED_BRONZE_CHAIN,
										RNBlocks.CRYSTALLIZED_BRONZE_LANTERN,
										RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER,
										RNBlocks.CRYSTALLIZED_BRONZE_LAMP,
										RNBlocks.CRYSTALLIZED_BRONZE_BULB,
										RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP,
										RNBlocks.CRYSTALLIZED_BRONZE_GRATE,
										RNBlocks.CRYSTALLIZED_BRONZE_SPRING,
										RNBlocks.CRYSTALLIZED_BRONZE_VENT,
										RNBlocks.CRYSTALLIZED_BRONZE_WINDER,
										RNBlocks.CRYSTALLIZED_BRONZE_BUTTON,
										RNBlocks.CRYSTALLIZED_BRONZE_LASER,
										RNBlocks.CRYSTALLIZED_BRONZE_VASE,
										RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX,
										RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX
								}
						);
						for (ItemLike[] stage : stages) addItems(output, stage);
						for (ItemLike[] stage : stages) addWaxedVariants(output, stage);
						for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_BOXES) output.accept(RNCreativeTabs.generated(box.get().asItem().getDefaultInstance()));
						for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_BOXES) output.accept(RNCreativeTabs.generated(getWaxed(box)));
					})
					.build()
	);
	@EventBusSubscriber(modid = RubinatedNether.MODID, bus = EventBusSubscriber.Bus.MOD)
	public static class VanillaTabInjector {
		private static final CreativeModeTab.TabVisibility BOTH_TABS =
				CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
		@SubscribeEvent
		public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
			injectOperatorUtilities(event);
			if (RNConfig.tabDisplay == RNConfig.TabDisplay.MODDED_ONLY) return;
			injectIngredients(event);
			injectTools(event);
			injectFood(event);
			injectCombat(event);
			injectNaturalBlocks(event);
			injectBuildingBlocks(event);
			injectColoredBlocks(event);
			injectFunctionalBlocks(event);
			injectRedstoneBlocks(event);
			injectSpawnEggs(event);
		}
		private static void injectOperatorUtilities(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.OP_BLOCKS) return;
			event.accept(RNBlocks.PRIMORDIAL_RUBINATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.accept(RNBlocks.PRIMORDIAL_NULL.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.END_GATEWAY.get().getDefaultInstance(), BOTH_TABS);
		}
		private static void injectIngredients(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.INGREDIENTS) return;
			event.insertAfter(Items.QUARTZ.getDefaultInstance(),
					RNItems.NETHER_MORION.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.RAW_GOLD.getDefaultInstance(),
					RNItems.MOLTEN_RUBY.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.MOLTEN_RUBY.get().getDefaultInstance(),
					RNItems.MOLTEN_RUBY_NUGGET.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.EMERALD.getDefaultInstance(),
					RNItems.RUBY.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.RUBY.get().getDefaultInstance(),
					RNItems.RUBY_SHARD.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.BREEZE_ROD.getDefaultInstance(),
					RNItems.BRONZE_ROD.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_ROD.get().getDefaultInstance(),
					RNItems.WINDING_KEY.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.WINDING_KEY.get().getDefaultInstance(),
					RNItems.COGWHEEL.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.COGWHEEL.get().getDefaultInstance(),
					RNItems.BRONZE_POWDER.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_POWDER.get().getDefaultInstance(),
					RNItems.BRONZE_SCRAP.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_SCRAP.get().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_BLIGHT.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.OMINOUS_TRIAL_KEY.getDefaultInstance(),
					RNItems.RITUAL_OFFERING.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.FLOWER_BANNER_PATTERN.getDefaultInstance(),
					RNItems.COGS_BANNER_PATTERN.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.SLOTH_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.GLUTTONY_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.GREED_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.VAINGLORY_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.WRATH_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.ENVY_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.PRIDE_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.ACEDIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.LUXURIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.INSIDIAE_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.SUPERBIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.TRISTIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.STUDIOSE_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.ARDENTER_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.NIMIS_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.IRA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.INVIDIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.GULA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.IGNAVIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.KENODOXIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
			event.accept(RNItems.PHILARGYRIA_RUNE.get().getDefaultInstance(), BOTH_TABS);
		}
		private static void injectTools(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
			event.insertAfter(Items.POWDER_SNOW_BUCKET.getDefaultInstance(),
					RNItems.MOLTEN_RUBY_BUCKET.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.NETHERITE_HOE.getDefaultInstance(),
					RNItems.BRONZE_DRILL.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_DRILL.get().getDefaultInstance(),
					RNItems.BRONZE_JACKHAMMER.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_JACKHAMMER.get().getDefaultInstance(),
					RNItems.BRONZE_CHAINSAW.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_CHAINSAW.get().getDefaultInstance(),
					RNItems.POCKETWATCH.get().getDefaultInstance(), BOTH_TABS);
			placeChain(event, List.<ItemLike>of(RNItems.MUSIC_BOX), RNItems.POCKETWATCH);
			placeChain(event, List.<ItemLike>of(RNItems.PETRIFIED_BOAT, RNItems.PETRIFIED_CHEST_BOAT),
					Items.BAMBOO_CHEST_RAFT, Items.BAMBOO_RAFT, Items.MANGROVE_CHEST_BOAT);
			event.insertAfter(Items.MUSIC_DISC_PIGSTEP.getDefaultInstance(),
					RNItems.MUSIC_DISC_SHIMMER.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.MUSIC_DISC_SHIMMER.get().getDefaultInstance(),
					RNItems.MUSIC_DISC_SINNER.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.MUSIC_DISC_SINNER.get().getDefaultInstance(),
					RNItems.MUSIC_DISC_SINNER_MUSIC_BOX.get().getDefaultInstance(), BOTH_TABS);
		}
		private static void injectFood(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.FOOD_AND_DRINKS) return;
			event.insertAfter(Items.ENCHANTED_GOLDEN_APPLE.getDefaultInstance(),
					RNItems.POMEGRANATE.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.POMEGRANATE.get().getDefaultInstance(),
					RNItems.RUBINATED_POMEGRANATE.get().getDefaultInstance(), BOTH_TABS);
		}
		private static void injectCombat(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
			event.insertAfter(Items.TURTLE_HELMET.getDefaultInstance(),
					RNItems.RUBY_LENS.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.WIND_CHARGE.getDefaultInstance(),
					RNItems.BRONZE_SHOT.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_SHOT.get().getDefaultInstance(),
					RNItems.CRYSTALLIZED_BRONZE_SHOT.get().getDefaultInstance(), BOTH_TABS);
		}
		private static void injectNaturalBlocks(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.NATURAL_BLOCKS) return;
			event.insertAfter(Items.WITHER_ROSE.getDefaultInstance(),
					RNBlocks.SOUL_MUSCARI.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.ANCIENT_DEBRIS.getDefaultInstance(),
					RNBlocks.MOLTEN_RUBY_ORE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.MOLTEN_RUBY_ORE.get().asItem().getDefaultInstance(),
					RNBlocks.NETHER_RUBY_ORE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.NETHER_RUBY_ORE.get().asItem().getDefaultInstance(),
					RNBlocks.RUBINATED_BLACKSTONE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.CRYING_OBSIDIAN.getDefaultInstance(),
					RNBlocks.BLEEDING_OBSIDIAN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertBefore(Items.ICE.getDefaultInstance(),
					RNItems.POWDER_SNOW.get().getDefaultInstance(), BOTH_TABS);
			event.insertBefore(Items.PACKED_ICE.getDefaultInstance(),
					RNItems.FROSTED_ICE.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.RAW_GOLD_BLOCK.getDefaultInstance(),
					RNBlocks.MOLTEN_RUBY_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.BLUE_ICE.getDefaultInstance(),
					RNBlocks.DRY_ICE.get().asItem().getDefaultInstance(), BOTH_TABS);
			List<ItemLike> netherStones = new java.util.ArrayList<>(List.of(RNBlocks.PUMICE, RNBlocks.CINDER, RNBlocks.SCORICOTTA));
			netherStones.addAll(dyedScoricotta());
			placeChain(event, netherStones, Items.NETHERRACK);
			placeChain(event, List.<ItemLike>of(RNBlocks.SOUL_STARVED_SAND), Items.SOUL_SOIL, Items.SOUL_SAND);
		}
		private static void injectColoredBlocks(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.COLORED_BLOCKS) return;
			event.insertAfter(Items.TINTED_GLASS.getDefaultInstance(),
					RNBlocks.RUBY_GLASS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.RUBY_GLASS.get().asItem().getDefaultInstance(),
					RNBlocks.MOLTEN_RUBY_GLASS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.MOLTEN_RUBY_GLASS.get().asItem().getDefaultInstance(),
					RNBlocks.ORNATE_RUBY_GLASS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.GLASS_PANE.getDefaultInstance(),
					RNBlocks.RUBY_GLASS_PANE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.RUBY_GLASS_PANE.get().asItem().getDefaultInstance(),
					RNBlocks.MOLTEN_RUBY_GLASS_PANE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.MOLTEN_RUBY_GLASS_PANE.get().asItem().getDefaultInstance(),
					RNBlocks.ORNATE_RUBY_GLASS_PANE.get().asItem().getDefaultInstance(), BOTH_TABS);
			placeChain(event, List.<ItemLike>of(RNBlocks.FROSTED_GLASS), RNBlocks.ORNATE_RUBY_GLASS, Items.TINTED_GLASS);
			placeChain(event, stainedFrostedGlass(), Items.PINK_STAINED_GLASS, Items.BLACK_STAINED_GLASS);
		}
		private static void injectFunctionalBlocks(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
			event.insertAfter(Items.BEACON.getDefaultInstance(),
					RNBlocks.BRAZIER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.ENCHANTING_TABLE.getDefaultInstance(),
					RNBlocks.RUBINATION_ALTAR.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.BLAST_FURNACE.getDefaultInstance(),
					RNBlocks.FREEZER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.BARREL.getDefaultInstance(),
					RNBlocks.SHRINE_STONE_COFFER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.SHRINE_STONE_COFFER.get().asItem().getDefaultInstance(),
					RNBlocks.RUBINATED_SHRINE_STONE_COFFER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.CHISELED_BOOKSHELF.getDefaultInstance(),
					RNBlocks.RUNESTONE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.LANTERN.getDefaultInstance(),
					RNBlocks.BRONZE_LANTERN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_LANTERN.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_LANTERN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_LANTERN.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_LANTERN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_LANTERN.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_LANTERN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_LANTERN.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_LANTERN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_LANTERN.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_LANTERN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_LANTERN),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_LANTERN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_LANTERN),
					getWaxed(RNBlocks.CORRODED_BRONZE_LANTERN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_LANTERN),
					getWaxed(RNBlocks.TARNISHED_BRONZE_LANTERN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_LANTERN),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_LANTERN), BOTH_TABS);

			event.insertAfter(Items.SOUL_LANTERN.getDefaultInstance(),
					RNBlocks.BRONZE_CHANDELIER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_CHANDELIER.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_CHANDELIER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_CHANDELIER),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_CHANDELIER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_CHANDELIER),
					getWaxed(RNBlocks.CORRODED_BRONZE_CHANDELIER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_CHANDELIER),
					getWaxed(RNBlocks.TARNISHED_BRONZE_CHANDELIER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_CHANDELIER),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER), BOTH_TABS);

			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER),
					RNBlocks.BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_LAMP),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_LAMP),
					getWaxed(RNBlocks.CORRODED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_LAMP),
					getWaxed(RNBlocks.TARNISHED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_LAMP),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_LAMP), BOTH_TABS);

			event.insertAfter(Items.CHAIN.getDefaultInstance(),
					RNBlocks.BRONZE_CHAIN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_CHAIN.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_CHAIN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_CHAIN.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_CHAIN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_CHAIN.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_CHAIN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_CHAIN.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_CHAIN.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_CHAIN.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_CHAIN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_CHAIN),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_CHAIN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_CHAIN),
					getWaxed(RNBlocks.CORRODED_BRONZE_CHAIN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_CHAIN),
					getWaxed(RNBlocks.TARNISHED_BRONZE_CHAIN), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_CHAIN),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_CHAIN), BOTH_TABS);

			event.insertAfter(Items.WAXED_OXIDIZED_COPPER_BULB.getDefaultInstance(),
					RNBlocks.BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_BULB),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_BULB),
					getWaxed(RNBlocks.CORRODED_BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_BULB),
					getWaxed(RNBlocks.TARNISHED_BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_BULB),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_BULB), BOTH_TABS);

			event.insertAfter(Items.DECORATED_POT.getDefaultInstance(),
					RNBlocks.BRONZE_VASE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_VASE.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_VASE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_VASE.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_VASE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_VASE.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_VASE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_VASE.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_VASE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_VASE.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_VASE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_VASE),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_VASE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_VASE),
					getWaxed(RNBlocks.CORRODED_BRONZE_VASE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_VASE),
					getWaxed(RNBlocks.TARNISHED_BRONZE_VASE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_VASE),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_VASE), BOTH_TABS);
			placeChain(event, List.<ItemLike>of(RNBlocks.PETRIFIED_SIGN_ITEM, RNBlocks.PETRIFIED_HANGING_SIGN_ITEM), Items.WARPED_HANGING_SIGN);
			placeChain(event, List.<ItemLike>of(RNBlocks.SUSPICIOUS_CINDER, RNBlocks.SUSPICIOUS_SHRINE_STONE_RUBBLE), Items.SUSPICIOUS_GRAVEL);
		}
		private static void injectBuildingBlocks(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
			// Quartz, then morion, then checkered
			event.remove(Items.QUARTZ_PILLAR.getDefaultInstance(), BOTH_TABS);
			placeChain(event, quartzBlocks(), Items.QUARTZ_BRICKS);
			placeChain(event, List.<ItemLike>of(Items.QUARTZ_PILLAR), Items.SMOOTH_QUARTZ_SLAB);
			placeChain(event, morionBlocks(), Items.QUARTZ_PILLAR);
			placeChain(event, checkeredBlocks(), RNBlocks.MORION_PILLAR);
			event.insertAfter(Items.NETHERITE_BLOCK.getDefaultInstance(),
					RNBlocks.RUBY_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(Items.GILDED_BLACKSTONE.getDefaultInstance(),
					RNBlocks.RUBINATED_BLACKSTONE.get().asItem().getDefaultInstance(), BOTH_TABS);
			placeChain(event, shrineStoneBlocks(), Items.CRACKED_POLISHED_BLACKSTONE_BRICKS);
			placeChain(event, petrifiedBuildingBlocks(), Items.WARPED_BUTTON, Items.WARPED_PRESSURE_PLATE, Items.WARPED_TRAPDOOR);

			// UNAFFECTED
			event.insertAfter(Items.WAXED_OXIDIZED_COPPER_BULB.getDefaultInstance(),
					RNBlocks.BRONZE_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_BLOCK.get().asItem().getDefaultInstance(),
					RNBlocks.CHISELED_BRONZE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CHISELED_BRONZE.get().asItem().getDefaultInstance(),
					RNBlocks.BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(),
					RNBlocks.CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(),
					RNBlocks.CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(),
					RNBlocks.CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(),
					RNBlocks.BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			// DISCOLORED
			event.insertAfter(RNBlocks.BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_BLOCK.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_CHISELED_BRONZE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_CHISELED_BRONZE.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			// CORRODED
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_BLOCK.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_CHISELED_BRONZE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_CHISELED_BRONZE.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			// TARNISHED
			event.insertAfter(RNBlocks.CORRODED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_BLOCK.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_CHISELED_BRONZE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_CHISELED_BRONZE.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			// CRYSTALLIZED
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_BLOCK.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_BLOCK.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_CHISELED_BRONZE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_CHISELED_BRONZE.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_BULB.get().asItem().getDefaultInstance(), BOTH_TABS);
			// WAXED UNAFFECTED
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_BULB.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_BLOCK), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_BLOCK),
					getWaxed(RNBlocks.CHISELED_BRONZE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CHISELED_BRONZE),
					getWaxed(RNBlocks.BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_GRATE),
					getWaxed(RNBlocks.CUT_BRONZE_BRICKS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CUT_BRONZE_BRICKS),
					getWaxed(RNBlocks.CUT_BRONZE_BRICKS_STAIRS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CUT_BRONZE_BRICKS_STAIRS),
					getWaxed(RNBlocks.CUT_BRONZE_BRICKS_SLAB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CUT_BRONZE_BRICKS_SLAB),
					getWaxed(RNBlocks.CUT_BRONZE_PILLAR), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CUT_BRONZE_PILLAR),
					getWaxed(RNBlocks.BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_LAMP),
					getWaxed(RNBlocks.BRONZE_BULB), BOTH_TABS);
			// WAXED DISCOLORED
			event.insertAfter(getWaxed(RNBlocks.BRONZE_BULB),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_BLOCK), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_BLOCK),
					getWaxed(RNBlocks.DISCOLORED_CHISELED_BRONZE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_CHISELED_BRONZE),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_GRATE),
					getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS),
					getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_STAIRS),
					getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_BRICKS_SLAB),
					getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_CUT_BRONZE_PILLAR),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_LAMP),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_BULB), BOTH_TABS);
			// WAXED CORRODED
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_BULB),
					getWaxed(RNBlocks.CORRODED_BRONZE_BLOCK), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_BLOCK),
					getWaxed(RNBlocks.CORRODED_CHISELED_BRONZE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_CHISELED_BRONZE),
					getWaxed(RNBlocks.CORRODED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_GRATE),
					getWaxed(RNBlocks.CORRODED_CUT_BRONZE_BRICKS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_CUT_BRONZE_BRICKS),
					getWaxed(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_STAIRS),
					getWaxed(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_CUT_BRONZE_BRICKS_SLAB),
					getWaxed(RNBlocks.CORRODED_CUT_BRONZE_PILLAR), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_CUT_BRONZE_PILLAR),
					getWaxed(RNBlocks.CORRODED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_LAMP),
					getWaxed(RNBlocks.CORRODED_BRONZE_BULB), BOTH_TABS);
			// WAXED TARNISHED
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_BULB),
					getWaxed(RNBlocks.TARNISHED_BRONZE_BLOCK), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_BLOCK),
					getWaxed(RNBlocks.TARNISHED_CHISELED_BRONZE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_CHISELED_BRONZE),
					getWaxed(RNBlocks.TARNISHED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_GRATE),
					getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS),
					getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_STAIRS),
					getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_BRICKS_SLAB),
					getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_PILLAR), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_CUT_BRONZE_PILLAR),
					getWaxed(RNBlocks.TARNISHED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_LAMP),
					getWaxed(RNBlocks.TARNISHED_BRONZE_BULB), BOTH_TABS);
			// WAXED CRYSTALLIZED
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_BULB),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_BLOCK), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_BLOCK),
					getWaxed(RNBlocks.CRYSTALLIZED_CHISELED_BRONZE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_CHISELED_BRONZE),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_GRATE),
					getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS),
					getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_STAIRS),
					getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_BRICKS_SLAB),
					getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_CUT_BRONZE_PILLAR),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_LAMP),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_BULB), BOTH_TABS);
		}
		private static void insertAfterFirstAvailable(BuildCreativeModeTabContentsEvent event, ItemStack stack,
																				ItemLike... anchors) {
			for (ItemLike anchor : anchors) {
				try {
					event.insertAfter(anchor.asItem().getDefaultInstance(), stack, BOTH_TABS);
					return;
				} catch (IllegalArgumentException ignored) {
					// anchor is not in this tab; try the next one
				}
			}
			event.accept(stack, BOTH_TABS);
		}
		private static void placeChain(BuildCreativeModeTabContentsEvent event, List<? extends ItemLike> items, ItemLike... anchors) {
			ItemStack previous = null;
			for (ItemLike item : items) {
				ItemStack stack = item.asItem().getDefaultInstance();
				if (previous == null) {
					insertAfterFirstAvailable(event, stack, anchors);
				} else {
					event.insertAfter(previous, stack, BOTH_TABS);
				}
				previous = stack;
			}
		}
		private static void injectRedstoneBlocks(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.REDSTONE_BLOCKS) return;
			// The redstone tab only lists a subset of vanilla buttons, so try a few anchors
			// and fall back to appending instead of crashing the whole tab build.
			insertAfterFirstAvailable(event, RNBlocks.BRONZE_BUTTON.get().asItem().getDefaultInstance(),
					Items.STONE_BUTTON, Items.OAK_BUTTON, Items.POLISHED_BLACKSTONE_BUTTON, Items.LEVER);
			event.insertAfter(RNBlocks.BRONZE_BUTTON.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_BUTTON.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_BUTTON.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_BUTTON.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_BUTTON.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_BUTTON.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_BUTTON.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_BUTTON.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_BUTTON.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_BUTTON), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_BUTTON),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_BUTTON), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_BUTTON),
					getWaxed(RNBlocks.CORRODED_BRONZE_BUTTON), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_BUTTON),
					getWaxed(RNBlocks.TARNISHED_BRONZE_BUTTON), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_BUTTON),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_BUTTON), BOTH_TABS);
			event.insertAfter(Items.WAXED_OXIDIZED_COPPER_BULB.getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_BULB),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_BULB),
					getWaxed(RNBlocks.CORRODED_BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_BULB),
					getWaxed(RNBlocks.TARNISHED_BRONZE_BULB), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_BULB),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_BULB), BOTH_TABS);

			event.insertAfter(Items.REDSTONE_LAMP.getDefaultInstance(),
					RNBlocks.BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_REDSTONE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_REDSTONE_LAMP),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_REDSTONE_LAMP),
					getWaxed(RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_REDSTONE_LAMP),
					getWaxed(RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_REDSTONE_LAMP),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_REDSTONE_LAMP), BOTH_TABS);

			event.insertAfter(Items.REDSTONE_ORE.getDefaultInstance(),
					RNBlocks.BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_GRATE.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_GRATE),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_GRATE),
					getWaxed(RNBlocks.CORRODED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_GRATE),
					getWaxed(RNBlocks.TARNISHED_BRONZE_GRATE), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_GRATE),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_GRATE), BOTH_TABS);

			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_GRATE),
					RNBlocks.BRONZE_SPRING.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_SPRING.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_SPRING.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_SPRING.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_SPRING.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_SPRING.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_SPRING.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_SPRING.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_SPRING.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_SPRING.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_SPRING), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_SPRING),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_SPRING), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_SPRING),
					getWaxed(RNBlocks.CORRODED_BRONZE_SPRING), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_SPRING),
					getWaxed(RNBlocks.TARNISHED_BRONZE_SPRING), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_SPRING),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_SPRING), BOTH_TABS);

			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_GRATE),
					RNBlocks.BRONZE_VENT.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_VENT.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_VENT.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_VENT.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_VENT.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_VENT.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_VENT.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_VENT.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_VENT.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_VENT.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_VENT), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_VENT),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_VENT), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_VENT),
					getWaxed(RNBlocks.CORRODED_BRONZE_VENT), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_VENT),
					getWaxed(RNBlocks.TARNISHED_BRONZE_VENT), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_VENT),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_VENT), BOTH_TABS);

			event.insertAfter(getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_VENT),
					RNBlocks.BRONZE_WINDER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_WINDER.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_WINDER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_WINDER.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_WINDER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_WINDER.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_WINDER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_WINDER.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_WINDER.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_WINDER.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_WINDER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_WINDER),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_WINDER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_WINDER),
					getWaxed(RNBlocks.CORRODED_BRONZE_WINDER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_WINDER),
					getWaxed(RNBlocks.TARNISHED_BRONZE_WINDER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_WINDER),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_WINDER), BOTH_TABS);

			event.insertAfter(Items.OBSERVER.getDefaultInstance(),
					RNBlocks.BRONZE_HEAD.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.BRONZE_HEAD.get().asItem().getDefaultInstance(),
					RNBlocks.DISCOLORED_BRONZE_HEAD.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.DISCOLORED_BRONZE_HEAD.get().asItem().getDefaultInstance(),
					RNBlocks.CORRODED_BRONZE_HEAD.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CORRODED_BRONZE_HEAD.get().asItem().getDefaultInstance(),
					RNBlocks.TARNISHED_BRONZE_HEAD.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.TARNISHED_BRONZE_HEAD.get().asItem().getDefaultInstance(),
					RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get().asItem().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_HEAD), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_HEAD),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_HEAD), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_HEAD),
					getWaxed(RNBlocks.CORRODED_BRONZE_HEAD), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_HEAD),
					getWaxed(RNBlocks.TARNISHED_BRONZE_HEAD), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_HEAD),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_HEAD), BOTH_TABS);
			placeChain(event, List.<ItemLike>of(RNBlocks.BRONZE_LASER, RNBlocks.DISCOLORED_BRONZE_LASER, RNBlocks.CORRODED_BRONZE_LASER,
					RNBlocks.TARNISHED_BRONZE_LASER, RNBlocks.CRYSTALLIZED_BRONZE_LASER), getWaxedItem(RNBlocks.CRYSTALLIZED_BRONZE_HEAD));
			event.insertAfter(RNBlocks.CRYSTALLIZED_BRONZE_LASER.get().asItem().getDefaultInstance(),
					getWaxed(RNBlocks.BRONZE_LASER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.BRONZE_LASER),
					getWaxed(RNBlocks.DISCOLORED_BRONZE_LASER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.DISCOLORED_BRONZE_LASER),
					getWaxed(RNBlocks.CORRODED_BRONZE_LASER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.CORRODED_BRONZE_LASER),
					getWaxed(RNBlocks.TARNISHED_BRONZE_LASER), BOTH_TABS);
			event.insertAfter(getWaxed(RNBlocks.TARNISHED_BRONZE_LASER),
					getWaxed(RNBlocks.CRYSTALLIZED_BRONZE_LASER), BOTH_TABS);
			placeChain(event, List.<ItemLike>of(RNBlocks.REDSTONE_ACCUMULATOR), Items.COMPARATOR, Items.REPEATER);
			placeChain(event, List.<ItemLike>of(RNBlocks.MOONPHASE_DETECTOR), Items.DAYLIGHT_DETECTOR, Items.OBSERVER);
			// Petrified wood redstone set
			placeChain(event, List.<ItemLike>of(RNBlocks.PETRIFIED_BUTTON), Items.WARPED_BUTTON, Items.POLISHED_BLACKSTONE_BUTTON, Items.STONE_BUTTON, Items.LEVER);
			placeChain(event, List.<ItemLike>of(RNBlocks.PETRIFIED_PRESSURE_PLATE), Items.WARPED_PRESSURE_PLATE, Items.POLISHED_BLACKSTONE_PRESSURE_PLATE, Items.STONE_PRESSURE_PLATE);
			placeChain(event, List.<ItemLike>of(RNBlocks.PETRIFIED_DOOR), Items.WARPED_DOOR, Items.IRON_DOOR);
			placeChain(event, List.<ItemLike>of(RNBlocks.PETRIFIED_TRAPDOOR), Items.WARPED_TRAPDOOR, Items.IRON_TRAPDOOR);
			placeChain(event, List.<ItemLike>of(RNBlocks.PETRIFIED_FENCE_GATE), Items.WARPED_FENCE_GATE);
		}
		private static void injectSpawnEggs(BuildCreativeModeTabContentsEvent event) {
			if (event.getTabKey() != CreativeModeTabs.SPAWN_EGGS) return;
			ItemStack previous = Items.TRIAL_SPAWNER.getDefaultInstance();
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_GEARBOXES) {
				ItemStack next = generated(box.get().asItem().getDefaultInstance());
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_GEARBOXES) {
				ItemStack next = generated(getWaxed(box));
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_STRONGBOXES) {
				ItemStack next = generated(box.get().asItem().getDefaultInstance());
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_STRONGBOXES) {
				ItemStack next = generated(getWaxed(box));
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			event.insertAfter(Items.BLAZE_SPAWN_EGG.getDefaultInstance(),
					RNItems.BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.DISCOLORED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.DISCOLORED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.CORRODED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.CORRODED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.TARNISHED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.TARNISHED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.CRYSTALLIZED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.CRYSTALLIZED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.WAXED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.WAXED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.WAXED_DISCOLORED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.WAXED_DISCOLORED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.WAXED_CORRODED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.WAXED_CORRODED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.WAXED_TARNISHED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			event.insertAfter(RNItems.WAXED_TARNISHED_BRONZE_SPAWN_EGG.get().getDefaultInstance(),
					RNItems.WAXED_CRYSTALLIZED_BRONZE_SPAWN_EGG.get().getDefaultInstance(), BOTH_TABS);
			previous = Items.ZOMBIFIED_PIGLIN_SPAWN_EGG.getDefaultInstance();
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_GEARBOXES) {
				ItemStack next = box.get().asItem().getDefaultInstance();
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_GEARBOXES) {
				ItemStack next = getWaxed(box);
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_STRONGBOXES) {
				ItemStack next = box.get().asItem().getDefaultInstance();
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
			for (DeferredBlock<?> box : RNCreativeTabs.GENERATED_STRONGBOXES) {
				ItemStack next = getWaxed(box);
				event.insertAfter(previous, next, BOTH_TABS);
				previous = next;
			}
		}
	}
	private static final DeferredBlock<?>[] GENERATED_STRONGBOXES = {
			RNBlocks.BRONZE_STRONGBOX,
			RNBlocks.DISCOLORED_BRONZE_STRONGBOX,
			RNBlocks.CORRODED_BRONZE_STRONGBOX,
			RNBlocks.TARNISHED_BRONZE_STRONGBOX,
			RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX
	};
	private static final DeferredBlock<?>[] GENERATED_BOXES = {
			RNBlocks.BRONZE_STRONGBOX,
			RNBlocks.BRONZE_GEARBOX,
			RNBlocks.DISCOLORED_BRONZE_STRONGBOX,
			RNBlocks.DISCOLORED_BRONZE_GEARBOX,
			RNBlocks.CORRODED_BRONZE_STRONGBOX,
			RNBlocks.CORRODED_BRONZE_GEARBOX,
			RNBlocks.TARNISHED_BRONZE_STRONGBOX,
			RNBlocks.TARNISHED_BRONZE_GEARBOX,
			RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX,
			RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX
	};
	private static ItemStack generated(ItemStack stack) {
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BronzeStrongboxBlock.NATURAL, true));
		stack.set(DataComponents.RARITY, Rarity.EPIC);
		return stack;
	}
	private static final DeferredBlock<?>[] GENERATED_GEARBOXES = {
			RNBlocks.BRONZE_GEARBOX,
			RNBlocks.DISCOLORED_BRONZE_GEARBOX,
			RNBlocks.CORRODED_BRONZE_GEARBOX,
			RNBlocks.TARNISHED_BRONZE_GEARBOX,
			RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX
	};
	private static ItemLike getWaxedItem(DeferredBlock<?> block) {
		return getWaxed(block).getItem();
	}
	private static ItemStack getWaxed(DeferredBlock<?> block) {
		return BuiltInRegistries.ITEM
				.get(RubinatedNether.id("waxed_" + BuiltInRegistries.BLOCK.getKey(block.get()).getPath()))
				.getDefaultInstance();
	}
	private static final String[] CREATIVE_DYE_ORDER = {
			"white", "light_gray", "gray", "black",
			"brown", "maroon", "rose", "red", "coral", "ginger", "orange", "tan",
			"beige", "yellow", "amber", "olive", "lime", "forest", "green", "verdant",
			"teal", "cyan", "mint", "aqua", "light_blue", "blue", "slate", "navy",
			"indigo", "purple", "magenta", "pink"
	};
	private static List<ItemLike> stainedFrostedGlass() {
		List<ItemLike> glass = new ArrayList<>();
		for (String name : CREATIVE_DYE_ORDER) {
			DyeColor color = DyeColor.byName(name, null);
			if (color == null) continue;
			DeferredBlock<?> block = RNBlocks.STAINED_FROSTED_GLASS.get(color);
			if (block != null) glass.add(block.get());
		}
		return glass;
	}
	private static List<ItemLike> dyedScoricotta() {
		List<ItemLike> scoricotta = new ArrayList<>();
		for (String name : CREATIVE_DYE_ORDER) {
			DyeColor color = DyeColor.byName(name, null);
			if (color == null) continue;
			DeferredBlock<?> block = RNBlocks.DYED_SCORICOTTA.get(color);
			if (block != null) scoricotta.add(block.get());
		}
		return scoricotta;
	}
	private static List<DeferredBlock<? extends net.minecraft.world.level.block.Block>> quartzBlocks() {
		return List.of(
				RNBlocks.QUARTZ_BRICKS_STAIRS,
				RNBlocks.QUARTZ_BRICKS_SLAB,
				RNBlocks.QUARTZ_TILES,
				RNBlocks.QUARTZ_TILES_STAIRS,
				RNBlocks.QUARTZ_TILES_SLAB,
				RNBlocks.QUARTZ_MOSAIC,
				RNBlocks.QUARTZ_MOSAIC_STAIRS,
				RNBlocks.QUARTZ_MOSAIC_SLAB
		);
	}
	private static List<DeferredBlock<? extends net.minecraft.world.level.block.Block>> morionBlocks() {
		return List.of(
				RNBlocks.MORION_BLOCK,
				RNBlocks.MORION_STAIRS,
				RNBlocks.MORION_SLAB,
				RNBlocks.CHISELED_MORION_BLOCK,
				RNBlocks.MORION_BRICKS,
				RNBlocks.MORION_BRICKS_STAIRS,
				RNBlocks.MORION_BRICKS_SLAB,
				RNBlocks.MORION_TILES,
				RNBlocks.MORION_TILES_STAIRS,
				RNBlocks.MORION_TILES_SLAB,
				RNBlocks.MORION_MOSAIC,
				RNBlocks.MORION_MOSAIC_STAIRS,
				RNBlocks.MORION_MOSAIC_SLAB,
				RNBlocks.SMOOTH_MORION,
				RNBlocks.SMOOTH_MORION_STAIRS,
				RNBlocks.SMOOTH_MORION_SLAB,
				RNBlocks.MORION_PILLAR
		);
	}
	private static List<DeferredBlock<? extends net.minecraft.world.level.block.Block>> checkeredBlocks() {
		return List.of(
				RNBlocks.CHECKERED_TILES,
				RNBlocks.CHECKERED_TILES_STAIRS,
				RNBlocks.CHECKERED_TILES_SLAB,
				RNBlocks.CHECKERED_MOSAIC,
				RNBlocks.CHECKERED_MOSAIC_STAIRS,
				RNBlocks.CHECKERED_MOSAIC_SLAB
		);
	}
	private static List<ItemLike> shrineStoneBlocks() {
		return List.<ItemLike>of(
				RNBlocks.SHRINE_STONE, RNBlocks.SHRINE_STONE_STAIRS, RNBlocks.SHRINE_STONE_SLAB, RNBlocks.SHRINE_STONE_WALL,
				RNBlocks.COBBLED_SHRINE_STONE, RNBlocks.COBBLED_SHRINE_STONE_STAIRS, RNBlocks.COBBLED_SHRINE_STONE_SLAB, RNBlocks.COBBLED_SHRINE_STONE_WALL,
				RNBlocks.POLISHED_SHRINE_STONE, RNBlocks.POLISHED_SHRINE_STONE_STAIRS, RNBlocks.POLISHED_SHRINE_STONE_SLAB, RNBlocks.POLISHED_SHRINE_STONE_WALL,
				RNBlocks.SHRINE_STONE_BRICKS, RNBlocks.SHRINE_STONE_BRICKS_STAIRS, RNBlocks.SHRINE_STONE_BRICKS_SLAB, RNBlocks.SHRINE_STONE_BRICKS_WALL,
				RNBlocks.SHRINE_STONE_TILES, RNBlocks.SHRINE_STONE_TILES_STAIRS, RNBlocks.SHRINE_STONE_TILES_SLAB, RNBlocks.SHRINE_STONE_TILES_WALL,
				RNBlocks.SHRINE_STONE_PILLAR, RNBlocks.CHISELED_SHRINE_STONE_BRICKS,
				RNBlocks.RUBINATED_SHRINE_STONE_BRICKS, RNBlocks.RUBINATED_SHRINE_STONE_TILES, RNBlocks.RUBINATED_SHRINE_STONE_PILLAR, RNBlocks.RUBINATED_CHISELED_SHRINE_STONE_BRICKS,
				RNBlocks.SHRINE_STONE_RUBBLE, RNBlocks.SHRINE_STONE_RUBBLE_STAIRS, RNBlocks.SHRINE_STONE_RUBBLE_SLAB, RNBlocks.SHRINE_STONE_RUBBLE_WALL
		);
	}
	private static List<ItemLike> petrifiedBuildingBlocks() {
		return List.<ItemLike>of(
				RNBlocks.PETRIFIED_SNAG, RNBlocks.STRIPPED_PETRIFIED_SNAG, RNBlocks.PETRIFIED_RIND, RNBlocks.STRIPPED_PETRIFIED_RIND, RNBlocks.PETRIFIED_ROOTS, RNBlocks.PETRIFIED_FLAGS,
				RNBlocks.PETRIFIED_STAIRS, RNBlocks.PETRIFIED_SLAB, RNBlocks.PETRIFIED_WALL,
				RNBlocks.PETRIFIED_FENCE, RNBlocks.PETRIFIED_FENCE_GATE, RNBlocks.PETRIFIED_DOOR, RNBlocks.PETRIFIED_TRAPDOOR,
				RNBlocks.PETRIFIED_PRESSURE_PLATE, RNBlocks.PETRIFIED_BUTTON
		);
	}

	private static void addItems(Output output, ItemLike... items) {
		for (var item : items)
			output.accept(item);
	}
	private static void addWaxedVariants(Output output, ItemLike... items) {
		for (var item : items)
			output.accept(BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(item))));
	}
	private static void addWaxableItems(Output output, ItemLike... items) {
		addItems(output, items);
		for (var item : items)
			output.accept(BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(item))));
	}
}