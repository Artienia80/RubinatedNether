package corundum.rubinated_nether.content.entity.goals;

import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNSoundEvents;
import corundum.rubinated_nether.content.TarnishStage;
import corundum.rubinated_nether.content.entity.BronzeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class DiscoloredRamGoal extends Goal {
    private final BronzeEntity entity;
    private Player target;

    private int phase = 0;
    private int phaseTicks = 0;
    private Vec3 dashDirection = Vec3.ZERO;
    // How long it stands still with its rod out, tracking the player, before ramming (30 ticks = 1.5s)
    private static final int AIM_TIME = 30;
    // Max degrees per tick it can turn to keep facing the player while aiming
    private static final float AIM_TURN_SPEED = 30.0F;
    private static final int DASH_TIME = 10;
    private static final int MAX_DASH_TIME = 24;
    private static final double ATTACK_RANGE = 25.0;
    private static final double JUMP_IMPULSE = 0.42;
    private int dashTime = DASH_TIME;
    private boolean hopping = false;
    private static final int COOLDOWN = 80;
    private static final double RAM_SPEED = 1.2;
    private boolean isStunned = false;
    private int stunTicks = 0;
    private static final int STUN_DURATION = 40;
    private static final double ROD_ORIGIN_HEIGHT = 1.0625;
    private static final double ROD_REACH = 3.0;
    private static final double PITCHED_RAM = 0.3;
    private static final double DIVE_RAM = -0.3;
    private static final double FLAT_RAM_HEIGHT = 1.0;
    private static final double LINE_START_SKIP = 0.6;
    private static final double END_CLEARANCE = 1.5;
    private static final double LINE_STEP = 0.4;
    private static final int MIN_ARC_TICKS = 4;
    private static final int MAX_ARC_TICKS = 44;
    private static final double MAX_ARC_VY = 1.6;
    private static final double HIT_REACH = 1.5;
    private static final double HIT_BODY_MARGIN = 0.1;
    private static final int HIT_HOLD_TICKS = 6;
    private static final int PIERCE_TAIL_TICKS = 6;
    private static final int MAX_PIERCE_DASH_TICKS = 48;
    private final java.util.Set<java.util.UUID> pierced = new java.util.HashSet<>();
    private static final double STEEP_ANGLE_TAN = Math.tan(Math.toRadians(75.0));
    private static final double SIDESTEP_ANGLE_TAN = Math.tan(Math.toRadians(60.0));
    private static final double STEEP_MIN_HEIGHT = 1.5;
    private static final int SIDESTEP_TIMEOUT = 40;
    private static final double SIDESTEP_SPEED = 1.3;
    private net.minecraft.world.level.pathfinder.Path sidestepPath;
    private Vec3 sidestepSpot;
    private boolean lineMode = false;
    private boolean arcMode = false;
    private double arcVy0;
    private double arcSpeed;
    private double arcDirX;
    private double arcDirZ;
    private int arcTick;
    private boolean airborneSeen;

    public DiscoloredRamGoal(BronzeEntity entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean isStunned() {
        return isStunned;
    }

    private Vec3 rodOrigin() {
        return entity.position().add(0.0, ROD_ORIGIN_HEIGHT, 0.0);
    }

    private Vec3 targetCenter() {
        return target.getBoundingBox().getCenter();
    }

    public boolean isDivingRam() {
        return phase == 2 && (arcMode || dashDirection.y < DIVE_RAM);
    }

    private void lookAt(Vec3 point, float yawSpeed, float pitchSpeed) {
        entity.getLookControl().setLookAt(point.x, point.y, point.z, yawSpeed, pitchSpeed);
    }

    @Override
    public boolean canUse() {
        if (!entity.getTarnishLevel().equals(TarnishStage.DISCOLORED)) return false;
        if (entity.getRamCooldown() > 0) return false;

        Player player = entity.level().getNearestPlayer(entity.getX(), entity.getY(), entity.getZ(), ATTACK_RANGE, e -> !e.isSpectator() && !BronzeEntity.isSoothed(e));
        if (player != null && entity.hasLineOfSight(player) && !player.isCreative()) {
            target = player;
            return true;
        }

        return false;
    }

    @Override
    public void start() {
        phaseTicks = 0;
        lineMode = false;
        arcMode = false;
        sidestepPath = null;
        sidestepSpot = null;
        entity.getNavigation().stop();
        if (isSteep() && planSidestep()) {
            phase = 3;
            entity.getNavigation().moveTo(sidestepPath, SIDESTEP_SPEED);
        } else {
            beginAim();
        }
    }

    private void beginAim() {
        phase = 1;
        phaseTicks = 0;
        sidestepPath = null;
        sidestepSpot = null;
        entity.getNavigation().stop();
        entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
        // Put the rod into ram position right away so the whole aiming phase is visibly a wind-up
        if (!entity.level().isClientSide) {
            entity.level().broadcastEntityEvent(entity, BronzeEntity.RAM_START);
            playSound(RNSoundEvents.BRONZE_RAM_CHARGE.get(), 1.2F);
        }
    }

    private void playSound(net.minecraft.sounds.SoundEvent sound, float volume) {
        entity.level().playSound(null, entity.blockPosition(), sound, net.minecraft.sounds.SoundSource.HOSTILE, volume, 0.95F + entity.getRandom().nextFloat() * 0.1F);
    }

    // The player is almost straight overhead: ramming up at that angle is awkward, so prefer stepping aside first.
    private boolean isSteep() {
        Vec3 delta = targetCenter().subtract(rodOrigin());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        return delta.y >= STEEP_MIN_HEIGHT && delta.y > horizontal * STEEP_ANGLE_TAN;
    }

    private boolean planSidestep() {
        Level level = entity.level();
        Vec3 center = targetCenter();
        double rise = center.y - rodOrigin().y;
        double radius = rise / SIDESTEP_ANGLE_TAN;

        java.util.List<BlockPos> spots = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            double angle = i * (Math.PI / 6.0);
            BlockPos pos = BlockPos.containing(center.x + Math.cos(angle) * radius, entity.getY(), center.z + Math.sin(angle) * radius);
            if (level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) continue;
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) continue;
            if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;
            spots.add(pos);
        }
        spots.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(entity.blockPosition())));

        int checks = 0;
        for (BlockPos pos : spots) {
            if (checks++ >= 4) break;
            net.minecraft.world.level.pathfinder.Path path = entity.getNavigation().createPath(pos, 0);
            if (path != null && path.canReach()) {
                sidestepPath = path;
                sidestepSpot = Vec3.atBottomCenterOf(pos);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (!entity.getTarnishLevel().equals(TarnishStage.DISCOLORED)) return false;
        if (phase == 2) return true;
        return (phase > 0 || isStunned) && target != null && target.isAlive() && !BronzeEntity.isSoothed(target);
    }

    @Override
    public void tick() {
        if (isStunned) {
            stunTicks--;
            entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
            if (stunTicks <= 0) {
                isStunned = false;
                entity.setRamCooldown(COOLDOWN);
                if (!entity.level().isClientSide) {
                    entity.level().broadcastEntityEvent(entity, (byte) 73);
                }
                stop();
            }
            return;
        }

        if (target == null) return;
        if (!entity.getTarnishLevel().equals(TarnishStage.DISCOLORED)) {
            stop();
            return;
        }

        switch (phase) {
            case 3:
                phaseTicks++;
                entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
                boolean arrived = sidestepSpot != null
                        && entity.position().distanceToSqr(sidestepSpot.x, entity.getY(), sidestepSpot.z) < 0.6 * 0.6;
                if (arrived || phaseTicks > SIDESTEP_TIMEOUT || entity.getNavigation().isDone() || !isSteep()) {
                    beginAim();
                }
                break;

            case 1:
                // Stay still, keep the whole body (not just the head) turned toward the player
                entity.getNavigation().stop();
                entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
                aimAt(targetCenter().subtract(rodOrigin()).normalize(), AIM_TURN_SPEED, false);

                phaseTicks++;
                if (phaseTicks >= AIM_TIME) {
                    dashDirection = targetCenter().subtract(rodOrigin()).normalize();
                    aimAt(dashDirection, 0.0F, true);

                    double dashDistance = targetCenter().distanceTo(rodOrigin());
                    dashTime = Mth.clamp(Mth.ceil(dashDistance / RAM_SPEED) + 3, DASH_TIME, MAX_DASH_TIME);
                    hopping = false;
                    pierced.clear();
                    planRam();
                    phase = 2;
                    phaseTicks = 0;
                    playSound(RNSoundEvents.BRONZE_RAM_LAUNCH.get(), 1.4F);
                }
                break;

            case 2:
                if (arcMode) {
                    double vy = arcTick == 0 ? arcVy0 : entity.getDeltaMovement().y;
                    Vec3 arcVelocity = new Vec3(arcDirX * arcSpeed, vy, arcDirZ * arcSpeed);
                    entity.setDeltaMovement(arcVelocity);
                    entity.hasImpulse = true;
                    dashDirection = arcVelocity.normalize();
                    arcTick++;
                    if (!entity.onGround()) airborneSeen = true;
                } else if (lineMode) {
                    entity.setDeltaMovement(dashDirection.scale(RAM_SPEED));
                    entity.hasImpulse = true;
                } else {
                    Vec3 dashVelocity = dashDirection.scale(RAM_SPEED);
                    boolean grounded = entity.onGround();
                    double dashY = dashVelocity.y;
                    if (grounded && !isDivingRam() && (gapAhead() || entity.horizontalCollision)) {
                        dashY = JUMP_IMPULSE;
                        hopping = true;
                    } else if (hopping && !grounded) {
                        dashY = entity.horizontalCollision ? JUMP_IMPULSE : entity.getDeltaMovement().y;
                    } else {
                        if (grounded) hopping = false;
                        if (dashY > 0.0) dashY = entity.getDeltaMovement().y;
                    }
                    dashVelocity = new Vec3(dashVelocity.x, dashY, dashVelocity.z);
                    entity.setDeltaMovement(dashVelocity);
                }
                aimAt(dashDirection, 0.0F, true);

                Vec3 rodStart = rodOrigin();
                Vec3 rodTip = rodStart.add(dashDirection.scale(HIT_REACH));
                AABB bodyBox = entity.getBoundingBox().inflate(HIT_BODY_MARGIN);
                AABB hitArea = bodyBox.minmax(new AABB(rodStart, rodTip)).inflate(1.0);

                java.util.List<net.minecraft.world.entity.LivingEntity> nearbyEntities = entity.level().getEntitiesOfClass(
                        net.minecraft.world.entity.LivingEntity.class,
                        hitArea,
                        e -> e != entity && e.isAlive() && !e.isSpectator()
                );

                for (net.minecraft.world.entity.LivingEntity hitEntity : nearbyEntities) {
                    if (pierced.contains(hitEntity.getUUID())) continue;

                    AABB victimBox = hitEntity.getBoundingBox();
                    boolean touching = victimBox.intersects(bodyBox)
                            || victimBox.contains(rodStart)
                            || victimBox.clip(rodStart, rodTip).isPresent();
                    if (!touching) continue;

                    boolean shouldStun = false;
                    if (hitEntity instanceof Player player && player.isBlocking()) {
                        Vec3 attackDir = entity.position().subtract(player.position()).normalize();
                        Vec3 lookVec = player.getLookAngle().normalize();
                        double dot = attackDir.dot(lookVec);

                        if (dot > 0.3) {
                            shouldStun = true;
                        }
                    }

                    pierced.add(hitEntity.getUUID());
                    BronzeEntity.hurtWithSinnerDrop(hitEntity, entity.damageSources().mobAttack(entity), 6.0F);

                    if (shouldStun) {
                        if (hitEntity instanceof Player player) {
                            player.getCooldowns().addCooldown(player.getUseItem().getItem(), 50);
                            player.stopUsingItem();
                        }
                        triggerStun();
                        entity.holdAfterRam(HIT_HOLD_TICKS);
                        return;
                    }

                    hitEntity.knockback(0.5, -dashDirection.x, -dashDirection.z);

                    // Keep going: a hit never ends the ram, so it plows through a whole wave.
                    dashTime = Math.min(MAX_PIERCE_DASH_TICKS, Math.max(dashTime, phaseTicks + PIERCE_TAIL_TICKS));
                }

                if (arcMode && airborneSeen && entity.onGround() && arcTick > 3) {
                    stop();
                    return;
                }

                phaseTicks++;
                if (phaseTicks >= dashTime) {
                    stop();
                }
                break;
        }
    }

    private void planRam() {
        lineMode = false;
        arcMode = false;
        arcTick = 0;
        airborneSeen = false;

        Vec3 start = entity.position();
        Vec3 goal = targetCenter().subtract(0.0, ROD_ORIGIN_HEIGHT, 0.0);
        if (Math.abs(goal.y - start.y) <= FLAT_RAM_HEIGHT) return;

        if (lineClear(start, goal)) {
            lineMode = true;
            dashDirection = goal.subtract(start).normalize();
            faceHorizontal(dashDirection);
            return;
        }
        if (planArc(start, goal)) {
            arcMode = true;
            faceHorizontal(new Vec3(arcDirX, 0.0, arcDirZ));
        }
    }

    private void faceHorizontal(Vec3 direction) {
        if (direction.x * direction.x + direction.z * direction.z < 1.0E-4) return;
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * (180F / Math.PI)) - 90F;
        entity.setYRot(yaw);
        entity.yBodyRot = yaw;
        entity.yHeadRot = yaw;
    }

    private boolean lineClear(Vec3 start, Vec3 goal) {
        Level level = entity.level();
        Vec3 delta = goal.subtract(start);
        double length = delta.length();
        if (length < 1.0E-3) return true;
        AABB box = entity.getBoundingBox();
        int steps = Math.max(1, (int) (length / LINE_STEP));
        for (int i = 1; i <= steps; i++) {
            double along = length * i / steps;
            if (along < LINE_START_SKIP) continue;
            if (length - along < END_CLEARANCE) break;
            if (!level.noCollision(entity, box.move(delta.scale((double) i / steps)))) {
                return false;
            }
        }
        return true;
    }

    private boolean planArc(Vec3 start, Vec3 goal) {
        Level level = entity.level();
        double dx = goal.x - start.x;
        double dz = goal.z - start.z;
        double dy = goal.y - start.y;
        double distance = Math.sqrt(dx * dx + dz * dz);
        double dirX = distance > 1.0E-3 ? dx / distance : 0.0;
        double dirZ = distance > 1.0E-3 ? dz / distance : 0.0;
        AABB box = entity.getBoundingBox();
        int minTicks = Math.max(MIN_ARC_TICKS, Mth.ceil(distance / RAM_SPEED));

        for (int n = minTicks; n <= MAX_ARC_TICKS; n++) {
            double lift = (1.0 - Math.pow(0.98, n)) / 0.02;
            double drop = ballisticHeight(0.0, n);
            double vy0 = (dy - drop) / lift;
            if (vy0 > MAX_ARC_VY || vy0 < -MAX_ARC_VY) continue;

            double speed = distance / n;
            double y = 0.0;
            double vy = vy0;
            boolean clear = true;
            for (int k = 1; k <= n && clear; k++) {
                y += vy;
                vy = (vy - 0.08) * 0.98;
                double ox = dirX * speed * k;
                double oz = dirZ * speed * k;
                double rx = dx - ox;
                double rz = dz - oz;
                double ry = dy - y;
                if (Math.sqrt(rx * rx + rz * rz + ry * ry) < END_CLEARANCE) break;
                clear = level.noCollision(entity, box.move(ox, y, oz));
            }
            if (!clear) continue;

            arcVy0 = vy0;
            arcSpeed = speed;
            arcDirX = dirX;
            arcDirZ = dirZ;
            dashTime = n + 10;
            dashDirection = new Vec3(dirX * speed, vy0, dirZ * speed).normalize();
            return true;
        }
        return false;
    }

    private static double ballisticHeight(double vy0, int ticks) {
        double y = 0.0;
        double vy = vy0;
        for (int i = 0; i < ticks; i++) {
            y += vy;
            vy = (vy - 0.08) * 0.98;
        }
        return y;
    }

    private boolean solidAt(double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y, z);
        return !entity.level().getBlockState(pos).getCollisionShape(entity.level(), pos).isEmpty();
    }

    private boolean floorBelow(double x, double z) {
        return solidAt(x, entity.getY() - 0.5, z) || solidAt(x, entity.getY() - 1.5, z);
    }

    private boolean gapAhead() {
        double length = Math.sqrt(dashDirection.x * dashDirection.x + dashDirection.z * dashDirection.z);
        if (length < 1.0E-4) return false;
        double hx = dashDirection.x / length;
        double hz = dashDirection.z / length;

        boolean gap = false;
        for (double d = 0.8; d <= 1.6; d += 0.8) {
            if (!floorBelow(entity.getX() + hx * d, entity.getZ() + hz * d)) {
                gap = true;
                break;
            }
        }
        if (!gap) return false;

        for (double d = 2.4; d <= 6.4; d += 0.8) {
            if (floorBelow(entity.getX() + hx * d, entity.getZ() + hz * d)) return true;
        }
        return false;
    }

    // Turns the whole body and head to look exactly along `direction` (measured from the rod origin), so the rods
    // and the head always agree. A negative or zero speed with snap=true turns instantly.
    private void aimAt(Vec3 direction, float maxTurn, boolean snap) {
        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float targetYaw = horizontal < 1.0E-4
                ? entity.getYRot()
                : (float) (Mth.atan2(direction.z, direction.x) * (180F / Math.PI)) - 90F;
        float targetPitch = (float) -(Mth.atan2(direction.y, horizontal) * (180F / Math.PI));

        float yaw = snap ? targetYaw : Mth.approachDegrees(entity.getYRot(), targetYaw, maxTurn);
        float pitch = snap ? targetPitch : Mth.approach(entity.getXRot(), targetPitch, maxTurn);

        entity.setYRot(yaw);
        entity.yBodyRot = yaw;
        entity.yHeadRot = yaw;
        entity.setXRot(pitch);

        // Keep the look control pointing the same way so it does not fight the angles set above.
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        Vec3 eye = entity.getEyePosition();
        entity.getLookControl().setLookAt(eye.x + look.x * 16.0, eye.y + look.y * 16.0, eye.z + look.z * 16.0, 360.0F, 360.0F);
    }

    public boolean isDashing() {
        return phase == 2;
    }

    private void triggerStun() {
        isStunned = true;
        stunTicks = STUN_DURATION;
        entity.setDeltaMovement(Vec3.ZERO);
        if (!entity.level().isClientSide) {
            entity.level().broadcastEntityEvent(entity, BronzeEntity.RAM_STOP); // Stop ram
            entity.level().broadcastEntityEvent(entity, BronzeEntity.STUN_START); // Start stun
            entity.level().playSound(null, entity.blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.HOSTILE, 1.2F, 0.8F);
            entity.level().playSound(null, entity.blockPosition(), net.minecraft.sounds.SoundEvents.REDSTONE_TORCH_BURNOUT, net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.5F);
        }
        phase = 0;
    }

    @Override
    public void stop() {
        if (!isStunned) {
            entity.setRamCooldown(COOLDOWN);
            if (!entity.level().isClientSide && phase != 0) {
                entity.level().broadcastEntityEvent(entity, BronzeEntity.RAM_STOP); // Stop ram
            }
        }
        entity.setDeltaMovement(Vec3.ZERO);
        if (phase == 2 && !pierced.isEmpty()) {
            entity.holdAfterRam(HIT_HOLD_TICKS);
        }
        entity.resetFallDistance();
        phase = 0;
        hopping = false;
        lineMode = false;
        arcMode = false;
        target = null;
    }
}