package corundum.rubinated_nether.data.registries;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.*;
import corundum.rubinated_nether.content.world.cinder.RNFeatures;
import corundum.rubinated_nether.content.world.sinkhole.PumiceSinkholeConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;

public class RNConfiguredFeatures {
	public static final ResourceKey<ConfiguredFeature<?, ?>> MOLTEN_RUBY_ORE = createKey("molten_ruby_ore");
	public static final ResourceKey<ConfiguredFeature<?, ?>> CINDER_OVERHANG = createKey("cinder_overhang");
	public static final ResourceKey<ConfiguredFeature<?, ?>> CINDER_BRIDGE = createKey("cinder_bridge");
	public static final ResourceKey<ConfiguredFeature<?, ?>> PUMICE_CHASM = createKey("pumice_chasm");
	public static final ResourceKey<ConfiguredFeature<?, ?>> PUMICE_SINKHOLE = createKey("pumice_sinkhole");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SOUL_MUSCARI_PATCH = createKey("soul_muscari_patch");

	public static ResourceKey<ConfiguredFeature<?, ?>> createKey(String name) {
		return ResourceKey.create(
				Registries.CONFIGURED_FEATURE,
				ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, name)
		);
	}

	public static void bootstap(BootstrapContext<ConfiguredFeature<?, ?>> context) {
		context.register(
				MOLTEN_RUBY_ORE,
				new ConfiguredFeature<>(
						Feature.ORE,
						new OreConfiguration(
								new BlockMatchTest(Blocks.MAGMA_BLOCK),
								RNBlocks.MOLTEN_RUBY_ORE.get().defaultBlockState(),
								5
						)
				)
		);

		context.register(
				SOUL_MUSCARI_PATCH,
				new ConfiguredFeature<>(
						Feature.RANDOM_PATCH,
						new RandomPatchConfiguration(
								32, 4, 3,
								PlacementUtils.filtered(
										Feature.SIMPLE_BLOCK,
										new SimpleBlockConfiguration(BlockStateProvider.simple(RNBlocks.SOUL_MUSCARI.get())),
										BlockPredicate.allOf(
												BlockPredicate.ONLY_IN_AIR_PREDICATE,
												BlockPredicate.matchesTag(new Vec3i(0, -1, 0), RNTags.Blocks.SOUL_MUSCARI_PLANTABLE)
										)
								)
						)
				)
		);

		context.register(CINDER_OVERHANG, new ConfiguredFeature<>(RNFeatures.CINDER_OVERHANG.get(), NoneFeatureConfiguration.INSTANCE));
		context.register(CINDER_BRIDGE, new ConfiguredFeature<>(RNFeatures.CINDER_BRIDGE.get(), NoneFeatureConfiguration.INSTANCE));
		context.register(PUMICE_CHASM, new ConfiguredFeature<>(RNFeatures.PUMICE_CHASM.get(), NoneFeatureConfiguration.INSTANCE));
		context.register(PUMICE_SINKHOLE, new ConfiguredFeature<>(RNFeatures.PUMICE_SINKHOLE.get(), PumiceSinkholeConfiguration.defaults()));
	}
}