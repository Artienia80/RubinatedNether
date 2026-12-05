package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RealmFloatClient {
    private static final int DOUBLE_TAP_TICKS = 7;
    private static boolean applied;
    private static boolean jumpWasDown;
    private static int lastPress = -100;

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!RealmFloat.isClientFloating()) {
            if (applied) {
                applied = false;
                player.setNoGravity(false);
            }
            jumpWasDown = false;
            return;
        }
        Input input = event.getInput();
        boolean jump = input.jumping;
        boolean pressed = jump && !jumpWasDown;
        jumpWasDown = jump;
        input.jumping = false;
        applied = true;
        player.noPhysics = true;
        player.fallDistance = 0.0F;
        player.setOnGround(false);

        if (player.isFallFlying()) {
            player.setNoGravity(false);
            return;
        }
        if (pressed) {
            if (player.tickCount - lastPress <= DOUBLE_TAP_TICKS && startGlide(player)) {
                lastPress = -100;
                return;
            }
            lastPress = player.tickCount;
        }

        if (player.isCrouching()) {
            double slow = player.getAttributeValue(Attributes.SNEAKING_SPEED);
            if (slow > 0.0) {
                input.forwardImpulse /= (float) slow;
                input.leftImpulse /= (float) slow;
            }
        }
        double boost = player.isSprinting() ? 2.0 : 1.0;
        double vertical = ((jump ? 1.0 : 0.0) - (input.shiftKeyDown ? 1.0 : 0.0)) * RealmFloat.VERTICAL_SPEED * boost;
        player.setNoGravity(true);
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, vertical, motion.z);
    }

    private static boolean startGlide(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.canElytraFly(player) || !player.tryToStartFallFlying()) {
            return false;
        }
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
        }
        return true;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RealmFloat.setClientFloating(false);
        applied = false;
        jumpWasDown = false;
    }
}
