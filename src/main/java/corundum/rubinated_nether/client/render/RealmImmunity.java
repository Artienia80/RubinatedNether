package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.content.RNTags;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

public final class RealmImmunity {
	private static final Set<Particle> PARTICLES = Collections.newSetFromMap(new WeakHashMap<>());
	private static ParticleEngine wrappedEngine;

	private RealmImmunity() {
	}

	public static boolean isBlockImmune(BlockState state) {
		return state.is(RNTags.Blocks.REALM_IMMUNE);
	}

	public static boolean isEntityImmune(Entity entity) {
		return entity.getType().is(RNTags.EntityTypes.REALM_IMMUNE);
	}

	public static boolean isSoundImmune(SoundInstance sound) {
		if (sound.getSource() == SoundSource.PLAYERS) return true;
		if (sound instanceof corundum.rubinated_nether.client.MusicBoxSoundInstance) return true;
		if (sound instanceof corundum.rubinated_nether.client.RealmAmbienceSoundInstance) return true;
		return BuiltInRegistries.SOUND_EVENT.getHolder(sound.getLocation())
				.map(holder -> holder.is(RNTags.Sounds.REALM_IMMUNE))
				.orElse(false);
	}

	public static boolean isParticleImmune(Particle particle) {
		return PARTICLES.contains(particle);
	}

	@SuppressWarnings("unchecked")
	public static void trackParticles(ParticleEngine engine) {
		if (wrappedEngine == engine) return;
		wrappedEngine = engine;
		for (Map.Entry<ResourceLocation, ParticleProvider<?>> entry : engine.providers.entrySet()) {
			ParticleProvider<?> provider = entry.getValue();
			if (provider instanceof TrackingProvider) continue;
			Optional<Holder.Reference<ParticleType<?>>> holder = BuiltInRegistries.PARTICLE_TYPE.getHolder(entry.getKey());
			if (holder.isEmpty()) continue;
			entry.setValue(new TrackingProvider((ParticleProvider<ParticleOptions>) provider, holder.get()));
		}
	}

	private static final class TrackingProvider implements ParticleProvider<ParticleOptions> {
		private final ParticleProvider<ParticleOptions> delegate;
		private final Holder<ParticleType<?>> type;

		private TrackingProvider(ParticleProvider<ParticleOptions> delegate, Holder<ParticleType<?>> type) {
			this.delegate = delegate;
			this.type = type;
		}

		@Override
		public Particle createParticle(ParticleOptions options, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
			Particle particle = this.delegate.createParticle(options, level, x, y, z, dx, dy, dz);
			if (particle != null && this.type.is(RNTags.Particles.REALM_IMMUNE)) {
				PARTICLES.add(particle);
			}
			return particle;
		}
	}
}
