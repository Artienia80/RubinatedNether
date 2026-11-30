package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNBlockStateProperties;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RunestoneBlockEntity;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.items.RuneItem;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class RunestoneBlock extends BaseEntityBlock {

	private final MapCodec<? extends BaseEntityBlock> codec = simpleCodec(RunestoneBlock::new);

	public static final EnumProperty<Rubination> HAS_RUNE = RNBlockStateProperties.HAS_RUNE;
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

	protected static final VoxelShape SHAPE_TOP = Shapes.or(Block.box(1.0, 0.0, 1.0, 15.0, 8.0, 15.0), Block.box(0.0, 8.0, 0.0, 16.0, 16.0, 16.0));
	protected static final VoxelShape SHAPE_BOTTOM = Shapes.or(Block.box(0.0, 0.0, 0.0, 16.0, 10.0, 16.0), Block.box(1.0, 10.0, 1.0, 15.0, 16.0, 15.0));

	public RunestoneBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER).setValue(HAS_RUNE, Rubination.EMPTY));
	}


	// General Block Definitions

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return codec;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HALF);
		builder.add(HAS_RUNE);
	}

	// Model and Shape handling

	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? SHAPE_BOTTOM : SHAPE_TOP;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
		DoubleBlockHalf doubleblockhalf = state.getValue(HALF);
		if (facing.getAxis() != Direction.Axis.Y || doubleblockhalf == DoubleBlockHalf.LOWER != (facing == Direction.UP))
			return doubleblockhalf == DoubleBlockHalf.LOWER && facing == Direction.DOWN && !state.canSurvive(level, currentPos)
					? Blocks.AIR.defaultBlockState()
					: super.updateShape(state, facing, facingState, level, currentPos, facingPos);
		else
			return facingState.getBlock() instanceof RunestoneBlock && facingState.getValue(HALF) != doubleblockhalf
					? facingState.setValue(HALF, doubleblockhalf)
					: Blocks.AIR.defaultBlockState();
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && (player.isCreative() || !player.hasCorrectToolForDrops(state, level, pos)))
			DoublePlantBlock.preventDropFromBottomPart(level, pos, state, player);

		return super.playerWillDestroy(level, pos, state, player);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		var blockPos = context.getClickedPos();
		var level = context.getLevel();
		var abovePos = blockPos.above();
		var aboveState = level.getBlockState(abovePos);

		if (blockPos.getY() < level.getMaxBuildHeight() - 1 && aboveState.canBeReplaced(context))
			return this.defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER).setValue(HAS_RUNE, Rubination.EMPTY);

		return null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);

		if (placer instanceof ServerPlayer serverPlayer && isNearAltar(level, pos)) {
			RNAdvancementAwards.award(serverPlayer, "place_runestone", "place_runestone");
		}

			level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		var blockpos = pos.below();
		var blockstate = level.getBlockState(blockpos);

		return state.getValue(HALF) == DoubleBlockHalf.LOWER 
			? blockstate.isFaceSturdy(level, blockpos, Direction.UP) 
			: blockstate.is(this);
	}


	// Block Entity handling

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (isRitualRunning(level, getCorrectBlockPos(pos, state))) return InteractionResult.CONSUME;
		if (state.getValue(HAS_RUNE) == Rubination.EMPTY) return InteractionResult.PASS;

		if(level.getBlockEntity(getCorrectBlockPos(pos, state)) instanceof RunestoneBlockEntity runestoneBlockEntity) {
			runestoneBlockEntity.popOutTheItem();
			syncRuneValue(level, pos, Rubination.EMPTY);
			level.playLocalSound(player, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		return InteractionResult.PASS;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (isRitualRunning(level, getCorrectBlockPos(pos, state))) return ItemInteractionResult.CONSUME;
		if (state.getValue(HAS_RUNE) != Rubination.EMPTY)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		var itemstack = player.getItemInHand(hand);
		var iteminteractionresult = tryInsertIntoRunestone(level, pos, itemstack, player);

		return !iteminteractionresult.consumesAction() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : iteminteractionresult;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (state.is(newState.getBlock())) return;

		if (level.getBlockEntity(pos) instanceof RunestoneBlockEntity runestoneBlockEntity)
			runestoneBlockEntity.popOutTheItem();

		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return switch (Rubination.parseRubinationTextureName(state.getValue(HAS_RUNE))) {
			case "weapon" -> 2;
			case "armor" -> 3;
			case "bow" -> 4;
			case "crossbow" -> 5;
			case "trident" -> 6;
			case "mace" -> 7;
			default -> state.getValue(HAS_RUNE) == Rubination.EMPTY ? 0 : 1;
		};
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
		return new RunestoneBlockEntity(blockPos, blockState);
	}


	// Private utility methods

	/**
	 * Always ensures that the position of the lower half of the block is returned.
	 * This is used mainly for the BlockEntity checks.
	 */
	private BlockPos getCorrectBlockPos(BlockPos pos, BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
	}

	/**
	 * Ensures the {@code HAS_RUNE} value is always synced and updated for both blocks.
	 * <p>
	 * The blocks NEED to be replaced to alter their values.
	 */
	public void syncRuneValue(Level level, BlockPos pos, Rubination rubination) {
		var state = level.getBlockState(pos);
		if (!state.is(this)) return;

		var lowerPos = getCorrectBlockPos(pos, state);
		var lower = level.getBlockState(lowerPos);
		var upper = level.getBlockState(lowerPos.above());
		if (!lower.is(this) || !upper.is(this)) return;
		if (lower.getValue(HAS_RUNE) == rubination && upper.getValue(HAS_RUNE) == rubination) return;

		level.setBlock(lowerPos, lower.setValue(HAS_RUNE, rubination).setValue(HALF, DoubleBlockHalf.LOWER), 2);
		level.setBlock(lowerPos.above(), upper.setValue(HAS_RUNE, rubination).setValue(HALF, DoubleBlockHalf.UPPER), 2);

		if (!level.isClientSide) {
			level.updateNeighbourForOutputSignal(lowerPos, this);
			level.updateNeighbourForOutputSignal(lowerPos.above(), this);
		}
	}

	private ItemInteractionResult tryInsertIntoRunestone(Level level, BlockPos pos, ItemStack stack, Player player) {
		var blockState = level.getBlockState(pos);

		if (!stack.is(RNTags.Items.RUNES) || !(stack.getItem() instanceof RuneItem))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		if (!blockState.is(RNBlocks.RUNESTONE) || blockState.getValue(HAS_RUNE) != Rubination.EMPTY)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		if (!level.isClientSide)
			setItemIntoRunestone(level, pos, blockState, player, stack);

		level.playLocalSound(player, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);

		return ItemInteractionResult.sidedSuccess(level.isClientSide);
		//  ItemInteractionResult.CONSUME; // Changed from sidedSuccess
	}

	private static boolean isRitualRunning(Level level, BlockPos lowerPos) {
		for (BlockPos offset : RubinationAltarBlock.RUNESTONE_OFFSETS) {
			if (level.getBlockEntity(lowerPos.subtract(offset)) instanceof RubinationAltarBlockEntity altar
					&& altar.getRitualState() == RubinationAltarBlockEntity.RitualState.RUNNING) {
				return true;
			}
		}
		return false;
	}

	private static boolean isNearAltar(Level level, BlockPos runestonePos) {
		for (BlockPos offset : RubinationAltarBlock.RUNESTONE_OFFSETS) {
			if (level.getBlockState(runestonePos.subtract(offset)).is(RNBlocks.RUBINATION_ALTAR.get())) {
				return true;
			}
		}
		return false;
	}

	private void setItemIntoRunestone(Level level, BlockPos pos, BlockState blockState, Player player, ItemStack stack) {
		// Update the block state FIRST
		syncRuneValue(level, pos, ((RuneItem) stack.getItem()).getRubination());

		// NOW get the block entity (which will be the new one after the block state change)
		var blockEntity = level.getBlockEntity(getCorrectBlockPos(pos, blockState));
		if (!(blockEntity instanceof RunestoneBlockEntity)) return;

		var itemStack = stack.consumeAndReturn(1, player);
		((RunestoneBlockEntity) blockEntity).setTheItem(itemStack);
		blockEntity.setChanged();

		if (player instanceof ServerPlayer serverPlayer && isNearAltar(level, getCorrectBlockPos(pos, blockState))) {
			AdvancementHolder advancementHolder = serverPlayer.server.getAdvancements()
					.get(RubinatedNether.id("insert_rune"));

			if (advancementHolder != null) {
				var progress = serverPlayer.getAdvancements().getOrStartProgress(advancementHolder);
				if (!progress.isDone()) {
					// Grant all remaining criteria to complete the advancement
					for (String criterion : progress.getRemainingCriteria()) {
						serverPlayer.getAdvancements().award(advancementHolder, criterion);
					}
				}
			}
		}

		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, blockState));
	}
}
