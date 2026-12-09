package corundum.rubinated_nether.content;

import com.mojang.serialization.Codec;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.items.MechanicalFuelData;
import corundum.rubinated_nether.content.items.MusicBoxData;
import corundum.rubinated_nether.content.items.PocketwatchData;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.trim.VaseEngraving;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RNDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, RubinatedNether.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> WAYSTONE_ICON = DATA_COMPONENTS.register("waystone_icon",
            () -> DataComponentType.<Item>builder()
                    .persistent(BuiltInRegistries.ITEM.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.ITEM))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BLOCKS_BROKEN = DATA_COMPONENTS.register("blocks_broken",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HYPERRUBINATED = DATA_COMPONENTS.register("hyperrubinated",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHAINSAW_WINDUP = DATA_COMPONENTS.register("chainsaw_windup",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> LAST_TICK = DATA_COMPONENTS.register("last_tick",
            () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Rubination>> RUNE_CARVING = DATA_COMPONENTS.register("rune_carving",
            () -> DataComponentType.<Rubination>builder()
                    .persistent(Rubination.CODEC)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.map(Rubination::byNameOrEmpty, Rubination::getSerializedName))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> STRONGBOX_PASSWORD = DATA_COMPONENTS.register("strongbox_password",
            () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<VaseEngraving>> VASE_ENGRAVING = DATA_COMPONENTS.register("vase_engraving",
            () -> DataComponentType.<VaseEngraving>builder()
                    .persistent(VaseEngraving.CODEC)
                    .networkSynchronized(VaseEngraving.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PocketwatchData>> POCKETWATCH_DATA = DATA_COMPONENTS.register("pocketwatch_data",
            () -> DataComponentType.<PocketwatchData>builder()
                    .persistent(PocketwatchData.CODEC)
                    .networkSynchronized(PocketwatchData.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SextantData>> SEXTANT_DATA = DATA_COMPONENTS.register("sextant_data",
            () -> DataComponentType.<SextantData>builder()
                    .persistent(SextantData.CODEC)
                    .networkSynchronized(SextantData.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MusicBoxData>> MUSIC_BOX_DATA = DATA_COMPONENTS.register("music_box_data",
            () -> DataComponentType.<MusicBoxData>builder()
                    .persistent(MusicBoxData.CODEC)
                    .networkSynchronized(MusicBoxData.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MechanicalFuelData>> MECHANICAL_FUEL = DATA_COMPONENTS.register("mechanical_fuel",
            () -> DataComponentType.<MechanicalFuelData>builder()
                    .persistent(MechanicalFuelData.CODEC)
                    .networkSynchronized(MechanicalFuelData.STREAM_CODEC)
                    .build());

    /** Level of each levelled module on a tool (module id -> level). Missing entry = level 1. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<ResourceLocation, Integer>>> MODULE_LEVELS = DATA_COMPONENTS.register("module_levels",
            () -> DataComponentType.<Map<ResourceLocation, Integer>>builder()
                    .persistent(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT))
                    .networkSynchronized(ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<ResourceLocation>>> TOOL_MODULES = DATA_COMPONENTS.register("tool_modules",
            () -> DataComponentType.<List<ResourceLocation>>builder()
                    .persistent(ResourceLocation.CODEC.listOf())
                    .networkSynchronized(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .build());
}
