package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RubinousOmen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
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
        if (RubinousOmen.anyPlayerHasOmen(level.getServer())) {
            level.scheduleTick(pos, this, CHECK_INTERVAL);
            return;
        }
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        level.removeBlock(pos, false);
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
