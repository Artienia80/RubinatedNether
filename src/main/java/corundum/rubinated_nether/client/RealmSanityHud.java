package corundum.rubinated_nether.client;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmSanityHud {
    private static final ResourceLocation FULL = RubinatedNether.id("hud/sanity/full");
    private static final ResourceLocation HALF = RubinatedNether.id("hud/sanity/half");
    private static final ResourceLocation EMPTY = RubinatedNether.id("hud/sanity/empty");
    private static int points = -1;

    private RealmSanityHud() {
    }

    public static void set(int value) {
        points = value;
    }

    @SubscribeEvent
    public static void onHealthLayer(RenderGuiLayerEvent.Pre event) {
        if (points < 0 || !VanillaGuiLayers.PLAYER_HEALTH.equals(event.getName())) {
            return;
        }
        event.setCanceled(true);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer()) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int left = graphics.guiWidth() / 2 - 91;
        int top = graphics.guiHeight() - minecraft.gui.leftHeight;
        for (int i = 0; i < 10; i++) {
            ResourceLocation sprite = points >= i * 2 + 2 ? FULL : points == i * 2 + 1 ? HALF : EMPTY;
            graphics.blitSprite(sprite, left + i * 8, top, 9, 9);
        }
        minecraft.gui.leftHeight += 10;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        points = -1;
    }
}
