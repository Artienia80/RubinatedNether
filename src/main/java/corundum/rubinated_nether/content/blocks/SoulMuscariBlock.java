package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Soul Muscari: a small, emissive (but not light-emitting) flower that grows on soul ground.
 * What counts as soul ground is data driven: {@link RNTags.Blocks#SOUL_MUSCARI_PLANTABLE}.
 */
public class SoulMuscariBlock extends BushBlock implements BonemealableBlock {
	public static final MapCodec<SoulMuscariBlock> CODEC = simpleCodec(SoulMuscariBlock::new);

	/** Horizontal/vertical search radius used when a soul-starved entity dies. */
	public static final int DEATH_GROW_RADIUS = 2;
	private static final int BONEMEAL_TRIES = 8;
	private static final int BONEMEAL_RADIUS = 2;
	private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

	public SoulMuscariBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BushBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Vec3 offset = state.getOffset(level, pos);
		return SHAPE.move(offset.x, offset.y, offset.z);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(RNTags.Blocks.SOUL_MUSCARI_PLANTABLE);
	}

	// ---- bone meal: the patch spreads onto nearby soul ground -------------------------------

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
		return true;
	}

	@Override
	public boolean isBonemealSuccess(net.minecraft.world.level.Level level, RandomSource random, BlockPos pos, BlockState state) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
		BlockState plant = RNBlocks.SOUL_MUSCARI.get().defaultBlockState();
		for (int i = 0; i < BONEMEAL_TRIES; i++) {
			BlockPos target = pos.offset(
					random.nextInt(BONEMEAL_RADIUS * 2 + 1) - BONEMEAL_RADIUS,
					random.nextInt(3) - 1,
					random.nextInt(BONEMEAL_RADIUS * 2 + 1) - BONEMEAL_RADIUS
			);
			if (isFree(level, target) && plant.canSurvive(level, target)) {
				level.setBlock(target, plant, Block.UPDATE_ALL);
				spawnSoulParticles(level, target);
			}
		}
	}

	// ---- growth when a soul-starved entity dies ----------------------------------------------

	/**
	 * Grows one Soul Muscari at {@code origin}, or at the closest valid spot within
	 * {@link #DEATH_GROW_RADIUS} blocks if the exact spot is taken or has unsuitable ground.
	 *
	 * @return true if a flower was placed
	 */
	public static boolean tryGrowNear(ServerLevel level, BlockPos origin) {
		BlockState plant = RNBlocks.SOUL_MUSCARI.get().defaultBlockState();
		List<BlockPos> candidates = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(
				origin.offset(-DEATH_GROW_RADIUS, -DEATH_GROW_RADIUS, -DEATH_GROW_RADIUS),
				origin.offset(DEATH_GROW_RADIUS, DEATH_GROW_RADIUS, DEATH_GROW_RADIUS))) {
			if (isFree(level, p) && plant.canSurvive(level, p)) {
				candidates.add(p.immutable());
			}
		}
		if (candidates.isEmpty()) {
			return false;
		}
		// random tie-break among equally close spots, then closest first
		Collections.shuffle(candidates, new java.util.Random(level.random.nextLong()));
		candidates.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));

		BlockPos chosen = candidates.get(0);
		level.setBlock(chosen, plant, Block.UPDATE_ALL);
		level.playSound(null, chosen, plant.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
		spawnSoulParticles(level, chosen);
		return true;
	}

	private static boolean isFree(ServerLevel level, BlockPos pos) {
		BlockState there = level.getBlockState(pos);
		return there.canBeReplaced() && there.getFluidState().isEmpty();
	}

	private static void spawnSoulParticles(ServerLevel level, BlockPos pos) {
		level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 10, 0.25, 0.2, 0.25, 0.02);
	}
}
