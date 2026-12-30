package corundum.rubinated_nether.client;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.Locale;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmAmbienceDebugHud {
    private static final String[] LABELS = {"Expanse", "Null", "Ley"};

    private RealmAmbienceDebugHud() {
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        if (FMLEnvironment.production) {
            return;
        }
        event.registerAboveAll(RubinatedNether.id("realm_ambience_debug"), (graphics, deltaTracker) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui) { // F1: keep it out of screenshots
            return;
        }
        for (int i = 0; i < LABELS.length; i++) {
            RealmAmbienceSoundInstance loop = RealmAmbienceController.loop(i);
            String line = loop == null ? LABELS[i] + ": -" : String.format(Locale.ROOT, "%s: %.2f", LABELS[i], loop.getVolume());
            graphics.drawString(minecraft.font, line, graphics.guiWidth() - minecraft.font.width(line) - 4, 4 + i * 10, 0xFFFFFF, true);
        }
    }
}
