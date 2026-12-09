package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;

public class BronzeRodBlock extends Block implements SimpleWaterloggedBlock {
	public static final MapCodec<BronzeRodBlock> CODEC = simpleCodec(BronzeRodBlock::new);

	public static final BooleanProperty AXIS_X = BooleanProperty.create("axis_x");
	public static final BooleanProperty AXIS_Y = BooleanProperty.create("axis_y");
	public static final BooleanProperty AXIS_Z = BooleanProperty.create("axis_z");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private static final Map<Direction.Axis, BooleanProperty> AXIS_PROPERTIES =
			Map.of(Direction.Axis.X, AXIS_X, Direction.Axis.Y, AXIS_Y, Direction.Axis.Z, AXIS_Z);

	private static final VoxelShape SHAPE_X = Block.box(0.0D, 7.0D, 7.0D, 16.0D, 9.0D, 9.0D);
	private static final VoxelShape SHAPE_Y = Block.box(7.0D, 0.0D, 7.0D, 9.0D, 16.0D, 9.0D);
	private static final VoxelShape SHAPE_Z = Block.box(7.0D, 7.0D, 0.0D, 9.0D, 9.0D, 16.0D);

	public BronzeRodBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(AXIS_X, false)
				.setValue(AXIS_Y, true)
				.setValue(AXIS_Z, false)
				.setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS_X, AXIS_Y, AXIS_Z, WATERLOGGED);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape shape = Shapes.empty();
		if (state.getValue(AXIS_X)) shape = Shapes.or(shape, SHAPE_X);
		if (state.getValue(AXIS_Y)) shape = Shapes.or(shape, SHAPE_Y);
		if (state.getValue(AXIS_Z)) shape = Shapes.or(shape, SHAPE_Z);
		return shape.isEmpty() ? SHAPE_Y : shape;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
		BooleanProperty axis = AXIS_PROPERTIES.get(context.getClickedFace().getAxis());
		if (existing.is(this)) {
			return existing.setValue(axis, true);
		}
		FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
		return this.defaultBlockState()
				.setValue(AXIS_X, false)
				.setValue(AXIS_Y, false)
				.setValue(AXIS_Z, false)
				.setValue(axis, true)
				.setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
	}

	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		if (!context.isSecondaryUseActive() && context.getItemInHand().is(RNItems.BRONZE_ROD.get())) {
			BooleanProperty axis = AXIS_PROPERTIES.get(context.getClickedFace().getAxis());
			if (!state.getValue(axis)) {
				return true;
			}
		}
		return super.canBeReplaced(state, context);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		int rods = 0;
		if (state.getValue(AXIS_X)) rods++;
		if (state.getValue(AXIS_Y)) rods++;
		if (state.getValue(AXIS_Z)) rods++;
		return rods == 0 ? List.of() : List.of(new ItemStack(RNItems.BRONZE_ROD.get(), rods));
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (state.getValue(WATERLOGGED)) {
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return switch (rotation) {
			case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state
					.setValue(AXIS_X, state.getValue(AXIS_Z))
					.setValue(AXIS_Z, state.getValue(AXIS_X));
			default -> state;
		};
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
