package corundum.rubinated_nether.content.world.structures.shrine;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.BronzeVaseBlock;
import corundum.rubinated_nether.content.blocks.entities.VaseBlockEntity;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.trim.VaseEngraving;
import corundum.rubinated_nether.content.trim.VaseEngravingMaterial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class ShrineVariant {
    private static final String[] PREFIXES = {"", "discolored_", "corroded_", "tarnished_", ""};
    private static final int[] WEIGHTS = {19, 19, 19, 19, 4};
    private static final int UNWAXED_VARIANT = 4;
    private static final String[] KNOWN_PREFIXES = {"discolored_", "corroded_", "tarnished_", "crystallized_"};
    private static final Set<String> DECORATIVE = Set.of(
            "bronze_block",
            "cut_bronze_bricks",
            "cut_bronze_bricks_slab",
            "cut_bronze_bricks_stairs",
            "cut_bronze_pillar",
            "chiseled_bronze",
            "bronze_chain",
            "bronze_chandelier",
            "bronze_grate",
            "bronze_lamp",
            "bronze_lantern",
            "bronze_vase",
            "bronze_redstone_lamp"
    );
    private static final String ENTRANCE_BULB = "bronze_bulb";
    private static final String BRAZIER_LASER = "bronze_laser";
    private static final String SIDE_VENT = "bronze_vent";
    private static final long SEED_SALT = 0x2545F4914F6CDD1DL;
    private static final int LARGE_ROOM_SIZE = 41;
    private static final int LARGE_ROOM_HEIGHT = 22;
    private static final int BRAZIER_ROOM_SIZE = 21;
    private static final int BRAZIER_ROOM_HEIGHT = 15;
    private static final int PEDESTAL_LAYER = 3;
    private static final int PEDESTAL_RADIUS = 2;

    private ShrineVariant() {
    }

    public static void apply(WorldGenLevel level, BoundingBox chunkBox, List<StructurePiece> pieces) {
        if (pieces.isEmpty()) {
            return;
        }

        BoundingBox entrance = pieces.get(0).getBoundingBox();
        RandomSource random = RandomSource.create(Mth.getSeed(entrance.minX(), entrance.minY(), entrance.minZ()) ^ SEED_SALT);
        int variant = pick(random);
        if (variant != 0) {
            recolor(level, chunkBox, pieces, entrance, variant);
        }
        engraveVases(level, chunkBox, pieces);
    }

    private static void recolor(WorldGenLevel level, BoundingBox chunkBox, List<StructurePiece> pieces, BoundingBox entrance, int variant) {
        String prefix = PREFIXES[variant];
        boolean unwaxed = variant == UNWAXED_VARIANT;

        List<BoundingBox> excluded = new ArrayList<>();
        for (StructurePiece piece : pieces) {
            BoundingBox box = piece.getBoundingBox();
            if (isPedestal(box)) {
                excluded.add(box);
            } else if (isLargeRoom(box)) {
                int centerX = (box.minX() + box.maxX()) / 2;
                int centerZ = (box.minZ() + box.maxZ()) / 2;
                excluded.add(new BoundingBox(
                        centerX - PEDESTAL_RADIUS, box.minY() + PEDESTAL_LAYER, centerZ - PEDESTAL_RADIUS,
                        centerX + PEDESTAL_RADIUS, box.minY() + PEDESTAL_LAYER + 1, centerZ + PEDESTAL_RADIUS
                ));
            }
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (StructurePiece piece : pieces) {
            BoundingBox box = piece.getBoundingBox();
            if (isPedestal(box)) {
                continue;
            }
            boolean isEntrance = box.equals(entrance);
            boolean isBrazier = isBrazierRoom(box);
            boolean isLarge = isLargeRoom(box);
            int minX = Math.max(box.minX(), chunkBox.minX());
            int maxX = Math.min(box.maxX(), chunkBox.maxX());
            int minY = Math.max(box.minY(), chunkBox.minY());
            int maxY = Math.min(box.maxY(), chunkBox.maxY());
            int minZ = Math.max(box.minZ(), chunkBox.minZ());
            int maxZ = Math.min(box.maxZ(), chunkBox.maxZ());
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        cursor.set(x, y, z);
                        BlockState state = level.getBlockState(cursor);
                        if (state.isAir() || isExcluded(excluded, x, y, z)) {
                            continue;
                        }
                        BlockState swapped = swapped(state, prefix, unwaxed, isEntrance, isBrazier, isLarge);
                        if (swapped != null) {
                            replace(level, cursor, swapped);
                        }
                    }
                }
            }
        }
    }

    private static void replace(WorldGenLevel level, BlockPos pos, BlockState state) {
        CompoundTag saved = level.getBlockEntity(pos) instanceof VaseBlockEntity vase
                ? vase.saveWithoutMetadata(level.registryAccess())
                : null;
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        if (saved != null && level.getBlockEntity(pos) instanceof VaseBlockEntity vase) {
            vase.loadWithComponents(saved, level.registryAccess());
            vase.setChanged();
        }
    }

    private static void engraveVases(WorldGenLevel level, BoundingBox chunkBox, List<StructurePiece> pieces) {
        List<Rubination> patterns = Rubination.carvableValues();
        for (StructurePiece piece : pieces) {
            BoundingBox box = piece.getBoundingBox();
            if (!box.intersects(chunkBox)) {
                continue;
            }
            for (BlockPos pos : BlockPos.betweenClosed(
                    Math.max(box.minX(), chunkBox.minX()), Math.max(box.minY(), chunkBox.minY()), Math.max(box.minZ(), chunkBox.minZ()),
                    Math.min(box.maxX(), chunkBox.maxX()), Math.min(box.maxY(), chunkBox.maxY()), Math.min(box.maxZ(), chunkBox.maxZ())
            )) {
                BlockState state = level.getBlockState(pos);
                if (!(state.getBlock() instanceof BronzeVaseBlock) || state.getValue(BronzeVaseBlock.HALF) != DoubleBlockHalf.LOWER) {
                    continue;
                }
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity instanceof VaseBlockEntity vase) {
                    RandomSource random = RandomSource.create(Mth.getSeed(pos.getX(), pos.getY(), pos.getZ()) ^ level.getSeed());
                    vase.setEngraving(new VaseEngraving(
                            patterns.get(random.nextInt(patterns.size())),
                            new VaseEngravingMaterial("ruby")
                    ));
                }
            }
        }
    }

    private static int pick(RandomSource random) {
        int total = 0;
        for (int weight : WEIGHTS) {
            total += weight;
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < WEIGHTS.length; i++) {
            if (roll < WEIGHTS[i]) {
                return i;
            }
            roll -= WEIGHTS[i];
        }
        return 0;
    }

    private static boolean isPedestal(BoundingBox box) {
        int width = box.getXSpan();
        return box.getYSpan() == 2 && width == box.getZSpan() && (width == 5 || width == 3);
    }

    private static boolean isLargeRoom(BoundingBox box) {
        return box.getXSpan() == LARGE_ROOM_SIZE && box.getZSpan() == LARGE_ROOM_SIZE && box.getYSpan() == LARGE_ROOM_HEIGHT;
    }

    private static boolean isBrazierRoom(BoundingBox box) {
        return box.getXSpan() == BRAZIER_ROOM_SIZE && box.getZSpan() == BRAZIER_ROOM_SIZE && box.getYSpan() == BRAZIER_ROOM_HEIGHT;
    }

    private static boolean isUnpoweredSideVent(BlockState state) {
        Property<?> powered = state.getBlock().getStateDefinition().getProperty("powered");
        Property<?> facing = state.getBlock().getStateDefinition().getProperty("facing");
        if (!(powered instanceof BooleanProperty flag) || facing == null || state.getValue(flag)) {
            return false;
        }
        String direction = valueName(state, facing);
        return direction.equals("north") || direction.equals("south") || direction.equals("east") || direction.equals("west");
    }

    private static boolean isExcluded(List<BoundingBox> excluded, int x, int y, int z) {
        for (BoundingBox box : excluded) {
            if (box.isInside(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    private static BlockState swapped(BlockState state, String prefix, boolean unwaxed, boolean isEntrance, boolean isBrazier, boolean isLarge) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals(RubinatedNether.MODID)) {
            return null;
        }
        String base = id.getPath();
        for (String known : KNOWN_PREFIXES) {
            if (base.startsWith(known)) {
                base = base.substring(known.length());
                break;
            }
        }
        boolean allowed = DECORATIVE.contains(base)
                || (isEntrance && base.equals(ENTRANCE_BULB))
                || (isBrazier && base.equals(BRAZIER_LASER))
                || (isLarge && base.equals(SIDE_VENT) && isUnpoweredSideVent(state));
        if (!allowed) {
            return null;
        }

        ResourceLocation target = ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, prefix + base);
        if (target.equals(id) && !unwaxed) {
            return null;
        }
        Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(target);
        if (block.isEmpty()) {
            return null;
        }
        BlockState result = block.get().defaultBlockState();
        for (Property<?> property : result.getProperties()) {
            result = copy(result, state, property);
        }
        if (unwaxed && result.getBlock().getStateDefinition().getProperty("waxed") instanceof BooleanProperty waxed) {
            result = result.setValue(waxed, false);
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
}
