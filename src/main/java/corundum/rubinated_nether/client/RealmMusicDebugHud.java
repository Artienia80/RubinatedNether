package corundum.rubinated_nether.client;

import corundum.rubinated_nether.RubinatedNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;

import java.io.InputStream;
import java.util.Locale;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmMusicDebugHud {
    private static final Probe[] PROBES = {
            new Probe("Normal", 0, "realm_normal"),
            new Probe("Null", 1, "realm_null_distorted"),
            new Probe("Ley", 2, "realm_ley")
    };

    private static final Probe AMBIENCE = new Probe("Ambi", -1, "realm_ambience");
    private static volatile float ambienceOffset;

    private RealmMusicDebugHud() {
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        if (FMLEnvironment.production) {
            return;
        }
        event.registerAboveAll(RubinatedNether.id("realm_music_debug"), (graphics, deltaTracker) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        long now = System.nanoTime();
        int y = 4;
        for (Probe probe : PROBES) {
            String line = probe.line(minecraft, now);
            graphics.drawString(minecraft.font, line, graphics.guiWidth() - minecraft.font.width(line) - 4, y, 0xFFFFFF, true);
            y += 10;
        }
        String line = ambienceLine(minecraft);
        graphics.drawString(minecraft.font, line, graphics.guiWidth() - minecraft.font.width(line) - 4, y, 0xFFFFFF, true);
    }

    /** Position is read from OpenAL, so it wraps exactly when the loop does. */
    private static String ambienceLine(Minecraft minecraft) {
        RealmMusicSoundInstance current = RealmAmbienceController.loop();
        if (current == null) {
            return AMBIENCE.label + ": -";
        }
        ChannelAccess.ChannelHandle handle = minecraft.getSoundManager().soundEngine.instanceToChannel.get(current);
        if (handle != null) {
            handle.execute(channel -> ambienceOffset = AL10.alGetSourcef(channel.source, AL11.AL_SEC_OFFSET));
        }
        if (AMBIENCE.length < 0.0) {
            AMBIENCE.length = AMBIENCE.readLength(minecraft);
        }
        double length = AMBIENCE.length;
        double at = ambienceOffset;
        return String.format(Locale.ROOT, "%s: %.1fs / %.1fs (loops in %.1fs) - %.2f",
                AMBIENCE.label, at, length, Math.max(0.0, length - at), current.getVolume());
    }

    private static final class Probe {
        private final String label;
        private final int index;
        private final String file;
        private RealmMusicSoundInstance instance;
        private volatile boolean playing;
        private double elapsed;
        private long last;
        private double length = -1.0;

        private Probe(String label, int index, String file) {
            this.label = label;
            this.index = index;
            this.file = file;
        }

        private String line(Minecraft minecraft, long now) {
            RealmMusicSoundInstance current = RealmMusicController.track(index);
            if (current != instance) {
                instance = current;
                elapsed = 0.0;
                playing = false;
                last = now;
            }
            if (current == null) {
                last = now;
                return label + " : -";
            }
            if (length < 0.0) {
                length = readLength(minecraft);
            }
            double dt = (now - last) / 1.0E9;
            last = now;
            if (playing && !minecraft.isPaused()) {
                elapsed += dt;
                if (length > 0.0 && elapsed >= length) {
                    elapsed %= length;
                }
            }
            ChannelAccess.ChannelHandle handle = minecraft.getSoundManager().soundEngine.instanceToChannel.get(current);
            if (handle == null) {
                playing = false;
            } else {
                handle.execute(channel -> playing = channel.playing());
            }
            return String.format(Locale.ROOT, "%s : %s / %s - %.2f", label, clock(elapsed), length > 0.0 ? clock(length) : "?:??", current.getVolume());
        }

        private double readLength(Minecraft minecraft) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "sounds/" + file + ".ogg");
            try (InputStream stream = minecraft.getResourceManager().getResourceOrThrow(location).open()) {
                byte[] data = stream.readAllBytes();
                int rate = 0;
                for (int i = 0; i + 16 < data.length; i++) {
                    if (data[i] == 1 && data[i + 1] == 'v' && data[i + 2] == 'o' && data[i + 3] == 'r' && data[i + 4] == 'b' && data[i + 5] == 'i' && data[i + 6] == 's') {
                        rate = (data[i + 12] & 0xFF) | (data[i + 13] & 0xFF) << 8 | (data[i + 14] & 0xFF) << 16 | (data[i + 15] & 0xFF) << 24;
                        break;
                    }
                }
                for (int i = data.length - 14; i >= 0; i--) {
                    if (data[i] == 'O' && data[i + 1] == 'g' && data[i + 2] == 'g' && data[i + 3] == 'S') {
                        long granule = 0;
                        for (int b = 7; b >= 0; b--) {
                            granule = granule << 8 | (data[i + 6 + b] & 0xFF);
                        }
                        return rate > 0 ? granule / (double) rate : 0.0;
                    }
                }
            } catch (Exception ignored) {
            }
            return 0.0;
        }

        private static String clock(double seconds) {
            int total = (int) seconds;
            return String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60);
        }
    }
}
