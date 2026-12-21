package corundum.rubinated_nether.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public final class RealmVeil {
    private static final long CLOSE_MS = 400L;
    private static final long HOLD_MS = 2500L;
    private static final long LIFT_MS = 1600L;
    private static final float LIFT_RADIUS = 128.0F;
    private static long full = -1L;
    private static ShaderInstance shader;
    private static RenderTarget depth;

    private RealmVeil() {
    }

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    public static void collapse() {
        full = Util.getMillis() + (RubinateRealmPayload.COLLAPSE_DURATION - 2) * 50L;
        RealmAbsences.expectJump();
    }

    public static void black() {
        full = Util.getMillis();
        RealmAbsences.expectJump();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        full = -1L;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (full < 0L || shader == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        long since = Util.getMillis() - full;
        if (since < -CLOSE_MS) {
            return;
        }
        float lift = (since - HOLD_MS) / (float) LIFT_MS;
        if (lift >= 1.0F) {
            full = -1L;
            return;
        }
        float strength = Math.min(1.0F, (since + CLOSE_MS) / (float) CLOSE_MS);
        float radius = 0.0F;
        if (lift > 0.0F) {
            radius = LIFT_RADIUS * (float) Math.pow(lift, 1.6);
            strength = Math.min(1.0F, (1.0F - lift) / 0.3F);
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (depth == null || depth.width != main.width || depth.height != main.height) {
            if (depth != null) {
                depth.destroyBuffers();
            }
            depth = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        }
        depth.copyDepthFrom(main);
        main.bindWrite(false);
        shader.setSampler("DepthSampler", depth.getDepthTextureId());
        shader.safeGetUniform("InverseProjection").set(new Matrix4f(event.getProjectionMatrix()).invert());
        shader.safeGetUniform("Radius").set(radius);
        shader.safeGetUniform("Strength").set(strength);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.addVertex(-1.0F, -1.0F, 0.0F);
        builder.addVertex(1.0F, -1.0F, 0.0F);
        builder.addVertex(1.0F, 1.0F, 0.0F);
        builder.addVertex(-1.0F, 1.0F, 0.0F);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
