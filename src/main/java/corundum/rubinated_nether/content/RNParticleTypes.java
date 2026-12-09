package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class RNParticleTypes {
	public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(
		BuiltInRegistries.PARTICLE_TYPE,
		RubinatedNether.MODID
	);

	public static final Supplier<SimpleParticleType> RUBY_AURA = PARTICLES.register(
		"ruby_aura",
		() -> new SimpleParticleType(true)
	);

	public static final Supplier<SimpleParticleType> RUBY_SPIRIT = PARTICLES.register(
			"ruby_spirit",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> RUBINOUS_OMEN_SPIRIT = PARTICLES.register(
			"rubinous_omen_spirit",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> RUBINATE = PARTICLES.register(
			"rubinate",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> RUBIN_GLYPH = PARTICLES.register(
			"rubin_glyph",
			() -> new SimpleParticleType(true)
	);

	public static final Supplier<SimpleParticleType> FOOTPRINT = PARTICLES.register(
			"footprint",
			() -> new SimpleParticleType(true)
	);

	public static final Supplier<SimpleParticleType> BRONZE_SCRAPE = PARTICLES.register(
			"bronze_scrape", () -> new SimpleParticleType(true));

	public static final Supplier<SimpleParticleType> BLOOD_DRIP = PARTICLES.register(
			"blood_drip",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> STEAM = PARTICLES.register(
			"steam",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> STEAM_HOT = PARTICLES.register(
			"steam_hot",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> STEAM_COLD = PARTICLES.register(
			"steam_cold",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> STEAM_HOT_HIGH = PARTICLES.register(
			"steam_hot_high",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> STEAM_COLD_HIGH = PARTICLES.register(
			"steam_cold_high",
			() -> new SimpleParticleType(false)
	);

	public static final Supplier<SimpleParticleType> STEAM_CRYSTALLIZED = PARTICLES.register(
			"steam_crystallized",
			() -> new SimpleParticleType(false)
	);

}
