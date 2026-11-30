package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.content.RubinousOmen;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class RubinateEssenceBlock extends Block {
    public static final MapCodec<RubinateEssenceBlock> CODEC = simpleCodec(RubinateEssenceBlock::new);
    private static final int CHECK_INTERVAL = 40;

    public RubinateEssenceBlock(Properties properties) {
        super(properties);
    }

    public static void dissipate(ServerLevel level, BlockPos pos) {
        burst(level, pos);
        level.removeBlock(pos, false);
    }

    public static void burst(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        level.sendParticles(RNParticleTypes.RUBY_SPIRIT.get(), x, pos.getY() + 0.4, z, 10, 0.25, 0.3, 0.25, 0.02);
        level.sendParticles(RNParticleTypes.RUBY_AURA.get(), x, pos.getY() + 0.3, z, 8, 0.25, 0.2, 0.25, 0.0);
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
        if (placer instanceof Player player && !RubinousOmen.hasOmen(player)) {
            dissipate(serverLevel, pos);
            return;
        }
        if (level.getBlockEntity(pos.below()) instanceof RubinationAltarBlockEntity altar) {
            Player giver = placer instanceof Player player ? player : null;
            if (!altar.acceptEssence(giver)) {
                dissipate(serverLevel, pos);
            }
        }
    }

    /** Right clicking a flame that sits on an altar takes it back and collapses the realm. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos.below()) instanceof RubinationAltarBlockEntity altar) || !altar.isHoldingEssence()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack essence = altar.removeEssence();
        if (!essence.isEmpty()) {
            player.getInventory().placeItemBackInInventory(essence);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, CHECK_INTERVAL);
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // On an altar the altar itself decides when the flame burns out
        if (level.getBlockEntity(pos.below()) instanceof RubinationAltarBlockEntity altar && altar.isHoldingEssence()) {
            level.scheduleTick(pos, this, CHECK_INTERVAL);
            return;
        }
        if (RubinousOmen.anyPlayerHasOmen(level.getServer())) {
            level.scheduleTick(pos, this, CHECK_INTERVAL);
            return;
        }
        dissipate(level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.FLAME,
                    pos.getX() + 0.25 + random.nextDouble() * 0.5,
                    pos.getY() + 0.2 + random.nextDouble() * 0.6,
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5,
                    0.0, 0.02, 0.0);
        }
    }
}
