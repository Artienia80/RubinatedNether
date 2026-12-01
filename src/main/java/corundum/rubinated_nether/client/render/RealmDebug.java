package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class RealmDebug {
	private static final Logger LOGGER = LoggerFactory.getLogger("RN/RealmDebug");
	private static final boolean ENABLED = !"false".equals(System.getProperty("rn.realmDebug"));
	private static final Path CLEAR_AUX_FILE = Path.of("rn_clear_aux");
	private static final int MAX_ATTACHMENTS = 8;
	private static final long INTERVAL_NANOS = 1_000_000_000L;
	private static final Map<String, Long> LAST = new HashMap<>();
	private static boolean clearAuxEnabled;
	private static long clearAuxChecked;
	private static boolean clearAuxAnnounced;

	private RealmDebug() {
	}

	private static boolean due(String tag) {
		if (!ENABLED) return false;
		long now = System.nanoTime();
		Long last = LAST.get(tag);
		if (last != null && now - last < INTERVAL_NANOS) return false;
		LAST.put(tag, now);
		return true;
	}

	private static String packName() {
		try {
			Object name = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPackName").invoke(null);
			return String.valueOf(name);
		} catch (Throwable t) {
			return "unknown(" + t.getClass().getSimpleName() + ")";
		}
	}

	private static String framebufferState() {
		StringBuilder out = new StringBuilder();
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		out.append("drawFbo=").append(draw).append(" readFbo=").append(read);
		out.append(" drawBuffers=[");
		for (int i = 0; i < MAX_ATTACHMENTS; i++) {
			int value = GL11.glGetInteger(GL20.GL_DRAW_BUFFER0 + i);
			out.append(value == GL11.GL_NONE ? "-" : "A" + (value - GL30.GL_COLOR_ATTACHMENT0));
			if (i < MAX_ATTACHMENTS - 1) out.append(',');
		}
		out.append("] attachments=[");
		for (int i = 0; i < MAX_ATTACHMENTS; i++) {
			int type = draw == 0 ? 0 : GL30.glGetFramebufferAttachmentParameteri(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + i, GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
			out.append(type == GL11.GL_NONE ? "-" : "T");
			if (i < MAX_ATTACHMENTS - 1) out.append(',');
		}
		out.append(']');
		return out.toString();
	}

	private static String worldState() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return "no level";
		return "rain=" + mc.level.getRainLevel(1.0F)
				+ " thunder=" + mc.level.getThunderLevel(1.0F)
				+ " playerInWater=" + mc.player.isInWater()
				+ " cameraFluid=" + mc.gameRenderer.getMainCamera().getFluidInCamera()
				+ " raining=" + mc.level.isRaining();
	}

	private static String shaderClasses() {
		Object cutout = GameRenderer.getRendertypeCutoutShader();
		Object position = GameRenderer.getPositionShader();
		return "cutout=" + (cutout == null ? "null" : cutout.getClass().getName())
				+ " position=" + (position == null ? "null" : position.getClass().getName());
	}

	public static void afterBind(boolean bound, boolean translucentPass, RenderTarget main) {
		if (!due("bind" + translucentPass)) return;
		LOGGER.info("[{}] pass={} packBound={} pack='{}' mainFbo={} size={}x{} {}",
				"realmQuad", translucentPass ? "translucent" : "opaque", bound, packName(), main.frameBufferId,
				main.width, main.height, framebufferState());
		LOGGER.info("[realmQuad] {} {}", worldState(), shaderClasses());
	}

	public static void forced(boolean translucentPass, int near, int far, float depthScale, double nearestDistance, double farthestDistance) {
		if (!due("forced" + translucentPass)) return;
		LOGGER.info("[forced] pass={} near={} far={} shellDepthScale={} nearest={} farthest={} {}",
				translucentPass ? "translucent" : "opaque", near, far, depthScale, nearestDistance, farthestDistance, framebufferState());
		LOGGER.info("[forced] {} {}", worldState(), shaderClasses());
	}

	private static boolean clearAuxActive() {
		long now = System.nanoTime();
		if (now - clearAuxChecked > INTERVAL_NANOS) {
			clearAuxChecked = now;
			boolean exists = Files.exists(CLEAR_AUX_FILE);
			if (exists != clearAuxEnabled || !clearAuxAnnounced) {
				clearAuxAnnounced = true;
				LOGGER.info("[clearAux] {} (create or delete {} to toggle)", exists ? "ENABLED" : "disabled", CLEAR_AUX_FILE.toAbsolutePath());
			}
			clearAuxEnabled = exists;
		}
		return clearAuxEnabled;
	}

	public static void clearAuxAttachments() {
		if (!clearAuxActive()) return;
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		if (draw == 0) return;
		int[] original = new int[MAX_ATTACHMENTS];
		int[] all = new int[MAX_ATTACHMENTS];
		for (int i = 0; i < MAX_ATTACHMENTS; i++) {
			original[i] = GL11.glGetInteger(GL20.GL_DRAW_BUFFER0 + i);
			int type = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + i, GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
			all[i] = type == GL11.GL_NONE ? GL11.GL_NONE : GL30.GL_COLOR_ATTACHMENT0 + i;
		}
		GL20.glDrawBuffers(all);
		float[] zero = new float[] {0.0F, 0.0F, 0.0F, 0.0F};
		for (int i = 1; i < MAX_ATTACHMENTS; i++) {
			if (all[i] != GL11.GL_NONE) {
				GL30.glClearBufferfv(GL30.GL_COLOR, i, zero);
			}
		}
		GL20.glDrawBuffers(original);
		if (due("clearAux")) {
			LOGGER.info("[clearAux] cleared auxiliary attachments, before: originalDrawBuffers={}", java.util.Arrays.toString(original));
		}
	}
}
