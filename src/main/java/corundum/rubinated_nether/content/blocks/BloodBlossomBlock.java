package corundum.rubinated_nether.content.blocks;

import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BloodBlossomBlock extends Block implements BonemealableBlock {
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
	public static final int IMMATURE = 0;
	public static final int MATURE = 1;
	public static final int UNRIPE = 2;
	public static final int RIPE = 3;

	private static final int RADIUS = 16;
	private static final int MAX_TREE_SIZE = 2048;

	private static final VoxelShape UP_SHAPE = Block.box(1, 12, 1, 15, 16, 15);
	private static final VoxelShape DOWN_SHAPE = Block.box(1, 0, 1, 15, 4, 15);
	private static final VoxelShape NORTH_SHAPE = Block.box(1, 1, 0, 15, 15, 4);
	private static final VoxelShape SOUTH_SHAPE = Block.box(1, 1, 12, 15, 15, 16);
	private static final VoxelShape EAST_SHAPE = Block.box(12, 1, 1, 16, 15, 15);
	private static final VoxelShape WEST_SHAPE = Block.box(0, 1, 1, 4, 15, 15);

	public BloodBlossomBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(STAGE, IMMATURE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, STAGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case DOWN -> DOWN_SHAPE;
			case NORTH -> NORTH_SHAPE;
			case SOUTH -> SOUTH_SHAPE;
			case EAST -> EAST_SHAPE;
			case WEST -> WEST_SHAPE;
			default -> UP_SHAPE;
		};
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.relative(state.getValue(FACING))).is(RNTags.Blocks.PETRIFIED_LOGS);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (direction == state.getValue(FACING) && !this.canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
		return this.canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (state.getValue(STAGE) != RIPE) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide) {
			ItemStack stack = new ItemStack(RNItems.POMEGRANATE.get());
			if (!player.getInventory().add(stack)) {
				player.drop(stack, false);
			}
			level.setBlock(pos, state.setValue(STAGE, MATURE), Block.UPDATE_ALL);
			if (player instanceof ServerPlayer serverPlayer) {
				RNAdvancementAwards.award(serverPlayer, "blood_sweat_and_tears", "trigger");
			}
			level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
		return state.getValue(STAGE) == IMMATURE;
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
		level.setBlock(pos, state.setValue(STAGE, MATURE), Block.UPDATE_ALL);
	}

	public static boolean advance(Level level, BlockPos pos, BlockState state) {
		int stage = state.getValue(STAGE);
		if (stage >= RIPE) {
			return false;
		}
		level.setBlock(pos, state.setValue(STAGE, stage + 1), Block.UPDATE_ALL);
		return true;
	}

	public static void onDeathNear(ServerLevel level, BlockPos origin, ServerPlayer killer) {
		Set<BlockPos> visited = new HashSet<>();
		int radiusSqr = RADIUS * RADIUS;
		for (BlockPos cursor : BlockPos.betweenClosed(origin.offset(-RADIUS, -RADIUS, -RADIUS), origin.offset(RADIUS, RADIUS, RADIUS))) {
			if (cursor.distSqr(origin) > radiusSqr || visited.contains(cursor) || !level.isLoaded(cursor)) {
				continue;
			}
			if (!level.getBlockState(cursor).is(RNTags.Blocks.PETRIFIED_LOGS)) {
				continue;
			}
			Tree tree = scan(level, cursor.immutable(), visited);
			if (tree.grounded) {
				if (tree.grow(level, level.getRandom()) && killer != null) {
					RNAdvancementAwards.award(killer, "bloodshed", "trigger");
				}
			}
		}
	}

	private static Tree scan(ServerLevel level, BlockPos start, Set<BlockPos> visited) {
		Tree tree = new Tree();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(start);
		visited.add(start);
		int size = 0;
		while (!queue.isEmpty() && size++ < MAX_TREE_SIZE) {
			BlockPos log = queue.poll();
			for (Direction direction : Direction.values()) {
				BlockPos next = log.relative(direction);
				if (!level.isLoaded(next)) {
					continue;
				}
				BlockState state = level.getBlockState(next);
				if (state.is(RNBlocks.SOUL_STARVED_SAND.get())) {
					tree.grounded = true;
				} else if (state.is(RNTags.Blocks.PETRIFIED_LOGS)) {
					if (visited.add(next)) {
						queue.add(next);
					}
				} else if (state.is(RNBlocks.BLOOD_BLOSSOM.get())) {
					if (state.getValue(FACING) == direction.getOpposite()) {
						tree.blossoms.add(next);
					}
				} else if (state.isAir()) {
					tree.spots.add(new Spot(next, direction.getOpposite()));
				}
			}
		}
		return tree;
	}

	private record Spot(BlockPos pos, Direction facing) {
	}

	private static final class Tree {
		boolean grounded;
		final List<BlockPos> blossoms = new ArrayList<>();
		final List<Spot> spots = new ArrayList<>();

		boolean grow(ServerLevel level, RandomSource random) {
			List<BlockPos> growable = new ArrayList<>();
			for (BlockPos pos : blossoms) {
				BlockState state = level.getBlockState(pos);
				if (state.is(RNBlocks.BLOOD_BLOSSOM.get()) && state.getValue(STAGE) < RIPE) {
					growable.add(pos);
				}
			}
			boolean spawn;
			if (spots.isEmpty()) {
				spawn = false;
			} else if (blossoms.isEmpty() || growable.isEmpty()) {
				spawn = true;
			} else {
				spawn = random.nextBoolean();
			}
			if (spawn) {
				Spot spot = spots.get(random.nextInt(spots.size()));
				if (level.getBlockState(spot.pos()).isAir()) {
					level.setBlock(spot.pos(), RNBlocks.BLOOD_BLOSSOM.get().defaultBlockState().setValue(FACING, spot.facing()), Block.UPDATE_ALL);
					return true;
				}
			} else if (!growable.isEmpty()) {
				BlockPos pos = growable.get(random.nextInt(growable.size()));
				return advance(level, pos, level.getBlockState(pos));
			}
			return false;
		}
	}
}
