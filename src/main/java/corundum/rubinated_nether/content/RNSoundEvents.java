package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;


public class RNSoundEvents {
	public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(
		BuiltInRegistries.SOUND_EVENT, 
		RubinatedNether.MODID
	);

	public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_SHIMMER = SOUNDS.register(
		"shimmer", 
		() -> SoundEvent.createVariableRangeEvent(
			ResourceLocation.fromNamespaceAndPath(
				RubinatedNether.MODID, 
				"shimmer"
			)
		)
	);

	public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_SINNER = SOUNDS.register(
			"sinner",
			() -> SoundEvent.createVariableRangeEvent(
					ResourceLocation.fromNamespaceAndPath(
							RubinatedNether.MODID,
							"sinner"
					)
			)
	);

	public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_SINNER_MUSIC_BOX = SOUNDS.register(
			"sinner_music_box",
			() -> SoundEvent.createVariableRangeEvent(
					ResourceLocation.fromNamespaceAndPath(
							RubinatedNether.MODID,
							"sinner_music_box"
					)
			)
	);

	public static final DeferredHolder<SoundEvent, SoundEvent> HEAD_TICK = SOUNDS.register(
			"head_tick",
			() -> SoundEvent.createVariableRangeEvent(
					ResourceLocation.fromNamespaceAndPath(
							RubinatedNether.MODID,
							"head_tick"
					)
			)
	);

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_AMBIENT = register("bronze_ambient");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_HURT = register("bronze_hurt");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_DEATH = register("bronze_death");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_DEATH_WEATHERED = register("bronze_death_weathered");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_DEATH_OXIDIZED = register("bronze_death_oxidized");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_BURROW = register("bronze_burrow");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_TUNNEL = register("bronze_tunnel");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_BURROW_UP = register("bronze_burrow_up");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_RAM_CHARGE = register("bronze_ram_charge");

	public static final DeferredHolder<SoundEvent, SoundEvent> BRONZE_RAM_LAUNCH = register("bronze_ram_launch");

	public static final DeferredHolder<SoundEvent, SoundEvent> REALM_NORMAL = register("realm_normal");

	public static final DeferredHolder<SoundEvent, SoundEvent> REALM_NULL_DISTORTED = register("realm_null_distorted");

	public static final DeferredHolder<SoundEvent, SoundEvent> REALM_LEY = register("realm_ley");

	public static final DeferredHolder<SoundEvent, SoundEvent> REALM_AMBIENCE = register("realm_ambience");

	public static final DeferredHolder<SoundEvent, SoundEvent> ENTER_SMALL = register("enter_small");

	public static final DeferredHolder<SoundEvent, SoundEvent> EXIT_SMALL = register("exit_small");

	public static final DeferredHolder<SoundEvent, SoundEvent> ENTER_GRAND = register("enter_grand");

	public static final DeferredHolder<SoundEvent, SoundEvent> EXIT_GRAND = register("exit_grand");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
		return SOUNDS.register(
				name,
				() -> SoundEvent.createVariableRangeEvent(
						ResourceLocation.fromNamespaceAndPath(
								RubinatedNether.MODID,
								name
						)
				)
		);
	}
}
