package corundum.rubinated_nether.data.tags;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.content.RNTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class RNParticleTags extends TagsProvider<ParticleType<?>> {
	public RNParticleTags(
			PackOutput output,
			CompletableFuture<HolderLookup.Provider> lookupProvider,
			ExistingFileHelper existingFileHelper
	) {
		super(output, Registries.PARTICLE_TYPE, lookupProvider, RubinatedNether.MODID, existingFileHelper);
	}

	@Override
	protected void addTags(HolderLookup.Provider provider) {
		this.tag(RNTags.Particles.REALM_IMMUNE).add(
				BuiltInRegistries.PARTICLE_TYPE.getResourceKey(RNParticleTypes.RUBY_AURA.get()).orElseThrow(),
				BuiltInRegistries.PARTICLE_TYPE.getResourceKey(RNParticleTypes.RUBY_SPIRIT.get()).orElseThrow(),
				BuiltInRegistries.PARTICLE_TYPE.getResourceKey(RNParticleTypes.RUBINOUS_OMEN_SPIRIT.get()).orElseThrow(),
				BuiltInRegistries.PARTICLE_TYPE.getResourceKey(RNParticleTypes.RUBINATE.get()).orElseThrow(),
				BuiltInRegistries.PARTICLE_TYPE.getResourceKey(RNParticleTypes.RUBIN_GLYPH.get()).orElseThrow(),
				BuiltInRegistries.PARTICLE_TYPE.getResourceKey(RNParticleTypes.BRONZE_SCRAPE.get()).orElseThrow()
		);
	}
}
