package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.content.RNTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

public final class RealmFloat {
    public static final float ACCELERATION = 0.05F;
    public static final double VERTICAL_SPEED = 0.3;
    private static volatile boolean clientFloating;

    private RealmFloat() {
    }

    public static boolean isClientFloating() {
        return clientFloating;
    }

    public static void setClientFloating(boolean floating) {
        clientFloating = floating;
    }

    public static boolean isFloating(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (entity.level().isClientSide()) {
            return player.isLocalPlayer() && clientFloating;
        }
        return RealmIsolation.isRealmed(entity);
    }

    public static void travel(LivingEntity self, Vec3 input) {
        if (!self.level().isClientSide()) {
            return;
        }
        self.moveRelative(ACCELERATION * (self.isSprinting() ? 2.0F : 1.0F), input);
        self.move(MoverType.SELF, self.getDeltaMovement());
        Vec3 motion = self.getDeltaMovement();
        self.setDeltaMovement(motion.x * 0.91, motion.y, motion.z * 0.91);
        self.calculateEntityAnimation(false);
    }

    public static Vec3 collideWithAltars(Entity entity, Vec3 movement) {
        Level level = entity.level();
        AABB box = entity.getBoundingBox();
        AABB sweep = box.expandTowards(movement);
        BlockPos min = BlockPos.containing(sweep.minX, sweep.minY, sweep.minZ);
        BlockPos max = BlockPos.containing(sweep.maxX, sweep.maxY, sweep.maxZ);
        List<VoxelShape> shapes = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(RNTags.Blocks.REALM_IMMUNE)) {
                VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.of(entity));
                if (!shape.isEmpty()) {
                    shapes.add(shape.move(pos.getX(), pos.getY(), pos.getZ()));
                }
            }
        }
        if (shapes.isEmpty()) {
            return movement;
        }
        double x = movement.x;
        double y = movement.y;
        double z = movement.z;
        AABB current = box;
        if (y != 0.0) {
            y = Shapes.collide(Direction.Axis.Y, current, shapes, y);
            if (y != 0.0) {
                current = current.move(0.0, y, 0.0);
            }
        }
        boolean zFirst = Math.abs(x) < Math.abs(z);
        if (zFirst && z != 0.0) {
            z = Shapes.collide(Direction.Axis.Z, current, shapes, z);
            if (z != 0.0) {
                current = current.move(0.0, 0.0, z);
            }
        }
        if (x != 0.0) {
            x = Shapes.collide(Direction.Axis.X, current, shapes, x);
            if (!zFirst && x != 0.0) {
                current = current.move(x, 0.0, 0.0);
            }
        }
        if (!zFirst && z != 0.0) {
            z = Shapes.collide(Direction.Axis.Z, current, shapes, z);
        }
        return new Vec3(x, y, z);
    }
}
