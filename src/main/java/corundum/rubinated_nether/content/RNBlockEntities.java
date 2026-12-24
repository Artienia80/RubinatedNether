package corundum.rubinated_nether.content;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.ChandelierBlock;
import corundum.rubinated_nether.content.blocks.TarnishingBronzeVentBlock;
import corundum.rubinated_nether.content.blocks.entities.BrazierBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.BronzeLaserBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.BronzeStrongboxBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.BronzeWinderBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.CofferBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.BronzeHeadBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.FreezerBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.PetrifiedRootsBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.VaseBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.WaystoneBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.gearbox.GearboxBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.PrimordialRubinateBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.NullAbsenceBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RubinateEssenceBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RubinatedCofferBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RunestoneBlockEntity;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class RNBlockEntities {
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			RubinatedNether.MODID
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FreezerBlockEntity>> FREEZER = BLOCK_ENTITY_TYPES.register(
			"freezer",
			() -> BlockEntityType.Builder.of(
					FreezerBlockEntity::new,
					RNBlocks.FREEZER.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "freezer")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PrimordialRubinateBlockEntity>> PRIMORDIAL_RUBINATE = BLOCK_ENTITY_TYPES.register(
			"primordial_rubinate",
			() -> BlockEntityType.Builder.of(
					PrimordialRubinateBlockEntity::new,
					RNBlocks.PRIMORDIAL_RUBINATE.get(),
					RNBlocks.PRIMORDIAL_NULL.get()
			).build(
					Util.fetchChoiceType(References.BLOCK_ENTITY, "primordial_rubinate")
			)
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrazierBlockEntity>> BRAZIER = BLOCK_ENTITY_TYPES.register(
			"brazier",
			() -> BlockEntityType.Builder.of(
					BrazierBlockEntity::new,
					RNBlocks.BRAZIER.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "brazier")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BronzeLaserBlockEntity>> BRONZE_LASER =
			BLOCK_ENTITY_TYPES.register(
					"bronze_laser",
					() -> BlockEntityType.Builder.of(
							BronzeLaserBlockEntity::new,
							RNBlocks.BRONZE_LASER.get(),
							RNBlocks.DISCOLORED_BRONZE_LASER.get(),
							RNBlocks.CORRODED_BRONZE_LASER.get(),
							RNBlocks.TARNISHED_BRONZE_LASER.get(),
							RNBlocks.CRYSTALLIZED_BRONZE_LASER.get()
					).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_laser")
            )
			);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BronzeWinderBlockEntity>> BRONZE_WINDER =
			BLOCK_ENTITY_TYPES.register(
					"bronze_winder",
					() -> BlockEntityType.Builder.of(
							BronzeWinderBlockEntity::new,
							RNBlocks.BRONZE_WINDER.get(),
							RNBlocks.DISCOLORED_BRONZE_WINDER.get(),
							RNBlocks.CORRODED_BRONZE_WINDER.get(),
							RNBlocks.TARNISHED_BRONZE_WINDER.get(),
							RNBlocks.CRYSTALLIZED_BRONZE_WINDER.get()
					).build(
							Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_winder")
					)
			);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BronzeHeadBlockEntity>> BRONZE_HEAD =
			BLOCK_ENTITY_TYPES.register(
					"bronze_head",
					() -> BlockEntityType.Builder.of(
							BronzeHeadBlockEntity::new,
							RNBlocks.BRONZE_HEAD.get(),
							RNBlocks.DISCOLORED_BRONZE_HEAD.get(),
							RNBlocks.CORRODED_BRONZE_HEAD.get(),
							RNBlocks.TARNISHED_BRONZE_HEAD.get(),
							RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get()
					).build(
							Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_head")
					)
			);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RunestoneBlockEntity>> RUNESTONE = BLOCK_ENTITY_TYPES.register(
			"runestone",
			() -> BlockEntityType.Builder.of(
					RunestoneBlockEntity::new,
					RNBlocks.RUNESTONE.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "runestone")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PetrifiedRootsBlockEntity>> PETRIFIED_ROOTS = BLOCK_ENTITY_TYPES.register(
			"petrified_roots",
			() -> BlockEntityType.Builder.of(
					PetrifiedRootsBlockEntity::new,
					RNBlocks.PETRIFIED_ROOTS.get()
			).build(
					Util.fetchChoiceType(References.BLOCK_ENTITY, "petrified_roots")
			)
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaystoneBlockEntity>> WAYSTONE = BLOCK_ENTITY_TYPES.register(
			"waystone",
			() -> BlockEntityType.Builder.of(
					WaystoneBlockEntity::new,
					RNBlocks.WAYSTONE.get()
			).build(
					Util.fetchChoiceType(References.BLOCK_ENTITY, "waystone")
			)
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RubinationAltarBlockEntity>> RUBINATION_ALTAR = BLOCK_ENTITY_TYPES.register(
			"rubination_altar",
			() -> BlockEntityType.Builder.of(
					RubinationAltarBlockEntity::new,
					RNBlocks.RUBINATION_ALTAR.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "rubination_altar")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RubinateEssenceBlockEntity>> RUBINATE_ESSENCE = BLOCK_ENTITY_TYPES.register(
			"rubinate_essence",
			() -> BlockEntityType.Builder.of(
					RubinateEssenceBlockEntity::new,
					RNBlocks.RUBINATE_ESSENCE.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "rubinate_essence")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NullAbsenceBlockEntity>> NULL_ABSENCE = BLOCK_ENTITY_TYPES.register(
			"null_absence",
			() -> BlockEntityType.Builder.of(
					NullAbsenceBlockEntity::new,
					RNBlocks.NULL_ABSENCE.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "null_absence")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CofferBlockEntity>> COFFER = BLOCK_ENTITY_TYPES.register(
			"coffer",
			() -> BlockEntityType.Builder.of(
					CofferBlockEntity::new,
					RNBlocks.SHRINE_STONE_COFFER.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "coffer")
            )
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BronzeStrongboxBlockEntity>> BRONZE_STRONGBOX = BLOCK_ENTITY_TYPES.register(
			"bronze_strongbox",
			() -> BlockEntityType.Builder.of(
					BronzeStrongboxBlockEntity::new,
					RNBlocks.BRONZE_STRONGBOX.get(),
					RNBlocks.DISCOLORED_BRONZE_STRONGBOX.get(),
					RNBlocks.CORRODED_BRONZE_STRONGBOX.get(),
					RNBlocks.TARNISHED_BRONZE_STRONGBOX.get(),
					RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX.get()
			).build(
					Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_strongbox")
			)
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RubinatedCofferBlockEntity>> RUBINATED_COFFER = BLOCK_ENTITY_TYPES.register(
			"rubinated_coffer",
			() -> BlockEntityType.Builder.of(
					RubinatedCofferBlockEntity::new,
					RNBlocks.RUBINATED_SHRINE_STONE_COFFER.get()
			).build(
					Util.fetchChoiceType(References.BLOCK_ENTITY, "rubinated_coffer")
			)
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChandelierBlock.ChandelierBlockEntity>> CHANDELIER = BLOCK_ENTITY_TYPES.register(
			"chandelier",
			() -> BlockEntityType.Builder.of(
					ChandelierBlock.ChandelierBlockEntity::new,
					RNBlocks.BRONZE_CHANDELIER.get(),
					RNBlocks.DISCOLORED_BRONZE_CHANDELIER.get(),
					RNBlocks.CORRODED_BRONZE_CHANDELIER.get(),
					RNBlocks.TARNISHED_BRONZE_CHANDELIER.get(),
					RNBlocks.CRYSTALLIZED_BRONZE_CHANDELIER.get()
			).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "chandelier")
            )
	);

    // The gearbox block entity used to be registered as "gearbox"; keep old saves loading.
    static {
        BLOCK_ENTITY_TYPES.addAlias(RubinatedNether.id("gearbox"), RubinatedNether.id("bronze_gearbox"));
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GearboxBlockEntity>> BRONZE_GEARBOX = BLOCK_ENTITY_TYPES.register(
            "bronze_gearbox",
            () -> BlockEntityType.Builder.of(
                    GearboxBlockEntity::new,
                    RNBlocks.BRONZE_GEARBOX.get(),
                    RNBlocks.DISCOLORED_BRONZE_GEARBOX.get(),
                    RNBlocks.CORRODED_BRONZE_GEARBOX.get(),
                    RNBlocks.TARNISHED_BRONZE_GEARBOX.get(),
                    RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX.get()
            ).build(
                    Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_gearbox")
            )
    );

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VaseBlockEntity>> BRONZE_VASE =
			BLOCK_ENTITY_TYPES.register(
					"bronze_vase",
					() -> BlockEntityType.Builder.of(
							VaseBlockEntity::new,
							RNBlocks.BRONZE_VASE.get(),
							RNBlocks.DISCOLORED_BRONZE_VASE.get(),
							RNBlocks.CORRODED_BRONZE_VASE.get(),
							RNBlocks.TARNISHED_BRONZE_VASE.get(),
							RNBlocks.CRYSTALLIZED_BRONZE_VASE.get()
					).build(
							Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_vase")
					)
			);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TarnishingBronzeVentBlock.VentBlockEntity>> BRONZE_VENT =
			BLOCK_ENTITY_TYPES.register(
					"bronze_vent",
					() -> BlockEntityType.Builder.of(
							TarnishingBronzeVentBlock.VentBlockEntity::new,
							RNBlocks.BRONZE_VENT.get(),
							RNBlocks.DISCOLORED_BRONZE_VENT.get(),
							RNBlocks.CORRODED_BRONZE_VENT.get(),
							RNBlocks.TARNISHED_BRONZE_VENT.get(),
							RNBlocks.CRYSTALLIZED_BRONZE_VENT.get()
					).build(
							Util.fetchChoiceType(References.BLOCK_ENTITY, "bronze_vent")
					)
			);
}