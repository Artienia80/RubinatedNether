package corundum.rubinated_nether.client.render;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmAbsences {
    private static final int JUMP_WINDOW = RubinateRealmPayload.COLLAPSE_DURATION + 60;
    private static int jumpTicks;
    private static final double VIEW_RANGE = 96.0;
    private static ClientLevel cachedLevel;
    private static long cachedTime;
    private static List<RealmField.Absence> cached = List.of();
    private static final LongOpenHashSet TAKEN = new LongOpenHashSet();

    private static int takenVersion;

    static int takenVersion() {
        return takenVersion;
    }

    static List<RealmField.Absence> taken() {
        return java.util.Arrays.stream(TAKEN.toLongArray()).mapToObj(RealmField::byCell).toList();
    }

    public static void setTaken(long[] cells) {
        takenVersion++;
        TAKEN.clear();
        for (long cell : cells) {
            TAKEN.add(cell);
        }
        cachedLevel = null;
    }

    static List<RealmField.Absence> untaken(List<RealmField.Absence> absences) {
        return absences.stream().filter(absence -> !TAKEN.contains(absence.cell())).toList();
    }

    private RealmAbsences() {
    }

    public static void expectJump() {
        jumpTicks = JUMP_WINDOW;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (jumpTicks > 0) {
            jumpTicks--;
        }
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (jumpTicks > 0 && event.getNewScreen() instanceof ReceivingLevelScreen) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        jumpTicks = 0;
        TAKEN.clear();
        cachedLevel = null;
    }

    static List<RealmField.Absence> visible(ClientLevel level, Vec3 camera) {
        if (cachedLevel != level || cachedTime != level.getGameTime()) {
            cachedLevel = level;
            cachedTime = level.getGameTime();
            cached = untaken(RealmField.absences(camera.x, camera.y, camera.z, VIEW_RANGE, RealmCompression.anchors()));
        }
        return cached;
    }

    static float reveal(RealmField.Absence absence, Vec3 camera) {
        if (corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(net.minecraft.core.BlockPos.containing(absence.centre()))) {
            double sphere = corundum.rubinated_nether.utils.RealmNullSpheres.RADIUS;
            return (float) Mth.smoothstep(Mth.clamp((sphere - absence.centre().distanceTo(camera)) / (sphere * 0.25), 0.0, 1.0));
        }
        double near = Mth.clamp(absence.core() * 0.15, 3.0, 12.0);
        double edge = Math.max(absence.core() * 0.6, near * 2.5);
        double inside = (edge - absence.centre().distanceTo(camera)) / (edge - near);
        return (float) Mth.smoothstep(Mth.clamp(inside, 0.0, 1.0));
    }

    public static boolean isAimedAt(Player player) {
        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        return RealmField.aimed(untaken(RealmField.absences(eye.x, eye.y, eye.z, reach + 1.0, RealmCompression.anchors())), eye, end, 1.0) != null;
    }
}
