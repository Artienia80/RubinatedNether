package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

public final class RubinateMenuSplash {
    private static final ResourceLocation SPLASHES = ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "texts/splashes.txt");
    private static Screen lastScreen;
    private static SplashRenderer chosen;

    private RubinateMenuSplash() {
    }

    public static SplashRenderer pick(Screen screen) {
        if (screen != lastScreen || chosen == null) {
            List<String> lines = load();
            lastScreen = screen;
            chosen = lines.isEmpty() ? null : new SplashRenderer(lines.get((int) (Math.random() * lines.size())));
        }
        return chosen;
    }

    private static List<String> load() {
        List<String> lines = new ArrayList<>();
        for (Resource resource : Minecraft.getInstance().getResourceManager().getResourceStack(SPLASHES)) {
            try (BufferedReader reader = resource.openAsReader()) {
                reader.lines().map(String::trim).filter(line -> !line.isEmpty()).forEach(lines::add);
            } catch (Exception ignored) {
            }
        }
        return lines;
    }
}
