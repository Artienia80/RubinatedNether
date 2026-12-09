package corundum.rubinated_nether.event;

import com.mojang.blaze3d.platform.NativeImage;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.MapRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.minecraft.world.item.MapItem;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RealmDevMap {
    private static final int GRID = 108;
    private static final int CELL_SIZE = 10;
    private static final int PIXELS = 128;
    private static final double BLOCKS_PER_PIXEL = 8.0;
    private static final double RADIUS = 63.0;
    private static final int YELLOW = 0xFF00FFFF;
    private static final int RED = 0xFF0000FF;
    private static final int DARK_RED = 0xFF000080;
    private static final int DARK_BLUE = 0xFF800000;
    private static final int DARK_PURPLE = 0xFF600060;
    private static final int ZERO = 0xFFFFFF00;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int CLEAR = 0;
    private static final int[] grid = new int[GRID * GRID];
    private static int cellX = Integer.MIN_VALUE;
    private static int cellZ;
    private static int cellY;
    private static long[] cellAnchors;
    private static MapId overridden;
    private static double lastX = Double.NaN;
    private static double lastZ;
    private static float lastYaw;
    private static boolean dirty;

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (FMLLoader.isProduction()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        ItemStack stack = event.getItemStack();
        if (player == null || minecraft.level == null || !RealmFloat.isClientFloating() || !stack.is(Items.FILLED_MAP)) {
            return;
        }
        MapId id = stack.get(DataComponents.MAP_ID);
        if (id == null) {
            return;
        }
        MapRenderer renderer = minecraft.gameRenderer.getMapRenderer();
        MapRenderer.MapInstance instance = renderer.maps.get(id.id());
        if (instance == null) {
            MapItemSavedData data = MapItem.getSavedData(id, minecraft.level);
            if (data == null) {
                return;
            }
            renderer.update(id, data);
            instance = renderer.maps.get(id.id());
            if (instance == null) {
                return;
            }
        }
        float partial = event.getPartialTick();
        double x = Mth.lerp(partial, player.xo, player.getX());
        double z = Mth.lerp(partial, player.zo, player.getZ());
        float yaw = player.getViewYRot(partial);
        int cx = Mth.floor(player.getX() / CELL_SIZE);
        int cz = Mth.floor(player.getZ() / CELL_SIZE);
        int cy = Mth.floor(player.getY() / CELL_SIZE);
        long[] anchors = RealmCompression.anchors();
        boolean rebuilt = false;
        if (cx != cellX || cz != cellZ || cy != cellY || anchors != cellAnchors) {
            cellX = cx;
            cellZ = cz;
            cellY = cy;
            cellAnchors = anchors;
            rebuild(cx, cz, player.getY());
            rebuilt = true;
        }
        boolean same = id.equals(overridden) && x == lastX && z == lastZ && yaw == lastYaw && !rebuilt && !dirty;
        instance.requiresUpload = false;
        if (same) {
            return;
        }
        NativeImage image = instance.texture.getPixels();
        if (image == null) {
            return;
        }
        overridden = id;
        lastX = x;
        lastZ = z;
        lastYaw = yaw;
        dirty = false;
        draw(image, x, z, yaw);
        instance.texture.upload();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (overridden == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        boolean keep = player != null && RealmFloat.isClientFloating() && !FMLLoader.isProduction()
                && (holds(player.getMainHandItem()) || holds(player.getOffhandItem()));
        if (keep) {
            return;
        }
        MapRenderer.MapInstance instance = minecraft.gameRenderer.getMapRenderer().maps.get(overridden.id());
        if (instance != null) {
            instance.requiresUpload = true;
        }
        overridden = null;
        lastX = Double.NaN;
    }

    private static boolean holds(ItemStack stack) {
        return stack.is(Items.FILLED_MAP) && overridden.equals(stack.get(DataComponents.MAP_ID));
    }

    private static void draw(NativeImage image, double x, double z, float yaw) {
        double rad = Math.toRadians(yaw);
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);
        double forwardX = -sin;
        double forwardZ = cos;
        double rightX = -cos;
        double rightZ = -sin;
        int originX = cellX - GRID / 2;
        int originZ = cellZ - GRID / 2;
        double centre = PIXELS / 2.0;
        for (int j = 0; j < PIXELS; j++) {
            double v = centre - (j + 0.5);
            for (int i = 0; i < PIXELS; i++) {
                double u = i + 0.5 - centre;
                int color = CLEAR;
                if (u * u + v * v <= RADIUS * RADIUS) {
                    double wx = x + (u * rightX + v * forwardX) * BLOCKS_PER_PIXEL;
                    double wz = z + (u * rightZ + v * forwardZ) * BLOCKS_PER_PIXEL;
                    int gx = Mth.floor(wx / CELL_SIZE) - originX;
                    int gz = Mth.floor(wz / CELL_SIZE) - originZ;
                    if (gx >= 0 && gx < GRID && gz >= 0 && gz < GRID) {
                        color = grid[gz * GRID + gx];
                    }
                }
                image.setPixelRGBA(i, j, color);
            }
        }
        double northU = sin;
        double northV = -cos;
        mark(image, (int) Math.floor(centre + northU * (RADIUS - 3.0)), (int) Math.floor(centre - northV * (RADIUS - 3.0)), 2, WHITE);
        for (int k = 0; k < 7; k++) {
            int half = 1 + k / 2;
            for (int dx = -half; dx <= half; dx++) {
                put(image, PIXELS / 2 + dx, PIXELS / 2 - 4 + k, WHITE);
            }
        }
    }

    private static void mark(NativeImage image, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                put(image, cx + dx, cy + dy, color);
            }
        }
    }

    private static void put(NativeImage image, int x, int y, int color) {
        if (x >= 0 && x < PIXELS && y >= 0 && y < PIXELS) {
            image.setPixelRGBA(x, y, color);
        }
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
        int originX = cx - GRID / 2;
        int originZ = cz - GRID / 2;
        for (int j = 0; j < GRID; j++) {
            double z = (originZ + j) * CELL_SIZE + CELL_SIZE / 2.0;
            for (int i = 0; i < GRID; i++) {
                double x = (originX + i) * CELL_SIZE + CELL_SIZE / 2.0;
                double anchor = RealmCompression.nearestDistance(x, y, z);
                if (RealmField.anchorInfluence(anchor) > 0.5) {
                    grid[j * GRID + i] = ZERO;
                    continue;
                }
                grid[j * GRID + i] = colorOf(RealmField.value(x, y, z, anchor));
            }
        }
    }
}
