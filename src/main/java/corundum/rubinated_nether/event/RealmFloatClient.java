package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.RealmMusicController;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import corundum.rubinated_nether.content.RNParticleTypes;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmLeylines;
import corundum.rubinated_nether.utils.RealmNull;
import corundum.rubinated_nether.utils.RealmMusicZones;
import net.minecraft.client.player.Input;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RealmFloatClient {
    private static final double STRIDE = 1.67;
    private static final double WALK_PER_SPEED = 2.158;
    private static final int PREFETCH_INTERVAL = 10;
    private static final double PREFETCH_TICKS = 100.0;
    private static final double GLASS_START = 0.9;
    private static final double GLASS_FULL = 0.95;
    private static final double GLASS_CHANCE_MIN = 0.004;
    private static final double GLASS_CHANCE_MAX = 0.025;
    private static boolean applied;
    private static boolean zonesSeeded;
    private static double stride;
    private static boolean leftFoot;
    private static float forwardInput;
    private static float strafeInput;

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!RealmFloat.isClientFloating()) {
            if (applied) {
                applied = false;
                stride = 0.0;
                player.setNoGravity(false);
            }
            return;
        }
        Input input = event.getInput();
        forwardInput = input.forwardImpulse;
        strafeInput = input.leftImpulse;
        if (!applied) {
            applied = true;
            RealmFloat.setGroundY(player.getY());
        }
        boolean jump = input.jumping;
        boolean shift = input.shiftKeyDown;
        input.jumping = false;
        input.shiftKeyDown = false;
        player.noPhysics = true;
        player.fallDistance = 0.0F;
        player.setOnGround(true);
        player.setNoGravity(true);

        if (player.isCrouching()) {
            double slow = player.getAttributeValue(Attributes.SNEAKING_SPEED);
            if (slow > 0.0) {
                input.forwardImpulse /= (float) slow;
                input.leftImpulse /= (float) slow;
            }
        }

        double ground = RealmFloat.getGroundY();
        if (Math.abs(player.getY() - ground) > 2.0) {
            ground = player.getY();
        }
        double boost = player.isSprinting() ? 2.0 : 1.0;
        ground += ((jump ? 1.0 : 0.0) - (shift ? 1.0 : 0.0)) * RealmFloat.VERTICAL_SPEED * boost;
        RealmFloat.setGroundY(ground);
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, 0.0, motion.z);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() || !player.isLocalPlayer()) {
            return;
        }
        RealmMusicController.tick(RealmFloat.isClientFloating() && RubinateRealmRenderer.isActive());
        if (!RealmFloat.isClientFloating()) {
            zonesSeeded = false;
            RealmMusicController.setZones(0.0, 0.0);
            stride = 0.0;
            RealmCompression.reset();
            if (RealmNull.fadeOut()) {
                RubinateRealmRenderer.playNullGlass(player.getRandom(), 1.0F);
                RubinateRealmRenderer.playNullGlass(player.getRandom(), 0.8F);
                RubinateRealmRenderer.playNullGlass(player.getRandom(), 0.6F);
            }
            return;
        }
        RealmNull.tick(player.getX(), player.getY(), player.getZ());
        if (!zonesSeeded || player.tickCount % RealmMusicZones.INTERVAL == 0) {
            zonesSeeded = true;
            RealmMusicController.setZones(
                    RealmMusicZones.nullAmount(player.getX(), player.getY(), player.getZ()),
                    RealmMusicZones.leyAmount(player.getX(), player.getY(), player.getZ()));
        }
        if (RealmNull.broken()) {
            RealmNull.latch();
        }
        double nullDepth = RealmNull.current();
        if (nullDepth > GLASS_START) {
            double t = Mth.clamp((nullDepth - GLASS_START) / (GLASS_FULL - GLASS_START), 0.0, 1.0);
            if (player.getRandom().nextDouble() < GLASS_CHANCE_MIN + (GLASS_CHANCE_MAX - GLASS_CHANCE_MIN) * t) {
                RubinateRealmRenderer.playNullGlass(player.getRandom(), (float) (0.3 + 0.6 * t));
            }
        }
        // Runs after the player has moved this tick, so xo/zo (start of tick) differ from getX/getZ.
        double dx = player.getX() - player.xo;
        double dy = player.getY() - player.yo;
        double dz = player.getZ() - player.zo;
        if (player.tickCount % PREFETCH_INTERVAL == 0) {
            RealmLeylines.prefetch(player.getX(), player.getY(), player.getZ(), dx * PREFETCH_TICKS, dy * PREFETCH_TICKS, dz * PREFETCH_TICKS);
        }
        double horizontalSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * WALK_PER_SPEED;
        double step = Math.sqrt(dx * dx + dz * dz);
        double pacedStep = Math.min(step, horizontalSpeed * 1.25);
        double verticalSpeed = RealmFloat.VERTICAL_SPEED * (player.isSprinting() ? 2.0 : 1.0);
        double vertical = dy * horizontalSpeed / verticalSpeed;
        stride += Math.sqrt(pacedStep * pacedStep + vertical * vertical);
        if (stride >= STRIDE) {
            stride %= STRIDE;
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 0.4F, 0.85F + player.getRandom().nextFloat() * 0.3F, false);
            if (step > 0.01) {
                spawnFootprint(player);
            }
        }
        double factor = RealmCompression.nextFactor(player.getX(), player.getY(), player.getZ(), RealmPathClient.isGuided(player));
        boolean steering = forwardInput != 0.0F || strafeInput != 0.0F;
        if (factor <= 1.0 || (!steering && step <= 1.0E-6)) {
            RealmCompression.setEffective(1.0);
            return;
        }
        double base = steering ? Math.max(step, horizontalSpeed) : step;
        factor = RealmCompression.limited(factor, base);
        RealmCompression.setEffective(factor);
        double dirX;
        double dirZ;
        if (steering) {
            double yaw = Math.toRadians(player.getYRot());
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            double mx = strafeInput * cos - forwardInput * sin;
            double mz = forwardInput * cos + strafeInput * sin;
            double length = Math.sqrt(mx * mx + mz * mz);
            dirX = mx / length;
            dirZ = mz / length;
        } else {
            dirX = dx / step;
            dirZ = dz / step;
        }
        double extra = base * (factor - 1.0);
        player.move(MoverType.SELF, new Vec3(dirX * extra, 0.0, dirZ * extra));
    }

    private static void spawnFootprint(Player player) {
        leftFoot = !leftFoot;
        player.level().addParticle(RNParticleTypes.FOOTPRINT.get(), player.getX(), player.getY() + 0.02, player.getZ(), player.getYRot(), leftFoot ? 1.0 : -1.0, 0.0);
    }

    @SubscribeEvent
    public static void onPlayerReplaced(ClientPlayerNetworkEvent.Clone event) {
        RealmFloat.setClientFloating(false);
        RealmCompression.reset();
        RealmNull.reset();
        RealmMusicController.reset();
        zonesSeeded = false;
        applied = false;
        stride = 0.0;
        forwardInput = 0.0F;
        strafeInput = 0.0F;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RealmFloat.setClientFloating(false);
        RealmCompression.reset();
        RealmNull.reset();
        RealmMusicController.reset();
        zonesSeeded = false;
        applied = false;
        stride = 0.0;
        forwardInput = 0.0F;
        strafeInput = 0.0F;
    }
}
