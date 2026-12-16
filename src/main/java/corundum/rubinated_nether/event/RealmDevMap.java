package corundum.rubinated_nether.event;

import com.mojang.blaze3d.platform.NativeImage;
import corundum.rubinated_nether.utils.RealmClock;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmPath;
import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.MapRenderer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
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
    private static final int LEY_MAX = 0xFFFFFFFF;
    private static final int LEY_HIGH = 0xFFA8F2FF;
    private static final int LEY_MID = 0xFF99CCFF;
    private static final int LEY_LOW = 0xFFC899FF;
    private static final int LEY_NONE = 0xFF6E6E6E;
    private static final int RED = 0xFF0000FF;
    private static final int DARK_RED = 0xFF00008B;
    private static final int DARK_BLUE = 0xFF800000;
    private static final int DARK_PURPLE = 0xFF500030;
    private static final int BLACK = 0xFF000000;
    private static final int ANCHOR = 0xFFFFFF00;
    private static final int PLAYER = 0xFF00FF00;
    private static final int PATH = 0xFFFF00FF;
    private static int lastPath = -1;
    private static final double RING_RADIUS = RealmField.ANCHOR_CLEARANCE;
    private static final double RING_WIDTH = 6.0;
    private static final int CLEAR = 0;
    private static final int[] grid = new int[GRID * GRID];
    private static int cellX = Integer.MIN_VALUE;
    private static int cellZ;
    private static int cellY;
    private static long cellBucket = Long.MIN_VALUE;
    private static long[] cellAnchors;
    private static MapId overridden;
    private static double lastX = Double.NaN;
    private static double lastZ;
    private static float lastYaw;
    private static boolean dirty;
    private static double speedX = Double.NaN;
    private static double speedZ;
    private static boolean devMode;

    public static boolean isDevMode() {
        return devMode;
    }

    @SubscribeEvent
    public static void onChat(ClientChatEvent event) {
        if (!event.getMessage().strip().equalsIgnoreCase("dev")) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || !RealmFloat.isClientFloating() || !(player.getMainHandItem().is(Items.FILLED_MAP) || player.getOffhandItem().is(Items.FILLED_MAP))) {
            return;
        }
        event.setCanceled(true);
        devMode = !devMode;
        player.displayClientMessage(Component.literal(devMode ? "Dev mode enabled" : "Dev mode disabled"), true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        devMode = false;
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (!devMode) {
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
        long bucket = RealmClock.bucket();
        if (cx != cellX || cz != cellZ || cy != cellY || anchors != cellAnchors || bucket != cellBucket) {
            cellBucket = bucket;
            cellX = cx;
            cellZ = cz;
            cellY = cy;
            cellAnchors = anchors;
            rebuild(cx, cz, player.getY());
            rebuilt = true;
        }
        int pathVersion = RealmPath.version();
        boolean same = id.equals(overridden) && x == lastX && z == lastZ && yaw == lastYaw && !rebuilt && !dirty && pathVersion == lastPath;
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
        lastPath = pathVersion;
        dirty = false;
        draw(image, x, z, yaw);
        instance.texture.upload();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        readout(minecraft, player);
        if (overridden == null) {
            return;
        }
        boolean keep = player != null && RealmFloat.isClientFloating() && devMode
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

    private static void readout(Minecraft minecraft, Player player) {
        boolean show = player != null && devMode && RealmFloat.isClientFloating()
                && (player.getMainHandItem().is(Items.FILLED_MAP) || player.getOffhandItem().is(Items.FILLED_MAP));
        if (!show) {
            speedX = Double.NaN;
            return;
        }
        double x = player.getX();
        double z = player.getZ();
        double speed = 0.0;
        if (!Double.isNaN(speedX)) {
            double dx = x - speedX;
            double dz = z - speedZ;
            speed = Math.sqrt(dx * dx + dz * dz) * 20.0;
        }
        speedX = x;
        speedZ = z;
        minecraft.gui.setOverlayMessage(Component.literal(String.format("%.2f blocks/s  \u00d7%.2f", speed, RealmCompression.effective())), false);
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
        long[] anchors = cellAnchors == null ? new long[0] : cellAnchors;
        double ringInner = RING_RADIUS - RING_WIDTH;
        double ringOuter = RING_RADIUS + RING_WIDTH;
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
                    for (long key : anchors) {
                        double dx = BlockPos.getX(key) + 0.5 - wx;
                        double dz = BlockPos.getZ(key) + 0.5 - wz;
                        double sq = dx * dx + dz * dz;
                        if (sq >= ringInner * ringInner && sq <= ringOuter * ringOuter) {
                            color = ANCHOR;
                            break;
                        }
                    }
                }
                image.setPixelRGBA(i, j, color);
            }
        }
        List<double[]> path = RealmPath.points();
        if (path != null) {
            for (int k = 0; k + 1 < path.size(); k++) {
                double[] p = path.get(k);
                double[] q = path.get(k + 1);
                double pu = ((p[0] - x) * rightX + (p[2] - z) * rightZ) / BLOCKS_PER_PIXEL;
                double pv = ((p[0] - x) * forwardX + (p[2] - z) * forwardZ) / BLOCKS_PER_PIXEL;
                double qu = ((q[0] - x) * rightX + (q[2] - z) * rightZ) / BLOCKS_PER_PIXEL;
                double qv = ((q[0] - x) * forwardX + (q[2] - z) * forwardZ) / BLOCKS_PER_PIXEL;
                line(image, (int) Math.floor(centre + pu), (int) Math.floor(centre - pv), (int) Math.floor(centre + qu), (int) Math.floor(centre - qv));
            }
        }
        for (long key : anchors) {
            double dx = BlockPos.getX(key) + 0.5 - x;
            double dz = BlockPos.getZ(key) + 0.5 - z;
            double u = (dx * rightX + dz * rightZ) / BLOCKS_PER_PIXEL;
            double v = (dx * forwardX + dz * forwardZ) / BLOCKS_PER_PIXEL;
            if (u * u + v * v <= (RADIUS - 2.0) * (RADIUS - 2.0)) {
                int ax = (int) Math.floor(centre + u);
                int ay = (int) Math.floor(centre - v);
                mark(image, ax, ay, 2, BLACK);
                mark(image, ax, ay, 1, ANCHOR);
            }
        }
        double northU = sin;
        double northV = -cos;
        mark(image, (int) Math.floor(centre + northU * (RADIUS - 3.0)), (int) Math.floor(centre - northV * (RADIUS - 3.0)), 2, PLAYER);
        for (int k = 0; k < 7; k++) {
            int half = 1 + k / 2;
            for (int dx = -half; dx <= half; dx++) {
                put(image, PIXELS / 2 + dx, PIXELS / 2 - 4 + k, PLAYER);
            }
        }
    }

    private static void line(NativeImage image, int x0, int y0, int x1, int y1) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        if (dx - dy > 4 * PIXELS) {
            return;
        }
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        double centre = PIXELS / 2.0;
        while (true) {
            double u = x0 + 0.5 - centre;
            double v = y0 + 0.5 - centre;
            if (u * u + v * v <= RADIUS * RADIUS) {
                put(image, x0, y0, PATH);
            }
            if (x0 == x1 && y0 == y1) {
                return;
            }
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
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

    private static int leylineColor(double speed) {
        if (speed >= RealmCompression.MAX_FACTOR - 1.0E-6) {
            return LEY_MAX;
        }
        if (speed >= 4.0) {
            return LEY_HIGH;
        }
        if (speed >= 2.0) {
            return LEY_MID;
        }
        if (speed > 1.0 + 1.0E-6) {
            return LEY_LOW;
        }
        return LEY_NONE;
    }

    private static double speedAt(double x, double y, double z, double anchor, long[] anchors) {
        double factor = RealmCompression.factorFor(anchor);
        return 1.0 + (factor - 1.0) * RealmCompression.leylineScale(RealmCompression.leylineHeat(x, y, z, anchors));
    }

    private static int colorOf(double value, double x, double y, double z, double anchor, long[] anchors) {
        if (value > 0.0) {
            return leylineColor(speedAt(x, y, z, anchor, anchors));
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
                double anchor = RealmCompression.nearestDistance(cellAnchors, x, y, z);
                grid[j * GRID + i] = colorOf(RealmField.value(x, y, z, cellAnchors), x, y, z, anchor, cellAnchors);
            }
        }
    }
}
