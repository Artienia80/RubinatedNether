package corundum.rubinated_nether.client.render;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class RubyIndicator {
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath("neoforge", "textures/gui/version_check_icons.png");
    private static final ResourceLocation RUBY = ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "textures/gui/version_check_icons_ruby.png");
    private static AbstractTexture applied;

    private RubyIndicator() {
    }

    public static void tick() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        boolean wanted = RNConfig.rubyUpdateIndicator || RubinateRealmRenderer.menuPanoramaActive();
        if (wanted) {
            if (applied == null || textures.getTexture(ICONS) != applied) {
                applied = new SimpleTexture(RUBY);
                textures.register(ICONS, applied);
            }
        } else if (applied != null) {
            if (textures.getTexture(ICONS) == applied) {
                textures.register(ICONS, new SimpleTexture(ICONS));
            }
            applied = null;
        }
    }
}
