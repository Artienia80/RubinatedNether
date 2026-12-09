package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmFloat;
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
    private static boolean applied;
    private static double stride;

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
        ground = Mth.clamp(ground, player.level().getMinBuildHeight(), player.level().getMaxBuildHeight());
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
        if (!RealmFloat.isClientFloating()) {
            stride = 0.0;
            RealmCompression.reset();
            return;
        }
        // Runs after the player has moved this tick, so xo/zo (start of tick) differ from getX/getZ.
        double dx = player.getX() - player.xo;
        double dy = player.getY() - player.yo;
        double dz = player.getZ() - player.zo;
        double horizontalSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * WALK_PER_SPEED;
        double verticalSpeed = RealmFloat.VERTICAL_SPEED * (player.isSprinting() ? 2.0 : 1.0);
        double vertical = dy * horizontalSpeed / verticalSpeed;
        stride += Math.sqrt(dx * dx + dz * dz + vertical * vertical);
        if (stride >= STRIDE) {
            stride -= STRIDE;
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 0.4F, 0.85F + player.getRandom().nextFloat() * 0.3F, false);
        }
        double factor = RealmCompression.limited(RealmCompression.nextFactor(player.getX(), player.getY(), player.getZ()), Math.sqrt(dx * dx + dz * dz));
        if (factor > 1.0 && (dx != 0.0 || dz != 0.0)) {
            player.move(MoverType.SELF, new Vec3(dx * (factor - 1.0), 0.0, dz * (factor - 1.0)));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RealmFloat.setClientFloating(false);
        RealmCompression.reset();
        applied = false;
        stride = 0.0;
    }
}
