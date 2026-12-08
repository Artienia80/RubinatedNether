package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.blocks.entities.PetrifiedRootsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class PetrifiedRootsBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
	public static final MapCodec<PetrifiedRootsBlock> CODEC = simpleCodec(PetrifiedRootsBlock::new);
	public static final BooleanProperty FILLED = BooleanProperty.create("filled");
	public static final BooleanProperty STRIPPED = BooleanProperty.create("stripped");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	public PetrifiedRootsBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(FILLED, false)
				.setValue(STRIPPED, false)
				.setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FILLED, STRIPPED, WATERLOGGED);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PetrifiedRootsBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
		return this.defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (state.getValue(WATERLOGGED)) {
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return !state.getValue(STRIPPED) && state.getFluidState().isEmpty();
	}

	@Override
	public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
		if (state.getValue(STRIPPED)) {
			return 15;
		}
		return state.getValue(WATERLOGGED) ? 1 : 0;
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return state.getValue(FILLED) ? Shapes.block() : Shapes.empty();
	}

	@Override
	protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction direction) {
		return adjacentState.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || super.skipRendering(state, adjacentState, direction);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (state.getValue(FILLED) && !state.getValue(STRIPPED) && stack.canPerformAction(ItemAbilities.SHEARS_HARVEST)) {
			level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
			if (!level.isClientSide) {
				level.setBlock(pos, state.setValue(STRIPPED, true), Block.UPDATE_ALL_IMMEDIATE);
				level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
				stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		if (state.getValue(FILLED) || !(stack.getItem() instanceof BlockItem blockItem)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
		}
		BlockState inserted = blockItem.getBlock().defaultBlockState();
		if (!inserted.is(RNTags.Blocks.PETRIFIED_ROOTS_FILLERS)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
		}
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof PetrifiedRootsBlockEntity roots) {
			roots.setContained(inserted);
			roots.setChanged();
			level.setBlock(pos, state.setValue(FILLED, true), Block.UPDATE_ALL);
			level.playSound(null, pos, inserted.getSoundType().getPlaceSound(), SoundSource.BLOCKS, (inserted.getSoundType().getVolume() + 1.0F) / 2.0F, inserted.getSoundType().getPitch() * 0.8F);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
			if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
		if (itemAbility == ItemAbilities.AXE_STRIP && state.getValue(FILLED) && !state.getValue(STRIPPED)) {
			return state.setValue(STRIPPED, true);
		}
		return super.getToolModifiedState(state, context, itemAbility, simulate);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
		if (state.getValue(FILLED) && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PetrifiedRootsBlockEntity roots) {
			BlockState contained = roots.getContained();
			if (!contained.isAir()) {
				drops.addAll(contained.getDrops(params));
			}
		}
		return drops;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
		if (state.getValue(STRIPPED) && level.getBlockEntity(pos) instanceof PetrifiedRootsBlockEntity roots && !roots.getContained().isAir()) {
			return new ItemStack(roots.getContained().getBlock());
		}
		return new ItemStack(this);
	}
}
