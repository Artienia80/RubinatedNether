package corundum.rubinated_nether.content.entity.goals;

import corundum.rubinated_nether.content.TarnishStage;
import corundum.rubinated_nether.content.blocks.BronzeSpringBlock;
import corundum.rubinated_nether.content.blocks.TarnishingBronzeVentBlock;
import corundum.rubinated_nether.content.entity.BronzeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

public class BronzeVerticalAssistGoal extends Goal {
    private static final double MIN_HEIGHT_GAP = 1.95;
    private static final double SEARCH_RADIUS = 32.0;
    private static final int SEARCH_DOWN = 16;
    private static final int SCAN_INTERVAL = 20;
    private static final int MAX_PATH_CHECKS = 5;
    private static final double LANDING_MARGIN = 0.3;
    private static final double LANDING_SLACK = 1.5;
    private static final double APPROACH_SPEED = 1.2;
    private static final double CLOSE_DISTANCE = 1.5;
    private static final double ARRIVE_DISTANCE = 0.4;
    private static final double AIR_ACCEL = 0.06;
    private static final double MAX_AIR_SPEED = 0.3;
    private static final double VENT_EXIT_MARGIN = 0.3;
    private static final double VENT_ESCAPE_RADIUS = 1.0;
    private static final double VENT_EXIT_ACCEL = 0.1;
    private static final int VENT_STALL_TICKS = 6;
    private static final int APPROACH_TIMEOUT = 300;
    private static final int LAUNCH_TIMEOUT = 40;
    private static final int AIRBORNE_TIMEOUT = 1200;

    private enum Kind { SPRING, VENT }

    private enum Phase { APPROACH, LAUNCH, AIRBORNE }

    private record Launcher(BlockPos pos, Kind kind, double distance) {}

    private final BronzeEntity entity;
    private Kind kind;
    private Phase phase = Phase.APPROACH;
    private BlockPos launcherPos;
    private double columnTop;
    private int phaseTicks;
    private int repathDelay;
    private int pathFailures;
    private int stallTicks;
    private int exitTicks;
    private boolean exiting;
    private int nextScanTick;

    public BronzeVerticalAssistGoal(BronzeEntity entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private LivingEntity validTarget() {
        if (entity.getTarnishLevel() != TarnishStage.UNAFFECTED || entity.isBurrowed() || entity.isCrystallized()) {
            return null;
        }
        LivingEntity target = entity.getTarget();
        if (target == null || !target.isAlive() || BronzeEntity.isSoothed(target)) {
            return null;
        }
        if (corundum.rubinated_nether.utils.RealmIsolation.isRealmed(target) || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return null;
        }
        return target;
    }

    @Override
    public boolean canUse() {
        if (entity.tickCount < nextScanTick) {
            return false;
        }
        LivingEntity target = validTarget();
        if (target == null || !entity.onGround() || entity.isInWater() || !target.onGround()) {
            return false;
        }
        if (target.getY() - entity.getY() < MIN_HEIGHT_GAP) {
            return false;
        }

        nextScanTick = entity.tickCount + SCAN_INTERVAL;

        Launcher launcher = findLauncher(target);
        if (launcher == null) {
            return false;
        }

        this.launcherPos = launcher.pos();
        this.kind = launcher.kind();
        return true;
    }

    private Launcher findLauncher(LivingEntity target) {
        Level level = entity.level();
        BlockPos origin = entity.blockPosition();
        int radius = Mth.ceil(SEARCH_RADIUS);

        int minX = origin.getX() - radius;
        int maxX = origin.getX() + radius;
        int minZ = origin.getZ() - radius;
        int maxZ = origin.getZ() + radius;
        int minY = Math.max(level.getMinBuildHeight(), origin.getY() - SEARCH_DOWN);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(target.getY() - 1.5));
        if (minY > maxY) {
            return null;
        }

        Predicate<BlockState> isAssist = state ->
                state.getBlock() instanceof BronzeSpringBlock || state.getBlock() instanceof TarnishingBronzeVentBlock;
        double maxDistanceSq = SEARCH_RADIUS * SEARCH_RADIUS;
        List<Launcher> candidates = new ArrayList<>();

        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }

                int fromX = Math.max(minX, chunkX << 4);
                int toX = Math.min(maxX, (chunkX << 4) + 15);
                int fromZ = Math.max(minZ, chunkZ << 4);
                int toZ = Math.min(maxZ, (chunkZ << 4) + 15);

                for (int sectionY = minY >> 4; sectionY <= maxY >> 4; sectionY++) {
                    int index = chunk.getSectionIndexFromSectionY(sectionY);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(isAssist)) {
                        continue;
                    }

                    int fromY = Math.max(minY, sectionY << 4);
                    int toY = Math.min(maxY, (sectionY << 4) + 15);
                    for (int y = fromY; y <= toY; y++) {
                        for (int z = fromZ; z <= toZ; z++) {
                            for (int x = fromX; x <= toX; x++) {
                                BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                                if (!isAssist.test(state)) {
                                    continue;
                                }
                                BlockPos pos = new BlockPos(x, y, z);
                                double distance = pos.distSqr(origin);
                                if (distance > maxDistanceSq) {
                                    continue;
                                }
                                Kind found = usableKind(level, pos, state, target);
                                if (found != null) {
                                    candidates.add(new Launcher(pos, found, distance));
                                }
                            }
                        }
                    }
                }
            }
        }

        candidates.sort(Comparator.comparingDouble(Launcher::distance));

        PathNavigation navigation = entity.getNavigation();
        int checks = 0;
        for (Launcher candidate : candidates) {
            if (candidate.distance() <= 4.0) {
                return candidate;
            }
            if (checks++ >= MAX_PATH_CHECKS) {
                break;
            }
            Path path = navigation.createPath(candidate.pos().above(), 0);
            if (path != null && path.canReach()) {
                return candidate;
            }
        }
        return null;
    }

    private Kind usableKind(Level level, BlockPos pos, BlockState state, LivingEntity target) {
        double needed = target.getY() - (pos.getY() + 1) + LANDING_MARGIN;
        int airTicks;
        Kind found;

        if (state.getBlock() instanceof BronzeSpringBlock spring) {
            if (state.getValue(BronzeSpringBlock.FACING) != Direction.UP || state.getValue(BronzeSpringBlock.EXTENDED)) {
                return null;
            }
            if (!hasHeadroom(level, pos.above())) {
                return null;
            }
            airTicks = spring.simulateLaunch(needed);
            found = Kind.SPRING;
        } else if (state.getBlock() instanceof TarnishingBronzeVentBlock vent) {
            if (state.getValue(TarnishingBronzeVentBlock.FACING) != Direction.UP || !vent.isPushingActive(state)) {
                return null;
            }
            if (TarnishingBronzeVentBlock.isFaceBlocked(level, pos, Direction.UP) || !hasHeadroom(level, pos.above())) {
                return null;
            }
            airTicks = vent.simulateLift(level, pos, state, needed);
            found = Kind.VENT;
        } else {
            return null;
        }

        if (airTicks < 0) {
            return null;
        }
        double dx = target.getX() - (pos.getX() + 0.5);
        double dz = target.getZ() - (pos.getZ() + 0.5);
        double reach = airTicks * MAX_AIR_SPEED * 0.85 + LANDING_SLACK;
        return dx * dx + dz * dz <= reach * reach ? found : null;
    }

    private boolean hasHeadroom(Level level, BlockPos feet) {
        int height = Mth.ceil(entity.getBbHeight());
        for (int i = 0; i < height; i++) {
            BlockPos check = feet.above(i);
            if (!level.getBlockState(check).getCollisionShape(level, check).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private boolean launcherStillValid() {
        BlockState state = entity.level().getBlockState(launcherPos);
        if (kind == Kind.SPRING) {
            return state.getBlock() instanceof BronzeSpringBlock
                    && state.getValue(BronzeSpringBlock.FACING) == Direction.UP;
        }
        return state.getBlock() instanceof TarnishingBronzeVentBlock vent
                && state.getValue(TarnishingBronzeVentBlock.FACING) == Direction.UP
                && vent.isPushingActive(state);
    }

    @Override
    public boolean canContinueToUse() {
        if (launcherPos == null) {
            return false;
        }
        if (phase == Phase.AIRBORNE) {
            return phaseTicks <= AIRBORNE_TIMEOUT;
        }
        if (validTarget() == null || !launcherStillValid()) {
            return false;
        }
        return switch (phase) {
            case APPROACH -> phaseTicks <= APPROACH_TIMEOUT;
            case LAUNCH -> phaseTicks <= LAUNCH_TIMEOUT;
            case AIRBORNE -> true;
        };
    }

    @Override
    public void start() {
        this.phase = Phase.APPROACH;
        this.phaseTicks = 0;
        this.repathDelay = 0;
        this.pathFailures = 0;
        this.stallTicks = 0;
        this.exitTicks = 0;
        this.exiting = false;
        BlockState state = entity.level().getBlockState(launcherPos);
        if (state.getBlock() instanceof TarnishingBronzeVentBlock vent) {
            this.columnTop = launcherPos.getY() + 1 + vent.getFrontRange(entity.level(), launcherPos, state);
        } else {
            this.columnTop = 0.0;
        }
    }

    @Override
    public void tick() {
        LivingEntity target = entity.getTarget();
        phaseTicks++;
        if (target != null) {
            entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (phase != Phase.AIRBORNE && !entity.onGround() && entity.getDeltaMovement().y > 0.1) {
            beginAirborne();
        }

        switch (phase) {
            case APPROACH -> tickApproach();
            case LAUNCH -> tickLaunch();
            case AIRBORNE -> tickAirborne(target);
        }
    }

    private void beginLaunch() {
        entity.getNavigation().stop();
        phase = Phase.LAUNCH;
        phaseTicks = 0;
    }

    private void beginAirborne() {
        entity.getNavigation().stop();
        phase = Phase.AIRBORNE;
        phaseTicks = 0;
        stallTicks = 0;
        exitTicks = 0;
        exiting = kind == Kind.SPRING;
    }

    private void tickApproach() {
        double cx = launcherPos.getX() + 0.5;
        double cz = launcherPos.getZ() + 0.5;
        double standY = launcherPos.getY() + 1;
        double dx = cx - entity.getX();
        double dz = cz - entity.getZ();
        double horizontalSq = dx * dx + dz * dz;

        if (horizontalSq > CLOSE_DISTANCE * CLOSE_DISTANCE) {
            if (--repathDelay <= 0) {
                repathDelay = 10;
                Path path = entity.getNavigation().createPath(launcherPos.above(), 0);
                if (path != null) {
                    pathFailures = 0;
                    entity.getNavigation().moveTo(path, APPROACH_SPEED);
                } else if (++pathFailures >= 3) {
                    phaseTicks = APPROACH_TIMEOUT + 1;
                    return;
                }
            }
        } else {
            entity.getNavigation().stop();
            entity.getMoveControl().setWantedPosition(cx, standY, cz, APPROACH_SPEED);
        }

        boolean centered = horizontalSq < ARRIVE_DISTANCE * ARRIVE_DISTANCE;
        if (centered && entity.onGround() && Math.abs(entity.getY() - standY) < 0.6) {
            beginLaunch();
        }
    }

    private void tickLaunch() {
        if (kind == Kind.SPRING) {
            Level level = entity.level();
            BlockState state = level.getBlockState(launcherPos);
            if (state.getBlock() instanceof BronzeSpringBlock spring
                    && spring.triggerLaunch(level, launcherPos, state, entity)) {
                beginAirborne();
            }
            return;
        }

        recenter();
    }

    private void tickAirborne(LivingEntity target) {
        if (entity.onGround() && phaseTicks > 5) {
            phaseTicks = AIRBORNE_TIMEOUT + 1;
            return;
        }

        if (!exiting) {
            Vec3 motion = entity.getDeltaMovement();
            if (!entity.onGround() && Math.abs(motion.y) < 0.03) {
                stallTicks++;
            } else {
                stallTicks = 0;
            }
            boolean atTop = entity.getY() >= columnTop - VENT_EXIT_MARGIN;
            boolean atLedge = target != null && entity.getY() >= target.getY() - 0.1
                    && entity.getY() > launcherPos.getY() + 1.5;
            if (atTop || atLedge || stallTicks >= VENT_STALL_TICKS) {
                exiting = true;
            } else {
                recenter();
                return;
            }
        }

        exitTicks++;
        double cx = launcherPos.getX() + 0.5;
        double cz = launcherPos.getZ() + 0.5;
        double fromVentX = entity.getX() - cx;
        double fromVentZ = entity.getZ() - cz;
        boolean insideColumn = kind == Kind.VENT
                && fromVentX * fromVentX + fromVentZ * fromVentZ < VENT_ESCAPE_RADIUS * VENT_ESCAPE_RADIUS;

        double dirX = 0.0;
        double dirZ = 0.0;
        boolean haveDirection = false;
        if (target != null) {
            dirX = target.getX() - entity.getX();
            dirZ = target.getZ() - entity.getZ();
            double targetFromVentX = target.getX() - cx;
            double targetFromVentZ = target.getZ() - cz;
            boolean targetClearOfColumn = targetFromVentX * targetFromVentX + targetFromVentZ * targetFromVentZ
                    >= 2.25;
            haveDirection = !insideColumn || targetClearOfColumn;
        }
        if (!haveDirection) {
            dirX = fromVentX;
            dirZ = fromVentZ;
            if (dirX * dirX + dirZ * dirZ < 1.0E-4) {
                dirX = 1.0;
                dirZ = 0.0;
            }
        }

        double horizontal = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (horizontal < 0.3) {
            return;
        }

        Vec3 motion = entity.getDeltaMovement();
        double accel = insideColumn ? VENT_EXIT_ACCEL : AIR_ACCEL;
        double mx = motion.x + dirX / horizontal * accel;
        double mz = motion.z + dirZ / horizontal * accel;
        double speed = Math.sqrt(mx * mx + mz * mz);
        if (speed > MAX_AIR_SPEED) {
            mx = mx / speed * MAX_AIR_SPEED;
            mz = mz / speed * MAX_AIR_SPEED;
        }
        entity.setDeltaMovement(mx, motion.y, mz);
        entity.hasImpulse = true;
    }

    private void recenter() {
        double dx = launcherPos.getX() + 0.5 - entity.getX();
        double dz = launcherPos.getZ() + 0.5 - entity.getZ();
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * 0.6 + dx * 0.1, motion.y, motion.z * 0.6 + dz * 0.1);
        entity.hasImpulse = true;
    }

    @Override
    public void stop() {
        entity.getNavigation().stop();
        launcherPos = null;
        exiting = false;
    }
}
