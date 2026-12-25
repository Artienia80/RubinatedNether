package corundum.rubinated_nether.data.tags;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class RNSoundTags extends TagsProvider<SoundEvent> {
	public RNSoundTags(
			PackOutput output,
			CompletableFuture<HolderLookup.Provider> lookupProvider,
			ExistingFileHelper existingFileHelper
	) {
		super(output, Registries.SOUND_EVENT, lookupProvider, RubinatedNether.MODID, existingFileHelper);
	}

	@Override
	protected void addTags(HolderLookup.Provider provider) {
		this.tag(RNTags.Sounds.REALM_IMMUNE).add(
				ResourceKey.create(Registries.SOUND_EVENT, ResourceLocation.withDefaultNamespace("block.amethyst_block.resonate")),
				ResourceKey.create(Registries.SOUND_EVENT, ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_normal")),
				ResourceKey.create(Registries.SOUND_EVENT, ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_null_distorted")),
				ResourceKey.create(Registries.SOUND_EVENT, ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_ley")),
				ResourceKey.create(Registries.SOUND_EVENT, ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_ambience"))
		);
	}
}
