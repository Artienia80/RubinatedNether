package corundum.rubinated_nether.content.world.structures.shrine;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.world.structures.RNStructureProcessorTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;

public class CenterPedestalMatchProcessor extends StructureProcessor {
    public static final MapCodec<CenterPedestalMatchProcessor> CODEC = MapCodec.unit(CenterPedestalMatchProcessor::new);

    private static final int CENTER_X = 20;
    private static final int CENTER_Z = 20;
    private static final int GEARBOX_Y = 4;
    private static final int PEDESTAL_Y = 3;
    private static final int PEDESTAL_RADIUS = 2;
    private static final long SEED_SALT = 0x5DEECE66DL;

    private static final String[] PREFIXES = {"crystallized_", "tarnished_", "tarnished_", "", "", "discolored_", "discolored_", "corroded_", "corroded_"};
    private static final boolean[] BROKEN = {true, true, false, true, false, true, false, true, false};
    private static final float[] CHANCES = {0.05F, 0.065789F, 0.197183F, 0.087719F, 0.269231F, 0.131579F, 0.424242F, 0.263158F};

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, StructureTemplate.StructureBlockInfo blockInfo, StructureTemplate.StructureBlockInfo relativeBlockInfo, StructurePlaceSettings settings) {
        BlockPos local = blockInfo.pos();
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(blockInfo.state().getBlock());
        if (!id.getNamespace().equals(RubinatedNether.MODID)) {
            return relativeBlockInfo;
        }
        String path = id.getPath();

        if (local.getY() == GEARBOX_Y && local.getX() == CENTER_X && local.getZ() == CENTER_Z && path.equals("tarnished_bronze_gearbox")) {
            int variant = roll(pos);
            BlockState swapped = swap(relativeBlockInfo.state(), "bronze_gearbox", variant);
            if (swapped == null) {
                return relativeBlockInfo;
            }
            if (swapped.getBlock().getStateDefinition().getProperty("broken") instanceof BooleanProperty broken) {
                swapped = swapped.setValue(broken, BROKEN[variant]);
            }
            return new StructureTemplate.StructureBlockInfo(relativeBlockInfo.pos(), swapped, relativeBlockInfo.nbt());
        }

        boolean inPedestal = local.getY() == PEDESTAL_Y
                && Math.abs(local.getX() - CENTER_X) <= PEDESTAL_RADIUS
                && Math.abs(local.getZ() - CENTER_Z) <= PEDESTAL_RADIUS;
        if (inPedestal && (path.equals("cut_bronze_pillar") || path.equals("cut_bronze_bricks") || path.equals("bronze_block"))) {
            BlockState swapped = swap(relativeBlockInfo.state(), path, roll(pos));
            if (swapped == null) {
                return relativeBlockInfo;
            }
            return new StructureTemplate.StructureBlockInfo(relativeBlockInfo.pos(), swapped, relativeBlockInfo.nbt());
        }

        return relativeBlockInfo;
    }

    private static int roll(BlockPos pos) {
        RandomSource random = RandomSource.create(Mth.getSeed(pos.getX(), pos.getY(), pos.getZ()) ^ SEED_SALT);
        for (int i = 0; i < CHANCES.length; i++) {
            if (random.nextFloat() < CHANCES[i]) {
                return i;
            }
        }
        return CHANCES.length;
    }

    private static BlockState swap(BlockState source, String base, int variant) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, PREFIXES[variant] + base);
        Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(id);
        if (block.isEmpty()) {
            return null;
        }
        BlockState result = block.get().defaultBlockState();
        for (Property<?> property : result.getProperties()) {
            result = copy(result, source, property);
        }
        return result;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState target, BlockState source, Property<T> property) {
        Property<?> sourceProperty = source.getBlock().getStateDefinition().getProperty(property.getName());
        if (sourceProperty == null) {
            return target;
        }
        return property.getValue(valueName(source, sourceProperty)).map(value -> target.setValue(property, value)).orElse(target);
    }

    private static <U extends Comparable<U>> String valueName(BlockState state, Property<U> property) {
        return property.getName(state.getValue(property));
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return RNStructureProcessorTypes.CENTER_PEDESTAL_MATCH.get();
    }
}
