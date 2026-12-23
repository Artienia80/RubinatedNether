package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.RNRarity;
import corundum.rubinated_nether.content.blocks.entities.WaystoneBlockEntity;
import corundum.rubinated_nether.utils.RealmAnchors;
import corundum.rubinated_nether.utils.RealmNullSpheres;
import corundum.rubinated_nether.utils.RealmNullSphereStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.ItemAbilities;
import org.jetbrains.annotations.Nullable;

public class WaystoneBlock extends Block implements EntityBlock {
	public static final MapCodec<WaystoneBlock> CODEC = simpleCodec(WaystoneBlock::new);
	public static final BooleanProperty RUBINATED = BooleanProperty.create("rubinated");
	public static final BooleanProperty NULLED = BooleanProperty.create("nulled");
	public static final int RUBINATED_MODEL_VALUE = 1;

	public WaystoneBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(RUBINATED, false).setValue(NULLED, false));
	}

	public static ItemStack rubinatedStack() {
		return stackOf(true, null);
	}

	public static ItemStack stackOf(boolean rubinated, @Nullable Component name) {
		return stackOf(rubinated, name, null);
	}

	public static ItemStack stackOf(boolean rubinated, @Nullable Component name, @Nullable Item icon) {
		ItemStack stack = new ItemStack(RNBlocks.WAYSTONE.get());
		if (icon != null) {
			stack.set(RNDataComponents.WAYSTONE_ICON.get(), icon);
		}
		if (rubinated) {
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(RUBINATED, true));
			stack.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
			stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(RUBINATED_MODEL_VALUE));
		}
		if (name != null) {
			stack.set(DataComponents.CUSTOM_NAME, name);
		}
		return stack;
	}

	public static ItemStack nulledStack(@Nullable Component name) {
		ItemStack stack = stackOf(false, name);
		stack.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_NULLED.get());
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(2));
		return stack;
	}

	@Nullable
	public static Component nameAt(BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof WaystoneBlockEntity waystone ? waystone.getCustomName() : null;
	}

	public static ItemStack displayStackOf(boolean rubinated, @Nullable Component name, @Nullable Item icon) {
		if (icon == null) {
			return stackOf(rubinated, name);
		}
		ItemStack stack = new ItemStack(icon);
		stack.remove(DataComponents.MAX_DAMAGE);
		stack.remove(DataComponents.DAMAGE);
		if (rubinated) {
			stack.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
		}
		stack.set(DataComponents.CUSTOM_NAME, name != null ? name : Component.translatable(RNBlocks.WAYSTONE.get().getDescriptionId()).withStyle(style -> style.withItalic(false)));
		return stack;
	}

	public static Component dyedName(@Nullable Component current, TextColor color) {
		Component base = current != null ? current : Component.translatable(RNBlocks.WAYSTONE.get().getDescriptionId());
		return recolor(base, color);
	}

	private static MutableComponent recolor(Component source, TextColor color) {
		MutableComponent copy = MutableComponent.create(source.getContents()).withStyle(source.getStyle().withColor(color));
		for (Component sibling : source.getSiblings()) {
			copy.append(recolor(sibling, color));
		}
		return copy;
	}

	private static int readable(int rgb) {
		double r = (rgb >> 16) & 255;
		double g = (rgb >> 8) & 255;
		double b = rgb & 255;
		double luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
		if (luminance >= 0.25) {
			return rgb & 0xFFFFFF;
		}
		double t = (0.25 - luminance) / (1.0 - luminance);
		int nr = (int) Math.round(r + (255.0 - r) * t);
		int ng = (int) Math.round(g + (255.0 - g) * t);
		int nb = (int) Math.round(b + (255.0 - b) * t);
		return (nr << 16) | (ng << 8) | nb;
	}

	@Nullable
	public static Item iconAt(BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof WaystoneBlockEntity waystone ? waystone.getIcon() : null;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WaystoneBlockEntity(pos, state);
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
		if (state.getValue(NULLED)) {
			return nulledStack(nameAt(level, pos));
		}
		return stackOf(state.getValue(RUBINATED), nameAt(level, pos), iconAt(level, pos));
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (!(level.getBlockEntity(pos) instanceof WaystoneBlockEntity waystone)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
		}
		if (stack.getItem() instanceof DyeItem dye) {
			Component dyed = dyedName(waystone.getCustomName(), TextColor.fromRgb(readable(dye.getDyeColor().getFireworkColor())));
			if (!dyed.equals(waystone.getCustomName()) && !level.isClientSide) {
				waystone.setCustomName(dyed);
				level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
				stack.consume(1, player);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		if (stack.is(Items.NAME_TAG) && stack.has(DataComponents.CUSTOM_NAME)) {
			if (!level.isClientSide) {
				Component tagged = stack.get(DataComponents.CUSTOM_NAME);
				Component previous = waystone.getCustomName();
				TextColor kept = previous != null ? previous.getStyle().getColor() : null;
				waystone.setCustomName(kept != null && tagged != null ? recolor(tagged, kept) : tagged);
				stack.consume(1, player);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		if ((waystone.getCustomName() != null || waystone.getIcon() != null) && stack.canPerformAction(ItemAbilities.AXE_SCRAPE)) {
			level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.levelEvent(player, 3005, pos, 0);
			if (!level.isClientSide) {
				waystone.setCustomName(null);
				waystone.setIcon(null);
				stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!state.is(oldState.getBlock()) && level instanceof ServerLevel serverLevel) {
			WaystoneChunkLoader.load(serverLevel, pos);
			RealmAnchors.register(level, pos);
			serverLevel.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		super.onRemove(state, level, pos, newState, movedByPiston);
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
			WaystoneChunkLoader.unload(serverLevel, pos);
			RealmAnchors.unregister(level, pos);
			if (state.getValue(NULLED)) {
				RealmNullSphereStore.remove(serverLevel.getServer(), pos);
			}
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		markNulled(level, pos);
	}

	public static void markNulled(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof WaystoneBlock && !state.getValue(NULLED) && RealmNullSpheres.isCentre(pos)) {
			level.setBlock(pos, state.setValue(NULLED, true).setValue(RUBINATED, false), 3);
		}
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(RUBINATED, NULLED);
	}
}
