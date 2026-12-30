package corundum.rubinated_nether.content.world;

import corundum.rubinated_nether.content.RNBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs once per new Nether chunk, after every feature (ours, vanilla, other mods) has placed its magma.
 * Gives each magma vein at least one Molten Ruby Ore, favouring blocks exposed to air around Y 25-35.
 */
public final class MagmaRubySeeder {
	private static final int MAX_Y = 40;
	private static final int BEST_LOW = 25;
	private static final int BEST_HIGH = 35;
	private static final float EDGE_WEIGHT = 0.2F;       // efficiency at Y 0 and at Y 40
	private static final float EXPOSED_CHANCE = 0.12F;   // extra rubies on air-exposed magma, at best height

	private MagmaRubySeeder() {
	}

	private static float weight(int y) {
		if (y < BEST_LOW) return Mth.lerp((float) y / BEST_LOW, EDGE_WEIGHT, 1.0F);
		if (y > BEST_HIGH) return Mth.lerp((float) (y - BEST_HIGH) / (MAX_Y - BEST_HIGH), 1.0F, EDGE_WEIGHT);
		return 1.0F;
	}

	public static void seed(ChunkAccess chunk, long worldSeed) {
		ChunkPos origin = chunk.getPos();
		RandomSource random = RandomSource.create(worldSeed ^ origin.toLong() * 0x9E3779B97F4A7C15L);
		BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
		BlockState ruby = RNBlocks.MOLTEN_RUBY_ORE.get().defaultBlockState();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		// nothing above the cap
		for (int y = MAX_Y + 1; y < chunk.getMaxBuildHeight(); y++) {
			for (int x = 0; x < 16; x++) {
				for (int z = 0; z < 16; z++) {
					pos.set(origin.getMinBlockX() + x, y, origin.getMinBlockZ() + z);
					if (chunk.getBlockState(pos).is(ruby.getBlock())) chunk.setBlockState(pos, magma, false);
				}
			}
		}

		boolean[] seen = new boolean[(MAX_Y + 1) * 256];
		for (int start = 0; start < seen.length; start++) {
			if (seen[start] || !isVein(chunk, at(origin, start, pos), ruby)) continue;

			// flood fill one vein (diagonals count as touching)
			List<BlockPos> vein = new ArrayList<>();
			ArrayDeque<Integer> open = new ArrayDeque<>();
			seen[start] = true;
			open.add(start);
			while (!open.isEmpty()) {
				int i = open.poll();
				vein.add(at(origin, i, pos).immutable());
				int x = i & 15, z = i >> 4 & 15, y = i >> 8;
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = -1; dy <= 1; dy++) {
						for (int dz = -1; dz <= 1; dz++) {
							int nx = x + dx, ny = y + dy, nz = z + dz;
							if (nx < 0 || nx > 15 || nz < 0 || nz > 15 || ny < 0 || ny > MAX_Y) continue;
							int n = ny << 8 | nz << 4 | nx;
							if (seen[n] || !isVein(chunk, at(origin, n, pos), ruby)) continue;
							seen[n] = true;
							open.add(n);
						}
					}
				}
			}

			List<BlockPos> exposed = vein.stream().filter(p -> touchesAir(chunk, p)).toList();
			boolean visible = false;
			for (BlockPos p : exposed) {
				if (chunk.getBlockState(p).is(ruby.getBlock())) {
					visible = true;
				} else if (random.nextFloat() < EXPOSED_CHANCE * weight(p.getY())) {
					chunk.setBlockState(p, ruby, false);
					visible = true;
				}
			}
			if (visible) continue;
			// guarantee: an exposed ore if the vein shows at all, otherwise at least a buried one
			if (exposed.isEmpty() && vein.stream().anyMatch(p -> chunk.getBlockState(p).is(ruby.getBlock()))) continue;
			chunk.setBlockState(pick(exposed.isEmpty() ? vein : exposed, random), ruby, false);
		}
	}

	private static BlockPos pick(List<BlockPos> from, RandomSource random) {
		float total = 0;
		for (BlockPos p : from) total += weight(p.getY());
		float roll = random.nextFloat() * total;
		for (BlockPos p : from) {
			roll -= weight(p.getY());
			if (roll <= 0) return p;
		}
		return from.get(from.size() - 1);
	}

	private static BlockPos.MutableBlockPos at(ChunkPos origin, int i, BlockPos.MutableBlockPos pos) {
		return pos.set(origin.getMinBlockX() + (i & 15), i >> 8, origin.getMinBlockZ() + (i >> 4 & 15));
	}

	private static boolean isVein(ChunkAccess chunk, BlockPos pos, BlockState ruby) {
		BlockState state = chunk.getBlockState(pos);
		return state.is(Blocks.MAGMA_BLOCK) || state.is(ruby.getBlock());
	}

	/** Neighbours in other chunks are not looked at. */
	private static boolean touchesAir(ChunkAccess chunk, BlockPos pos) {
		ChunkPos origin = chunk.getPos();
		for (Direction direction : Direction.values()) {
			BlockPos next = pos.relative(direction);
			if (next.getX() >> 4 == origin.x && next.getZ() >> 4 == origin.z && chunk.getBlockState(next).isAir()) return true;
		}
		return false;
	}
}
