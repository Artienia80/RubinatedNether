package corundum.rubinated_nether.event;

import com.mojang.blaze3d.platform.NativeImage;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RealmDevMap {
    private static final int CELLS = 100;
    private static final int CELL_SIZE = 10;
    private static final int SCALE = 2;
    private static final int MARGIN = 8;
    private static final int YELLOW = 0xFF00FFFF;
    private static final int RED = 0xFF0000FF;
    private static final int DARK_RED = 0xFF000080;
    private static final int DARK_BLUE = 0xFF800000;
    private static final int DARK_PURPLE = 0xFF600060;
    private static final int ZERO = 0xFFFFFF00;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final ResourceLocation TEXTURE = RubinatedNether.id("dev_realm_map");
    private static DynamicTexture texture;
    private static int cellX = Integer.MIN_VALUE;
    private static int cellZ;
    private static int cellY;
    private static long[] cellAnchors;

    @SubscribeEvent
    public static void onLayer(RenderGuiLayerEvent.Post event) {
        if (FMLLoader.isProduction() || !VanillaGuiLayers.HOTBAR.equals(event.getName())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || !RealmFloat.isClientFloating() || !holdingMap(player)) {
            return;
        }
        if (texture == null) {
            texture = new DynamicTexture(CELLS, CELLS, false);
            minecraft.getTextureManager().register(TEXTURE, texture);
        }
        int cx = Mth.floor(player.getX() / CELL_SIZE);
        int cz = Mth.floor(player.getZ() / CELL_SIZE);
        int cy = Mth.floor(player.getY() / CELL_SIZE);
        long[] anchors = RealmCompression.anchors();
        if (cx != cellX || cz != cellZ || cy != cellY || anchors != cellAnchors) {
            cellX = cx;
            cellZ = cz;
            cellY = cy;
            cellAnchors = anchors;
            rebuild(cx, cz, player.getY());
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int size = CELLS * SCALE;
        graphics.blit(TEXTURE, MARGIN, MARGIN, size, size, 0.0F, 0.0F, CELLS, CELLS, CELLS, CELLS);
        double fx = player.getX() / CELL_SIZE - cx;
        double fz = player.getZ() / CELL_SIZE - cz;
        int px = MARGIN + (int) ((CELLS / 2 + fx) * SCALE);
        int pz = MARGIN + (int) ((CELLS / 2 + fz) * SCALE);
        graphics.fill(px - 1, pz - 1, px + 2, pz + 2, WHITE);
    }

    private static boolean holdingMap(Player player) {
        return player.getMainHandItem().is(Items.FILLED_MAP) || player.getOffhandItem().is(Items.FILLED_MAP)
                || player.getMainHandItem().is(Items.MAP) || player.getOffhandItem().is(Items.MAP);
    }

    private static int colorOf(double value) {
        if (value > 0.0) {
            return YELLOW;
        }
        double depth = -value;
        if (depth >= RealmField.BREAK_DEPTH) {
            return BLACK;
        }
        if (depth >= 0.8) {
            return DARK_PURPLE;
        }
        if (depth >= 0.5) {
            return DARK_BLUE;
        }
        if (depth >= 0.2) {
            return DARK_RED;
        }
        return RED;
    }

    private static void rebuild(int cx, int cz, double y) {
        NativeImage image = texture.getPixels();
        if (image == null) {
            return;
        }
        for (int j = 0; j < CELLS; j++) {
            double z = (cz - CELLS / 2 + j) * CELL_SIZE + CELL_SIZE / 2.0;
            for (int i = 0; i < CELLS; i++) {
                double x = (cx - CELLS / 2 + i) * CELL_SIZE + CELL_SIZE / 2.0;
                double anchor = RealmCompression.nearestDistance(x, y, z);
                if (RealmField.anchorInfluence(anchor) > 0.5) {
                    image.setPixelRGBA(i, j, ZERO);
                    continue;
                }
                image.setPixelRGBA(i, j, colorOf(RealmField.value(x, z, anchor)));
            }
        }
        texture.upload();
    }
}
