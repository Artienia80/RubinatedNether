package corundum.rubinated_nether.content.entity;

import corundum.rubinated_nether.content.RNBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

public class SoulSandWalkerNavigation extends GroundPathNavigation {
    public SoulSandWalkerNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new Evaluator();
        this.nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    public boolean isStableDestination(BlockPos pos) {
        return this.level.getBlockState(pos.below()).is(RNBlocks.SOUL_STARVED_SAND.get()) || super.isStableDestination(pos);
    }

    private static class Evaluator extends WalkNodeEvaluator {
        @Override
        public PathType getPathType(PathfindingContext context, int x, int y, int z) {
            if (context.level().getBlockState(new BlockPos(x, y, z)).is(RNBlocks.SOUL_STARVED_SAND.get())) {
                return PathType.BLOCKED;
            }
            return super.getPathType(context, x, y, z);
        }
    }
}
