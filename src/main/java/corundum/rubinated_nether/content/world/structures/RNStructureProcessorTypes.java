package corundum.rubinated_nether.content.world.structures;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.world.structures.shrine.CenterPedestalMatchProcessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class RNStructureProcessorTypes {
    public static final DeferredRegister<StructureProcessorType<?>> STRUCTURE_PROCESSOR_TYPES = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, RubinatedNether.MODID);

    public static final DeferredHolder<StructureProcessorType<?>, StructureProcessorType<CenterPedestalMatchProcessor>> CENTER_PEDESTAL_MATCH = STRUCTURE_PROCESSOR_TYPES.register("center_pedestal_match", () -> () -> CenterPedestalMatchProcessor.CODEC);
}
