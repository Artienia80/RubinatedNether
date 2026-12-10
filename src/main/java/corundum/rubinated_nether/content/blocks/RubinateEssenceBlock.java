package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.render.RubinateEssenceRenderer;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.content.RubinousOmen;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import corundum.rubinated_nether.content.blocks.entities.RubinateEssenceBlockEntity;
import corundum.rubinated_nether.content.items.Hyperrubination;
import corundum.rubinated_nether.content.items.PocketwatchItem;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class RubinateEssenceBlock extends Block implements LiquidBlockContainer, EntityBlock {
    public static final MapCodec<RubinateEssenceBlock> CODEC = simpleCodec(RubinateEssenceBlock::new);
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);

    public enum Kind implements StringRepresentable {
        FLAME("flame", "block/rubinate_essence", 1, 0),
        WAYSTONE("waystone", "block/waystone_essence", 4, 1),
        TRACKED_WAYSTONE("tracked_waystone", "block/waystone_essence", 4, 0);

        public static final int FRAME_TICKS = 10;

        private final String serializedName;
        private final ResourceLocation sprite;
        private final int strip;
        private final int firstFrame;

        Kind(String serializedName, String sprite, int strip, int firstFrame) {
            this.serializedName = serializedName;
            this.sprite = RubinatedNether.id(sprite);
            this.strip = strip;
            this.firstFrame = firstFrame;
        }

        public ResourceLocation sprite() {
            return this.sprite;
        }

        public boolean isStrip() {
            return this.strip > 1;
        }

        public int strip() {
            return this.strip;
        }

        public int frameAt(long gameTime) {
            int cycle = this.strip - this.firstFrame;
            return this.firstFrame + (int) ((gameTime / FRAME_TICKS) % cycle);
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }
    }

    public RubinateEssenceBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(KIND, Kind.FLAME));
    }

    public static BlockState waystoneState(BlockState essence, boolean tracked) {
        return essence.setValue(KIND, tracked ? Kind.TRACKED_WAYSTONE : Kind.WAYSTONE);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    public static void dissipate(ServerLevel level, BlockPos pos) {
        level.removeBlock(pos, false);
    }

    public static void burst(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        level.sendParticles(RNParticleTypes.RUBY_SPIRIT.get(), x, pos.getY() + 0.4, z, 10, 0.25, 0.3, 0.25, 0.02);
        level.sendParticles(RNParticleTypes.RUBY_AURA.get(), x, pos.getY() + 0.3, z, 8, 0.25, 0.2, 0.25, 0.0);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RubinateEssenceBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext
                && entityContext.getEntity() instanceof Player player
                && RubinousOmen.hasOmen(player)) {
            return SHAPE;
        }
        return Shapes.empty();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        Player player = context.getPlayer();
        return player != null && !RubinousOmen.hasOmen(player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            burst(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Placing the essence on top of an altar (shift + right click) hands it to the altar
        if (context.getLevel().getBlockEntity(context.getClickedPos().below()) instanceof RubinationAltarBlockEntity altar) {
            Player player = context.getPlayer();
            String refusal = altar.essenceRefusal(player);
            if (refusal != null && !altar.isOmenRefusal(refusal)) {
                if (player != null && !context.getLevel().isClientSide) {
                    player.displayClientMessage(Component.translatable(refusal), true);
                }
                return null;
            }
        }
        return this.defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (level.getBlockEntity(pos.below()) instanceof RubinationAltarBlockEntity altar) {
            Player giver = placer instanceof Player player ? player : null;
            if (!altar.acceptEssence(giver)) {
                dissipate(serverLevel, pos);
            }
            return;
        }
        if (placer instanceof Player player && !RubinousOmen.hasOmen(player)) {
            dissipate(serverLevel, pos);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!RubinousOmen.hasOmen(player)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos altarPos = pos.below();
        BlockState altarState = level.getBlockState(altarPos);
        if (altarState.getBlock() instanceof RubinationAltarBlock altarBlock
                && !stack.isEmpty()
                && (PocketwatchItem.isBroken(stack) || Hyperrubination.isEligible(level.registryAccess(), stack))) {
            return switch (altarBlock.use(altarState, level, altarPos, player, hand)) {
                case InteractionResult.SUCCESS -> ItemInteractionResult.SUCCESS;
                case InteractionResult.CONSUME -> ItemInteractionResult.CONSUME;
                default -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            };
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    /** Right clicking a flame takes it; one on an altar also collapses the realm. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!RubinousOmen.hasOmen(player)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack essence;
        if (level.getBlockEntity(pos.below()) instanceof RubinationAltarBlockEntity altar && altar.isHoldingEssence()) {
            essence = altar.removeEssence();
        } else {
            essence = new ItemStack(this);
            level.removeBlock(pos, false);
        }
        if (!essence.isEmpty()) {
            player.getInventory().placeItemBackInInventory(essence);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        return false;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) == 0 && RubinateEssenceRenderer.seesEssence()) {
            level.addParticle(RNParticleTypes.RUBY_SPIRIT.get(),
                    pos.getX() + 0.25 + random.nextDouble() * 0.5,
                    pos.getY() + 0.2 + random.nextDouble() * 0.6,
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5,
                    0.0, 0.02, 0.0);
        }
    }
}
