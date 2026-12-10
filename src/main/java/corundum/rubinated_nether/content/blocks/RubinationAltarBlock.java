package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.RNBlockStateProperties;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.utils.RealmAnchors;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.content.RubinousOmen;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RunestoneBlockEntity;
import corundum.rubinated_nether.content.items.Hyperrubination;
import corundum.rubinated_nether.content.items.PocketwatchItem;
import corundum.rubinated_nether.content.items.Rubination;
import corundum.rubinated_nether.content.menu.RubinationMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RubinationAltarBlock extends BaseEntityBlock {

	private final MapCodec<? extends BaseEntityBlock> codec = simpleCodec(RubinationAltarBlock::new);

	protected static final VoxelShape SHAPE_BOTTOM = Block.box(2.0, 0.0, 2.0, 14.0, 4.0, 14.0);
	protected static final VoxelShape SHAPE_TOP = Block.box(0.0, 4.0, 0.0, 16.0, 14.0, 16.0);
	protected static final VoxelShape SHAPE = Shapes.or(SHAPE_BOTTOM, SHAPE_TOP);

	public static final List<BlockPos> RUNESTONE_OFFSETS = BlockPos.betweenClosedStream(-3, 0, -3, 3, 1, 3)
			.filter((blockPos) -> Math.abs(blockPos.getX()) > 1 || Math.abs(blockPos.getZ()) > 1).map(BlockPos::immutable).toList();

	public RubinationAltarBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return codec;
	}

	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		super.animateTick(state, level, pos, random);

		for (BlockPos blockPos : RUNESTONE_OFFSETS) {
			if (random.nextInt(2) == 0) {
				BlockPos stonePos = pos.offset(blockPos);
				if (isValidCatalyst(level, pos, blockPos) &&
						level.getBlockState(stonePos).getValue(RNBlockStateProperties.HAS_RUNE) != Rubination.EMPTY) {
					level.addParticle(
							RNParticleTypes.RUBINATE.get(),
							(double) pos.getX() + 0.5, (double) pos.getY() + 2.0, (double) pos.getZ() + 0.5,
							(double) ((float) blockPos.getX() + random.nextFloat()) - 0.5,
							(float) blockPos.getY() - random.nextFloat() - 0.5F,
							(double) ((float) blockPos.getZ() + random.nextFloat()) - 0.5
					);
				}
			}
		}
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof RubinationAltarBlockEntity altar && altar.isReady() ? 15 : 0;
	}

	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RubinationAltarBlockEntity(pos, state);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
		return createTicker(level, blockEntityType, RNBlockEntities.RUBINATION_ALTAR.get());
	}

	private static <T extends BlockEntity> BlockEntityTicker<T> createTicker(Level level, BlockEntityType<T> serverType, BlockEntityType<? extends RubinationAltarBlockEntity> clientType) {
		return createTickerHelper(serverType, clientType, RubinationAltarBlockEntity::tick);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		return use(state, level, pos, player, InteractionHand.MAIN_HAND);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		return switch(use(state, level, pos, player, hand)) {
			case InteractionResult.SUCCESS -> ItemInteractionResult.SUCCESS;
			case InteractionResult.CONSUME -> ItemInteractionResult.CONSUME;
			default -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		};
	}

	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
		if (level.isClientSide) {
			return InteractionResult.SUCCESS;
		}

		if (level.getBlockEntity(pos) instanceof RubinationAltarBlockEntity altar) {
			InteractionResult altarResult = useRitualAltar(altar, level, pos, player, hand);
			if (altarResult != InteractionResult.PASS) {
				return altarResult;
			}
		}

		if (player instanceof ServerPlayer realmPlayer && RubinationAltarBlockEntity.isRealmLocked(realmPlayer)) {
			if (level.getBlockEntity(pos) instanceof RubinationAltarBlockEntity altar) {
				boolean empty = altar.getRitualState() == RubinationAltarBlockEntity.RitualState.EMPTY;
				if (empty && !player.getItemInHand(hand).is(RNTags.Items.REALM_INPUT)) {
					RubinationAltarBlockEntity.leaveRealm(realmPlayer);
					return InteractionResult.CONSUME;
				}
				InteractionResult realmResult = useRitualAltar(altar, level, pos, player, hand);
				if (realmResult != InteractionResult.PASS) {
					return realmResult;
				}
			}
			return InteractionResult.CONSUME;
		}

		InteractionResult ritualResult = RubinationMenu.handleRitualOffering(level, pos, player, hand);
		if (ritualResult != InteractionResult.PASS) {
			return ritualResult;
		}

		player.openMenu(state.getMenuProvider(level, pos));
		return InteractionResult.CONSUME;
	}

	private static InteractionResult useRitualAltar(RubinationAltarBlockEntity altar, Level level, BlockPos pos, Player player, InteractionHand hand) {
		switch (altar.getRitualState()) {
			case RUNNING:
				return InteractionResult.CONSUME;
			case COMPLETE:
				ItemStack collected = altar.collectRitualItem();
				if (!collected.isEmpty()) {
					player.getInventory().placeItemBackInInventory(collected);
					level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
				}
				return InteractionResult.CONSUME;
			case ESSENCE:
				ItemStack inHand = player.getItemInHand(hand);
				boolean offering = !inHand.isEmpty()
						&& (PocketwatchItem.isBroken(inHand)
						|| inHand.is(RNTags.Items.REALM_INPUT)
						|| (level instanceof ServerLevel sl && Hyperrubination.isEligible(sl.registryAccess(), inHand)));
				if (!offering) {
					if (!RubinousOmen.hasOmen(player)) {
						return InteractionResult.PASS;
					}
					ItemStack essence = altar.removeEssence();
					if (!essence.isEmpty()) {
						player.getInventory().placeItemBackInInventory(essence);
					}
					return InteractionResult.CONSUME;
				}
				break;
			default:
				break;
		}

		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty() || !(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.PASS;
		}

		if (held.is(RNTags.Items.REALM_INPUT)) {
			if (altar.getRitualState() != RubinationAltarBlockEntity.RitualState.EMPTY) {
				return InteractionResult.PASS;
			}
			String refusal = altar.giveEssence(serverPlayer, held);
			if (refusal != null) {
				if (altar.isOmenRefusal(refusal) && !player.getAbilities().instabuild) {
					held.shrink(1);
					RubinateEssenceBlock.burst(serverLevel, pos.above());
				}
				serverPlayer.displayClientMessage(Component.translatable(refusal), true);
				return InteractionResult.CONSUME;
			}
			if (!player.getAbilities().instabuild) {
				held.shrink(1);
			}
			return InteractionResult.CONSUME;
		}

		if (Hyperrubination.isConversionInput(held) && altar.getRitualState() != RubinationAltarBlockEntity.RitualState.ESSENCE) {
			return InteractionResult.PASS;
		}

		if (PocketwatchItem.isBroken(held) || Hyperrubination.isEligible(serverLevel.registryAccess(), held)) {
			ItemStack single = held.copyWithCount(1);
			RubinationAltarBlockEntity.BeginResult result = altar.beginHyperrubination(serverPlayer, single);
			switch (result) {
				case STARTED:
					if (!player.getAbilities().instabuild) {
						held.shrink(1);
					}
					return InteractionResult.CONSUME;
				case NO_ESSENCE:
					serverPlayer.displayClientMessage(Component.translatable("message.rubinated_nether.hyperrubination_needs_essence"), true);
					return InteractionResult.CONSUME;
				case NO_RUNE:
					serverPlayer.displayClientMessage(Component.translatable("message.rubinated_nether.hyperrubination_missing_rune"), true);
					return InteractionResult.CONSUME;
				case NOT_READY:
					serverPlayer.displayClientMessage(Component.translatable("message.rubinated_nether.hyperrubination_not_ready"), true);
					return InteractionResult.CONSUME;
				case NO_OMEN:
					serverPlayer.displayClientMessage(Component.translatable("message.rubinated_nether.hyperrubination_needs_omen"), true);
					return InteractionResult.CONSUME;
				default:
					return InteractionResult.PASS;
			}
		}

		if (Hyperrubination.hasReconstitution(held) && held.isDamaged()) {
			int consumed = Hyperrubination.reconstitute(serverLevel, pos, held);
			if (consumed > 0) {
				level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F + level.random.nextFloat() * 0.2F);
			} else {
				serverPlayer.displayClientMessage(Component.translatable("message.rubinated_nether.reconstitution_no_blocks"), true);
			}
			return InteractionResult.CONSUME;
		}

		return InteractionResult.PASS;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!state.is(oldState.getBlock())) {
			RealmAnchors.register(level, pos);
		}
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock())) {
			RealmAnchors.unregister(level, pos);
			if (level.getBlockEntity(pos) instanceof RubinationAltarBlockEntity altar) {
				altar.dropRitualItem(level, pos);
			}
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Nullable
	@Override
	public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		var blockEntity = level.getBlockEntity(pos);
		if(!(blockEntity instanceof RubinationAltarBlockEntity altarBlockEntity)) return null;

		var component = altarBlockEntity.getDisplayName();
		return new SimpleMenuProvider(
				(i, inventory, player) -> new RubinationMenu(i, inventory, ContainerLevelAccess.create(level, pos)),
				component
		);
	}

	@Override
	public boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return false;
	}

	public static boolean isValidCatalyst(Level level, BlockPos tablePos, BlockPos offsetPos) {
		return level.getBlockState(tablePos.offset(offsetPos)).is(RNBlocks.RUNESTONE.get());
	}

	public static Item getRuneFromCatalyst(Level level, BlockPos tablePos, BlockPos offsetPos) {
		if(!(level.getBlockEntity(tablePos.offset(offsetPos)) instanceof RunestoneBlockEntity runestoneBlockEntity)) return null;
		return runestoneBlockEntity.getTheItem().getItem();
	}
}